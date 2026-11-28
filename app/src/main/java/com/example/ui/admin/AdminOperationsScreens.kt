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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.config.SchoolConfig
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@Composable
fun AdminFeesTab(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("ALL") }
    var payingRecord by remember { mutableStateOf<FeeRecord?>(null) }
    var editingReverseFee by remember { mutableStateOf<FeeRecord?>(null) }
    var editingStructure by remember { mutableStateOf<FeeStructure?>(null) }

    val filtered = uiState.feeRecords.filter { rec ->
        when (statusFilter) {
            "DUE" -> rec.remainingDue > 0
            "PAID" -> rec.status == "PAID"
            "PARTIAL" -> rec.status == "PARTIAL"
            else -> true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(tr(lang, "Fees & Dues Management", "शुल्क और बकाया प्रबंधन"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        // Class Fee Structure Strip
        item {
            Text(tr(lang, "Class Fee Structures (Tap to edit)", "कक्षा शुल्क संरचना (संपादित करने के लिए टैप करें)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.feeStructures.forEach { fs ->
                    Card(
                        onClick = { editingStructure = fs },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(fs.className, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("₹${fs.monthlyTotal}/mo", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "DUE" to "Defaulters / Due", "PARTIAL" to "Partial", "PAID" to "Paid").forEach { (key, lbl) ->
                    FilterChip(selected = statusFilter == key, onClick = { statusFilter = key }, label = { Text(lbl) })
                }
            }
        }

        items(filtered.take(60), key = { it.id }) { fee ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${fee.studentName} • ${fee.className}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Month: ${fee.monthKey} • Receipt: ${fee.receiptNumber.ifBlank { "Pending" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            fee.status,
                            when (fee.status) {
                                "PAID" -> EmeraldLight
                                "PARTIAL" -> GoldLight
                                else -> StatusAbsent.copy(alpha = 0.14f)
                            },
                            when (fee.status) {
                                "PAID" -> Color(0xFF065F46)
                                "PARTIAL" -> Color(0xFF92400E)
                                else -> StatusAbsent
                            }
                        )
                    }
                    Text(
                        "Total: ₹${fee.totalFee} • Concession: ₹${fee.concession} • Paid: ₹${fee.paidAmount} • Due: ₹${fee.remainingDue}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (fee.remainingDue > 0) {
                            Button(
                                onClick = { payingRecord = fee },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                            ) { Text("Record Payment") }
                            OutlinedButton(onClick = {
                                NotificationAndPaymentService.openWhatsAppMessage(
                                    context,
                                    fee.parentMobile,
                                    "${SchoolConfig.SCHOOL_NAME_EN} Fee Reminder: Rs. ${fee.remainingDue} due for ${fee.studentName} (${fee.className}, ${fee.monthKey}). Pay online in Student Portal."
                                )
                            }) {
                                Icon(Icons.Filled.NotificationsActive, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remind")
                            }
                        }
                        if (fee.paidAmount > 0) {
                            OutlinedButton(onClick = { PdfAndExportGenerator.generateFeeReceiptPdf(context, fee) }) {
                                Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF Receipt")
                            }
                            OutlinedButton(onClick = { editingReverseFee = fee }) {
                                Icon(Icons.Filled.Undo, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit / Reverse")
                            }
                        }
                    }
                }
            }
        }
    }

    if (payingRecord != null) {
        RecordFeePaymentDialog(
            fee = payingRecord!!,
            onDismiss = { payingRecord = null },
            onConfirm = { amount, concession, mode, slipUri ->
                viewModel.recordFeePayment(
                    fee = payingRecord!!,
                    additionalPayment = amount,
                    concession = concession,
                    paymentMode = mode,
                    slipUri = slipUri,
                    actorName = uiState.profile?.displayName ?: "Admin",
                    actorRole = "ADMIN"
                )
                payingRecord = null
            }
        )
    }

    if (editingReverseFee != null) {
        val target = editingReverseFee!!
        AdminEditReverseFeeDialog(
            fee = target,
            onDismiss = { editingReverseFee = null },
            onSaveEdit = { newPaid, newConc, newMode ->
                viewModel.adminEditOrReverseFeePayment(target, newPaid, newConc, newMode, reverse = false)
                editingReverseFee = null
            },
            onReverse = {
                viewModel.adminEditOrReverseFeePayment(target, 0, target.concession, "UNPAID", reverse = true)
                editingReverseFee = null
            }
        )
    }

    if (editingStructure != null) {
        val fs = editingStructure!!
        var tuition by remember { mutableStateOf(fs.tuitionFee.toString()) }
        var exam by remember { mutableStateOf(fs.examFee.toString()) }
        var lab by remember { mutableStateOf(fs.labFee.toString()) }
        var bus by remember { mutableStateOf(fs.transportFee.toString()) }
        Dialog(onDismissRequest = { editingStructure = null }) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Edit Fee Structure: ${fs.className}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = tuition, onValueChange = { tuition = it.filter(Char::isDigit) }, label = { Text("Tuition Fee ₹") }, singleLine = true)
                    OutlinedTextField(value = exam, onValueChange = { exam = it.filter(Char::isDigit) }, label = { Text("Exam Fee ₹") }, singleLine = true)
                    OutlinedTextField(value = lab, onValueChange = { lab = it.filter(Char::isDigit) }, label = { Text("Lab Fee ₹") }, singleLine = true)
                    OutlinedTextField(value = bus, onValueChange = { bus = it.filter(Char::isDigit) }, label = { Text("Transport Fee ₹") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { editingStructure = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.saveFeeStructure(
                                    fs.copy(
                                        tuitionFee = tuition.toIntOrNull() ?: fs.tuitionFee,
                                        examFee = exam.toIntOrNull() ?: fs.examFee,
                                        labFee = lab.toIntOrNull() ?: fs.labFee,
                                        transportFee = bus.toIntOrNull() ?: fs.transportFee
                                    )
                                )
                                editingStructure = null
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
fun RecordFeePaymentDialog(
    fee: FeeRecord,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, String, String) -> Unit
) {
    var payAmt by remember { mutableStateOf(fee.remainingDue.toString()) }
    var concession by remember { mutableStateOf(fee.concession.toString()) }
    var mode by remember { mutableStateOf("CASH") }
    var slipUri by remember { mutableStateOf(fee.slipUri) }

    val slipPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) slipUri = uri.toString()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Record Payment • ${fee.studentName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Month: ${fee.monthKey} • Remaining Due: ₹${fee.remainingDue}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = payAmt, onValueChange = { payAmt = it.filter(Char::isDigit) }, label = { Text("Payment Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = concession, onValueChange = { concession = it.filter(Char::isDigit) }, label = { Text("Concession / Discount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH", "UPI", "BANK", "ONLINE").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                OutlinedButton(
                    onClick = { slipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AttachFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (slipUri.isBlank()) "Attach Fee Slip Photo" else "Fee Slip Attached")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onConfirm(
                                (payAmt.toIntOrNull() ?: 0).coerceAtLeast(0),
                                (concession.toIntOrNull() ?: fee.concession).coerceAtLeast(0),
                                mode,
                                slipUri
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                    ) { Text("Save & Receipt") }
                }
            }
        }
    }
}

private enum class MoreSection(val label: String) {
    CMS("Website CMS"),
    ENTRIES("Edit / Reverse"),
    NOTICES("Notices"),
    ADMISSIONS("Admissions"),
    DOCS("Certificates"),
    TIMETABLE("Timetable"),
    AUDIT("Audit & Security")
}

@Composable
fun AdminMoreHubTab(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(MoreSection.CMS) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MoreSection.entries.forEach { s ->
                FilterChip(selected = section == s, onClick = { section = s }, label = { Text(s.label) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (section) {
                MoreSection.CMS -> {
                    item {
                        val currentQuote = uiState.publicContent.firstOrNull { it.contentType == "QUOTE" }
                        AdminHomepageQuoteEditorCard(
                            currentQuote = currentQuote,
                            onSaveQuote = { qEn, aEn, qHi, aHi ->
                                viewModel.saveHomepageQuote(qEn, aEn, qHi, aHi)
                            }
                        )
                    }
                    item {
                        var title by remember { mutableStateOf("") }
                        var subtitle by remember { mutableStateOf("") }
                        var desc by remember { mutableStateOf("") }
                        var type by remember { mutableStateOf("EVENT") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Public Website Content (No Code Needed)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("LEADERSHIP", "EVENT", "GALLERY", "TOPPER", "DOWNLOAD", "FACILITY").forEach { t ->
                                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                                    }
                                }
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle / Date / Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Message") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (title.isNotBlank()) {
                                            viewModel.savePublicContent(
                                                PublicContentItem(
                                                    contentType = type,
                                                    title = title.trim(),
                                                    subtitle = subtitle.trim(),
                                                    description = desc.trim(),
                                                    meta = "Published by Admin",
                                                    imageKey = if (type == "LEADERSHIP") "principal" else "campus",
                                                    displayOrder = uiState.publicContent.size + 1,
                                                    demoData = false
                                                )
                                            )
                                            title = ""; subtitle = ""; desc = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Publish to Public Website") }
                            }
                        }
                    }
                    items(uiState.publicContent, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    StatusPill(item.contentType, NavyLightContainer, NavyPrimary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deletePublicContent(item.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = StatusAbsent)
                                }
                            }
                        }
                    }
                }

                MoreSection.ENTRIES -> {
                    item {
                        AdminEditReverseEntriesSection(uiState = uiState, viewModel = viewModel)
                    }
                }

                MoreSection.NOTICES -> {
                    item {
                        var title by remember { mutableStateOf("") }
                        var body by remember { mutableStateOf("") }
                        var scope by remember { mutableStateOf("ALL") }
                        var targetClass by remember { mutableStateOf("Class 10") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Broadcast Notice / Circular", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("ALL", "CLASS", "PARENT").forEach { s ->
                                        FilterChip(selected = scope == s, onClick = { scope = s }, label = { Text(s) })
                                    }
                                }
                                if (scope == "CLASS") {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SchoolCalculators.allClasses.forEach { c ->
                                            FilterChip(selected = targetClass == c, onClick = { targetClass = c }, label = { Text(c) })
                                        }
                                    }
                                }
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Circular Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (title.isNotBlank() && body.isNotBlank()) {
                                            viewModel.postNotice(
                                                NoticeItem(
                                                    title = title.trim(),
                                                    body = body.trim(),
                                                    targetScope = scope,
                                                    targetClass = if (scope == "CLASS") targetClass else "",
                                                    category = "CIRCULAR",
                                                    authorName = uiState.profile?.displayName ?: SchoolConfig.PRINCIPAL_NAME,
                                                    authorRole = "ADMIN",
                                                    demoData = false
                                                ),
                                                uiState.profile?.displayName ?: SchoolConfig.PRINCIPAL_NAME,
                                                "ADMIN"
                                            )
                                            title = ""; body = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Send Notice") }
                            }
                        }
                    }
                    items(uiState.notices, key = { it.id }) { n ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${n.title} (${n.targetScope})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Text("${n.dateStr} • ${n.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                MoreSection.ADMISSIONS -> {
                    items(uiState.admissions, key = { it.id }) { adm ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${adm.applicantName} (${adm.applyingClass})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(adm.status, GoldLight, Color(0xFF92400E))
                                }
                                Text("Parent: ${adm.parentName} (${adm.parentMobile})", style = MaterialTheme.typography.bodySmall)
                                Text("Previous School: ${adm.previousSchool} • Doc: ${adm.documentLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (adm.status != "CONVERTED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (adm.status == "PENDING") {
                                            OutlinedButton(onClick = { viewModel.updateAdmissionStatus(adm, "APPROVED") }) { Text("Approve") }
                                            OutlinedButton(onClick = { viewModel.updateAdmissionStatus(adm, "REJECTED") }) { Text("Reject", color = StatusAbsent) }
                                        }
                                        Button(
                                            onClick = { viewModel.updateAdmissionStatus(adm, "CONVERTED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                                        ) { Text("Convert to Student") }
                                    }
                                }
                            }
                        }
                    }
                }

                MoreSection.DOCS -> {
                    item {
                        Text("Documents, Certificates & Reports Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (uiState.students.isNotEmpty()) {
                                    PdfAndExportGenerator.exportStudentsCsvAndShare(context, uiState.students)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                        ) {
                            Icon(Icons.Filled.TableChart, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Export Complete School Directory (CSV / Excel)")
                        }
                    }
                    items(uiState.students.take(15), key = { it.id }) { stu ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${stu.name} • ${stu.className}-${stu.section} (${stu.admissionNo})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("ID Card", "Bonafide Certificate", "Transfer Certificate", "Character Certificate").forEach { cert ->
                                        OutlinedButton(onClick = { PdfAndExportGenerator.generateStudentCertificatePdf(context, stu, cert) }) {
                                            Text(cert.replace(" Certificate", ""), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MoreSection.TIMETABLE -> {
                    item {
                        var cls by remember { mutableStateOf("Class 10") }
                        var day by remember { mutableStateOf("Monday") }
                        var subject by remember { mutableStateOf("Physics") }
                        var teacher by remember { mutableStateOf("Meenakshi Verma") }
                        var period by remember { mutableStateOf("6") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Timetable Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SchoolCalculators.allClasses.forEach { c ->
                                        FilterChip(selected = cls == c, onClick = { cls = c }, label = { Text(c) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("Day") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = period, onValueChange = { period = it.filter(Char::isDigit) }, label = { Text("Period #") }, singleLine = true, modifier = Modifier.weight(0.7f))
                                }
                                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        viewModel.addTimetableSlot(
                                            TimetableSlot(
                                                className = cls,
                                                dayOfWeek = day,
                                                periodNumber = (period.toIntOrNull() ?: 1).coerceIn(1, 12),
                                                timeRange = "12:35 - 01:20",
                                                subject = subject,
                                                teacherName = teacher,
                                                demoData = false
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Add Timetable Slot") }
                            }
                        }
                    }
                    items(uiState.timetable.take(25), key = { it.id }) { slot ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${slot.className} • ${slot.dayOfWeek} (P${slot.periodNumber})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("${slot.subject} — ${slot.teacherName}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(slot.timeRange, style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                        }
                    }
                }

                MoreSection.AUDIT -> {
                    item {
                        val twoFa = uiState.profile?.twoFactorEnabled ?: false
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Admin 2FA Verification Guard", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Require additional verification for privileged actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = twoFa, onCheckedChange = { viewModel.toggleTwoFactor(it) })
                            }
                        }
                    }
                    items(uiState.auditLogs, key = { it.id }) { log ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${log.action} • ${log.targetEntity}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyPrimary)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text("Actor: ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
