package com.example.ui.staff

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.auth.AccessControl
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.admin.RecordFeePaymentDialog
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class StaffTab(val label: String) {
    ATTENDANCE("Attendance"),
    RESULTS("Results"),
    STUDENTS("Students"),
    NOTICES("Notices"),
    FEES("Fees"),
    CLASS_DATA("Class Data"),
    HOMEWORK("Homework"),
    MY_PROFILE("My Profile")
}

@Composable
fun StaffPortalScreen(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val staff = uiState.activeStaff
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar("Error: $it")
            viewModel.clearError()
        }
    }

    val assignedClasses = staff?.assignedClasses.orEmpty()
    var selectedClass by remember(staff?.id, assignedClasses) {
        mutableStateOf(assignedClasses.firstOrNull() ?: "")
    }
    var currentTab by remember { mutableStateOf(StaffTab.ATTENDANCE) }
    var inspectingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var payingFee by remember { mutableStateOf<FeeRecord?>(null) }
    var editingMarksStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    Scaffold(
        topBar = {
            Column {
                PortalUtilityBar(
                    title = staff?.name ?: tr(lang, "Staff / Teacher Portal", "शिक्षक पोर्टल"),
                    subtitle = "${staff?.staffCode ?: ""} • ${staff?.designation ?: "Faculty"}",
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleLanguage = onToggleLanguage,
                    signedIn = true,
                    onSignOut = onSignOut,
                    onOpenPublicSite = onSignOut
                )
                if (uiState.isAdminPreviewingStaff && staff != null) {
                    Surface(
                        color = GoldLight,
                        contentColor = Color(0xFF78350F)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Admin Preview: Viewing as ${staff.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { viewModel.enterAdminPortal() },
                                modifier = Modifier.testTag("admin_preview_back_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                Text("Back to Admin", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (staff != null) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Badge,
                                    contentDescription = "Authenticated Staff",
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${staff.staffCode} • ${staff.subject} • Classes: ${assignedClasses.joinToString(", ").ifBlank { "None" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                if (uiState.isAdminPreviewingStaff) "ADMIN PREVIEW" else "VERIFIED STAFF",
                                if (uiState.isAdminPreviewingStaff) GoldLight else RoyalBlueLight,
                                if (uiState.isAdminPreviewingStaff) Color(0xFF92400E) else NavyPrimary
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { pad ->
        if (staff == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(pad).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AccessDeniedCard(
                        title = "Staff Session Ended",
                        message = AccessControl.UNKNOWN_USER_MESSAGE
                    )
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("staff_session_return_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) {
                        Text(tr(lang, "Return to Public Website", "वेबसाइट पर लौटें"))
                    }
                }
            }
            return@Scaffold
        }

        val classStudents = uiState.students.filter { it.className == selectedClass && it.status == "ACTIVE" }

        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            // "Choose Class" Pill Selector strictly limited to staff.assignedClasses
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        tr(lang, "Choose Assigned Class", "आवंटित कक्षा चुनें"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        assignedClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClass == cls,
                                onClick = { selectedClass = cls },
                                label = { Text(cls, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("staff_class_pill_$cls")
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val unreadNotifsCount = uiState.staffNotifications.count { it.staffId == staff.id && !it.read }
                    val visibleTabs = buildList {
                        if (staff.permAttendance) add(StaffTab.ATTENDANCE)
                        if (staff.permResults) add(StaffTab.RESULTS)
                        if (staff.permStudents) add(StaffTab.STUDENTS)
                        if (staff.permNotices) add(StaffTab.NOTICES)
                        add(StaffTab.FEES) // Checked via guard -> shows AccessDeniedCard if not permitted!
                        add(StaffTab.CLASS_DATA) // Checked via guard -> shows AccessDeniedCard if not permitted!
                        add(StaffTab.HOMEWORK)
                        add(StaffTab.MY_PROFILE)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        visibleTabs.forEach { tab ->
                            val locked = (tab == StaffTab.FEES && !staff.permFees) ||
                                (tab == StaffTab.CLASS_DATA && !staff.permCompleteClassData)
                            val labelText = if (tab == StaffTab.MY_PROFILE && unreadNotifsCount > 0) {
                                "${tab.label} ($unreadNotifsCount)"
                            } else tab.label
                            FilterChip(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                label = { Text(labelText, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("staff_tab_${tab.name.lowercase()}"),
                                leadingIcon = if (locked) {
                                    { Icon(Icons.Filled.Lock, contentDescription = "Locked", modifier = Modifier.size(14.dp), tint = StatusAbsent) }
                                } else null
                            )
                        }
                    }
                }
            }

            // Tab Content
            LazyColumn(
                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!SchoolCalculators.canStaffAccessClass(staff, selectedClass) && currentTab != StaffTab.MY_PROFILE) {
                    item {
                        AccessDeniedCard(
                            title = "Access Denied — Class Not Assigned",
                            message = "You do not have permission to access records for '$selectedClass'. Contact the Principal."
                        )
                    }
                } else {
                    when (currentTab) {
                        StaffTab.ATTENDANCE -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.ATTENDANCE)) {
                                item { AccessDeniedCard("Access Denied", "Attendance permission is disabled for ${staff.name}.") }
                            } else {
                                item {
                                    StaffAttendanceSection(
                                        selectedClass = selectedClass,
                                        classStudents = classStudents,
                                        allAttendance = uiState.attendance,
                                        staff = staff,
                                        viewModel = viewModel
                                    )
                                }
                            }
                        }

                        StaffTab.RESULTS -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.RESULTS)) {
                                item { AccessDeniedCard("Access Denied", "Exam marks & results entry is not granted for ${staff.name}.") }
                            } else {
                                item {
                                    Text("Marks Entry & Report Cards — $selectedClass", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                items(classStudents, key = { it.id }) { stu ->
                                    val existing = uiState.examResults.firstOrNull {
                                        it.studentId == stu.id && it.examName == "Half-Yearly 2026"
                                    }
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${stu.name} (Roll #${stu.rollNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                if (existing != null) {
                                                    Text(
                                                        "Half-Yearly: ${existing.totalMarks}/${existing.maxMarks} • ${existing.percentage}% • Grade ${existing.grade} • Rank #${existing.rank}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Emerald
                                                    )
                                                } else {
                                                    Text("Marks not entered yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Button(onClick = { editingMarksStudent = stu }) {
                                                Text(if (existing == null) "Enter Marks" else "Edit")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        StaffTab.STUDENTS -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.STUDENTS)) {
                                item { AccessDeniedCard("Access Denied", "Student roster access is restricted for ${staff.name}.") }
                            } else {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "$selectedClass Roster (${classStudents.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Add, edit, or move students across your assigned classes. Saved parent mobile auto-links OTP login.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = { showAddStudentDialog = true },
                                            modifier = Modifier.testTag("staff_add_student_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                                        ) {
                                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Student")
                                        }
                                    }
                                }
                                if (classStudents.isEmpty()) {
                                    item {
                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Text(
                                                text = "No active students in $selectedClass yet. Tap \"Add Student\" to enroll one.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    }
                                }
                                items(classStudents, key = { it.id }) { stu ->
                                    Card(
                                        onClick = { inspectingStudent = stu },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        "${stu.rollNumber}. ${stu.name}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (stu.classCaptain) ClassCaptainBadge()
                                                }
                                                Text(
                                                    "${stu.className}-${stu.section} • Parent: ${stu.parentName} • ${stu.parentMobile}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (stu.photoUri.isNotBlank()) {
                                                    Text(
                                                        "Photo attached",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Emerald
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = { editingStudent = stu },
                                                modifier = Modifier.testTag("staff_edit_student_${stu.id}"),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit or Move Student", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Edit / Move")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        StaffTab.NOTICES -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.NOTICES)) {
                                item { AccessDeniedCard("Access Denied", "Posting class notices is disabled for ${staff.name}.") }
                            } else {
                                item {
                                    var title by remember { mutableStateOf("") }
                                    var body by remember { mutableStateOf("") }
                                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Post Class Notice ($selectedClass)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notice Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Details for students & parents") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                            Button(
                                                onClick = {
                                                    if (title.isNotBlank() && body.isNotBlank()) {
                                                        viewModel.postNotice(
                                                            NoticeItem(
                                                                title = title.trim(),
                                                                body = body.trim(),
                                                                targetScope = "CLASS",
                                                                targetClass = selectedClass,
                                                                category = "NOTICE",
                                                                authorName = staff.name,
                                                                authorRole = "STAFF",
                                                                demoData = false
                                                            ),
                                                            staff.name,
                                                            "STAFF"
                                                        )
                                                        title = ""; body = ""
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Publish Notice") }
                                        }
                                    }
                                }
                                items(uiState.notices.filter { it.targetScope == "ALL" || it.targetClass == selectedClass }, key = { it.id }) { n ->
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        StaffTab.FEES -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.FEES)) {
                                item {
                                    AccessDeniedCard(
                                        title = "Access Denied — Fee Module Restricted",
                                        message = "${staff.name} (${staff.staffCode}) does not have Fees permission enabled. Ask the Principal to toggle 'Fees' in Staff Management."
                                    )
                                }
                            } else {
                                val classFees = uiState.feeRecords.filter { it.className == selectedClass && it.monthKey == "2026-11" }
                                item { Text("$selectedClass Fee Collection (Nov 2026)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                                items(classFees, key = { it.id }) { fee ->
                                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(fee.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("Paid ₹${fee.paidAmount} • Due ₹${fee.remainingDue} (${fee.status})", style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (fee.remainingDue > 0) {
                                                Button(onClick = { payingFee = fee }) { Text("Collect") }
                                            } else {
                                                OutlinedButton(onClick = { PdfAndExportGenerator.generateFeeReceiptPdf(context, fee) }) { Text("Receipt") }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        StaffTab.CLASS_DATA -> {
                            if (!SchoolCalculators.canStaffAccessModule(staff, StaffModule.COMPLETE_CLASS_DATA)) {
                                item {
                                    AccessDeniedCard(
                                        title = "Access Denied — Complete Class Data Restricted",
                                        message = "Only authorized class coordinators with 'Complete Class Data' permission can view full financial & academic analytics."
                                    )
                                }
                            } else {
                                val classAtt = uiState.attendance.filter { it.className == selectedClass && it.monthKey == "2026-11" }
                                val classFees = uiState.feeRecords.filter { it.className == selectedClass && it.monthKey == "2026-11" }
                                val classRes = uiState.examResults.filter { it.className == selectedClass && it.examName == "Half-Yearly 2026" }
                                val captain = classStudents.firstOrNull { it.classCaptain }
                                item {
                                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("Complete Class Summary: $selectedClass", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                MiniMetricBox("Students", "${classStudents.size}", NavyPrimary, Modifier.weight(1f))
                                                MiniMetricBox("Nov Att %", "${SchoolCalculators.calculateAttendancePercentage(classAtt)}%", Emerald, Modifier.weight(1f))
                                                MiniMetricBox("Avg Score", "${if (classRes.isEmpty()) 0 else classRes.map { it.percentage }.average().toInt()}%", RoyalBlue, Modifier.weight(1f))
                                            }
                                            Text("Class Captain: ${captain?.name ?: "Not assigned"}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("Nov Fee Collected: ₹${classFees.sumOf { it.paidAmount }} • Pending Dues: ₹${classFees.sumOf { it.remainingDue }}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }

                        StaffTab.HOMEWORK -> {
                            item {
                                var title by remember { mutableStateOf("") }
                                var desc by remember { mutableStateOf("") }
                                var due by remember { mutableStateOf("2026-12-05") }
                                var matType by remember { mutableStateOf("HOMEWORK") }
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Upload Homework / Study Material ($selectedClass)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("HOMEWORK", "ASSIGNMENT", "STUDY_MATERIAL").forEach { m ->
                                                FilterChip(selected = matType == m, onClick = { matType = m }, label = { Text(m.replace('_', ' '), style = MaterialTheme.typography.labelSmall) })
                                            }
                                        }
                                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Chapter") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instructions / Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                        Button(
                                            onClick = {
                                                if (title.isNotBlank() && desc.isNotBlank()) {
                                                    viewModel.postHomework(
                                                        HomeworkItem(
                                                            className = selectedClass,
                                                            subject = staff.subject,
                                                            title = title.trim(),
                                                            description = desc.trim(),
                                                            materialType = matType,
                                                            dueDate = due.ifBlank { "2026-12-05" },
                                                            attachmentLabel = "${selectedClass}_${staff.subject}.pdf",
                                                            teacherName = staff.name,
                                                            demoData = false
                                                        ),
                                                        staff.name,
                                                        "STAFF"
                                                    )
                                                    title = ""; desc = ""
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Upload Material") }
                                    }
                                }
                            }
                            items(uiState.homework.filter { it.className == selectedClass }, key = { it.id }) { hw ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            StatusPill(hw.materialType.replace('_', ' '), RoyalBlueLight, NavyPrimary)
                                            Text("Due: ${hw.dueDate}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("${hw.subject}: ${hw.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(hw.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        StaffTab.MY_PROFILE -> {
                            item {
                                StaffMyProfileSection(
                                    staff = staff,
                                    ownSalarySlips = uiState.salarySlips.filter { it.staffId == staff.id },
                                    ownAttendance = uiState.staffAttendance.filter { it.staffId == staff.id },
                                    ownLeaveRequests = uiState.leaveRequests.filter { it.requesterId == staff.id && it.requesterRole == "STAFF" },
                                    ownDocuments = uiState.staffDocuments.filter { it.staffId == staff.id },
                                    ownNotifications = uiState.staffNotifications.filter { it.staffId == staff.id },
                                    ownTimetable = uiState.timetable,
                                    isAdminPreview = uiState.isAdminPreviewingStaff,
                                    viewModel = viewModel,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (inspectingStudent != null) {
        val st = inspectingStudent!!
        StudentProfileDetailDialog(
            student = st,
            attendanceRecords = uiState.attendance.filter { it.studentId == st.id },
            feeRecords = uiState.feeRecords.filter { it.studentId == st.id },
            examResults = uiState.examResults.filter { it.studentId == st.id },
            allowAdminActions = false,
            onToggleCaptain = {},
            onGeneratePdf = {},
            onDismiss = { inspectingStudent = null }
        )
    }

    if (payingFee != null && staff != null) {
        RecordFeePaymentDialog(
            fee = payingFee!!,
            onDismiss = { payingFee = null },
            onConfirm = { amount, concession, mode, slipUri ->
                viewModel.recordFeePayment(
                    fee = payingFee!!,
                    additionalPayment = amount,
                    concession = concession,
                    paymentMode = mode,
                    slipUri = slipUri,
                    actorName = staff.name,
                    actorRole = "STAFF"
                )
                payingFee = null
            }
        )
    }

    if (editingMarksStudent != null && staff != null) {
        val stu = editingMarksStudent!!
        val existing = uiState.examResults.firstOrNull { it.studentId == stu.id && it.examName == "Half-Yearly 2026" }
        MarksEntryDialog(
            student = stu,
            existing = existing,
            onDismiss = { editingMarksStudent = null },
            onSave = { examName, m, s, e, h, soc, pub ->
                viewModel.saveExamMarks(stu, examName, m, s, e, h, soc, pub, staff.name, "STAFF")
                editingMarksStudent = null
            }
        )
    }

    if ((showAddStudentDialog || editingStudent != null) && staff != null && staff.permStudents) {
        val previous = editingStudent
        StaffStudentEditDialog(
            initial = previous,
            defaultClass = selectedClass,
            assignedClasses = assignedClasses,
            onDismiss = {
                showAddStudentDialog = false
                editingStudent = null
            },
            onSave = { updated ->
                viewModel.saveStudentAsStaff(staff, updated, previousStudent = previous)
                showAddStudentDialog = false
                editingStudent = null
            }
        )
    }
}

@Composable
private fun StaffAttendanceSection(
    selectedClass: String,
    classStudents: List<StudentRecord>,
    allAttendance: List<AttendanceRecord>,
    staff: StaffRecord,
    viewModel: SchoolViewModel
) {
    val months = listOf("2026-09", "2026-10", "2026-11", "2026-12")
    var monthIdx by remember { mutableIntStateOf(2) }
    val monthKey = months[monthIdx]
    var selectedDay by remember { mutableIntStateOf(28) }
    val dateStr = "$monthKey-${selectedDay.toString().padStart(2, '0')}"

    val classMonthRecords = allAttendance.filter { it.className == selectedClass && it.monthKey == monthKey }
    val monthlyPct = SchoolCalculators.calculateAttendancePercentage(classMonthRecords)

    val dayStatusMap = remember(classMonthRecords) {
        classMonthRecords.groupBy { it.dateStr.takeLast(2).toIntOrNull() ?: 1 }
            .mapValues { (_, list) ->
                when {
                    list.any { it.status == "HOLIDAY" } -> "HOLIDAY"
                    list.any { it.status == "SUNDAY" } -> "SUNDAY"
                    list.count { it.status == "ABSENT" } > list.size / 2 -> "ABSENT"
                    else -> "PRESENT"
                }
            }
    }

    val existingForDate = remember(allAttendance, selectedClass, dateStr) {
        allAttendance.filter { it.className == selectedClass && it.dateStr == dateStr }
            .associate { it.studentId to it.status }
    }

    var toggleMap by remember(selectedClass, dateStr, classStudents) {
        mutableStateOf(
            classStudents.associate { stu ->
                stu.id to (existingForDate[stu.id]?.takeIf { it == "PRESENT" || it == "ABSENT" } ?: "PRESENT")
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("$selectedClass Attendance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            StatusPill("Monthly: $monthlyPct%", EmeraldLight, Color(0xFF065F46))
        }

        AttendanceColorCalendar(
            monthKey = monthKey,
            dayStatusMap = dayStatusMap,
            selectedDay = selectedDay,
            onPrevMonth = { if (monthIdx > 0) monthIdx-- },
            onNextMonth = { if (monthIdx < months.lastIndex) monthIdx++ },
            onSelectDay = { selectedDay = it }
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Mark Attendance for $dateStr", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                classStudents.forEach { stu ->
                    val isPresent = (toggleMap[stu.id] ?: "PRESENT") == "PRESENT"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stu.rollNumber}. ${stu.name}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (stu.classCaptain) Text("Class Captain", style = MaterialTheme.typography.labelSmall, color = Gold)
                        }
                        FilterChip(
                            selected = isPresent,
                            onClick = {
                                toggleMap = toggleMap + (stu.id to if (isPresent) "ABSENT" else "PRESENT")
                            },
                            label = { Text(if (isPresent) "PRESENT" else "ABSENT", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StatusPresent,
                                selectedLabelColor = Color.White,
                                containerColor = StatusAbsent.copy(alpha = 0.14f),
                                labelColor = StatusAbsent
                            )
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Button(
                    onClick = {
                        val payload = classStudents.map { stu -> stu to (toggleMap[stu.id] ?: "PRESENT") }
                        viewModel.saveClassAttendance(dateStr, payload, staff.name, "STAFF")
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_attendance_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                ) {
                    Text("Save Attendance & Notify Absentees")
                }
            }
        }
    }
}

@Composable
private fun MarksEntryDialog(
    student: StudentRecord,
    existing: ExamResult?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Int, Boolean) -> Unit
) {
    var examName by remember { mutableStateOf(existing?.examName ?: "Half-Yearly 2026") }
    var math by remember { mutableStateOf((existing?.math ?: 85).toString()) }
    var science by remember { mutableStateOf((existing?.science ?: 82).toString()) }
    var english by remember { mutableStateOf((existing?.english ?: 84).toString()) }
    var hindi by remember { mutableStateOf((existing?.hindi ?: 88).toString()) }
    var social by remember { mutableStateOf((existing?.social ?: 80).toString()) }
    var published by remember { mutableStateOf(existing?.published ?: true) }

    val preview = SchoolCalculators.calculateExamPerformance(
        math.toIntOrNull() ?: 0,
        science.toIntOrNull() ?: 0,
        english.toIntOrNull() ?: 0,
        hindi.toIntOrNull() ?: 0,
        social.toIntOrNull() ?: 0
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Marks Entry: ${student.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Unit Test 1", "Half-Yearly 2026").forEach { ex ->
                        FilterChip(selected = examName == ex, onClick = { examName = ex }, label = { Text(ex) })
                    }
                }
                OutlinedTextField(value = math, onValueChange = { math = it.filter(Char::isDigit).take(3) }, label = { Text("Mathematics (0-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = science, onValueChange = { science = it.filter(Char::isDigit).take(3) }, label = { Text("Science (0-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = english, onValueChange = { english = it.filter(Char::isDigit).take(3) }, label = { Text("English (0-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hindi, onValueChange = { hindi = it.filter(Char::isDigit).take(3) }, label = { Text("Hindi (0-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = social, onValueChange = { social = it.filter(Char::isDigit).take(3) }, label = { Text("Social Science (0-100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Surface(color = EmeraldLight, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Emerald)) {
                    Text(
                        "Auto Total: ${preview.totalMarks}/500 • ${preview.percentage}% • Grade ${preview.grade}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF065F46),
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Publish Report Card to Parent", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = published, onCheckedChange = { published = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                examName,
                                (math.toIntOrNull() ?: 0).coerceIn(0, 100),
                                (science.toIntOrNull() ?: 0).coerceIn(0, 100),
                                (english.toIntOrNull() ?: 0).coerceIn(0, 100),
                                (hindi.toIntOrNull() ?: 0).coerceIn(0, 100),
                                (social.toIntOrNull() ?: 0).coerceIn(0, 100),
                                published
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Marks") }
                }
            }
        }
    }
}

/**
 * Allows Staff with `permStudents == true` to add, edit, or move students strictly within their
 * assigned classes (name, roll no., class, section, parent mobile, photo) with zero admin approval.
 * Uses Android's zero-permission Photo Picker for student photos.
 */
@Composable
private fun StaffStudentEditDialog(
    initial: StudentRecord?,
    defaultClass: String,
    assignedClasses: List<String>,
    onDismiss: () -> Unit,
    onSave: (StudentRecord) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var rollNumber by remember { mutableStateOf((initial?.rollNumber ?: 1).toString()) }
    var className by remember {
        mutableStateOf(
            initial?.className?.takeIf { it in assignedClasses }
                ?: defaultClass.takeIf { it in assignedClasses }
                ?: assignedClasses.firstOrNull().orEmpty()
        )
    }
    var section by remember { mutableStateOf(initial?.section?.ifBlank { "A" } ?: "A") }
    var parentName by remember { mutableStateOf(initial?.parentName ?: "") }
    var parentMobile by remember { mutableStateOf(initial?.parentMobile ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "Add Student (Assigned Class)" else "Edit / Move Student",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Changes save directly to Firestore and are logged with your teacher name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Student Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_student_name_input")
                )

                OutlinedTextField(
                    value = rollNumber,
                    onValueChange = { rollNumber = it.filter(Char::isDigit).take(3); validationError = null },
                    label = { Text("Roll Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_student_roll_input")
                )

                Text(
                    text = "Class (Your Assigned Classes Only)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assignedClasses.forEach { cls ->
                        FilterChip(
                            selected = className == cls,
                            onClick = { className = cls; validationError = null },
                            label = { Text(cls) },
                            modifier = Modifier.testTag("staff_student_class_chip_$cls")
                        )
                    }
                }

                Text(
                    text = "Section",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B", "C").forEach { sec ->
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text("Section $sec") }
                        )
                    }
                }

                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent / Guardian Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_student_parent_name_input")
                )

                OutlinedTextField(
                    value = parentMobile,
                    onValueChange = { parentMobile = it.filter(Char::isDigit).take(15); validationError = null },
                    label = { Text("Parent Mobile Number (Auto-links OTP Login)") },
                    placeholder = { Text("10-digit mobile number") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().testTag("staff_student_parent_mobile_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Student Photo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (photoUri.isBlank()) "No photo selected" else "Photo selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (photoUri.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Emerald
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (photoUri.isNotBlank()) {
                                TextButton(onClick = { photoUri = "" }) { Text("Clear") }
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("staff_student_photo_picker_button")
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pick Photo")
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusAbsent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val roll = rollNumber.toIntOrNull() ?: 0
                            val normalizedMobile = AccessControl.normalizeMobile(parentMobile)
                            when {
                                cleanName.isBlank() -> validationError = "Enter the student's full name."
                                roll < 1 -> validationError = "Enter a valid roll number (1 or higher)."
                                className !in assignedClasses -> validationError = "Select one of your assigned classes."
                                normalizedMobile.length < 10 -> validationError = "Enter a valid 10-digit parent mobile number."
                                else -> {
                                    val record = (initial ?: StudentRecord(
                                        admissionNo = "SIC-2026-${(1000..9999).random()}",
                                        status = "ACTIVE",
                                        demoData = false
                                    )).copy(
                                        name = cleanName,
                                        rollNumber = roll,
                                        className = className,
                                        section = section,
                                        parentName = parentName.trim().ifBlank { "Parent of $cleanName" },
                                        parentMobile = normalizedMobile,
                                        photoUri = photoUri,
                                        demoData = false
                                    )
                                    onSave(record)
                                }
                            }
                        },
                        modifier = Modifier.weight(1.2f).testTag("staff_save_student_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) {
                        Text(if (initial == null) "Save Student" else "Save Changes")
                    }
                }
            }
        }
    }
}
