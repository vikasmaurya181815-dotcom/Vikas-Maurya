package com.example.ui.staff

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.SchoolViewModel
import com.example.ui.components.AttendanceColorCalendar
import com.example.ui.components.MiniMetricBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private enum class MyProfileSection(val labelEn: String, val labelHi: String) {
    DETAILS("My Details", "मेरा विवरण"),
    SALARY("Salary", "वेतन"),
    ATTENDANCE("My Attendance", "मेरी उपस्थिति"),
    LEAVE("Leave", "अवकाश"),
    TIMETABLE("Timetable", "समय-सारिणी"),
    DOCUMENTS("Documents", "दस्तावेज़"),
    NOTIFICATIONS("Notifications", "सूचनाएँ"),
    SECURITY("Password", "पासवर्ड")
}

/**
 * Self-service Staff "My Profile" workspace.
 * Strictly receives and displays ONLY records belonging to `staff.id` — never another staff's data.
 */
@Composable
fun StaffMyProfileSection(
    staff: StaffRecord,
    ownSalarySlips: List<SalarySlip>,
    ownAttendance: List<StaffAttendanceRecord>,
    ownLeaveRequests: List<LeaveRequest>,
    ownDocuments: List<StaffDocumentRecord>,
    ownNotifications: List<StaffNotificationRecord>,
    ownTimetable: List<TimetableSlot>,
    isAdminPreview: Boolean,
    viewModel: SchoolViewModel,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Defensive client-side self-isolation (in addition to Firestore server-side rules)
    val mySlips = remember(ownSalarySlips, staff.id) { ownSalarySlips.filter { it.staffId == staff.id } }
    val myAttendance = remember(ownAttendance, staff.id) { ownAttendance.filter { it.staffId == staff.id } }
    val myLeaves = remember(ownLeaveRequests, staff.id) { ownLeaveRequests.filter { it.requesterId == staff.id && it.requesterRole == "STAFF" } }
    val myDocs = remember(ownDocuments, staff.id) { ownDocuments.filter { it.staffId == staff.id } }
    val myNotifs = remember(ownNotifications, staff.id) { ownNotifications.filter { it.staffId == staff.id } }
    val unreadCount = remember(myNotifs) { myNotifs.count { !it.read } }

    var activeSection by remember { mutableStateOf(MyProfileSection.DETAILS) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Profile Header Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = NavyPrimary),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (staff.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = staff.photoUri,
                            contentDescription = staff.name,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = staff.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(staff.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "${staff.staffCode} • ${staff.designation} (${staff.subject})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBFDBFE)
                    )
                    Text(
                        "Joined: ${staff.joiningDate.ifBlank { "On Record" }} • Last login: ${staff.lastLoginAt.ifBlank { "Active" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Sub-section horizontal selector pills
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MyProfileSection.entries.forEach { sec ->
                val badge = if (sec == MyProfileSection.NOTIFICATIONS && unreadCount > 0) " ($unreadCount)" else ""
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = {
                        Text(
                            text = tr(lang, sec.labelEn, sec.labelHi) + badge,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("my_profile_tab_${sec.name.lowercase()}")
                )
            }
        }

        when (activeSection) {
            // 4. MY DETAILS (Staff can edit ONLY phone, photo, and address)
            MyProfileSection.DETAILS -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                tr(lang, "My Staff Profile Details", "मेरा स्टाफ विवरण"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FilledTonalButton(
                                onClick = { showEditDetailsDialog = true },
                                enabled = !isAdminPreview,
                                modifier = Modifier.testTag("staff_edit_my_details_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Edit Contact", "संपादित करें"))
                            }
                        }

                        DetailRow("Staff ID", staff.staffCode)
                        DetailRow("Designation", staff.designation)
                        DetailRow("Subject", staff.subject)
                        DetailRow("Joining Date", staff.joiningDate.ifBlank { "Not specified" })
                        DetailRow("Mobile (Editable)", staff.mobile.ifBlank { "Not set" })
                        DetailRow("Email", staff.email.ifBlank { "Not set" })
                        DetailRow("Address (Editable)", staff.address.ifBlank { "Not set" })
                        DetailRow("Photo", if (staff.photoUri.isNotBlank()) "Custom photo uploaded" else "Default avatar")
                        DetailRow("Assigned Classes", staff.assignedClasses.joinToString(", ").ifBlank { "None" })

                        HorizontalDivider()
                        Text(
                            tr(lang, "Assigned Permissions", "प्रदत्त अनुमतियाँ"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (staff.permAttendance) StatusPill("Attendance", EmeraldLight, Color(0xFF065F46))
                            if (staff.permResults) StatusPill("Marks / Results", RoyalBlueLight, NavyPrimary)
                            if (staff.permStudents) StatusPill("Students", EmeraldLight, Color(0xFF065F46))
                            if (staff.permNotices) StatusPill("Notices", GoldLight, Color(0xFF92400E))
                            if (staff.permFees) StatusPill("Fees", GoldLight, Color(0xFF92400E))
                            if (staff.permCompleteClassData) StatusPill("Class Analytics", RoyalBlueLight, NavyPrimary)
                        }
                        Text(
                            tr(
                                lang,
                                "Note: You can update your mobile number, photo, and address. Other profile fields are managed by Admin.",
                                "नोट: आप केवल अपना मोबाइल नंबर, फोटो और पता बदल सकते हैं। अन्य विवरण एडमिन द्वारा प्रबंधित हैं।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. SALARY (Monthly slips, PDF download, and Yearly Salary History)
            MyProfileSection.SALARY -> {
                val yearlyTotals = remember(mySlips) {
                    mySlips.groupBy { it.monthKey.take(4).ifBlank { "2026" } }
                        .map { (year, slips) ->
                            Triple(year, slips.size, slips.sumOf { it.netPay })
                        }
                        .sortedByDescending { it.first }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr(lang, "Yearly Salary History", "वार्षिक वेतन इतिहास"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (yearlyTotals.isEmpty()) {
                            Text("No salary slips issued yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            yearlyTotals.forEach { (year, monthsCount, totalNet) ->
                                val yearSlips = mySlips.filter { it.monthKey.startsWith(year) }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldLight.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Year $year ($monthsCount months)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("₹$totalNet", style = MaterialTheme.typography.titleSmall, color = Emerald, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Text(
                                            "Basic ₹${yearSlips.sumOf { it.basicPay }} • Allowances ₹${yearSlips.sumOf { it.allowance }} • Deductions ₹${yearSlips.sumOf { it.deduction }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    tr(lang, "Monthly Salary Slips (Private)", "मासिक वेतन पर्ची (निजी)"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (mySlips.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "No monthly salary slips available yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    mySlips.forEach { slip ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${slip.monthKey} • Net Pay ₹${slip.netPay}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        slip.status,
                                        if (slip.status == "PAID") EmeraldLight else GoldLight,
                                        if (slip.status == "PAID") Color(0xFF065F46) else Color(0xFF92400E)
                                    )
                                }
                                Text(
                                    "Basic: ₹${slip.basicPay}  •  Allowances: +₹${slip.allowance}  •  Deductions: -₹${slip.deduction}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Paid Date: ${slip.paidDate.ifBlank { "Pending disbursement" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { PdfAndExportGenerator.generateSalarySlipPdf(context, slip) },
                                    modifier = Modifier.fillMaxWidth().testTag("download_salary_pdf_${slip.id}")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(lang, "Download Salary Slip PDF", "वेतन पर्ची PDF डाउनलोड करें"))
                                }
                            }
                        }
                    }
                }
            }

            // 2. MY ATTENDANCE (Own monthly calendar with Present, Absent, Leave, Holiday + percentage)
            MyProfileSection.ATTENDANCE -> {
                val months = listOf("2026-09", "2026-10", "2026-11", "2026-12")
                var monthIdx by remember { mutableIntStateOf(2) }
                val monthKey = months[monthIdx]
                var selectedDay by remember { mutableIntStateOf(28) }
                val monthRecords = myAttendance.filter { it.monthKey == monthKey }
                val pct = SchoolCalculators.calculateStaffAttendancePercentage(monthRecords)
                val dayMap = monthRecords.associate { (it.dateStr.takeLast(2).toIntOrNull() ?: 1) to it.status }
                val presentDays = monthRecords.count { it.status == "PRESENT" }
                val absentDays = monthRecords.count { it.status == "ABSENT" }
                val leaveDays = monthRecords.count { it.status == "LEAVE" }
                val holidayDays = monthRecords.count { it.status == "HOLIDAY" }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr(lang, "My Monthly Attendance", "मेरी मासिक उपस्थिति"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    StatusPill("$pct%", EmeraldLight, Color(0xFF065F46))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniMetricBox("Present", "$presentDays", StatusPresent, Modifier.weight(1f))
                    MiniMetricBox("Absent", "$absentDays", StatusAbsent, Modifier.weight(1f))
                    MiniMetricBox("Leave", "$leaveDays", Gold, Modifier.weight(1f))
                    MiniMetricBox("Holiday", "$holidayDays", StatusHoliday, Modifier.weight(1f))
                }

                AttendanceColorCalendar(
                    monthKey = monthKey,
                    dayStatusMap = dayMap,
                    selectedDay = selectedDay,
                    showLeaveLegend = true,
                    onPrevMonth = { if (monthIdx > 0) monthIdx-- },
                    onNextMonth = { if (monthIdx < months.lastIndex) monthIdx++ },
                    onSelectDay = { selectedDay = it }
                )

                val selectedRecord = monthRecords.firstOrNull {
                    (it.dateStr.takeLast(2).toIntOrNull() ?: -1) == selectedDay
                }
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Date: $monthKey-${selectedDay.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Status: ${selectedRecord?.status ?: "No Record / Future"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NavyPrimary
                        )
                        if (!selectedRecord?.markedBy.isNullOrBlank()) {
                            Text("Marked by: ${selectedRecord!!.markedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 3. LEAVE (Remaining balance, Apply form with type/dates/reason, and status history)
            MyProfileSection.LEAVE -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr(lang, "Remaining Leave Balance", "शेष अवकाश बैलेंस"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniMetricBox("Casual", "${staff.leaveBalanceCasual}d", RoyalBlue, Modifier.weight(1f))
                            MiniMetricBox("Sick", "${staff.leaveBalanceSick}d", Emerald, Modifier.weight(1f))
                            MiniMetricBox("Earned", "${staff.leaveBalanceEarned}d", Gold, Modifier.weight(1f))
                        }
                    }
                }

                var leaveType by remember { mutableStateOf("CASUAL") }
                var fromDate by remember { mutableStateOf("2026-12-08") }
                var toDate by remember { mutableStateOf("2026-12-09") }
                var daysCountText by remember { mutableStateOf("2") }
                var reason by remember { mutableStateOf("") }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr(lang, "Apply for Leave", "अवकाश हेतु आवेदन"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("CASUAL", "SICK", "EARNED", "UNPAID").forEach { type ->
                                FilterChip(
                                    selected = leaveType == type,
                                    onClick = { leaveType = type },
                                    label = { Text(type) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = fromDate,
                                onValueChange = { fromDate = it },
                                label = { Text("From") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = toDate,
                                onValueChange = { toDate = it },
                                label = { Text("To") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = daysCountText,
                                onValueChange = { daysCountText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Days") },
                                singleLine = true,
                                modifier = Modifier.width(76.dp)
                            )
                        }
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text(tr(lang, "Reason for Leave", "अवकाश का कारण")) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("staff_leave_reason_input")
                        )
                        Button(
                            onClick = {
                                if (reason.isNotBlank()) {
                                    viewModel.submitLeave(
                                        LeaveRequest(
                                            requesterId = staff.id,
                                            requesterName = staff.name,
                                            requesterRole = "STAFF",
                                            leaveType = leaveType,
                                            fromDate = fromDate.trim(),
                                            toDate = toDate.trim(),
                                            daysCount = (daysCountText.toIntOrNull() ?: 1).coerceIn(1, 30),
                                            reason = reason.trim(),
                                            status = "PENDING",
                                            demoData = false
                                        )
                                    )
                                    reason = ""
                                }
                            },
                            enabled = !isAdminPreview && reason.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("staff_submit_leave_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                        ) {
                            Text(tr(lang, "Submit Leave Request", "अवकाश आवेदन भेजें"))
                        }
                    }
                }

                Text(tr(lang, "My Leave History", "मेरे अवकाश आवेदन"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (myLeaves.isEmpty()) {
                    Text("No leave applications submitted yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    myLeaves.forEach { lv ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${lv.leaveType} • ${lv.fromDate} → ${lv.toDate} (${lv.daysCount}d)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                                Text(lv.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 5. MY TIMETABLE (Weekly timetable for their classes)
            MyProfileSection.TIMETABLE -> {
                Text(tr(lang, "My Weekly Timetable", "मेरी साप्ताहिक समय-सारिणी"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val mySlots = remember(ownTimetable, staff.name, staff.assignedClasses) {
                    ownTimetable.filter {
                        it.teacherName.equals(staff.name, ignoreCase = true) ||
                            it.className in staff.assignedClasses
                    }
                }
                if (mySlots.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "No timetable periods assigned yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    val grouped = mySlots.groupBy { it.dayOfWeek }
                    grouped.forEach { (day, slots) ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(day, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                                slots.sortedBy { it.periodNumber }.forEach { slot ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Period ${slot.periodNumber}: ${slot.className} • ${slot.subject}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            if (!slot.teacherName.equals(staff.name, ignoreCase = true)) {
                                                Text("Teacher: ${slot.teacherName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(slot.timeRange, style = MaterialTheme.typography.labelSmall, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 6. DOCUMENTS (Appointment Letter, ID Card, Experience Certificate uploaded by Admin)
            MyProfileSection.DOCUMENTS -> {
                Text(tr(lang, "My HR Documents", "मेरे आधिकारिक दस्तावेज़"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (myDocs.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "No HR documents uploaded by Admin yet (Appointment Letter, Staff ID Card, Experience Certificate).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    myDocs.forEach { doc ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    StatusPill(doc.docType.replace('_', ' '), RoyalBlueLight, NavyPrimary)
                                    Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Issued: ${doc.issuedDate} • By ${doc.uploadedBy}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { PdfAndExportGenerator.generateStaffDocumentPdf(context, staff, doc) },
                                    modifier = Modifier.testTag("download_staff_doc_${doc.id}")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF")
                                }
                            }
                        }
                    }
                }
            }

            // 7. NOTIFICATIONS (Salary slip added, leave approved/rejected, notice posted)
            MyProfileSection.NOTIFICATIONS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr(lang, "My Notifications", "मेरी सूचनाएँ"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (unreadCount > 0) {
                        StatusPill("$unreadCount unread", GoldLight, Color(0xFF92400E))
                    }
                }
                if (myNotifs.isEmpty()) {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "No notifications yet. Salary slips, leave updates, and notices will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    myNotifs.forEach { notif ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!notif.read && !isAdminPreview) {
                                        viewModel.markStaffNotificationRead(notif.id)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.read) MaterialTheme.colorScheme.surface else RoyalBlueLight.copy(alpha = 0.25f)
                            ),
                            border = if (notif.read) null else BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatusPill(
                                        notif.category,
                                        when (notif.category) {
                                            "SALARY" -> EmeraldLight
                                            "LEAVE" -> GoldLight
                                            else -> RoyalBlueLight
                                        },
                                        when (notif.category) {
                                            "SALARY" -> Color(0xFF065F46)
                                            "LEAVE" -> Color(0xFF92400E)
                                            else -> NavyPrimary
                                        }
                                    )
                                    Text(
                                        text = if (notif.read) "Read" else "NEW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else RoyalBlue,
                                        fontWeight = if (notif.read) FontWeight.Normal else FontWeight.Bold
                                    )
                                }
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(notif.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 8. CHANGE PASSWORD & LOGOUT
            MyProfileSection.SECURITY -> {
                var currentPassword by remember { mutableStateOf("") }
                var newPassword by remember { mutableStateOf("") }
                var confirmPassword by remember { mutableStateOf("") }
                var showPw by remember { mutableStateOf(false) }
                var pwBusy by remember { mutableStateOf(false) }
                var pwError by remember { mutableStateOf<String?>(null) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr(lang, "Change My Password", "पासवर्ड बदलें"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = currentPassword,
                            onValueChange = { currentPassword = it; pwError = null },
                            label = { Text("Current Password") },
                            singleLine = true,
                            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("staff_current_password_input")
                        )
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it; pwError = null },
                            label = { Text("New Password (min 6 chars)") },
                            singleLine = true,
                            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("staff_new_password_input")
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; pwError = null },
                            label = { Text("Confirm New Password") },
                            singleLine = true,
                            visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPw = !showPw }) {
                                    Icon(
                                        imageVector = if (showPw) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (pwError != null) {
                            Text(pwError!!, style = MaterialTheme.typography.bodySmall, color = StatusAbsent, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                if (newPassword != confirmPassword) {
                                    pwError = "New passwords do not match."
                                } else {
                                    pwBusy = true
                                    pwError = null
                                    scope.launch {
                                        val err = viewModel.changeOwnStaffPassword(staff, currentPassword, newPassword)
                                        pwBusy = false
                                        if (err == null) {
                                            currentPassword = ""
                                            newPassword = ""
                                            confirmPassword = ""
                                        } else {
                                            pwError = err
                                        }
                                    }
                                }
                            },
                            enabled = !pwBusy && !isAdminPreview,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_change_password_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                        ) {
                            if (pwBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.LockReset, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(tr(lang, "Update Password", "पासवर्ड अपडेट करें"))
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("staff_profile_logout_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsent),
                    border = BorderStroke(1.dp, StatusAbsent)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr(lang, "Logout from Staff Portal", "स्टाफ पोर्टल से लॉगआउट करें"))
                }
            }
        }
    }

    if (showEditDetailsDialog) {
        EditStaffSelfDetailsDialog(
            staff = staff,
            onDismiss = { showEditDetailsDialog = false },
            onSave = { mobile, address, photoUri ->
                viewModel.updateStaffSelfDetails(staff, mobile, address, photoUri)
                showEditDetailsDialog = false
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun EditStaffSelfDetailsDialog(
    staff: StaffRecord,
    onDismiss: () -> Unit,
    onSave: (mobile: String, address: String, photoUri: String) -> Unit
) {
    var mobile by remember { mutableStateOf(staff.mobile) }
    var address by remember { mutableStateOf(staff.address) }
    var photoUri by remember { mutableStateOf(staff.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Edit My Contact Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Only your phone number, photo, and residential address can be updated here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(15); errorMsg = null },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_self_mobile_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("Residential Address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("staff_self_address_input")
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri.isBlank()) "Select Profile Photo" else "Photo Selected (Tap to Change)")
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusAbsent)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (mobile.length < 10) {
                                errorMsg = "Enter a valid 10-digit mobile number."
                            } else {
                                onSave(mobile.trim(), address.trim(), photoUri.trim())
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("staff_self_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) { Text("Save") }
                }
            }
        }
    }
}
