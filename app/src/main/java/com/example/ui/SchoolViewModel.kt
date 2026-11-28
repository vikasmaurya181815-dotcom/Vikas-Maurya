package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AccessControl
import com.example.config.SchoolConfig
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Active authenticated portal session inside the school workspace.
 * Strictly separates Admin (exclusive email), Staff (verified Staff ID + password or Admin preview),
 * Student/Parent (verified Mobile + OTP), and Public Website browsing.
 */
sealed class PortalSession {
    data object PublicSite : PortalSession()
    data object Admin : PortalSession()
    data class Staff(val staffId: String, val isAdminPreview: Boolean = false) : PortalSession()
    data class StudentParent(val normalizedMobile: String) : PortalSession()
}

data class PortalDashboardKpis(
    val totalStudents: Int = 0,
    val totalStaff: Int = 0,
    val todayAttendancePct: Double = 0.0,
    val feesCollectedThisMonth: Int = 0,
    val pendingDues: Int = 0,
    val upcomingEventsCount: Int = 0,
    val classStrengths: Map<String, Int> = emptyMap(),
    val monthlyAttendanceTrend: List<Pair<String, Double>> = emptyList(),
    val classAvgResults: List<Pair<String, Double>> = emptyList()
)

data class SchoolPortalUiState(
    val loading: Boolean = true,
    val busyAction: Boolean = false,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val profile: UserPortalProfile? = null,
    val portalSession: PortalSession = PortalSession.Admin,
    val selectedStudentId: String? = null,
    val students: List<StudentRecord> = emptyList(),
    val staff: List<StaffRecord> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val feeStructures: List<FeeStructure> = emptyList(),
    val feeRecords: List<FeeRecord> = emptyList(),
    val examResults: List<ExamResult> = emptyList(),
    val notices: List<NoticeItem> = emptyList(),
    val homework: List<HomeworkItem> = emptyList(),
    val admissions: List<AdmissionApplication> = emptyList(),
    val leaveRequests: List<LeaveRequest> = emptyList(),
    val publicContent: List<PublicContentItem> = emptyList(),
    val timetable: List<TimetableSlot> = emptyList(),
    val salarySlips: List<SalarySlip> = emptyList(),
    val staffAttendance: List<StaffAttendanceRecord> = emptyList(),
    val staffDocuments: List<StaffDocumentRecord> = emptyList(),
    val staffNotifications: List<StaffNotificationRecord> = emptyList(),
    val feedbackList: List<FeedbackRecord> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val kpis: PortalDashboardKpis = PortalDashboardKpis()
) {
    val activeRole: PortalRole
        get() = when (portalSession) {
            is PortalSession.Admin, is PortalSession.PublicSite -> PortalRole.ADMIN
            is PortalSession.Staff -> PortalRole.STAFF
            is PortalSession.StudentParent -> PortalRole.STUDENT_PARENT
        }

    val viewingPublicSite: Boolean
        get() = portalSession is PortalSession.PublicSite

    val isAdminPreviewingStaff: Boolean
        get() = (portalSession as? PortalSession.Staff)?.isAdminPreview == true

    val activeStaff: StaffRecord?
        get() {
            val staffSession = portalSession as? PortalSession.Staff ?: return null
            return staff.firstOrNull {
                it.id == staffSession.staffId && (it.active || staffSession.isAdminPreview)
            }
        }

    /**
     * Strictly matches active students whose saved parentMobile equals the verified mobile.
     * NEVER falls back to arbitrary students — unknown numbers strictly receive an empty list.
     */
    val linkedParentStudents: List<StudentRecord>
        get() {
            val parentSession = portalSession as? PortalSession.StudentParent ?: return emptyList()
            val target = AccessControl.normalizeMobile(parentSession.normalizedMobile)
            if (target.length < 10) return emptyList()
            return students.filter {
                it.status == "ACTIVE" && AccessControl.normalizeMobile(it.parentMobile) == target
            }
        }

    val activeStudent: StudentRecord?
        get() {
            val linked = linkedParentStudents
            if (linked.isEmpty()) return null
            return linked.firstOrNull { it.id == selectedStudentId }
                ?: if (linked.size == 1) linked.first() else null
        }

    val hasDemoData: Boolean
        get() = profile?.demoSeeded == true || students.any { it.demoData }
}

class SchoolViewModel(
    private val repository: SchoolRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    initialSession: PortalSession = PortalSession.Admin
) : ViewModel() {

    private val _localState = MutableStateFlow(
        LocalUiOverlay(portalSession = initialSession)
    )

    private val staffLockouts = mutableMapOf<String, AccessControl.StaffLockoutState>()
    private var activeOtpChallenge: AccessControl.OtpChallenge? = null

    private data class LocalUiOverlay(
        val portalSession: PortalSession = PortalSession.Admin,
        val selectedStudentId: String? = null,
        val busyAction: Boolean = false,
        val snackbarMessage: String? = null,
        val errorMessage: String? = null
    )

    private fun <T> Flow<T>.safeFlow(label: String, defaultVal: T): Flow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Stream error [$label]: ${root.message}", root)
            _localState.update { it.copy(errorMessage = root.message ?: "Unable to sync $label") }
            emit(defaultVal)
        }

    private val coreStreams = combine(
        repository.observeProfile(currentUserId).safeFlow("profile", null),
        repository.observeStudents(currentUserId).safeFlow("students", emptyList()),
        repository.observeStaff(currentUserId).safeFlow("staff", emptyList()),
        repository.observeAttendance(currentUserId).safeFlow("attendance", emptyList()),
        repository.observeFeeRecords(currentUserId).safeFlow("fee_records", emptyList())
    ) { profile, students, staff, attendance, fees ->
        CoreBundle(profile, students, staff, attendance, fees)
    }

    private val academicStreams = combine(
        repository.observeFeeStructures(currentUserId).safeFlow("fee_structures", emptyList()),
        repository.observeExamResults(currentUserId).safeFlow("exam_results", emptyList()),
        repository.observeNotices(currentUserId).safeFlow("notices", emptyList()),
        repository.observeHomework(currentUserId).safeFlow("homework", emptyList()),
        repository.observePublicContent(currentUserId).safeFlow("public_content", emptyList())
    ) { structures, results, notices, homework, publicContent ->
        AcademicBundle(structures, results, notices, homework, publicContent)
    }

    private val opsStreams = combine(
        repository.observeAdmissions(currentUserId).safeFlow("admissions", emptyList()),
        repository.observeLeaveRequests(currentUserId).safeFlow("leave_requests", emptyList()),
        repository.observeTimetable(currentUserId).safeFlow("timetable", emptyList()),
        repository.observeSalarySlips(currentUserId).safeFlow("salary_slips", emptyList()),
        repository.observeFeedback(currentUserId).safeFlow("feedback", emptyList())
    ) { admissions, leaves, timetable, salaries, feedback ->
        OpsBundle(admissions, leaves, timetable, salaries, feedback)
    }

    private val hrAndAuditStreams = combine(
        repository.observeStaffAttendance(currentUserId).safeFlow("staff_attendance", emptyList()),
        repository.observeStaffDocuments(currentUserId).safeFlow("staff_documents", emptyList()),
        repository.observeStaffNotifications(currentUserId).safeFlow("staff_notifications", emptyList()),
        repository.observeAuditLogs(currentUserId).safeFlow("audit_logs", emptyList())
    ) { staffAtt, staffDocs, staffNotifs, audits ->
        HrAuditBundle(staffAtt, staffDocs, staffNotifs, audits)
    }

    val uiState: StateFlow<SchoolPortalUiState> = combine(
        coreStreams,
        academicStreams,
        opsStreams,
        hrAndAuditStreams,
        _localState
    ) { core, acad, ops, hr, overlay ->
        val kpis = computeKpis(core.students, core.staff, core.attendance, core.fees, acad.results, acad.publicContent)
        SchoolPortalUiState(
            loading = false,
            busyAction = overlay.busyAction,
            errorMessage = overlay.errorMessage,
            snackbarMessage = overlay.snackbarMessage,
            profile = core.profile,
            portalSession = overlay.portalSession,
            selectedStudentId = overlay.selectedStudentId,
            students = core.students.sortedWith(compareBy({ SchoolCalculators.allClasses.indexOf(it.className) }, { it.rollNumber })),
            staff = core.staff.sortedBy { it.staffCode },
            attendance = core.attendance,
            feeStructures = acad.structures.ifEmpty { SeedDataFactory.defaultFeeStructures() }
                .sortedBy { SchoolCalculators.allClasses.indexOf(it.className) },
            feeRecords = core.fees.sortedByDescending { it.monthKey },
            examResults = acad.results,
            notices = acad.notices.sortedByDescending { it.dateStr },
            homework = acad.homework.sortedByDescending { it.dueDate },
            admissions = ops.admissions.sortedByDescending { it.createdAt?.seconds ?: 0L },
            leaveRequests = ops.leaves.sortedByDescending { it.createdAt?.seconds ?: 0L },
            publicContent = acad.publicContent.sortedBy { it.displayOrder },
            timetable = ops.timetable.sortedBy { it.periodNumber },
            salarySlips = ops.salaries.sortedByDescending { it.monthKey },
            staffAttendance = hr.staffAttendance.sortedByDescending { it.dateStr },
            staffDocuments = hr.staffDocuments.sortedByDescending { it.issuedDate },
            staffNotifications = hr.staffNotifications.sortedByDescending { it.createdAt?.seconds ?: 0L },
            feedbackList = ops.feedback.sortedByDescending { it.createdAt?.seconds ?: 0L },
            auditLogs = hr.audits.sortedByDescending { it.createdAt?.seconds ?: 0L },
            kpis = kpis
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SchoolPortalUiState(loading = true, portalSession = initialSession)
    )

    init {
        if (AccessControl.isAuthorizedAdminEmail(userEmail)) {
            viewModelScope.launch {
                repository.ensurePortalProfile(
                    displayName = userDisplayName,
                    email = userEmail,
                    initialRole = PortalRole.ADMIN,
                    staffIdentifier = "",
                    parentMobile = ""
                ).onFailure { err ->
                    _localState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to initialize portal profile") }
                }
            }
        }
        // Instant deactivation watcher: immediately logs out any active (non-preview) staff session
        // the moment Admin sets their account active = false in Firestore.
        viewModelScope.launch {
            uiState.collect { state ->
                val session = state.portalSession as? PortalSession.Staff ?: return@collect
                if (!session.isAdminPreview && state.staff.isNotEmpty()) {
                    val member = state.staff.firstOrNull { it.id == session.staffId }
                    if (member == null || !member.active) {
                        _localState.update {
                            it.copy(
                                portalSession = PortalSession.PublicSite,
                                selectedStudentId = null,
                                errorMessage = "Your staff account has been deactivated by Admin."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun computeKpis(
        students: List<StudentRecord>,
        staff: List<StaffRecord>,
        attendance: List<AttendanceRecord>,
        fees: List<FeeRecord>,
        results: List<ExamResult>,
        publicContent: List<PublicContentItem>
    ): PortalDashboardKpis {
        val activeStudents = students.filter { it.status == "ACTIVE" }
        val novAtt = attendance.filter { it.monthKey == "2026-11" }
        val sepAtt = attendance.filter { it.monthKey == "2026-09" }
        val octAtt = attendance.filter { it.monthKey == "2026-10" }

        val novFees = fees.filter { it.monthKey == "2026-11" }
        val collected = novFees.sumOf { it.paidAmount }
        val pending = fees.sumOf { it.remainingDue }

        val eventsCount = publicContent.count { it.contentType == "EVENT" }
        val strengths = SchoolCalculators.allClasses.associateWith { cls ->
            activeStudents.count { it.className == cls }
        }
        val trend = listOf(
            "Sep" to SchoolCalculators.calculateAttendancePercentage(sepAtt),
            "Oct" to SchoolCalculators.calculateAttendancePercentage(octAtt),
            "Nov" to SchoolCalculators.calculateAttendancePercentage(novAtt)
        )
        val hyResults = results.filter { it.examName.contains("Half", true) }.ifEmpty { results }
        val classResults = SchoolCalculators.allClasses.map { cls ->
            val clsRes = hyResults.filter { it.className == cls }
            val avg = if (clsRes.isEmpty()) 0.0 else clsRes.map { it.percentage }.average()
            cls.removePrefix("Class ") to avg
        }

        return PortalDashboardKpis(
            totalStudents = activeStudents.size,
            totalStaff = staff.count { it.active },
            todayAttendancePct = SchoolCalculators.calculateAttendancePercentage(novAtt),
            feesCollectedThisMonth = collected,
            pendingDues = pending,
            upcomingEventsCount = eventsCount,
            classStrengths = strengths,
            monthlyAttendanceTrend = trend,
            classAvgResults = classResults
        )
    }

    fun clearSnackbar() = _localState.update { it.copy(snackbarMessage = null) }
    fun clearError() = _localState.update { it.copy(errorMessage = null) }
    fun selectStudentProfile(studentId: String?) = _localState.update { it.copy(selectedStudentId = studentId) }

    fun setViewingPublicSite(viewing: Boolean) {
        if (viewing) {
            _localState.update { it.copy(portalSession = PortalSession.PublicSite, selectedStudentId = null) }
        } else if (AccessControl.isAuthorizedAdminEmail(userEmail)) {
            _localState.update { it.copy(portalSession = PortalSession.Admin, selectedStudentId = null) }
        }
    }

    /**
     * Enters Admin portal ONLY if the signed-in Google email is vikasmauraji15@gmail.com.
     */
    fun enterAdminPortal(): String? {
        if (!AccessControl.isAuthorizedAdminEmail(userEmail)) {
            return AccessControl.UNKNOWN_USER_MESSAGE
        }
        _localState.update {
            it.copy(portalSession = PortalSession.Admin, selectedStudentId = null, errorMessage = null)
        }
        return null
    }

    /**
     * Exits Staff or Student/Parent session cleanly back to the Public Website (never into Admin).
     */
    fun exitSubPortal() {
        activeOtpChallenge = null
        _localState.update {
            it.copy(
                portalSession = PortalSession.PublicSite,
                selectedStudentId = null,
                snackbarMessage = "Signed out of portal"
            )
        }
    }

    /**
     * Allows authorized Admin to switch into any staff member's view to inspect what they see.
     */
    fun previewAsStaff(staff: StaffRecord) {
        if (!AccessControl.isAuthorizedAdminEmail(userEmail)) return
        _localState.update {
            it.copy(
                portalSession = PortalSession.Staff(staff.id, isAdminPreview = true),
                selectedStudentId = null,
                errorMessage = null,
                snackbarMessage = "Admin Preview: Viewing portal as ${staff.name} (${staff.staffCode})"
            )
        }
    }

    /**
     * Authenticates Staff strictly using Admin-created Staff ID + salted PBKDF2 password.
     * Immediately blocks deactivated accounts and records lastLoginAt on success.
     */
    suspend fun authenticateStaff(staffIdInput: String, passwordInput: String): String? {
        val code = staffIdInput.trim()
        if (code.isBlank() || passwordInput.isBlank()) {
            return "Enter both Staff ID and password."
        }
        val lockKey = code.uppercase()
        if (AccessControl.isStaffLockedOut(staffLockouts[lockKey])) {
            return "Too many failed attempts. Please wait 1 minute and try again."
        }
        val matchedRecord = uiState.value.staff.firstOrNull {
            it.staffCode.equals(code, ignoreCase = true)
        }
        if (matchedRecord != null && !matchedRecord.active) {
            return "This staff account is deactivated. Contact Admin."
        }
        val valid = matchedRecord != null && withContext(Dispatchers.Default) {
            AccessControl.verifyStaffPassword(passwordInput, matchedRecord.passwordSalt, matchedRecord.passwordHash)
        }
        if (!valid || matchedRecord == null) {
            staffLockouts[lockKey] = AccessControl.recordStaffFailure(staffLockouts[lockKey])
            return "Invalid Staff ID or password. Contact your Admin."
        }
        staffLockouts.remove(lockKey)
        _localState.update {
            it.copy(
                portalSession = PortalSession.Staff(matchedRecord.id, isAdminPreview = false),
                selectedStudentId = null,
                errorMessage = null,
                snackbarMessage = "Welcome, ${matchedRecord.name} (${matchedRecord.staffCode})"
            )
        }
        viewModelScope.launch {
            repository.recordStaffLogin(matchedRecord)
            repository.logAuditEvent(
                actorName = "${matchedRecord.name} (${matchedRecord.staffCode})",
                actorRole = "STAFF",
                action = "STAFF_LOGIN",
                targetEntity = "staff/${matchedRecord.id}",
                details = "${matchedRecord.name} signed in using Staff ID ${matchedRecord.staffCode}"
            )
        }
        return null
    }

    /**
     * Checks whether a parent mobile number is linked to at least one active student.
     * Unknown mobile numbers strictly receive an empty list and "Contact your class teacher."
     */
    fun findLinkedStudentsForMobile(rawMobile: String): List<StudentRecord> {
        val normalized = AccessControl.normalizeMobile(rawMobile)
        if (normalized.length < 10) return emptyList()
        return uiState.value.students.filter {
            it.status == "ACTIVE" && AccessControl.normalizeMobile(it.parentMobile) == normalized
        }
    }

    /**
     * Completes Student/Parent login after Firebase Phone Authentication (or test-mode demo OTP)
     * succeeds. Auto-opens single child or displays "Select Student Profile" when 2+ children match.
     */
    fun completeParentPhoneLogin(rawMobile: String): String? {
        val normalized = AccessControl.normalizeMobile(rawMobile)
        val matched = findLinkedStudentsForMobile(normalized)
        if (matched.isEmpty()) {
            return AccessControl.UNKNOWN_USER_MESSAGE
        }
        _localState.update {
            it.copy(
                portalSession = PortalSession.StudentParent(normalized),
                selectedStudentId = if (matched.size == 1) matched.first().id else null,
                errorMessage = null,
                snackbarMessage = if (matched.size > 1) {
                    "Verified! Select a student profile (${matched.size} children linked)"
                } else {
                    "Verified! Welcome, ${matched.first().name}"
                }
            )
        }
        return null
    }

    data class OtpRequestOutcome(
        val success: Boolean,
        val errorMessage: String? = null,
        val testModeOtpPreview: String? = null,
        val matchedChildrenCount: Int = 0
    )

    fun requestParentOtp(rawMobile: String): OtpRequestOutcome {
        val normalized = AccessControl.normalizeMobile(rawMobile)
        if (normalized.length < 10) {
            return OtpRequestOutcome(success = false, errorMessage = "Enter a valid 10-digit mobile number.")
        }
        val matched = findLinkedStudentsForMobile(normalized)
        if (matched.isEmpty()) {
            activeOtpChallenge = null
            return OtpRequestOutcome(success = false, errorMessage = AccessControl.UNKNOWN_USER_MESSAGE)
        }
        val challenge = AccessControl.generateOtpChallenge(normalized)
        activeOtpChallenge = challenge
        NotificationAndPaymentService.dispatchParentAlert(
            channel = "SMS",
            recipientMobile = normalized,
            message = "${SchoolConfig.SCHOOL_NAME_EN} OTP: ${challenge.otpCode} (valid for 5 minutes)."
        )
        return OtpRequestOutcome(
            success = true,
            testModeOtpPreview = if (normalized == SchoolConfig.DEMO_PARENT_MOBILE) SchoolConfig.DEMO_PARENT_OTP else null,
            matchedChildrenCount = matched.size
        )
    }

    fun verifyParentOtp(rawMobile: String, enteredOtp: String): String? {
        val normalized = AccessControl.normalizeMobile(rawMobile)
        val challenge = activeOtpChallenge
        if (challenge == null || challenge.normalizedMobile != normalized) {
            return "Please request a fresh OTP first."
        }
        val (result, updated) = AccessControl.verifyOtp(challenge, enteredOtp)
        activeOtpChallenge = updated
        return when (result) {
            is AccessControl.OtpVerificationResult.Verified -> {
                activeOtpChallenge = null
                completeParentPhoneLogin(normalized)
            }
            is AccessControl.OtpVerificationResult.Invalid ->
                "Incorrect OTP. ${result.remainingAttempts} attempts remaining."
            is AccessControl.OtpVerificationResult.Expired -> {
                activeOtpChallenge = null
                "OTP expired. Please request a new OTP."
            }
            is AccessControl.OtpVerificationResult.Locked -> {
                activeOtpChallenge = null
                "Too many incorrect OTP attempts. Please request a new OTP."
            }
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _localState.update { it.copy(busyAction = true, errorMessage = null) }
            val res = block()
            res.fold(
                onSuccess = {
                    _localState.update { it.copy(busyAction = false, snackbarMessage = successMessage) }
                },
                onFailure = { err ->
                    _localState.update {
                        it.copy(
                            busyAction = false,
                            errorMessage = err.localizedMessage ?: "Operation failed"
                        )
                    }
                }
            )
        }
    }

    fun seedDemoData() = runMutation("Loaded ${SchoolConfig.SCHOOL_NAME_EN} Demo Dataset (40 students, 5 staff, 3 months)") {
        repository.seedDemoData()
    }

    fun clearAllDemoData() = runMutation("Removed all demo records from Firestore") {
        repository.clearAllDemoData()
    }

    fun saveStudent(student: StudentRecord) {
        val previous = if (student.id.isNotBlank()) uiState.value.students.firstOrNull { it.id == student.id } else null
        runMutation("Student record saved") {
            repository.saveStudent(
                student = student,
                actorName = uiState.value.profile?.displayName ?: userDisplayName,
                actorRole = "ADMIN",
                previousStudent = previous
            )
        }
    }

    /**
     * Allows Staff with `permStudents == true` to add, edit, and move students within
     * their assigned classes only — no Admin approval required, audit-logged with teacher's name.
     */
    fun saveStudentAsStaff(staff: StaffRecord, student: StudentRecord, previousStudent: StudentRecord?) {
        val verb = when {
            previousStudent == null -> "added"
            previousStudent.className != student.className || previousStudent.section != student.section -> "moved"
            else -> "updated"
        }
        runMutation("Student ${student.name} $verb (parent mobile linked automatically)") {
            repository.saveStudentAsStaff(staff, student, previousStudent)
        }
    }

    fun deleteStudent(student: StudentRecord) = runMutation("Student deleted") {
        repository.deleteStudent(student, uiState.value.profile?.displayName ?: userDisplayName)
    }

    fun toggleClassCaptain(student: StudentRecord) {
        val roster = uiState.value.students.filter { it.className == student.className }
        val msg = if (!student.classCaptain) "${student.name} assigned as Class Captain" else "Class Captain badge removed"
        runMutation(msg) {
            repository.toggleClassCaptain(student, roster, uiState.value.profile?.displayName ?: userDisplayName)
        }
    }

    fun promoteClass(className: String) {
        val roster = uiState.value.students.filter { it.className == className }
        runMutation("Promoted $className students to next session") {
            repository.promoteClassStudents(className, roster, uiState.value.profile?.displayName ?: userDisplayName)
        }
    }

    fun importCsvStudents(csvText: String) {
        val parsed = SchoolCalculators.parseStudentsFromCsv(csvText)
        if (parsed.isEmpty()) {
            _localState.update { it.copy(errorMessage = "No valid student rows found in CSV.") }
            return
        }
        runMutation("Imported ${parsed.size} students from CSV") {
            repository.importStudentsBulk(parsed, uiState.value.profile?.displayName ?: userDisplayName)
        }
    }

    fun saveStaff(staff: StaffRecord, newPlainPassword: String? = null) {
        val duplicateCode = uiState.value.staff.any {
            it.id != staff.id && it.staffCode.equals(staff.staffCode.trim(), ignoreCase = true)
        }
        if (duplicateCode) {
            _localState.update { it.copy(errorMessage = "Staff ID '${staff.staffCode}' already exists. Choose a unique Staff ID.") }
            return
        }
        runMutation("Staff & permissions saved (${staff.staffCode})") {
            val prepared = if (!newPlainPassword.isNullOrBlank()) {
                val hashed = withContext(Dispatchers.Default) {
                    AccessControl.hashStaffPassword(newPlainPassword)
                }
                staff.copy(passwordHash = hashed.hashHex, passwordSalt = hashed.saltHex)
            } else {
                staff
            }
            repository.saveStaff(prepared, uiState.value.profile?.displayName ?: userDisplayName)
        }
    }

    fun setStaffActive(staff: StaffRecord, active: Boolean) =
        runMutation(if (active) "${staff.name} activated" else "${staff.name} deactivated & blocked") {
            repository.setStaffActive(staff, active, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun resetStaffPassword(staff: StaffRecord, newPlainPassword: String) {
        if (newPlainPassword.length < 6) {
            _localState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }
        runMutation("Password reset for ${staff.name} (${staff.staffCode})") {
            val hashed = withContext(Dispatchers.Default) {
                AccessControl.hashStaffPassword(newPlainPassword)
            }
            repository.resetStaffPassword(
                staff = staff,
                passwordHash = hashed.hashHex,
                passwordSalt = hashed.saltHex,
                actorName = uiState.value.profile?.displayName ?: userDisplayName,
                actorRole = "ADMIN"
            )
        }
    }

    suspend fun changeOwnStaffPassword(
        staff: StaffRecord,
        currentPassword: String,
        newPassword: String
    ): String? {
        if (newPassword.length < 6) return "New password must be at least 6 characters."
        val verified = withContext(Dispatchers.Default) {
            AccessControl.verifyStaffPassword(currentPassword, staff.passwordSalt, staff.passwordHash)
        }
        if (!verified) return "Current password is incorrect."
        val hashed = withContext(Dispatchers.Default) {
            AccessControl.hashStaffPassword(newPassword)
        }
        val res = repository.resetStaffPassword(
            staff = staff,
            passwordHash = hashed.hashHex,
            passwordSalt = hashed.saltHex,
            actorName = "${staff.name} (${staff.staffCode})",
            actorRole = "STAFF"
        )
        return res.fold(
            onSuccess = {
                _localState.update { it.copy(snackbarMessage = "Password updated successfully") }
                null
            },
            onFailure = { it.localizedMessage ?: "Failed to update password" }
        )
    }

    fun updateStaffSelfDetails(staff: StaffRecord, mobile: String, address: String, photoUri: String) =
        runMutation("My details updated") {
            repository.updateStaffSelfDetails(staff, mobile, address, photoUri)
        }

    fun saveSalarySlip(slip: SalarySlip) =
        runMutation("Salary slip saved for ${slip.staffName} (${slip.monthKey})") {
            repository.saveSalarySlip(slip, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun updateStaffLeaveBalances(staff: StaffRecord, casual: Int, sick: Int, earned: Int) =
        runMutation("Leave balances updated for ${staff.name}") {
            repository.updateStaffLeaveBalances(
                staff, casual, sick, earned,
                uiState.value.profile?.displayName ?: userDisplayName
            )
        }

    fun saveStaffDocument(doc: StaffDocumentRecord) =
        runMutation("Document uploaded for ${doc.staffName}") {
            repository.saveStaffDocument(doc, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun markStaffNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markStaffNotificationRead(notifId)
        }
    }

    fun adminEditAttendance(record: AttendanceRecord, newStatus: String) =
        runMutation("Attendance updated to $newStatus (audit logged)") {
            repository.adminEditAttendance(record, newStatus, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun adminReverseAttendance(record: AttendanceRecord) =
        runMutation("Attendance entry reversed (audit logged)") {
            repository.adminReverseAttendance(record, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun adminReverseExamResult(result: ExamResult) =
        runMutation("Marks entry reversed for ${result.studentName} (audit logged)") {
            repository.adminReverseExamResult(result, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun adminEditOrReverseFeePayment(
        fee: FeeRecord,
        newPaidAmount: Int,
        newConcession: Int,
        newMode: String,
        reverse: Boolean
    ) = runMutation(if (reverse) "Fee payment reversed (audit logged)" else "Fee entry updated (audit logged)") {
        repository.adminEditOrReverseFeePayment(
            fee, newPaidAmount, newConcession, newMode, reverse,
            uiState.value.profile?.displayName ?: userDisplayName
        )
    }

    fun saveHomepageQuote(
        quoteEn: String,
        attributionEn: String,
        quoteHi: String,
        attributionHi: String
    ) {
        val existing = uiState.value.publicContent.firstOrNull { it.contentType == "QUOTE" }
        val item = PublicContentItem(
            id = existing?.id?.ifBlank { "pub_homepage_quote" } ?: "pub_homepage_quote",
            contentType = "QUOTE",
            title = quoteEn.trim().ifBlank { SchoolConfig.DEFAULT_QUOTE_EN },
            subtitle = attributionEn.trim().ifBlank { SchoolConfig.DEFAULT_QUOTE_ATTRIBUTION_EN },
            description = quoteHi.trim().ifBlank { SchoolConfig.DEFAULT_QUOTE_HI },
            meta = attributionHi.trim().ifBlank { SchoolConfig.DEFAULT_QUOTE_ATTRIBUTION_HI },
            imageKey = "",
            displayOrder = 0,
            demoData = false
        )
        runMutation("Homepage quote updated (English & Hindi)") {
            repository.savePublicContent(item, uiState.value.profile?.displayName ?: userDisplayName)
        }
    }

    fun saveClassAttendance(dateStr: String, entries: List<Pair<StudentRecord, String>>, markedBy: String, role: String) {
        val absentStudents = entries.filter { it.second == "ABSENT" }.map { it.first }
        runMutation("Attendance saved for $dateStr (${absentStudents.size} absent alerts queued)") {
            val res = repository.saveClassAttendance(dateStr, entries, markedBy, role)
            if (res.isSuccess) {
                absentStudents.forEach { stu ->
                    NotificationAndPaymentService.dispatchParentAlert(
                        "SMS/WhatsApp",
                        stu.parentMobile,
                        "${SchoolConfig.SCHOOL_NAME_EN}: ${stu.name} (${stu.className}) was marked ABSENT on $dateStr."
                    )
                }
            }
            res
        }
    }

    fun recordFeePayment(
        fee: FeeRecord,
        additionalPayment: Int,
        concession: Int,
        paymentMode: String,
        slipUri: String = fee.slipUri,
        razorpayRef: String = fee.razorpayRef,
        actorName: String,
        actorRole: String
    ) = runMutation("Payment recorded & receipt updated") {
        repository.recordFeePayment(
            fee, additionalPayment, concession, paymentMode, slipUri, razorpayRef, actorName, actorRole
        )
    }

    fun saveFeeStructure(structure: FeeStructure) = runMutation("Fee structure updated for ${structure.className}") {
        repository.saveFeeStructure(structure, uiState.value.profile?.displayName ?: userDisplayName)
    }

    fun saveExamMarks(
        student: StudentRecord,
        examName: String,
        math: Int,
        science: Int,
        english: Int,
        hindi: Int,
        social: Int,
        published: Boolean,
        actorName: String,
        actorRole: String
    ) {
        val existingClassResults = uiState.value.examResults.filter {
            it.className == student.className && it.examName == examName
        }
        runMutation("Marks & rank saved for ${student.name}") {
            val res = repository.saveExamResult(
                student, examName, math, science, english, hindi, social,
                published, existingClassResults, actorName, actorRole
            )
            if (res.isSuccess && published) {
                NotificationAndPaymentService.dispatchParentAlert(
                    "WhatsApp",
                    student.parentMobile,
                    "${SchoolConfig.SCHOOL_NAME_EN}: $examName result published for ${student.name}."
                )
            }
            res
        }
    }

    fun postNotice(notice: NoticeItem, actorName: String, actorRole: String) {
        val activeStaffIds = uiState.value.staff.filter { it.active }.map { it.id }
        runMutation("Notice published") {
            repository.addNotice(notice, actorName, actorRole, notifyStaffIds = activeStaffIds)
        }
    }

    fun postHomework(hw: HomeworkItem, actorName: String, actorRole: String) =
        runMutation("${hw.materialType.replace('_', ' ')} uploaded") {
            repository.addHomework(hw, actorName, actorRole)
        }

    fun submitAdmission(app: AdmissionApplication) =
        runMutation("Admission application submitted successfully") {
            repository.submitAdmission(app)
        }

    fun updateAdmissionStatus(app: AdmissionApplication, newStatus: String) =
        runMutation("Admission marked $newStatus") {
            repository.updateAdmissionStatus(app, newStatus, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun submitLeave(leave: LeaveRequest) =
        runMutation("Leave application submitted") {
            repository.submitLeaveRequest(leave)
        }

    fun updateLeaveStatus(leaveId: String, status: String) {
        val leave = uiState.value.leaveRequests.firstOrNull { it.id == leaveId } ?: return
        val staffMember = if (leave.requesterRole == "STAFF") {
            uiState.value.staff.firstOrNull { it.id == leave.requesterId }
        } else null
        runMutation("Leave marked $status") {
            repository.updateLeaveStatusWithBalance(
                leave = leave,
                status = status,
                staffMember = staffMember,
                actorName = uiState.value.profile?.displayName ?: userDisplayName
            )
        }
    }

    fun savePublicContent(item: PublicContentItem) =
        runMutation("Website content saved") {
            repository.savePublicContent(item, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun deletePublicContent(itemId: String) =
        runMutation("Website item deleted") {
            repository.deletePublicContent(itemId, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun addTimetableSlot(slot: TimetableSlot) =
        runMutation("Timetable period added") {
            repository.addTimetableSlot(slot, uiState.value.profile?.displayName ?: userDisplayName)
        }

    fun submitFeedback(feedback: FeedbackRecord) =
        runMutation("Feedback submitted to school office") {
            repository.submitFeedback(feedback)
        }

    fun toggleTwoFactor(enabled: Boolean) =
        runMutation(if (enabled) "Admin 2FA (OTP) enabled" else "Admin 2FA disabled") {
            repository.updateActivePortalContext(PortalRole.ADMIN, twoFactorEnabled = enabled)
        }

    private data class CoreBundle(
        val profile: UserPortalProfile?,
        val students: List<StudentRecord>,
        val staff: List<StaffRecord>,
        val attendance: List<AttendanceRecord>,
        val fees: List<FeeRecord>
    )

    private data class AcademicBundle(
        val structures: List<FeeStructure>,
        val results: List<ExamResult>,
        val notices: List<NoticeItem>,
        val homework: List<HomeworkItem>,
        val publicContent: List<PublicContentItem>
    )

    private data class OpsBundle(
        val admissions: List<AdmissionApplication>,
        val leaves: List<LeaveRequest>,
        val timetable: List<TimetableSlot>,
        val salaries: List<SalarySlip>,
        val feedback: List<FeedbackRecord>
    )

    private data class HrAuditBundle(
        val staffAttendance: List<StaffAttendanceRecord>,
        val staffDocuments: List<StaffDocumentRecord>,
        val staffNotifications: List<StaffNotificationRecord>,
        val audits: List<AuditLogEntry>
    )

    private companion object {
        const val TAG = "SchoolVM"
    }
}
