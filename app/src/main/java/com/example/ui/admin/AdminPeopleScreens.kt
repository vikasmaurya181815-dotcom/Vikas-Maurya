package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.config.SchoolConfig
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.components.ClassCaptainBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentProfileDetailDialog
import com.example.ui.theme.*

@Composable
fun AdminStudentsTab(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("All") }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var inspectingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var showCsvImportDialog by remember { mutableStateOf(false) }

    val filtered = uiState.students.filter { s ->
        (selectedClass == "All" || s.className == selectedClass) &&
            (searchQuery.isBlank() ||
                s.name.contains(searchQuery, true) ||
                s.admissionNo.contains(searchQuery, true) ||
                s.parentMobile.contains(searchQuery, true))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    tr(lang, "Students (${filtered.size})", "छात्र सूची (${filtered.size})"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_student_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Add", "जोड़ें"))
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(tr(lang, "Search name, admission no, or parent mobile", "नाम, प्रवेश सं. या मोबाइल खोजें")) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("All") + SchoolCalculators.allClasses).forEach { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = cls },
                        label = { Text(cls) }
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showCsvImportDialog = true }) {
                    Icon(Icons.Filled.UploadFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Bulk CSV Import")
                }
                OutlinedButton(onClick = {
                    if (filtered.isNotEmpty()) PdfAndExportGenerator.exportStudentsCsvAndShare(context, filtered)
                }) {
                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export CSV/Excel")
                }
                if (selectedClass != "All") {
                    OutlinedButton(onClick = { viewModel.promoteClass(selectedClass) }) {
                        Icon(Icons.Filled.Upgrade, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Promote $selectedClass")
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { student ->
            Card(
                onClick = { inspectingStudent = student },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${student.className}-${student.section} • Roll #${student.rollNumber} • ${student.admissionNo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            student.status,
                            if (student.status == "ACTIVE") EmeraldLight else GoldLight,
                            if (student.status == "ACTIVE") Color(0xFF065F46) else Color(0xFF92400E)
                        )
                    }
                    if (student.classCaptain) ClassCaptainBadge()
                    Text(
                        "Parent: ${student.parentName} (${student.parentMobile}) • Concession: ₹${student.feeConcession}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { editingStudent = student }) { Text("Edit") }
                        TextButton(onClick = { viewModel.toggleClassCaptain(student) }) {
                            Text(if (student.classCaptain) "Remove Captain" else "Make Captain", color = Gold)
                        }
                        TextButton(onClick = { viewModel.deleteStudent(student) }) {
                            Text("Delete", color = StatusAbsent)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingStudent != null) {
        StudentEditDialog(
            initial = editingStudent,
            onDismiss = { showAddDialog = false; editingStudent = null },
            onSave = { rec ->
                viewModel.saveStudent(rec)
                showAddDialog = false
                editingStudent = null
            }
        )
    }

    if (inspectingStudent != null) {
        val st = inspectingStudent!!
        StudentProfileDetailDialog(
            student = st,
            attendanceRecords = uiState.attendance.filter { it.studentId == st.id },
            feeRecords = uiState.feeRecords.filter { it.studentId == st.id },
            examResults = uiState.examResults.filter { it.studentId == st.id },
            allowAdminActions = true,
            onToggleCaptain = {
                viewModel.toggleClassCaptain(st)
                inspectingStudent = null
            },
            onGeneratePdf = { certType ->
                PdfAndExportGenerator.generateStudentCertificatePdf(context, st, certType)
            },
            onDismiss = { inspectingStudent = null }
        )
    }

    if (showCsvImportDialog) {
        var csvText by remember {
            mutableStateOf("AdmissionNo,Name,Class,Section,RollNo,ParentName,ParentMobile,Concession\n${SchoolConfig.SCHOOL_SHORT_CODE}-${SchoolConfig.COPYRIGHT_YEAR}-501,Nikhil Kumar,Class 9,A,21,Suresh Kumar,9876501122,200")
        }
        Dialog(onDismissRequest = { showCsvImportDialog = false }) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bulk CSV Student Import", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = csvText,
                        onValueChange = { csvText = it },
                        minLines = 5,
                        label = { Text("Paste CSV rows") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCsvImportDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.importCsvStudents(csvText)
                                showCsvImportDialog = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Import") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentEditDialog(
    initial: StudentRecord?,
    onDismiss: () -> Unit,
    onSave: (StudentRecord) -> Unit
) {
    var admNo by remember { mutableStateOf(initial?.admissionNo ?: "${SchoolConfig.SCHOOL_SHORT_CODE}-${SchoolConfig.COPYRIGHT_YEAR}-${(300..999).random()}") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var cls by remember { mutableStateOf(initial?.className ?: "Class 10") }
    var section by remember { mutableStateOf(initial?.section ?: "A") }
    var roll by remember { mutableStateOf((initial?.rollNumber ?: 1).toString()) }
    var parentName by remember { mutableStateOf(initial?.parentName ?: "") }
    var parentMobile by remember { mutableStateOf(initial?.parentMobile ?: "") }
    var concession by remember { mutableStateOf((initial?.feeConcession ?: 0).toString()) }
    var status by remember { mutableStateOf(initial?.status ?: "ACTIVE") }
    var photoUri by remember { mutableStateOf(initial?.photoUri ?: "") }
    var transport by remember { mutableStateOf(initial?.transportRoute ?: "Route 1 - Station Road") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial == null) "Add Student" else "Edit Student", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = admNo, onValueChange = { admNo = it }, label = { Text("Admission No") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolCalculators.allClasses.forEach { c ->
                        FilterChip(selected = cls == c, onClick = { cls = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = section, onValueChange = { section = it.take(4) }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = roll, onValueChange = { roll = it.filter(Char::isDigit) }, label = { Text("Roll") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = concession, onValueChange = { concession = it.filter(Char::isDigit) }, label = { Text("Concession ₹") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent / Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentMobile, onValueChange = { parentMobile = it.filter(Char::isDigit).take(15) }, label = { Text("Linked Parent Mobile") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = transport, onValueChange = { transport = it }, label = { Text("Transport Route") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "PROMOTED", "TC_ISSUED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoCamera, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (photoUri.isBlank()) "Pick Student Photo (Photo Picker)" else "Photo Selected")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && parentName.isNotBlank() && parentMobile.length >= 10) {
                                onSave(
                                    (initial ?: StudentRecord()).copy(
                                        admissionNo = admNo.trim(),
                                        name = name.trim(),
                                        className = cls,
                                        section = section.ifBlank { "A" },
                                        rollNumber = (roll.toIntOrNull() ?: 1).coerceIn(1, 500),
                                        parentName = parentName.trim(),
                                        parentMobile = parentMobile.trim(),
                                        feeConcession = (concession.toIntOrNull() ?: 0).coerceAtLeast(0),
                                        status = status,
                                        photoUri = photoUri,
                                        transportRoute = transport.trim(),
                                        demoData = initial?.demoData ?: false
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
fun AdminStaffTab(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var showAddStaff by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffRecord?>(null) }
    var resettingPwStaff by remember { mutableStateOf<StaffRecord?>(null) }
    var activityHistoryStaff by remember { mutableStateOf<StaffRecord?>(null) }
    var salaryStaff by remember { mutableStateOf<StaffRecord?>(null) }
    var leaveBalanceStaff by remember { mutableStateOf<StaffRecord?>(null) }
    var uploadDocStaff by remember { mutableStateOf<StaffRecord?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tr(lang, "Staff & Controls (${uiState.staff.size})", "स्टाफ और नियंत्रण (${uiState.staff.size})"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showAddStaff = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.PersonAdd, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Staff")
                }
            }
        }

        items(uiState.staff, key = { it.id }) { stf ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${stf.name} (${stf.staffCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    if (stf.active) "ACTIVE" else "BLOCKED",
                                    if (stf.active) EmeraldLight else StatusAbsent.copy(alpha = 0.14f),
                                    if (stf.active) Color(0xFF065F46) else StatusAbsent
                                )
                            }
                            Text("${stf.designation} • ${stf.subject} • ${stf.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Last login: ${stf.lastLoginAt.ifBlank { "Never" }} • Balance: CL ${stf.leaveBalanceCasual} / SL ${stf.leaveBalanceSick} / EL ${stf.leaveBalanceEarned}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Switch(
                                checked = stf.active,
                                onCheckedChange = { checked -> viewModel.setStaffActive(stf, checked) },
                                modifier = Modifier.testTag("staff_active_switch_${stf.id}")
                            )
                            TextButton(onClick = { editingStaff = stf }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                Text("Edit")
                            }
                        }
                    }
                    Text(
                        "Assigned Classes: ${stf.assignedClasses.joinToString(", ").ifBlank { "None" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue
                    )
                    // 6 Live Permission Toggles
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PermissionChip("Attendance", stf.permAttendance) {
                            viewModel.saveStaff(stf.copy(permAttendance = !stf.permAttendance))
                        }
                        PermissionChip("Notices", stf.permNotices) {
                            viewModel.saveStaff(stf.copy(permNotices = !stf.permNotices))
                        }
                        PermissionChip("Students", stf.permStudents) {
                            viewModel.saveStaff(stf.copy(permStudents = !stf.permStudents))
                        }
                        PermissionChip("Results", stf.permResults) {
                            viewModel.saveStaff(stf.copy(permResults = !stf.permResults))
                        }
                        PermissionChip("Fees", stf.permFees) {
                            viewModel.saveStaff(stf.copy(permFees = !stf.permFees))
                        }
                        PermissionChip("Full Class Data", stf.permCompleteClassData) {
                            viewModel.saveStaff(stf.copy(permCompleteClassData = !stf.permCompleteClassData))
                        }
                    }

                    // Admin Control & HR Management Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = { viewModel.previewAsStaff(stf) },
                            label = { Text("View As Staff") },
                            leadingIcon = { Icon(Icons.Filled.Visibility, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("admin_view_as_staff_${stf.id}")
                        )
                        AssistChip(
                            onClick = { resettingPwStaff = stf },
                            label = { Text("Reset Password") },
                            leadingIcon = { Icon(Icons.Filled.LockReset, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("admin_reset_pw_${stf.id}")
                        )
                        AssistChip(
                            onClick = { activityHistoryStaff = stf },
                            label = { Text("Activity Log") },
                            leadingIcon = { Icon(Icons.Filled.History, null, Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = { salaryStaff = stf },
                            label = { Text("Salary Slips") },
                            leadingIcon = { Icon(Icons.Filled.Payments, null, Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = { leaveBalanceStaff = stf },
                            label = { Text("Leave Balance") },
                            leadingIcon = { Icon(Icons.Filled.EventAvailable, null, Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = { uploadDocStaff = stf },
                            label = { Text("Upload Doc") },
                            leadingIcon = { Icon(Icons.Filled.UploadFile, null, Modifier.size(16.dp)) }
                        )
                    }

                    val slip = uiState.salarySlips.firstOrNull { it.staffId == stf.id }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Monthly Basic: ₹${stf.monthlySalary}", style = MaterialTheme.typography.labelMedium)
                        if (slip != null) {
                            OutlinedButton(onClick = { PdfAndExportGenerator.generateSalarySlipPdf(context, slip) }) {
                                Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Latest Slip PDF")
                            }
                        }
                    }
                }
            }
        }

        // Leave Approvals Section
        item {
            Spacer(Modifier.height(6.dp))
            Text(tr(lang, "Leave Approvals", "अवकाश स्वीकृतियाँ"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(uiState.leaveRequests, key = { it.id }) { lv ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${lv.requesterName} (${lv.requesterRole} • ${lv.leaveType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(
                            lv.status,
                            when (lv.status) {
                                "APPROVED" -> EmeraldLight
                                "REJECTED" -> StatusAbsent.copy(alpha = 0.14f)
                                else -> GoldLight
                            },
                            when (lv.status) {
                                "APPROVED" -> Color(0xFF065F46)
                                "REJECTED" -> StatusAbsent
                                else -> Color(0xFF92400E)
                            }
                        )
                    }
                    Text("${lv.fromDate} to ${lv.toDate} (${lv.daysCount} day${if (lv.daysCount > 1) "s" else ""}) • ${lv.reason}", style = MaterialTheme.typography.bodySmall)
                    if (lv.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.updateLeaveStatus(lv.id, "APPROVED") },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                            ) { Text("Approve") }
                            OutlinedButton(onClick = { viewModel.updateLeaveStatus(lv.id, "REJECTED") }) {
                                Text("Reject", color = StatusAbsent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStaff || editingStaff != null) {
        StaffEditDialog(
            initial = editingStaff,
            onDismiss = { showAddStaff = false; editingStaff = null },
            onSave = { staffRecord, plainPassword ->
                viewModel.saveStaff(staffRecord, newPlainPassword = plainPassword)
                showAddStaff = false
                editingStaff = null
            }
        )
    }

    if (resettingPwStaff != null) {
        val target = resettingPwStaff!!
        ResetStaffPasswordDialog(
            staff = target,
            onDismiss = { resettingPwStaff = null },
            onReset = { newPw ->
                viewModel.resetStaffPassword(target, newPw)
                resettingPwStaff = null
            }
        )
    }

    if (activityHistoryStaff != null) {
        StaffActivityHistoryDialog(
            staff = activityHistoryStaff!!,
            auditLogs = uiState.auditLogs,
            onDismiss = { activityHistoryStaff = null }
        )
    }

    if (salaryStaff != null) {
        val target = salaryStaff!!
        AdminSalarySlipDialog(
            staff = target,
            existingSlips = uiState.salarySlips.filter { it.staffId == target.id },
            onDismiss = { salaryStaff = null },
            onSave = { slip ->
                viewModel.saveSalarySlip(slip)
                salaryStaff = null
            }
        )
    }

    if (leaveBalanceStaff != null) {
        val target = leaveBalanceStaff!!
        AdminLeaveBalanceDialog(
            staff = target,
            onDismiss = { leaveBalanceStaff = null },
            onSave = { cl, sl, el ->
                viewModel.updateStaffLeaveBalances(target, cl, sl, el)
                leaveBalanceStaff = null
            }
        )
    }

    if (uploadDocStaff != null) {
        val target = uploadDocStaff!!
        AdminUploadStaffDocDialog(
            staff = target,
            existingDocs = uiState.staffDocuments.filter { it.staffId == target.id },
            onDismiss = { uploadDocStaff = null },
            onSave = { doc ->
                viewModel.saveStaffDocument(doc)
                uploadDocStaff = null
            }
        )
    }
}

@Composable
private fun PermissionChip(label: String, enabled: Boolean, onToggle: () -> Unit) {
    FilterChip(
        selected = enabled,
        onClick = onToggle,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        leadingIcon = {
            Icon(
                imageVector = if (enabled) Icons.Filled.CheckCircle else Icons.Filled.Block,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
        }
    )
}

@Composable
private fun StaffEditDialog(
    initial: StaffRecord?,
    onDismiss: () -> Unit,
    onSave: (StaffRecord, String?) -> Unit
) {
    var code by remember { mutableStateOf(initial?.staffCode ?: "${SchoolConfig.SCHOOL_SHORT_CODE}-T${(10..99).random()}") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var mobile by remember { mutableStateOf(initial?.mobile ?: "") }
    var designation by remember { mutableStateOf(initial?.designation ?: "TGT Teacher") }
    var subject by remember { mutableStateOf(initial?.subject ?: "Mathematics") }
    var salary by remember { mutableStateOf((initial?.monthlySalary ?: 35000).toString()) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var assigned by remember { mutableStateOf(initial?.assignedClasses?.toSet() ?: setOf("Class 10")) }

    var permAttendance by remember { mutableStateOf(initial?.permAttendance ?: true) }
    var permNotices by remember { mutableStateOf(initial?.permNotices ?: true) }
    var permStudents by remember { mutableStateOf(initial?.permStudents ?: true) }
    var permResults by remember { mutableStateOf(initial?.permResults ?: false) }
    var permFees by remember { mutableStateOf(initial?.permFees ?: false) }
    var permCompleteClassData by remember { mutableStateOf(initial?.permCompleteClassData ?: false) }
    var validationErr by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial == null) "Add Staff Member" else "Edit Staff & Credentials", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it; validationErr = null },
                    label = { Text("Staff ID (Login ID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_staff_code_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; validationErr = null },
                    label = { Text(if (initial == null) "Login Password (min 6 chars)" else "Reset Password (leave blank to keep)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_staff_password_input")
                )
                OutlinedTextField(value = name, onValueChange = { name = it; validationErr = null }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter(Char::isDigit).take(15); validationErr = null }, label = { Text("Mobile Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Primary Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = salary, onValueChange = { salary = it.filter(Char::isDigit) }, label = { Text("Monthly Salary (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Assign Classes", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolCalculators.allClasses.forEach { cls ->
                        FilterChip(
                            selected = cls in assigned,
                            onClick = { assigned = if (cls in assigned) assigned - cls else assigned + cls },
                            label = { Text(cls) }
                        )
                    }
                }

                Text("Module Permissions", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PermissionChip("Students", permStudents) { permStudents = !permStudents }
                    PermissionChip("Attendance", permAttendance) { permAttendance = !permAttendance }
                    PermissionChip("Notices", permNotices) { permNotices = !permNotices }
                    PermissionChip("Results", permResults) { permResults = !permResults }
                    PermissionChip("Fees", permFees) { permFees = !permFees }
                    PermissionChip("Full Class Data", permCompleteClassData) { permCompleteClassData = !permCompleteClassData }
                }

                if (validationErr != null) {
                    Text(validationErr!!, color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            when {
                                code.trim().isBlank() -> validationErr = "Staff ID is required."
                                name.trim().isBlank() -> validationErr = "Staff full name is required."
                                mobile.length < 10 -> validationErr = "Enter a valid 10-digit mobile number."
                                initial == null && password.length < 6 -> validationErr = "Set a login password (at least 6 characters)."
                                password.isNotEmpty() && password.length < 6 -> validationErr = "New password must be at least 6 characters."
                                else -> {
                                    onSave(
                                        (initial ?: StaffRecord()).copy(
                                            staffCode = code.trim(),
                                            name = name.trim(),
                                            mobile = mobile.trim(),
                                            designation = designation.trim(),
                                            subject = subject.trim(),
                                            assignedClasses = assigned.toList(),
                                            permAttendance = permAttendance,
                                            permNotices = permNotices,
                                            permStudents = permStudents,
                                            permResults = permResults,
                                            permFees = permFees,
                                            permCompleteClassData = permCompleteClassData,
                                            monthlySalary = (salary.toIntOrNull() ?: 35000).coerceIn(0, 500000),
                                            demoData = initial?.demoData ?: false
                                        ),
                                        password.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("save_staff_button")
                    ) { Text("Save") }
                }
            }
        }
    }
}
