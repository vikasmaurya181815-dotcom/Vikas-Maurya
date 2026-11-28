package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import com.example.data.*
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@Composable
fun ResetStaffPasswordDialog(
    staff: StaffRecord,
    onDismiss: () -> Unit,
    onReset: (String) -> Unit
) {
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Reset Password • ${staff.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Staff ID: ${staff.staffCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it; err = null },
                    label = { Text("New Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_reset_pw_input")
                )
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it; err = null },
                    label = { Text("Confirm New Password") },
                    singleLine = true,
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err!!, color = StatusAbsent, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            when {
                                newPw.length < 6 -> err = "Password must be at least 6 characters."
                                newPw != confirmPw -> err = "Passwords do not match."
                                else -> onReset(newPw)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("admin_confirm_reset_pw_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) { Text("Reset") }
                }
            }
        }
    }
}

@Composable
fun StaffActivityHistoryDialog(
    staff: StaffRecord,
    auditLogs: List<AuditLogEntry>,
    onDismiss: () -> Unit
) {
    val staffLogs = remember(auditLogs, staff) {
        auditLogs.filter { log ->
            log.actorName.contains(staff.name, ignoreCase = true) ||
                log.actorName.contains(staff.staffCode, ignoreCase = true) ||
                log.targetEntity.contains(staff.id, ignoreCase = true) ||
                log.details.contains(staff.name, ignoreCase = true) ||
                log.details.contains(staff.staffCode, ignoreCase = true)
        }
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${staff.name} (${staff.staffCode})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Activity History & Login Audit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                Surface(color = RoyalBlueLight.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Account Status: ${if (staff.active) "ACTIVE" else "DEACTIVATED"}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("Last Login: ${staff.lastLoginAt.ifBlank { "No login recorded yet" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Assigned Classes: ${staff.assignedClasses.joinToString(", ").ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (staffLogs.isEmpty()) {
                    Text(
                        "No activity logs found yet for ${staff.name}. Staff logins, attendance, student edits, and HR updates will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    staffLogs.take(30).forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${log.action} • ${log.targetEntity}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text("By ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSalarySlipDialog(
    staff: StaffRecord,
    existingSlips: List<SalarySlip>,
    onDismiss: () -> Unit,
    onSave: (SalarySlip) -> Unit
) {
    val context = LocalContext.current
    var editingSlipId by remember { mutableStateOf("") }
    var monthKey by remember { mutableStateOf("2026-12") }
    var basicPay by remember { mutableStateOf(staff.monthlySalary.toString()) }
    var allowance by remember { mutableStateOf("4500") }
    var deduction by remember { mutableStateOf("1800") }
    var paidDate by remember { mutableStateOf("2026-12-01") }
    var status by remember { mutableStateOf("PAID") }

    val computedNet = ((basicPay.toIntOrNull() ?: 0) + (allowance.toIntOrNull() ?: 0) - (deduction.toIntOrNull() ?: 0)).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Salary Slips • ${staff.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (existingSlips.isNotEmpty()) {
                    Text("Tap existing slip to edit or download PDF:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    existingSlips.take(6).forEach { slip ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${slip.monthKey} • Net ₹${slip.netPay} (${slip.status})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("Paid: ${slip.paidDate.ifBlank { "Pending" }}", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = {
                                        editingSlipId = slip.id
                                        monthKey = slip.monthKey
                                        basicPay = slip.basicPay.toString()
                                        allowance = slip.allowance.toString()
                                        deduction = slip.deduction.toString()
                                        paidDate = slip.paidDate
                                        status = slip.status
                                    }) { Text("Edit") }
                                    IconButton(onClick = { PdfAndExportGenerator.generateSalarySlipPdf(context, slip) }) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", tint = RoyalBlue)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                }

                Text(
                    if (editingSlipId.isBlank()) "Add Monthly Salary Slip" else "Editing Slip ($monthKey)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(value = monthKey, onValueChange = { monthKey = it }, label = { Text("Month (YYYY-MM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = basicPay, onValueChange = { basicPay = it.filter(Char::isDigit) }, label = { Text("Basic ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = allowance, onValueChange = { allowance = it.filter(Char::isDigit) }, label = { Text("Allow ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deduction, onValueChange = { deduction = it.filter(Char::isDigit) }, label = { Text("Ded ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Computed Net Pay: ₹$computedNet", style = MaterialTheme.typography.titleSmall, color = Emerald, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = paidDate, onValueChange = { paidDate = it }, label = { Text("Paid Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PAID", "PENDING").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Close") }
                    Button(
                        onClick = {
                            if (monthKey.isNotBlank()) {
                                onSave(
                                    SalarySlip(
                                        id = editingSlipId,
                                        staffId = staff.id,
                                        staffName = staff.name,
                                        monthKey = monthKey.trim(),
                                        basicPay = (basicPay.toIntOrNull() ?: 0).coerceAtLeast(0),
                                        allowance = (allowance.toIntOrNull() ?: 0).coerceAtLeast(0),
                                        deduction = (deduction.toIntOrNull() ?: 0).coerceAtLeast(0),
                                        netPay = computedNet,
                                        paidDate = if (status == "PAID") paidDate.trim() else "",
                                        status = status,
                                        demoData = false
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("admin_save_salary_slip_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                    ) { Text("Save Slip") }
                }
            }
        }
    }
}

@Composable
fun AdminLeaveBalanceDialog(
    staff: StaffRecord,
    onDismiss: () -> Unit,
    onSave: (casual: Int, sick: Int, earned: Int) -> Unit
) {
    var casual by remember { mutableStateOf(staff.leaveBalanceCasual.toString()) }
    var sick by remember { mutableStateOf(staff.leaveBalanceSick.toString()) }
    var earned by remember { mutableStateOf(staff.leaveBalanceEarned.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Set Leave Balances • ${staff.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = casual, onValueChange = { casual = it.filter(Char::isDigit).take(3) }, label = { Text("Casual Leave Days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sick, onValueChange = { sick = it.filter(Char::isDigit).take(3) }, label = { Text("Sick Leave Days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = earned, onValueChange = { earned = it.filter(Char::isDigit).take(3) }, label = { Text("Earned Leave Days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                (casual.toIntOrNull() ?: 0).coerceIn(0, 120),
                                (sick.toIntOrNull() ?: 0).coerceIn(0, 120),
                                (earned.toIntOrNull() ?: 0).coerceIn(0, 120)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("admin_save_leave_balance_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
fun AdminUploadStaffDocDialog(
    staff: StaffRecord,
    existingDocs: List<StaffDocumentRecord>,
    onDismiss: () -> Unit,
    onSave: (StaffDocumentRecord) -> Unit
) {
    var docType by remember { mutableStateOf("APPOINTMENT_LETTER") }
    var title by remember { mutableStateOf("Appointment Letter (${staff.designation})") }
    var issuedDate by remember { mutableStateOf("2026-11-28") }
    var fileUri by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) fileUri = uri.toString()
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
                Text("Upload Staff Document • ${staff.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (existingDocs.isNotEmpty()) {
                    Text("Uploaded Documents (${existingDocs.size}):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    existingDocs.forEach { d ->
                        Text("• ${d.docType.replace('_', ' ')}: ${d.title} (${d.issuedDate})", style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "APPOINTMENT_LETTER" to "Appointment",
                        "ID_CARD" to "ID Card",
                        "EXPERIENCE_CERTIFICATE" to "Experience Cert"
                    ).forEach { (key, lbl) ->
                        FilterChip(
                            selected = docType == key,
                            onClick = {
                                docType = key
                                title = when (key) {
                                    "ID_CARD" -> "Official Staff ID Card (${staff.staffCode})"
                                    "EXPERIENCE_CERTIFICATE" -> "Service Experience Certificate"
                                    else -> "Appointment Letter (${staff.designation})"
                                }
                            },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = issuedDate, onValueChange = { issuedDate = it }, label = { Text("Issued Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (fileUri.isBlank()) "Attach Scan / Image (Optional)" else "Attachment Selected")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(
                                    StaffDocumentRecord(
                                        staffId = staff.id,
                                        staffName = staff.name,
                                        docType = docType,
                                        title = title.trim(),
                                        fileUri = fileUri,
                                        issuedDate = issuedDate.trim().ifBlank { "2026-11-28" },
                                        uploadedBy = "Admin",
                                        demoData = false
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("admin_upload_staff_doc_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) { Text("Upload") }
                }
            }
        }
    }
}

@Composable
fun AdminEditReverseFeeDialog(
    fee: FeeRecord,
    onDismiss: () -> Unit,
    onSaveEdit: (newPaid: Int, newConcession: Int, newMode: String) -> Unit,
    onReverse: () -> Unit
) {
    var paidText by remember { mutableStateOf(fee.paidAmount.toString()) }
    var concessionText by remember { mutableStateOf(fee.concession.toString()) }
    var mode by remember { mutableStateOf(fee.paymentMode.ifBlank { "CASH" }) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Edit / Reverse Fee Entry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${fee.studentName} • ${fee.className} (${fee.monthKey})", style = MaterialTheme.typography.bodySmall)
                Text("Total Fee: ₹${fee.totalFee} • Currently Paid: ₹${fee.paidAmount}", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                OutlinedTextField(value = paidText, onValueChange = { paidText = it.filter(Char::isDigit) }, label = { Text("Corrected Paid Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = concessionText, onValueChange = { concessionText = it.filter(Char::isDigit) }, label = { Text("Concession (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH", "UPI", "BANK", "ONLINE").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                OutlinedButton(
                    onClick = onReverse,
                    modifier = Modifier.fillMaxWidth().testTag("admin_reverse_fee_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                    border = BorderStroke(1.dp, StatusAbsent)
                ) {
                    Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reverse Payment Completely (Reset to Due)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSaveEdit(
                                (paidText.toIntOrNull() ?: fee.paidAmount).coerceAtLeast(0),
                                (concessionText.toIntOrNull() ?: fee.concession).coerceAtLeast(0),
                                mode
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("admin_save_fee_edit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) { Text("Save Edit") }
                }
            }
        }
    }
}

/**
 * Admin Override Center: lets Admin edit or reverse any Attendance, Marks, or Fee entry
 * made by staff, with every edit or reversal recorded in `audit_logs`.
 */
@Composable
fun AdminEditReverseEntriesSection(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel
) {
    var entryType by remember { mutableStateOf("ATTENDANCE") }
    var editingFee by remember { mutableStateOf<FeeRecord?>(null) }
    var editingMarks by remember { mutableStateOf<ExamResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Admin Entry Override (Edit / Reverse)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Edit or reverse any attendance, exam marks, or fee entry recorded by staff. Every change is automatically recorded in the audit log.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ATTENDANCE" to "Attendance", "MARKS" to "Marks", "FEES" to "Fees").forEach { (key, lbl) ->
                FilterChip(
                    selected = entryType == key,
                    onClick = { entryType = key },
                    label = { Text(lbl) },
                    modifier = Modifier.testTag("admin_override_tab_${key.lowercase()}")
                )
            }
        }

        when (entryType) {
            "ATTENDANCE" -> {
                val recentAtt = uiState.attendance.sortedByDescending { it.dateStr }.take(25)
                if (recentAtt.isEmpty()) {
                    Text("No attendance entries found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    recentAtt.forEach { rec ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.studentName} • ${rec.className}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${rec.dateStr} • Marked by: ${rec.markedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        rec.status,
                                        if (rec.status == "PRESENT") EmeraldLight else StatusAbsent.copy(alpha = 0.14f),
                                        if (rec.status == "PRESENT") Color(0xFF065F46) else StatusAbsent
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val flipTarget = if (rec.status == "PRESENT") "ABSENT" else "PRESENT"
                                    OutlinedButton(onClick = { viewModel.adminEditAttendance(rec, flipTarget) }) {
                                        Text("Mark $flipTarget", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(onClick = { viewModel.adminEditAttendance(rec, "HOLIDAY") }) {
                                        Text("Holiday", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { viewModel.adminReverseAttendance(rec) }) {
                                        Text("Reverse", color = StatusAbsent, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "MARKS" -> {
                val recentMarks = uiState.examResults.take(25)
                if (recentMarks.isEmpty()) {
                    Text("No exam marks entries found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    recentMarks.forEach { res ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${res.studentName} • ${res.className}-${res.section}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${res.examName}: ${res.totalMarks}/${res.maxMarks} (${res.percentage}% • Grade ${res.grade})", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusPill(if (res.published) "PUBLISHED" else "DRAFT", RoyalBlueLight, NavyPrimary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editingMarks = res }) { Text("Edit Marks") }
                                    TextButton(onClick = { viewModel.adminReverseExamResult(res) }) {
                                        Text("Reverse / Delete", color = StatusAbsent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "FEES" -> {
                val paidFees = uiState.feeRecords.filter { it.paidAmount > 0 || it.concession > 0 }.take(25)
                if (paidFees.isEmpty()) {
                    Text("No paid or partial fee entries found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    paidFees.forEach { fee ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${fee.studentName} • ${fee.className} (${fee.monthKey})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Paid ₹${fee.paidAmount} / ₹${fee.totalFee} • Mode: ${fee.paymentMode} • ${fee.status}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { editingFee = fee }) {
                                    Text("Edit / Reverse")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingFee != null) {
        val target = editingFee!!
        AdminEditReverseFeeDialog(
            fee = target,
            onDismiss = { editingFee = null },
            onSaveEdit = { newPaid, newConc, newMode ->
                viewModel.adminEditOrReverseFeePayment(target, newPaid, newConc, newMode, reverse = false)
                editingFee = null
            },
            onReverse = {
                viewModel.adminEditOrReverseFeePayment(target, 0, target.concession, "UNPAID", reverse = true)
                editingFee = null
            }
        )
    }

    if (editingMarks != null) {
        val res = editingMarks!!
        var m by remember { mutableStateOf(res.math.toString()) }
        var s by remember { mutableStateOf(res.science.toString()) }
        var e by remember { mutableStateOf(res.english.toString()) }
        var h by remember { mutableStateOf(res.hindi.toString()) }
        var soc by remember { mutableStateOf(res.social.toString()) }
        var published by remember { mutableStateOf(res.published) }
        Dialog(onDismissRequest = { editingMarks = null }) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Admin Edit Marks • ${res.studentName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${res.examName} (${res.className}-${res.section})", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = m, onValueChange = { m = it.filter(Char::isDigit).take(3) }, label = { Text("Math /100") }, singleLine = true)
                    OutlinedTextField(value = s, onValueChange = { s = it.filter(Char::isDigit).take(3) }, label = { Text("Science /100") }, singleLine = true)
                    OutlinedTextField(value = e, onValueChange = { e = it.filter(Char::isDigit).take(3) }, label = { Text("English /100") }, singleLine = true)
                    OutlinedTextField(value = h, onValueChange = { h = it.filter(Char::isDigit).take(3) }, label = { Text("Hindi /100") }, singleLine = true)
                    OutlinedTextField(value = soc, onValueChange = { soc = it.filter(Char::isDigit).take(3) }, label = { Text("Social /100") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Published to Parent")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { editingMarks = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val stu = uiState.students.firstOrNull { it.id == res.studentId } ?: StudentRecord(
                                    id = res.studentId,
                                    name = res.studentName,
                                    className = res.className,
                                    section = res.section
                                )
                                viewModel.saveExamMarks(
                                    student = stu,
                                    examName = res.examName,
                                    math = (m.toIntOrNull() ?: res.math).coerceIn(0, 100),
                                    science = (s.toIntOrNull() ?: res.science).coerceIn(0, 100),
                                    english = (e.toIntOrNull() ?: res.english).coerceIn(0, 100),
                                    hindi = (h.toIntOrNull() ?: res.hindi).coerceIn(0, 100),
                                    social = (soc.toIntOrNull() ?: res.social).coerceIn(0, 100),
                                    published = published,
                                    actorName = uiState.profile?.displayName ?: "Admin",
                                    actorRole = "ADMIN"
                                )
                                editingMarks = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminHomepageQuoteEditorCard(
    currentQuote: PublicContentItem?,
    onSaveQuote: (quoteEn: String, attrEn: String, quoteHi: String, attrHi: String) -> Unit
) {
    val fallback = remember { SchoolConfig.defaultHomepageQuoteItem() }
    val active = currentQuote ?: fallback
    var quoteEn by remember(active.id, active.title) { mutableStateOf(active.title) }
    var attrEn by remember(active.id, active.subtitle) { mutableStateOf(active.subtitle) }
    var quoteHi by remember(active.id, active.description) { mutableStateOf(active.description) }
    var attrHi by remember(active.id, active.meta) { mutableStateOf(active.meta) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.FormatQuote, contentDescription = null, tint = Gold)
                Text("Homepage Quote Card (English & Hindi)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = quoteEn,
                onValueChange = { quoteEn = it },
                label = { Text("Quote (English)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cms_quote_en_input")
            )
            OutlinedTextField(
                value = attrEn,
                onValueChange = { attrEn = it },
                label = { Text("Attribution (English)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = quoteHi,
                onValueChange = { quoteHi = it },
                label = { Text("उद्धरण (हिन्दी)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cms_quote_hi_input")
            )
            OutlinedTextField(
                value = attrHi,
                onValueChange = { attrHi = it },
                label = { Text("लेखक / श्रेय (हिन्दी)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSaveQuote(quoteEn, attrEn, quoteHi, attrHi) },
                modifier = Modifier.fillMaxWidth().testTag("cms_save_quote_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.White)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Bilingual Homepage Quote")
            }
        }
    }
}
