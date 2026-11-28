package com.example.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import com.example.auth.AccessControl
import com.example.config.SchoolConfig
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.PortalSession
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class StudentTab { ATTENDANCE, FEES, RESULTS, ACADEMICS, SERVICES }

@Composable
fun StudentParentPortalScreen(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val linkedChildren = uiState.linkedParentStudents
    val activeStudent = uiState.activeStudent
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

    val verifiedMobile = (uiState.portalSession as? PortalSession.StudentParent)?.normalizedMobile.orEmpty()

    // Multi-child "Select Student Profile" screen when >1 child is linked and none chosen yet
    if (linkedChildren.size > 1 && activeStudent == null) {
        Scaffold(
            topBar = {
                PortalUtilityBar(
                    title = tr(lang, "Select Student Profile", "विद्यार्थी प्रोफ़ाइल चुनें"),
                    subtitle = "Verified Mobile: $verifiedMobile",
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleLanguage = onToggleLanguage,
                    signedIn = true,
                    onSignOut = onSignOut,
                    onOpenPublicSite = onSignOut
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    tr(lang, "Multiple Children Linked to Your Mobile", "आपके मोबाइल से जुड़े विद्यार्थी"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    tr(lang, "Tap a student profile to view attendance, fees, report cards, and homework.", "उपस्थिति, शुल्क, परिणाम और गृहकार्य देखने के लिए विद्यार्थी चुनें।"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                linkedChildren.forEach { child ->
                    Card(
                        onClick = { viewModel.selectStudentProfile(child.id) },
                        modifier = Modifier.fillMaxWidth().testTag("select_student_${child.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, NavyPrimary.copy(alpha = 0.25f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                Text(child.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${child.className}-${child.section} • Roll #${child.rollNumber} • ${child.admissionNo}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (child.classCaptain) ClassCaptainBadge()
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Open Profile", tint = NavyPrimary)
                        }
                    }
                }
            }
        }
        return
    }

    if (activeStudent == null) {
        Scaffold(
            topBar = {
                PortalUtilityBar(
                    title = "Student / Parent Portal",
                    subtitle = SchoolConfig.SCHOOL_NAME_EN,
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleLanguage = onToggleLanguage,
                    signedIn = true,
                    onSignOut = onSignOut
                )
            }
        ) { pad ->
            Box(modifier = Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    AccessDeniedCard(
                        title = "Access Denied",
                        message = AccessControl.UNKNOWN_USER_MESSAGE
                    )
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("student_no_access_return_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) {
                        Text(tr(lang, "Return to Public Website", "वेबसाइट पर लौटें"))
                    }
                }
            }
        }
        return
    }

    if (linkedChildren.size > 1) {
        BackHandler { viewModel.selectStudentProfile(null) }
    }

    var currentTab by remember { mutableStateOf(StudentTab.ATTENDANCE) }
    var razorpayFee by remember { mutableStateOf<FeeRecord?>(null) }

    val studentAttendance = uiState.attendance.filter { it.studentId == activeStudent.id }
    val studentFees = uiState.feeRecords.filter { it.studentId == activeStudent.id }
    val studentResults = uiState.examResults.filter { it.studentId == activeStudent.id && it.published }
    val studentNotices = uiState.notices.filter { it.targetScope == "ALL" || it.targetClass == activeStudent.className }
    val studentHomework = uiState.homework.filter { it.className == activeStudent.className }
    val studentTimetable = uiState.timetable.filter { it.className == activeStudent.className }

    Scaffold(
        topBar = {
            Column {
                PortalUtilityBar(
                    title = activeStudent.name,
                    subtitle = "${activeStudent.className}-${activeStudent.section} • Roll #${activeStudent.rollNumber}",
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleLanguage = onToggleLanguage,
                    signedIn = true,
                    onSignOut = onSignOut,
                    onOpenPublicSite = onSignOut
                )
                // Persistent Student Profile Header with Switch Student button & Captain Badge
                if (linkedChildren.size > 1 || activeStudent.classCaptain) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (linkedChildren.size > 1) {
                                FilledTonalButton(
                                    onClick = { viewModel.selectStudentProfile(null) },
                                    modifier = Modifier.testTag("switch_student_button"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr(lang, "Switch Student", "छात्र बदलें"), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (activeStudent.classCaptain) ClassCaptainBadge()
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == StudentTab.ATTENDANCE,
                    onClick = { currentTab = StudentTab.ATTENDANCE },
                    icon = { Icon(Icons.Filled.CalendarMonth, null) },
                    label = { Text(tr(lang, "Attend.", "उपस्थिति")) }
                )
                NavigationBarItem(
                    selected = currentTab == StudentTab.FEES,
                    onClick = { currentTab = StudentTab.FEES },
                    icon = { Icon(Icons.Filled.Payments, null) },
                    label = { Text(tr(lang, "Fees", "शुल्क")) }
                )
                NavigationBarItem(
                    selected = currentTab == StudentTab.RESULTS,
                    onClick = { currentTab = StudentTab.RESULTS },
                    icon = { Icon(Icons.Filled.EmojiEvents, null) },
                    label = { Text(tr(lang, "Results", "परिणाम")) }
                )
                NavigationBarItem(
                    selected = currentTab == StudentTab.ACADEMICS,
                    onClick = { currentTab = StudentTab.ACADEMICS },
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) },
                    label = { Text(tr(lang, "Study", "पढ़ाई")) }
                )
                NavigationBarItem(
                    selected = currentTab == StudentTab.SERVICES,
                    onClick = { currentTab = StudentTab.SERVICES },
                    icon = { Icon(Icons.Filled.SupportAgent, null) },
                    label = { Text(tr(lang, "More", "सेवाएँ")) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (currentTab) {
                StudentTab.ATTENDANCE -> {
                    item {
                        val months = listOf("2026-09", "2026-10", "2026-11", "2026-12")
                        var monthIdx by remember { mutableIntStateOf(2) }
                        val monthKey = months[monthIdx]
                        var selectedDay by remember { mutableIntStateOf(28) }
                        val monthRecords = studentAttendance.filter { it.monthKey == monthKey }
                        val pct = SchoolCalculators.calculateAttendancePercentage(monthRecords)
                        val dayMap = monthRecords.associate { (it.dateStr.takeLast(2).toIntOrNull() ?: 1) to it.status }
                        val selectedStatus = dayMap[selectedDay] ?: "No Record / Future"

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr(lang, "Monthly Attendance", "मासिक उपस्थिति"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill("$pct%", EmeraldLight, Color(0xFF065F46))
                            }
                            AttendanceColorCalendar(
                                monthKey = monthKey,
                                dayStatusMap = dayMap,
                                selectedDay = selectedDay,
                                onPrevMonth = { if (monthIdx > 0) monthIdx-- },
                                onNextMonth = { if (monthIdx < months.lastIndex) monthIdx++ },
                                onSelectDay = { selectedDay = it }
                            )
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Date Details: $monthKey-${selectedDay.toString().padStart(2, '0')}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Status: $selectedStatus", style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
                                }
                            }
                        }
                    }
                }

                StudentTab.FEES -> {
                    item {
                        val totalDue = studentFees.sumOf { it.remainingDue }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = NavyPrimary)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("Total Outstanding Dues", style = MaterialTheme.typography.labelMedium, color = Color(0xFFBFDBFE))
                                    Text("₹$totalDue", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                StatusPill(
                                    if (totalDue == 0) "ALL CLEAR" else "PAYMENT DUE",
                                    if (totalDue == 0) EmeraldLight else GoldLight,
                                    if (totalDue == 0) Color(0xFF065F46) else Color(0xFF92400E)
                                )
                            }
                        }
                    }
                    items(studentFees, key = { it.id }) { fee ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Month: ${fee.monthKey}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                Text("Fee: ₹${fee.totalFee} • Concession: ₹${fee.concession} • Paid: ₹${fee.paidAmount} • Due: ₹${fee.remainingDue}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (fee.remainingDue > 0) {
                                        Button(
                                            onClick = { razorpayFee = fee },
                                            modifier = Modifier.testTag("pay_online_razorpay_${fee.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
                                        ) {
                                            Icon(Icons.Filled.Payments, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Pay Online (Razorpay)")
                                        }
                                    }
                                    if (fee.paidAmount > 0) {
                                        OutlinedButton(onClick = { PdfAndExportGenerator.generateFeeReceiptPdf(context, fee) }) {
                                            Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Receipt PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                StudentTab.RESULTS -> {
                    item { Text(tr(lang, "Published Report Cards", "प्रकाशित परीक्षा परिणाम"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(studentResults, key = { it.id }) { res ->
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(res.examName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill("Rank #${res.rank} • Grade ${res.grade}", GoldLight, Color(0xFF92400E))
                                }
                                Text("Math: ${res.math} • Science: ${res.science} • English: ${res.english} • Hindi: ${res.hindi} • Social: ${res.social}", style = MaterialTheme.typography.bodySmall)
                                Text("Total: ${res.totalMarks}/${res.maxMarks} (${res.percentage}%)", style = MaterialTheme.typography.titleSmall, color = Emerald, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { PdfAndExportGenerator.generateReportCardPdf(context, res) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download Report Card PDF")
                                }
                            }
                        }
                    }
                }

                StudentTab.ACADEMICS -> {
                    item { Text(tr(lang, "Notices & Circulars", "सूचनाएँ और परिपत्र"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(studentNotices, key = { it.id }) { n ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Text("${n.dateStr} • ${n.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(tr(lang, "Homework & Study Materials", "गृहकार्य और अध्ययन सामग्री"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(studentHomework, key = { it.id }) { hw ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill("${hw.subject} • ${hw.materialType.replace('_', ' ')}", RoyalBlueLight, NavyPrimary)
                                Text(hw.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(hw.description, style = MaterialTheme.typography.bodySmall)
                                Text("Due: ${hw.dueDate} • File: ${hw.attachmentLabel}", style = MaterialTheme.typography.labelSmall, color = RoyalBlue)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(tr(lang, "Class Timetable", "कक्षा समय-सारिणी"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(studentTimetable, key = { it.id }) { slot ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${slot.dayOfWeek} P${slot.periodNumber}: ${slot.subject}", style = MaterialTheme.typography.labelLarge)
                                Text("${slot.timeRange} • ${slot.teacherName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                StudentTab.SERVICES -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Transport Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Assigned Bus Route: ${activeStudent.transportRoute.ifBlank { "Self / Walking" }}", style = MaterialTheme.typography.bodyMedium)
                                Text("Pickup Window: 07:45 AM • Drop: 02:45 PM • GPS Verified", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        var from by remember { mutableStateOf("2026-12-03") }
                        var to by remember { mutableStateOf("2026-12-04") }
                        var reason by remember { mutableStateOf("") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Student Leave Application", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = from, onValueChange = { from = it }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason for Leave") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (reason.isNotBlank()) {
                                            viewModel.submitLeave(
                                                LeaveRequest(
                                                    requesterId = activeStudent.id,
                                                    requesterName = activeStudent.name,
                                                    requesterRole = "STUDENT",
                                                    fromDate = from,
                                                    toDate = to,
                                                    reason = reason.trim(),
                                                    status = "PENDING",
                                                    demoData = false
                                                )
                                            )
                                            reason = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Submit Leave Application") }
                            }
                        }
                    }
                    item {
                        var category by remember { mutableStateOf("Academics") }
                        var message by remember { mutableStateOf("") }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Parent Feedback / Complaint Form", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Academics", "Transport", "Fees", "General").forEach { cat ->
                                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                                    }
                                }
                                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Write feedback or concern") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        if (message.isNotBlank()) {
                                            viewModel.submitFeedback(
                                                FeedbackRecord(
                                                    studentId = activeStudent.id,
                                                    studentName = activeStudent.name,
                                                    parentMobile = activeStudent.parentMobile,
                                                    category = category,
                                                    message = message.trim(),
                                                    status = "OPEN",
                                                    demoData = false
                                                )
                                            )
                                            message = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Send to Principal Office") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (razorpayFee != null) {
        RazorpayTestCheckoutDialog(
            fee = razorpayFee!!,
            onDismiss = { razorpayFee = null },
            onPaymentConfirmed = { amount, razorpayRef ->
                viewModel.recordFeePayment(
                    fee = razorpayFee!!,
                    additionalPayment = amount,
                    concession = razorpayFee!!.concession,
                    paymentMode = "ONLINE",
                    razorpayRef = razorpayRef,
                    actorName = activeStudent.parentName,
                    actorRole = "STUDENT_PARENT"
                )
                razorpayFee = null
            }
        )
    }
}
