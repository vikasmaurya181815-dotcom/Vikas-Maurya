package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.SchoolConfig
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.PortalRole
import com.example.ui.SchoolPortalUiState
import com.example.ui.SchoolViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

private enum class AdminTab { OVERVIEW, STUDENTS, STAFF, FEES, MORE }

@Composable
fun AdminPortalScreen(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPortalLogin: (PortalRole) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var currentTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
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

    Scaffold(
        topBar = {
            Column {
                PortalUtilityBar(
                    title = tr(lang, "Principal / Admin Portal", "प्रधानाचार्य / एडमिन पोर्टल"),
                    subtitle = "${SchoolConfig.SCHOOL_NAME_EN} • ${uiState.profile?.academicSession ?: SchoolConfig.ACADEMIC_SESSION}",
                    darkMode = darkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onToggleLanguage = onToggleLanguage,
                    signedIn = true,
                    onSignOut = onSignOut,
                    onOpenPublicSite = { viewModel.setViewingPublicSite(true) }
                )
                // Verified Portal Login Bar (Staff requires Staff ID + Password; Student requires Mobile + OTP)
                Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = { Text(tr(lang, "Admin Panel", "एडमिन")) },
                            leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onOpenPortalLogin(PortalRole.STAFF) },
                            label = { Text(tr(lang, "Staff Login", "स्टाफ लॉगिन")) },
                            leadingIcon = { Icon(Icons.Filled.Badge, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("switch_to_staff_chip")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onOpenPortalLogin(PortalRole.STUDENT_PARENT) },
                            label = { Text(tr(lang, "Student OTP Login", "छात्र OTP लॉगिन")) },
                            leadingIcon = { Icon(Icons.Filled.School, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("switch_to_student_chip")
                        )
                        if (uiState.hasDemoData) {
                            DemoDataBadge()
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == AdminTab.OVERVIEW,
                    onClick = { currentTab = AdminTab.OVERVIEW },
                    icon = { Icon(Icons.Filled.Dashboard, contentDescription = null) },
                    label = { Text(tr(lang, "Home", "डैशबोर्ड")) },
                    modifier = Modifier.testTag("admin_nav_overview")
                )
                NavigationBarItem(
                    selected = currentTab == AdminTab.STUDENTS,
                    onClick = { currentTab = AdminTab.STUDENTS },
                    icon = { Icon(Icons.Filled.Groups, contentDescription = null) },
                    label = { Text(tr(lang, "Students", "छात्र")) },
                    modifier = Modifier.testTag("admin_nav_students")
                )
                NavigationBarItem(
                    selected = currentTab == AdminTab.STAFF,
                    onClick = { currentTab = AdminTab.STAFF },
                    icon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    label = { Text(tr(lang, "Staff", "स्टाफ")) },
                    modifier = Modifier.testTag("admin_nav_staff")
                )
                NavigationBarItem(
                    selected = currentTab == AdminTab.FEES,
                    onClick = { currentTab = AdminTab.FEES },
                    icon = { Icon(Icons.Filled.CurrencyRupee, contentDescription = null) },
                    label = { Text(tr(lang, "Fees", "शुल्क")) },
                    modifier = Modifier.testTag("admin_nav_fees")
                )
                NavigationBarItem(
                    selected = currentTab == AdminTab.MORE,
                    onClick = { currentTab = AdminTab.MORE },
                    icon = { Icon(Icons.Filled.Apps, contentDescription = null) },
                    label = { Text(tr(lang, "More", "अन्य")) },
                    modifier = Modifier.testTag("admin_nav_more")
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                when (currentTab) {
                    AdminTab.OVERVIEW -> AdminDashboardOverview(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigate = { currentTab = it }
                    )
                    AdminTab.STUDENTS -> AdminStudentsTab(uiState, viewModel)
                    AdminTab.STAFF -> AdminStaffTab(uiState, viewModel)
                    AdminTab.FEES -> AdminFeesTab(uiState, viewModel)
                    AdminTab.MORE -> AdminMoreHubTab(uiState, viewModel)
                }
            }

            if (uiState.busyAction) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = Gold
                )
            }
        }
    }
}

@Composable
private fun AdminDashboardOverview(
    uiState: SchoolPortalUiState,
    viewModel: SchoolViewModel,
    onNavigate: (AdminTab) -> Unit
) {
    val lang = LocalAppLanguage.current
    val kpis = uiState.kpis

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1-Click Demo Data Management Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.hasDemoData) GoldLight else NavyLightContainer
                ),
                border = BorderStroke(1.dp, if (uiState.hasDemoData) Gold else RoyalBlue)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.hasDemoData) {
                                tr(lang, "Demo Dataset Active (40 Students • 5 Staff)", "डेमो डेटा सक्रिय (40 छात्र • 5 शिक्षक)")
                            } else {
                                tr(lang, "Seed ${SchoolConfig.SCHOOL_NAME_EN} Sample Data", "विद्यालय का सैंपल डेटा लोड करें")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.hasDemoData) DemoDataBadge()
                    }
                    Text(
                        text = if (uiState.hasDemoData) {
                            "Includes 3 months of attendance & fees, 2 exams, public website content, and parent 9876543210 with 2 siblings. Clear in 1 click before production go-live."
                        } else {
                            "Populate Firestore with 1 Admin, 5 Staff (varied permissions), 40 Students across Classes 6–12, 3 months attendance & fees, and 2 exams."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate700
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!uiState.hasDemoData) {
                            Button(
                                onClick = { viewModel.seedDemoData() },
                                enabled = !uiState.busyAction,
                                modifier = Modifier.testTag("seed_demo_data_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr(lang, "Load Demo Data", "डेमो डेटा लोड करें"))
                            }
                        } else {
                            Button(
                                onClick = { viewModel.clearAllDemoData() },
                                enabled = !uiState.busyAction,
                                modifier = Modifier.testTag("remove_demo_data_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusAbsent, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr(lang, "Remove All Demo Data (1-Click)", "सारा डेमो डेटा हटाएँ"))
                            }
                        }
                    }
                }
            }
        }

        // 6 KPI Cards in 2x3 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiStatCard(
                        title = tr(lang, "Total Students", "कुल छात्र"),
                        value = kpis.totalStudents.toString(),
                        icon = Icons.Filled.Groups,
                        accent = NavyPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = tr(lang, "Active Staff", "सक्रिय स्टाफ"),
                        value = kpis.totalStaff.toString(),
                        icon = Icons.Filled.Badge,
                        accent = RoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiStatCard(
                        title = tr(lang, "Attendance %", "उपस्थिति %"),
                        value = "${kpis.todayAttendancePct}%",
                        icon = Icons.AutoMirrored.Filled.FactCheck,
                        accent = Emerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = tr(lang, "Upcoming Events", "आगामी कार्यक्रम"),
                        value = kpis.upcomingEventsCount.toString(),
                        icon = Icons.Filled.Event,
                        accent = StatusHoliday,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiStatCard(
                        title = tr(lang, "Fees Collected", "प्राप्त शुल्क"),
                        value = "₹${kpis.feesCollectedThisMonth}",
                        icon = Icons.Filled.AccountBalanceWallet,
                        accent = Emerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = tr(lang, "Pending Dues", "बकाया शुल्क"),
                        value = "₹${kpis.pendingDues}",
                        icon = Icons.Filled.PendingActions,
                        accent = StatusAbsent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions
        item {
            Text(tr(lang, "Quick Actions", "त्वरित कार्य"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { onNavigate(AdminTab.STUDENTS) }, label = { Text("+ Add Student") }, leadingIcon = { Icon(Icons.Filled.PersonAdd, null, Modifier.size(16.dp)) })
                AssistChip(onClick = { onNavigate(AdminTab.STAFF) }, label = { Text("Staff Permissions") }, leadingIcon = { Icon(Icons.Filled.Security, null, Modifier.size(16.dp)) })
                AssistChip(onClick = { onNavigate(AdminTab.FEES) }, label = { Text("Collect Fee") }, leadingIcon = { Icon(Icons.Filled.CurrencyRupee, null, Modifier.size(16.dp)) })
                AssistChip(onClick = { onNavigate(AdminTab.MORE) }, label = { Text("Certificates & CMS") }, leadingIcon = { Icon(Icons.Filled.Description, null, Modifier.size(16.dp)) })
            }
        }

        // 4 Analytics Charts
        item {
            NativeTrendLineChart(
                title = tr(lang, "Monthly Attendance Trend (%)", "मासिक उपस्थिति ट्रेंड (%)"),
                points = kpis.monthlyAttendanceTrend,
                lineColor = RoyalBlue
            )
        }
        item {
            NativeBarChart(
                title = tr(lang, "Fee Collection vs Pending Dues (₹)", "शुल्क संग्रह बनाम बकाया (₹)"),
                items = listOf(
                    "Collected" to kpis.feesCollectedThisMonth.toFloat(),
                    "Pending" to kpis.pendingDues.toFloat()
                ),
                barColor = Emerald
            )
        }
        item {
            NativeBarChart(
                title = tr(lang, "Class-wise Strength (Classes 6–12)", "कक्षा-वार छात्र संख्या"),
                items = kpis.classStrengths.map { (cls, cnt) -> cls.removePrefix("Class ") to cnt.toFloat() },
                barColor = NavyPrimary
            )
        }
        item {
            NativeBarChart(
                title = tr(lang, "Result Performance Avg (%)", "परीक्षा परिणाम औसत (%)"),
                items = kpis.classAvgResults.map { (cls, avg) -> cls to avg.toFloat() },
                barColor = Gold,
                valueSuffix = "%"
            )
        }

        // Recent Activity / Audit Feed
        item {
            Text(tr(lang, "Recent Activity & Audit Feed", "हाल की गतिविधियाँ (ऑडिट लॉग)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (uiState.auditLogs.isEmpty()) {
                        Text("No activity logged yet. Load demo data or make an edit to see real-time audit logs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        uiState.auditLogs.take(6).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.History, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.action} • ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}
