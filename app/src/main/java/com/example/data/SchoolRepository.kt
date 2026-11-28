package com.example.data

import android.content.Context
import com.example.R
import com.example.auth.AccessControl
import com.example.config.SchoolConfig
import com.example.domain.SchoolCalculators
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (!AccessControl.isAuthorizedAdminEmail(user.email)) {
            throw SecurityException(AccessControl.UNKNOWN_USER_MESSAGE)
        }
        return user.uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun todayDateStr(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun generateDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun <T> observeCollection(
        uid: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$collectionName"
        emitAll(
            userRoot(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(uid: String): Flow<UserPortalProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userRoot(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPortalProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudents(uid: String) = observeCollection(uid, "students", StudentRecord::class.java)
    fun observeStaff(uid: String) = observeCollection(uid, "staff", StaffRecord::class.java)
    fun observeAttendance(uid: String) = observeCollection(uid, "attendance", AttendanceRecord::class.java)
    fun observeFeeStructures(uid: String) = observeCollection(uid, "fee_structures", FeeStructure::class.java)
    fun observeFeeRecords(uid: String) = observeCollection(uid, "fee_records", FeeRecord::class.java)
    fun observeExamResults(uid: String) = observeCollection(uid, "exam_results", ExamResult::class.java)
    fun observeNotices(uid: String) = observeCollection(uid, "notices", NoticeItem::class.java)
    fun observeHomework(uid: String) = observeCollection(uid, "homework", HomeworkItem::class.java)
    fun observeAdmissions(uid: String) = observeCollection(uid, "admissions", AdmissionApplication::class.java)
    fun observeLeaveRequests(uid: String) = observeCollection(uid, "leave_requests", LeaveRequest::class.java)
    fun observePublicContent(uid: String) = observeCollection(uid, "public_content", PublicContentItem::class.java)
    fun observeTimetable(uid: String) = observeCollection(uid, "timetable", TimetableSlot::class.java)
    fun observeSalarySlips(uid: String) = observeCollection(uid, "salary_slips", SalarySlip::class.java)
    fun observeStaffAttendance(uid: String) = observeCollection(uid, "staff_attendance", StaffAttendanceRecord::class.java)
    fun observeStaffDocuments(uid: String) = observeCollection(uid, "staff_documents", StaffDocumentRecord::class.java)
    fun observeStaffNotifications(uid: String) = observeCollection(uid, "staff_notifications", StaffNotificationRecord::class.java)
    fun observeFeedback(uid: String) = observeCollection(uid, "feedback", FeedbackRecord::class.java)
    fun observeAuditLogs(uid: String) = observeCollection(uid, "audit_logs", AuditLogEntry::class.java)

    suspend fun ensurePortalProfile(
        displayName: String,
        email: String,
        initialRole: PortalRole,
        staffIdentifier: String,
        parentMobile: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val profile = UserPortalProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "Principal Admin" },
                    email = email,
                    activeRole = initialRole.code,
                    activeStaffId = staffIdentifier.ifBlank { "stf_01" },
                    activeParentMobile = parentMobile.ifBlank { SchoolConfig.DEMO_PARENT_MOBILE },
                    demoSeeded = false,
                    academicSession = SchoolConfig.ACADEMIC_SESSION,
                    twoFactorEnabled = false
                )
                docRef.set(profile.toCreateMap(uid)).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "activeRole" to initialRole.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (staffIdentifier.isNotBlank()) updates["activeStaffId"] = staffIdentifier.take(80)
                if (parentMobile.isNotBlank()) updates["activeParentMobile"] = parentMobile.take(20)
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActivePortalContext(
        role: PortalRole,
        activeStaffId: String? = null,
        activeParentMobile: String? = null,
        academicSession: String? = null,
        twoFactorEnabled: Boolean? = null
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "activeRole" to role.code,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (activeStaffId != null) updates["activeStaffId"] = activeStaffId.take(80)
            if (activeParentMobile != null) updates["activeParentMobile"] = activeParentMobile.take(20)
            if (academicSession != null) updates["academicSession"] = academicSession.take(30)
            if (twoFactorEnabled != null) updates["twoFactorEnabled"] = twoFactorEnabled
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        uid: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetEntity: String,
        details: String,
        demoData: Boolean = false
    ) {
        val logId = generateDocId("log")
        val entry = AuditLogEntry(
            userId = uid,
            actorName = actorName.ifBlank { "Portal User" },
            actorRole = actorRole.ifBlank { "ADMIN" },
            action = action,
            targetEntity = targetEntity,
            details = details,
            demoData = demoData
        )
        userRoot(uid).collection("audit_logs").document(logId)
            .set(entry.toCreateMap(uid))
            .await()
    }

    // --- SEED & ONE-CLICK REMOVE DEMO DATA ---

    suspend fun seedDemoData(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/seed"
            // Clear any previously seeded demo records first so deterministic seed IDs always trigger create rules cleanly
            clearAllDemoData()
            val operations = withContext(Dispatchers.Default) {
                val students = SeedDataFactory.seedStudents()
                val staff = SeedDataFactory.seedStaff()
                val structures = SeedDataFactory.defaultFeeStructures()
                val attendance = SeedDataFactory.seedAttendance(students)
                val feeRecords = SeedDataFactory.seedFeeRecords(students, structures)
                val examResults = SeedDataFactory.seedExamResults(students)
                val notices = SeedDataFactory.defaultNotices()
                val homework = SeedDataFactory.seedHomework()
                val publicContent = SeedDataFactory.defaultPublicContent()
                val timetable = SeedDataFactory.seedTimetable()
                val salarySlips = SeedDataFactory.seedSalarySlips(staff)
                val staffAttendance = SeedDataFactory.seedStaffAttendance(staff)
                val staffDocuments = SeedDataFactory.seedStaffDocuments(staff)
                val staffNotifications = SeedDataFactory.seedStaffNotifications(staff)
                val admissions = SeedDataFactory.seedAdmissions()
                val leaves = SeedDataFactory.seedLeaveRequests()

                buildList<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>> {
                    students.forEach { add(userRoot(uid).collection("students").document(it.id) to it.toCreateMap(uid)) }
                    staff.forEach { add(userRoot(uid).collection("staff").document(it.id) to it.toCreateMap(uid)) }
                    structures.forEach { add(userRoot(uid).collection("fee_structures").document(it.id) to it.toCreateMap(uid)) }
                    attendance.forEach { add(userRoot(uid).collection("attendance").document(it.id) to it.toCreateMap(uid)) }
                    feeRecords.forEach { add(userRoot(uid).collection("fee_records").document(it.id) to it.toCreateMap(uid)) }
                    examResults.forEach { add(userRoot(uid).collection("exam_results").document(it.id) to it.toCreateMap(uid)) }
                    notices.forEach { add(userRoot(uid).collection("notices").document(it.id) to it.toCreateMap(uid)) }
                    homework.forEach { add(userRoot(uid).collection("homework").document(it.id) to it.toCreateMap(uid)) }
                    publicContent.forEach { add(userRoot(uid).collection("public_content").document(it.id) to it.toCreateMap(uid)) }
                    timetable.forEach { add(userRoot(uid).collection("timetable").document(it.id) to it.toCreateMap(uid)) }
                    salarySlips.forEach { add(userRoot(uid).collection("salary_slips").document(it.id) to it.toCreateMap(uid)) }
                    staffAttendance.forEach { add(userRoot(uid).collection("staff_attendance").document(it.id) to it.toCreateMap(uid)) }
                    staffDocuments.forEach { add(userRoot(uid).collection("staff_documents").document(it.id) to it.toCreateMap(uid)) }
                    staffNotifications.forEach { add(userRoot(uid).collection("staff_notifications").document(it.id) to it.toCreateMap(uid)) }
                    admissions.forEach { add(userRoot(uid).collection("admissions").document(it.id) to it.toCreateMap(uid)) }
                    leaves.forEach { add(userRoot(uid).collection("leave_requests").document(it.id) to it.toCreateMap(uid)) }
                }
            }

            operations.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.set(ref, payload) }
                batch.commit().await()
            }

            userRoot(uid).update(
                mapOf("demoSeeded" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            writeAuditLog(
                uid = uid,
                actorName = SchoolConfig.PRINCIPAL_NAME,
                actorRole = "ADMIN",
                action = "SEED_DEMO_DATA",
                targetEntity = "school",
                details = "Loaded 40 students, 5 staff, 3 months attendance & fees, HR records, 2 exams, and public content (DEMO DATA).",
                demoData = true
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllDemoData(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/clear_demo"
            val collections = listOf(
                "students", "staff", "attendance", "staff_attendance", "staff_documents",
                "staff_notifications", "fee_structures", "fee_records", "exam_results",
                "notices", "homework", "admissions", "leave_requests",
                "public_content", "timetable", "salary_slips", "feedback", "audit_logs"
            )
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (col in collections) {
                val snap = userRoot(uid).collection(col).whereEqualTo("demoData", true).get().await()
                snap.documents.forEach { refsToDelete += it.reference }
            }
            refsToDelete.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            userRoot(uid).update(
                mapOf("demoSeeded" to false, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- STUDENT CRUD & ACTIONS ---

    suspend fun saveStudent(
        student: StudentRecord,
        actorName: String,
        actorRole: String = "ADMIN",
        previousStudent: StudentRecord? = null
    ): Result<Unit> {
        var path = "students"
        return try {
            val uid = requireUserId()
            val normalizedMobile = AccessControl.normalizeMobile(student.parentMobile)
            require(normalizedMobile.length >= 10) { "Parent mobile number must have at least 10 digits." }
            val sanitized = student.copy(
                admissionNo = student.admissionNo.ifBlank { "${SchoolConfig.SCHOOL_SHORT_CODE}-${SchoolConfig.COPYRIGHT_YEAR}-${(300..999).random()}" },
                parentName = student.parentName.ifBlank { "Parent of ${student.name}" },
                parentMobile = normalizedMobile
            )
            val isNew = sanitized.id.isBlank()
            val docId = if (isNew) generateDocId("stu") else sanitized.id
            val ref = userRoot(uid).collection("students").document(docId)
            path = ref.path
            if (isNew) {
                ref.set(sanitized.toCreateMap(uid)).await()
                val action = if (actorRole == "STAFF") "STAFF_ADD_STUDENT" else "ADD_STUDENT"
                writeAuditLog(
                    uid = uid,
                    actorName = actorName,
                    actorRole = actorRole,
                    action = action,
                    targetEntity = "students/$docId",
                    details = "$actorName added ${sanitized.name} (Roll #${sanitized.rollNumber}, ${sanitized.className}-${sanitized.section}, Parent Mobile: ${sanitized.parentMobile})"
                )
            } else {
                ref.update(
                    mapOf(
                        "admissionNo" to sanitized.admissionNo.take(40),
                        "name" to sanitized.name.take(100),
                        "className" to sanitized.className.take(20),
                        "section" to sanitized.section.take(10),
                        "rollNumber" to sanitized.rollNumber.coerceIn(1, 500),
                        "parentName" to sanitized.parentName.take(100),
                        "parentMobile" to sanitized.parentMobile.take(15),
                        "address" to sanitized.address.take(240),
                        "photoUri" to sanitized.photoUri.take(500),
                        "feeConcession" to sanitized.feeConcession.coerceIn(0, 100000),
                        "status" to sanitized.status,
                        "classCaptain" to sanitized.classCaptain,
                        "transportRoute" to sanitized.transportRoute.take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val changes = buildStudentChangeSummary(previousStudent, sanitized)
                val moved = previousStudent != null &&
                    (previousStudent.className != sanitized.className || previousStudent.section != sanitized.section)
                val action = when {
                    actorRole == "STAFF" && moved -> "STAFF_MOVE_STUDENT"
                    actorRole == "STAFF" -> "STAFF_EDIT_STUDENT"
                    moved -> "MOVE_STUDENT"
                    else -> "UPDATE_STUDENT"
                }
                writeAuditLog(
                    uid = uid,
                    actorName = actorName,
                    actorRole = actorRole,
                    action = action,
                    targetEntity = "students/$docId",
                    details = "$actorName updated ${sanitized.name}: $changes"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudentAsStaff(
        staff: StaffRecord,
        student: StudentRecord,
        previousStudent: StudentRecord?
    ): Result<Unit> {
        if (!staff.active || !staff.permStudents) {
            return Result.failure(SecurityException("You do not have permission to manage students."))
        }
        if (student.className !in staff.assignedClasses) {
            return Result.failure(SecurityException("You can only add or move students within your assigned classes (${staff.assignedClasses.joinToString()})."))
        }
        if (previousStudent != null && previousStudent.className !in staff.assignedClasses) {
            return Result.failure(SecurityException("You cannot edit students outside your assigned classes."))
        }
        return saveStudent(
            student = student,
            actorName = "${staff.name} (${staff.staffCode})",
            actorRole = "STAFF",
            previousStudent = previousStudent
        )
    }

    private fun buildStudentChangeSummary(before: StudentRecord?, after: StudentRecord): String {
        if (before == null) {
            return "${after.className}-${after.section}, Roll #${after.rollNumber}, Mobile ${after.parentMobile}"
        }
        val parts = mutableListOf<String>()
        if (before.name != after.name) parts += "Name '${before.name}' -> '${after.name}'"
        if (before.className != after.className || before.section != after.section) {
            parts += "Moved ${before.className}-${before.section} -> ${after.className}-${after.section}"
        }
        if (before.rollNumber != after.rollNumber) parts += "Roll #${before.rollNumber} -> #${after.rollNumber}"
        if (before.parentMobile != after.parentMobile) parts += "Parent Mobile ${before.parentMobile} -> ${after.parentMobile}"
        if (before.parentName != after.parentName) parts += "Parent '${before.parentName}' -> '${after.parentName}'"
        if (before.photoUri != after.photoUri) parts += "Photo updated"
        return if (parts.isEmpty()) "Profile saved (${after.className}-${after.section})" else parts.joinToString("; ")
    }

    suspend fun logAuditEvent(
        actorName: String,
        actorRole: String,
        action: String,
        targetEntity: String,
        details: String
    ): Result<Unit> {
        var path = "audit_logs"
        return try {
            val uid = requireUserId()
            path = "users/$uid/audit_logs"
            writeAuditLog(uid, actorName, actorRole, action, targetEntity, details, demoData = false)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(student: StudentRecord, actorName: String): Result<Unit> {
        var path = "students/${student.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("students").document(student.id)
            path = ref.path
            ref.delete().await()
            writeAuditLog(uid, actorName, "ADMIN", "DELETE_STUDENT", "students/${student.id}", "Removed ${student.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleClassCaptain(
        targetStudent: StudentRecord,
        classRoster: List<StudentRecord>,
        actorName: String
    ): Result<Unit> {
        var path = "students/${targetStudent.id}"
        return try {
            val uid = requireUserId()
            val makeCaptain = !targetStudent.classCaptain
            val batch = db.batch()
            if (makeCaptain) {
                // Only one captain per class
                classRoster.filter { it.classCaptain && it.id != targetStudent.id }.forEach { prev ->
                    batch.update(
                        userRoot(uid).collection("students").document(prev.id),
                        mapOf("classCaptain" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
            }
            val ref = userRoot(uid).collection("students").document(targetStudent.id)
            path = ref.path
            batch.update(ref, mapOf("classCaptain" to makeCaptain, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            val verb = if (makeCaptain) "Assigned Class Captain" else "Removed Class Captain"
            writeAuditLog(uid, actorName, "ADMIN", "CLASS_CAPTAIN", "students/${targetStudent.id}", "$verb: ${targetStudent.name} (${targetStudent.className})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteClassStudents(className: String, roster: List<StudentRecord>, actorName: String): Result<Unit> {
        var path = "students"
        return try {
            val uid = requireUserId()
            val nextClass = SchoolCalculators.nextClassName(className)
            val batch = db.batch()
            roster.filter { it.status == "ACTIVE" }.forEach { s ->
                val ref = userRoot(uid).collection("students").document(s.id)
                path = ref.path
                val newStatus = if (className == "Class 12") "PROMOTED" else "ACTIVE"
                batch.update(
                    ref,
                    mapOf(
                        "className" to nextClass,
                        "status" to newStatus,
                        "academicSession" to "2027-28",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAuditLog(uid, actorName, "ADMIN", "PROMOTE_CLASS", "students", "Promoted $className (${roster.size} students) -> $nextClass")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun importStudentsBulk(students: List<StudentRecord>, actorName: String): Result<Unit> {
        var path = "students/bulk"
        return try {
            val uid = requireUserId()
            students.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { s ->
                    val ref = userRoot(uid).collection("students").document(generateDocId("stu"))
                    batch.set(ref, s.toCreateMap(uid))
                }
                batch.commit().await()
            }
            writeAuditLog(uid, actorName, "ADMIN", "CSV_IMPORT", "students", "Imported ${students.size} students via CSV")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- STAFF & PERMISSIONS ---

    suspend fun saveStaff(staff: StaffRecord, actorName: String): Result<Unit> {
        var path = "staff"
        return try {
            val uid = requireUserId()
            val isNew = staff.id.isBlank()
            val docId = if (isNew) generateDocId("stf") else staff.id
            val ref = userRoot(uid).collection("staff").document(docId)
            path = ref.path
            if (isNew) {
                ref.set(staff.toCreateMap(uid)).await()
                writeAuditLog(uid, actorName, "ADMIN", "ADD_STAFF", "staff/$docId", "Added ${staff.name} (${staff.staffCode})")
            } else {
                val updates = mutableMapOf<String, Any>(
                    "staffCode" to staff.staffCode.take(30),
                    "name" to staff.name.take(100),
                    "mobile" to staff.mobile.take(15),
                    "email" to staff.email.take(160),
                    "address" to staff.address.take(240),
                    "photoUri" to staff.photoUri.take(500),
                    "joiningDate" to staff.joiningDate.take(20),
                    "designation" to staff.designation.take(80),
                    "subject" to staff.subject.take(60),
                    "assignedClasses" to staff.assignedClasses.take(20),
                    "permAttendance" to staff.permAttendance,
                    "permNotices" to staff.permNotices,
                    "permStudents" to staff.permStudents,
                    "permResults" to staff.permResults,
                    "permFees" to staff.permFees,
                    "permCompleteClassData" to staff.permCompleteClassData,
                    "monthlySalary" to staff.monthlySalary.coerceIn(0, 500000),
                    "leaveBalanceCasual" to staff.leaveBalanceCasual.coerceIn(0, 100),
                    "leaveBalanceSick" to staff.leaveBalanceSick.coerceIn(0, 100),
                    "leaveBalanceEarned" to staff.leaveBalanceEarned.coerceIn(0, 100),
                    "active" to staff.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (staff.passwordHash.isNotBlank() && staff.passwordSalt.isNotBlank()) {
                    updates["passwordHash"] = staff.passwordHash.take(160)
                    updates["passwordSalt"] = staff.passwordSalt.take(64)
                }
                ref.update(updates).await()
                writeAuditLog(uid, actorName, "ADMIN", "UPDATE_STAFF_PERMISSIONS", "staff/$docId", "Updated permissions/classes/credentials for ${staff.name} (${staff.staffCode})")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setStaffActive(staff: StaffRecord, active: Boolean, actorName: String): Result<Unit> {
        var path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("staff").document(staff.id)
            path = ref.path
            ref.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val action = if (active) "STAFF_ACTIVATED" else "STAFF_DEACTIVATED"
            val verb = if (active) "Activated" else "Deactivated"
            writeAuditLog(
                uid, actorName, "ADMIN", action, "staff/${staff.id}",
                "$verb staff account ${staff.name} (${staff.staffCode})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetStaffPassword(
        staff: StaffRecord,
        passwordHash: String,
        passwordSalt: String,
        actorName: String,
        actorRole: String
    ): Result<Unit> {
        var path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("staff").document(staff.id)
            path = ref.path
            ref.update(
                mapOf(
                    "passwordHash" to passwordHash.take(160),
                    "passwordSalt" to passwordSalt.take(64),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val action = if (actorRole == "STAFF") "STAFF_CHANGE_PASSWORD" else "STAFF_PASSWORD_RESET"
            val detail = if (actorRole == "STAFF") {
                "${staff.name} (${staff.staffCode}) changed their portal password"
            } else {
                "$actorName reset password for ${staff.name} (${staff.staffCode})"
            }
            writeAuditLog(uid, actorName, actorRole, action, "staff/${staff.id}", detail)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStaffLogin(staff: StaffRecord): Result<Unit> {
        var path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("staff").document(staff.id)
            path = ref.path
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            ref.update(
                mapOf(
                    "lastLoginAt" to stamp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffSelfDetails(
        staff: StaffRecord,
        mobile: String,
        address: String,
        photoUri: String
    ): Result<Unit> {
        var path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val normalizedMobile = AccessControl.normalizeMobile(mobile)
            require(normalizedMobile.length >= 10) { "Enter a valid 10-digit mobile number." }
            val ref = userRoot(uid).collection("staff").document(staff.id)
            path = ref.path
            ref.update(
                mapOf(
                    "mobile" to normalizedMobile.take(15),
                    "address" to address.trim().take(240),
                    "photoUri" to photoUri.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                uid,
                "${staff.name} (${staff.staffCode})",
                "STAFF",
                "STAFF_UPDATE_PROFILE",
                "staff/${staff.id}",
                "Updated phone ($normalizedMobile), address, or photo"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffLeaveBalances(
        staff: StaffRecord,
        casual: Int,
        sick: Int,
        earned: Int,
        actorName: String
    ): Result<Unit> {
        var path = "staff/${staff.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("staff").document(staff.id)
            path = ref.path
            ref.update(
                mapOf(
                    "leaveBalanceCasual" to casual.coerceIn(0, 100),
                    "leaveBalanceSick" to sick.coerceIn(0, 100),
                    "leaveBalanceEarned" to earned.coerceIn(0, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_UPDATE_LEAVE_BALANCE", "staff/${staff.id}",
                "Set leave balances for ${staff.name}: Casual=$casual, Sick=$sick, Earned=$earned"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeStaffNotification(
        uid: String,
        staffId: String,
        category: String,
        title: String,
        message: String
    ) {
        val docId = generateDocId("snot")
        val notif = StaffNotificationRecord(
            id = docId,
            userId = uid,
            staffId = staffId,
            category = category,
            title = title,
            message = message,
            read = false,
            demoData = false
        )
        userRoot(uid).collection("staff_notifications").document(docId)
            .set(notif.toCreateMap(uid))
            .await()
    }

    suspend fun saveSalarySlip(slip: SalarySlip, actorName: String): Result<Unit> {
        var path = "salary_slips"
        return try {
            val uid = requireUserId()
            val netPay = (slip.basicPay + slip.allowance - slip.deduction).coerceAtLeast(0)
            val paidDate = if (slip.status == "PAID") slip.paidDate.ifBlank { todayDateStr() } else ""
            val docId = slip.id.ifBlank { "sal_${slip.monthKey}_${slip.staffId}" }
            val ref = userRoot(uid).collection("salary_slips").document(docId)
            path = ref.path
            val prepared = slip.copy(id = docId, netPay = netPay, paidDate = paidDate)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "basicPay" to prepared.basicPay.coerceIn(0, 500000),
                        "allowance" to prepared.allowance.coerceIn(0, 200000),
                        "deduction" to prepared.deduction.coerceIn(0, 200000),
                        "netPay" to prepared.netPay.coerceIn(0, 700000),
                        "paidDate" to prepared.paidDate.take(20),
                        "status" to prepared.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(prepared.toCreateMap(uid)).await()
            }
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_SAVE_SALARY_SLIP", "salary_slips/$docId",
                "Salary slip ${prepared.monthKey} for ${prepared.staffName}: Net Rs. ${prepared.netPay} (${prepared.status})"
            )
            writeStaffNotification(
                uid = uid,
                staffId = prepared.staffId,
                category = "SALARY",
                title = "Salary Slip Updated (${prepared.monthKey})",
                message = "Net Pay Rs. ${prepared.netPay} • Status: ${prepared.status}" +
                    if (prepared.paidDate.isNotBlank()) " • Paid on ${prepared.paidDate}" else ""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffDocument(doc: StaffDocumentRecord, actorName: String): Result<Unit> {
        var path = "staff_documents"
        return try {
            val uid = requireUserId()
            val docId = doc.id.ifBlank { generateDocId("sdoc") }
            val ref = userRoot(uid).collection("staff_documents").document(docId)
            path = ref.path
            val prepared = doc.copy(
                id = docId,
                issuedDate = doc.issuedDate.ifBlank { todayDateStr() },
                uploadedBy = actorName
            )
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "docType" to prepared.docType,
                        "title" to prepared.title.take(160),
                        "fileUri" to prepared.fileUri.take(500),
                        "issuedDate" to prepared.issuedDate.take(20),
                        "uploadedBy" to prepared.uploadedBy.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(prepared.toCreateMap(uid)).await()
            }
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_UPLOAD_STAFF_DOC", "staff_documents/$docId",
                "Uploaded ${prepared.docType} '${prepared.title}' for ${prepared.staffName}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markStaffNotificationRead(notifId: String): Result<Unit> {
        var path = "staff_notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("staff_notifications").document(notifId)
            path = ref.path
            ref.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN EDIT / REVERSE STAFF ENTRIES ---

    suspend fun adminEditAttendance(
        record: AttendanceRecord,
        newStatus: String,
        actorName: String
    ): Result<Unit> {
        var path = "attendance/${record.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("attendance").document(record.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus,
                    "markedBy" to "$actorName (Edited)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_EDIT_ATTENDANCE", "attendance/${record.id}",
                "Changed ${record.studentName} (${record.dateStr}) from ${record.status} -> $newStatus (originally by ${record.markedBy})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReverseAttendance(record: AttendanceRecord, actorName: String): Result<Unit> {
        var path = "attendance/${record.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("attendance").document(record.id)
            path = ref.path
            ref.delete().await()
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_REVERSE_ATTENDANCE", "attendance/${record.id}",
                "Reversed attendance ${record.status} for ${record.studentName} on ${record.dateStr} (originally by ${record.markedBy})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReverseExamResult(result: ExamResult, actorName: String): Result<Unit> {
        var path = "exam_results/${result.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("exam_results").document(result.id)
            path = ref.path
            ref.delete().await()
            writeAuditLog(
                uid, actorName, "ADMIN", "ADMIN_REVERSE_MARKS", "exam_results/${result.id}",
                "Reversed ${result.examName} marks (${result.totalMarks}/${result.maxMarks}) for ${result.studentName} (${result.className})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminEditOrReverseFeePayment(
        fee: FeeRecord,
        newPaidAmount: Int,
        newConcession: Int,
        newMode: String,
        reverse: Boolean,
        actorName: String
    ): Result<Unit> {
        var path = "fee_records/${fee.id}"
        return try {
            val uid = requireUserId()
            val targetPaid = if (reverse) 0 else newPaidAmount.coerceAtLeast(0)
            val calc = SchoolCalculators.calculateFee(fee.totalFee, newConcession, targetPaid)
            val ref = userRoot(uid).collection("fee_records").document(fee.id)
            path = ref.path
            ref.update(
                mapOf(
                    "concession" to newConcession.coerceIn(0, fee.totalFee),
                    "paidAmount" to calc.paidAmount,
                    "remainingDue" to calc.remainingDue,
                    "status" to calc.status,
                    "paymentMode" to if (calc.paidAmount == 0) "NONE" else newMode,
                    "paymentDate" to if (calc.paidAmount == 0) "" else fee.paymentDate.ifBlank { todayDateStr() },
                    "receiptNumber" to if (calc.paidAmount == 0) "" else fee.receiptNumber.ifBlank { "${SchoolConfig.SCHOOL_SHORT_CODE}-RCP-${(1000..9999).random()}" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val action = if (reverse) "ADMIN_REVERSE_FEE" else "ADMIN_EDIT_FEE"
            val summary = if (reverse) {
                "Reversed Rs. ${fee.paidAmount} fee entry for ${fee.studentName} (${fee.monthKey}); Due reset to Rs. ${calc.remainingDue}"
            } else {
                "Edited fee for ${fee.studentName} (${fee.monthKey}): Paid Rs. ${fee.paidAmount} -> Rs. ${calc.paidAmount}, Concession Rs. $newConcession"
            }
            writeAuditLog(uid, actorName, "ADMIN", action, "fee_records/${fee.id}", summary)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ATTENDANCE ---

    suspend fun saveClassAttendance(
        dateStr: String,
        entries: List<Pair<StudentRecord, String>>,
        markedBy: String,
        actorRole: String
    ): Result<Unit> {
        var path = "attendance"
        return try {
            val uid = requireUserId()
            val monthKey = dateStr.take(7)
            val existingIds = userRoot(uid).collection("attendance")
                .whereEqualTo("dateStr", dateStr)
                .get()
                .await()
                .documents
                .map { it.id }
                .toSet()
            val batch = db.batch()
            entries.forEach { (student, status) ->
                val docId = "${dateStr}_${student.id}"
                val ref = userRoot(uid).collection("attendance").document(docId)
                path = ref.path
                if (docId in existingIds) {
                    batch.update(
                        ref,
                        mapOf(
                            "status" to status,
                            "markedBy" to markedBy.take(100),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val rec = AttendanceRecord(
                        id = docId,
                        userId = uid,
                        studentId = student.id,
                        studentName = student.name,
                        className = student.className,
                        section = student.section,
                        dateStr = dateStr,
                        monthKey = monthKey,
                        status = status,
                        markedBy = markedBy,
                        demoData = false
                    )
                    batch.set(ref, rec.toCreateMap(uid))
                }
            }
            batch.commit().await()
            val absentCount = entries.count { it.second == "ABSENT" }
            writeAuditLog(uid, markedBy, actorRole, "MARK_ATTENDANCE", "attendance/$dateStr", "Saved ${entries.size} records ($absentCount absent)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- FEES & RAZORPAY PAYMENTS ---

    suspend fun recordFeePayment(
        fee: FeeRecord,
        additionalPayment: Int,
        newConcession: Int,
        paymentMode: String,
        slipUri: String,
        razorpayRef: String,
        actorName: String,
        actorRole: String
    ): Result<Unit> {
        var path = "fee_records/${fee.id}"
        return try {
            val uid = requireUserId()
            val totalPaid = fee.paidAmount + additionalPayment.coerceAtLeast(0)
            val calc = SchoolCalculators.calculateFee(fee.totalFee, newConcession, totalPaid)
            val receipt = fee.receiptNumber.ifBlank { "${SchoolConfig.SCHOOL_SHORT_CODE}-RCP-${(1000..9999).random()}" }
            val ref = userRoot(uid).collection("fee_records").document(fee.id)
            path = ref.path
            ref.update(
                mapOf(
                    "concession" to newConcession.coerceIn(0, fee.totalFee),
                    "paidAmount" to calc.paidAmount,
                    "remainingDue" to calc.remainingDue,
                    "status" to calc.status,
                    "paymentMode" to paymentMode,
                    "paymentDate" to todayDateStr(),
                    "receiptNumber" to receipt,
                    "slipUri" to slipUri.take(500),
                    "razorpayRef" to razorpayRef.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                uid, actorName, actorRole, "FEE_PAYMENT", "fee_records/${fee.id}",
                "Rs. $additionalPayment via $paymentMode for ${fee.studentName} (${fee.monthKey}), Due: Rs. ${calc.remainingDue}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFeeStructure(structure: FeeStructure, actorName: String): Result<Unit> {
        var path = "fee_structures/${structure.id}"
        return try {
            val uid = requireUserId()
            val docId = structure.id.ifBlank { "fs_${structure.className.lowercase().replace(" ", "_")}" }
            val ref = userRoot(uid).collection("fee_structures").document(docId)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "tuitionFee" to structure.tuitionFee,
                        "examFee" to structure.examFee,
                        "labFee" to structure.labFee,
                        "transportFee" to structure.transportFee,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(structure.toCreateMap(uid)).await()
            }
            writeAuditLog(uid, actorName, "ADMIN", "UPDATE_FEE_STRUCTURE", path, "${structure.className}: Rs. ${structure.monthlyTotal}/month")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- EXAM RESULTS ---

    suspend fun saveExamResult(
        student: StudentRecord,
        examName: String,
        math: Int,
        science: Int,
        english: Int,
        hindi: Int,
        social: Int,
        published: Boolean,
        existingClassResults: List<ExamResult>,
        actorName: String,
        actorRole: String
    ): Result<Unit> {
        var path = "exam_results"
        return try {
            val uid = requireUserId()
            val calc = SchoolCalculators.calculateExamPerformance(math, science, english, hindi, social)
            val safeExamSlug = examName.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24)
            val docId = "res_${safeExamSlug}_${student.id}"
            val updatedItem = ExamResult(
                id = docId,
                userId = uid,
                studentId = student.id,
                studentName = student.name,
                className = student.className,
                section = student.section,
                examName = examName,
                math = math.coerceIn(0, 100),
                science = science.coerceIn(0, 100),
                english = english.coerceIn(0, 100),
                hindi = hindi.coerceIn(0, 100),
                social = social.coerceIn(0, 100),
                totalMarks = calc.totalMarks,
                maxMarks = calc.maxMarks,
                percentage = calc.percentage,
                grade = calc.grade,
                rank = 1,
                published = published,
                demoData = false
            )
            val combined = existingClassResults.filter { it.studentId != student.id } + updatedItem
            val ranked = SchoolCalculators.assignClassRanks(combined)
            val rankedTarget = ranked.first { it.studentId == student.id }
            val ref = userRoot(uid).collection("exam_results").document(docId)
            path = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "math" to rankedTarget.math,
                        "science" to rankedTarget.science,
                        "english" to rankedTarget.english,
                        "hindi" to rankedTarget.hindi,
                        "social" to rankedTarget.social,
                        "totalMarks" to rankedTarget.totalMarks,
                        "maxMarks" to rankedTarget.maxMarks,
                        "percentage" to rankedTarget.percentage,
                        "grade" to rankedTarget.grade,
                        "rank" to rankedTarget.rank,
                        "published" to rankedTarget.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(rankedTarget.toCreateMap(uid)).await()
            }
            writeAuditLog(
                uid, actorName, actorRole, "SAVE_MARKS", path,
                "${student.name} ($examName): ${calc.totalMarks}/500 (${calc.percentage}% Grade ${calc.grade})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- NOTICES, HOMEWORK, ADMISSIONS, LEAVES, PUBLIC CONTENT, FEEDBACK, TIMETABLE ---

    suspend fun addNotice(
        notice: NoticeItem,
        actorName: String,
        actorRole: String,
        notifyStaffIds: List<String> = emptyList()
    ): Result<Unit> {
        var path = "notices"
        return try {
            val uid = requireUserId()
            val id = generateDocId("not")
            val ref = userRoot(uid).collection("notices").document(id)
            path = ref.path
            ref.set(notice.copy(dateStr = notice.dateStr.ifBlank { todayDateStr() }).toCreateMap(uid)).await()
            notifyStaffIds.forEach { staffId ->
                writeStaffNotification(
                    uid = uid,
                    staffId = staffId,
                    category = "NOTICE",
                    title = "New Notice: ${notice.title.take(120)}",
                    message = notice.body.take(500)
                )
            }
            writeAuditLog(uid, actorName, actorRole, "POST_NOTICE", path, "${notice.title} (${notice.targetScope})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addHomework(hw: HomeworkItem, actorName: String, actorRole: String): Result<Unit> {
        var path = "homework"
        return try {
            val uid = requireUserId()
            val id = generateDocId("hw")
            val ref = userRoot(uid).collection("homework").document(id)
            path = ref.path
            ref.set(hw.toCreateMap(uid)).await()
            writeAuditLog(uid, actorName, actorRole, "UPLOAD_HOMEWORK", path, "${hw.className} ${hw.subject}: ${hw.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAdmission(app: AdmissionApplication): Result<Unit> {
        var path = "admissions"
        return try {
            val uid = requireUserId()
            val id = generateDocId("adm")
            val ref = userRoot(uid).collection("admissions").document(id)
            path = ref.path
            ref.set(app.toCreateMap(uid)).await()
            writeAuditLog(uid, app.parentName, "PUBLIC", "ADMISSION_ENQUIRY", path, "${app.applicantName} for ${app.applyingClass}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdmissionStatus(
        app: AdmissionApplication,
        newStatus: String,
        actorName: String
    ): Result<Unit> {
        var path = "admissions/${app.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("admissions").document(app.id)
            path = ref.path
            ref.update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
            if (newStatus == "CONVERTED") {
                val stuId = generateDocId("stu")
                val newStudent = StudentRecord(
                    admissionNo = "${SchoolConfig.SCHOOL_SHORT_CODE}-${SchoolConfig.COPYRIGHT_YEAR}-${(200..999).random()}",
                    name = app.applicantName,
                    className = app.applyingClass,
                    section = "A",
                    rollNumber = (10..60).random(),
                    parentName = app.parentName,
                    parentMobile = app.parentMobile,
                    status = "ACTIVE",
                    academicSession = SchoolConfig.ACADEMIC_SESSION,
                    demoData = false
                )
                userRoot(uid).collection("students").document(stuId).set(newStudent.toCreateMap(uid)).await()
            }
            writeAuditLog(uid, actorName, "ADMIN", "ADMISSION_$newStatus", path, "${app.applicantName} -> $newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitLeaveRequest(leave: LeaveRequest): Result<Unit> {
        var path = "leave_requests"
        return try {
            val uid = requireUserId()
            val id = generateDocId("lv")
            val ref = userRoot(uid).collection("leave_requests").document(id)
            path = ref.path
            ref.set(leave.toCreateMap(uid)).await()
            writeAuditLog(
                uid,
                leave.requesterName,
                leave.requesterRole,
                "LEAVE_APPLY",
                "leave_requests/$id",
                "${leave.requesterName} applied for ${leave.leaveType} leave (${leave.fromDate} to ${leave.toDate}, ${leave.daysCount} day(s))"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLeaveStatusWithBalance(
        leave: LeaveRequest,
        status: String,
        staffMember: StaffRecord?,
        actorName: String
    ): Result<Unit> {
        var path = "leave_requests/${leave.id}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("leave_requests").document(leave.id)
            path = ref.path
            ref.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
            if (leave.requesterRole == "STAFF" && staffMember != null) {
                if (status == "APPROVED" && leave.status != "APPROVED") {
                    val balanceField = when (leave.leaveType) {
                        "SICK" -> "leaveBalanceSick" to (staffMember.leaveBalanceSick - leave.daysCount).coerceAtLeast(0)
                        "EARNED" -> "leaveBalanceEarned" to (staffMember.leaveBalanceEarned - leave.daysCount).coerceAtLeast(0)
                        "CASUAL" -> "leaveBalanceCasual" to (staffMember.leaveBalanceCasual - leave.daysCount).coerceAtLeast(0)
                        else -> null
                    }
                    if (balanceField != null) {
                        userRoot(uid).collection("staff").document(staffMember.id).update(
                            mapOf(
                                balanceField.first to balanceField.second,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                writeStaffNotification(
                    uid = uid,
                    staffId = staffMember.id,
                    category = "LEAVE",
                    title = "Leave Request $status",
                    message = "Your ${leave.leaveType} leave (${leave.fromDate} to ${leave.toDate}) was $status by $actorName."
                )
            }
            writeAuditLog(
                uid, actorName, "ADMIN", "LEAVE_$status", path,
                "${leave.requesterRole} leave for ${leave.requesterName} (${leave.leaveType}, ${leave.fromDate}..${leave.toDate}) marked $status"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePublicContent(item: PublicContentItem, actorName: String): Result<Unit> {
        var path = "public_content"
        return try {
            val uid = requireUserId()
            val isNew = item.id.isBlank()
            val docId = if (isNew) generateDocId("pub") else item.id
            val ref = userRoot(uid).collection("public_content").document(docId)
            path = ref.path
            val exists = !isNew && ref.get().await().exists()
            if (!exists) {
                ref.set(item.copy(id = docId).toCreateMap(uid)).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to item.title.take(300),
                        "subtitle" to item.subtitle.take(160),
                        "description" to item.description.take(1500),
                        "meta" to item.meta.take(300),
                        "imageKey" to item.imageKey.take(500),
                        "displayOrder" to item.displayOrder.coerceIn(0, 1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog(uid, actorName, "ADMIN", "CMS_UPDATE", path, "${item.contentType}: ${item.title.take(120)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePublicContent(itemId: String, actorName: String): Result<Unit> {
        var path = "public_content/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("public_content").document(itemId)
            path = ref.path
            ref.delete().await()
            writeAuditLog(uid, actorName, "ADMIN", "CMS_DELETE", path, "Deleted website item $itemId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTimetableSlot(slot: TimetableSlot, actorName: String): Result<Unit> {
        var path = "timetable"
        return try {
            val uid = requireUserId()
            val id = generateDocId("tt")
            val ref = userRoot(uid).collection("timetable").document(id)
            path = ref.path
            ref.set(slot.toCreateMap(uid)).await()
            writeAuditLog(uid, actorName, "ADMIN", "TIMETABLE_ADD", path, "${slot.className} ${slot.dayOfWeek} P${slot.periodNumber}: ${slot.subject}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitFeedback(feedback: FeedbackRecord): Result<Unit> {
        var path = "feedback"
        return try {
            val uid = requireUserId()
            val id = generateDocId("fb")
            val ref = userRoot(uid).collection("feedback").document(id)
            path = ref.path
            ref.set(feedback.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
