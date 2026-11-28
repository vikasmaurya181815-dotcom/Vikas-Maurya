package com.example.ui.publicsite

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.SchoolConfig
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.components.PortalUtilityBar
import com.example.ui.components.SchoolBrandLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Complete Public Website (Classes 6 to 12) driven entirely by SchoolConfig + Firestore CMS:
 * 1. School logo, name & tagline
 * 2. Founders' and Principal's profile cards in a horizontal row (tap -> detailed profile page)
 * 3. Portal Login section with exactly 3 options: Admin, Staff, Student/Parent
 * 4. Notice board / latest news ticker
 * 5. Events calendar and photo gallery
 * 6. About, Vision/Mission, facilities, faculty list
 * 7. Online admission enquiry/application form with document upload (Android Photo Picker)
 * 8. Fee structure and downloads (forms, syllabus, academic calendar)
 * 9. Toppers/results showcase, testimonials, alumni section
 * 10. Contact page with Google Map, phone, email, WhatsApp button
 * 11. Centered elegant Homepage Quote Card (editable by Admin in EN & HI) + quick links
 */
@Composable
fun PublicWebsiteScreen(
    publicContent: List<PublicContentItem>,
    notices: List<NoticeItem>,
    feeStructures: List<FeeStructure>,
    facultyList: List<StaffRecord>,
    darkMode: Boolean,
    signedIn: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPortalLogin: (PortalRole) -> Unit,
    onReturnToPortal: (() -> Unit)? = null,
    onSubmitAdmission: ((AdmissionApplication) -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    val effectiveContent = remember(publicContent) { publicContent.ifEmpty { SeedDataFactory.defaultPublicContent() } }
    val effectiveNotices = remember(notices) { notices.ifEmpty { SeedDataFactory.defaultNotices() } }
    val effectiveFees = remember(feeStructures) { feeStructures.ifEmpty { SeedDataFactory.defaultFeeStructures() } }
    val effectiveFaculty = remember(facultyList) { facultyList.ifEmpty { SeedDataFactory.defaultPublicFaculty() } }

    val leadership = remember(effectiveContent) { effectiveContent.filter { it.contentType == "LEADERSHIP" } }
    val events = remember(effectiveContent) { effectiveContent.filter { it.contentType == "EVENT" } }
    val gallery = remember(effectiveContent) { effectiveContent.filter { it.contentType == "GALLERY" } }
    val facilities = remember(effectiveContent) { effectiveContent.filter { it.contentType == "FACILITY" } }
    val toppers = remember(effectiveContent) { effectiveContent.filter { it.contentType == "TOPPER" } }
    val downloads = remember(effectiveContent) { effectiveContent.filter { it.contentType == "DOWNLOAD" } }
    val homepageQuote = remember(effectiveContent) {
        effectiveContent.firstOrNull { it.contentType == "QUOTE" } ?: SchoolConfig.defaultHomepageQuoteItem()
    }

    var selectedLeader by remember { mutableStateOf<PublicContentItem?>(null) }

    // Admission form state
    var applicantName by remember { mutableStateOf("") }
    var applyingClass by remember { mutableStateOf("Class 6") }
    var parentName by remember { mutableStateOf("") }
    var parentMobile by remember { mutableStateOf("") }
    var previousSchool by remember { mutableStateOf("") }
    var uploadedDocLabel by remember { mutableStateOf("") }
    var admissionFeedback by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadedDocLabel = "Document attached (${uri.lastPathSegment?.take(24) ?: "photo"})"
        }
    }

    // Detailed Leadership Profile sub-screen with BackHandler
    if (selectedLeader != null) {
        BackHandler { selectedLeader = null }
        LeadershipProfileDetailScreen(
            leader = selectedLeader!!,
            onBack = { selectedLeader = null }
        )
        return
    }

    Scaffold(
        topBar = {
            PortalUtilityBar(
                title = SchoolConfig.schoolNameUpper,
                subtitle = tr(lang, SchoolConfig.TAGLINE_EN, SchoolConfig.TAGLINE_HI),
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                signedIn = signedIn,
                onSignOut = onSignOut,
                onOpenLogin = { onOpenPortalLogin(PortalRole.ADMIN) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Optional Return to Portal Banner if already signed in
            if (signedIn && onReturnToPortal != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Emerald.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, Emerald)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr(lang, "Signed in to Cloud Portal", "क्लाउड पोर्टल में लॉग इन हैं"),
                                style = MaterialTheme.typography.titleSmall,
                                color = Emerald,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onReturnToPortal,
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                            ) {
                                Text(tr(lang, "Open Portal", "पोर्टल खोलें"))
                            }
                        }
                    }
                }
            }

            // 1. HERO: School Logo, Name, Tagline & Campus Showcase
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                        Image(
                            painter = painterResource(id = SchoolConfig.campusHeroDrawableRes),
                            contentDescription = "${SchoolConfig.SCHOOL_NAME_EN} Campus",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(NavyPrimary.copy(alpha = 0.35f), NavyPrimary.copy(alpha = 0.90f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SchoolBrandLogo(sizeDp = 48)
                                Column {
                                    Text(
                                        text = SchoolConfig.schoolNameUpper,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = tr(lang, SchoolConfig.TAGLINE_EN, SchoolConfig.TAGLINE_HI),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFDE68A)
                                    )
                                }
                            }
                            Text(
                                text = tr(lang, SchoolConfig.HERO_MOTTO_EN, SchoolConfig.HERO_MOTTO_HI),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // 2. FOUNDERS' & PRINCIPAL'S PROFILE CARDS (Horizontal Row -> Tap for Full Detail Page)
            item {
                SectionHeading(
                    title = tr(lang, "Our Leadership", "हमारा नेतृत्व"),
                    subtitle = tr(lang, "Tap a card to read full message & qualifications", "संदेश और योग्यता पढ़ने के लिए कार्ड पर टैप करें")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    leadership.forEach { leader ->
                        LeadershipCard(
                            leader = leader,
                            onClick = { selectedLeader = leader }
                        )
                    }
                }
            }

            // 3. PORTAL LOGIN SECTION — EXACTLY 3 OPTIONS: Admin, Staff, Student/Parent
            item {
                SectionHeading(
                    title = tr(lang, "School Portal Login", "विद्यालय पोर्टल लॉगिन"),
                    subtitle = tr(lang, "Select your role to access live cloud records", "लाइव क्लाउड रिकॉर्ड के लिए अपनी भूमिका चुनें")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortalRoleCard(
                        title = tr(lang, "Admin", "एडमिन"),
                        subtitle = tr(lang, "Principal", "प्रधानाचार्य"),
                        icon = Icons.Filled.AdminPanelSettings,
                        accent = NavyPrimary,
                        testTag = "portal_login_admin",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenPortalLogin(PortalRole.ADMIN) }
                    )
                    PortalRoleCard(
                        title = tr(lang, "Staff", "स्टाफ"),
                        subtitle = tr(lang, "Teachers", "शिक्षक"),
                        icon = Icons.Filled.Badge,
                        accent = RoyalBlue,
                        testTag = "portal_login_staff",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenPortalLogin(PortalRole.STAFF) }
                    )
                    PortalRoleCard(
                        title = tr(lang, "Student", "छात्र"),
                        subtitle = tr(lang, "& Parent", "अभिभावक"),
                        icon = Icons.Filled.School,
                        accent = Emerald,
                        testTag = "portal_login_student",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenPortalLogin(PortalRole.STUDENT_PARENT) }
                    )
                }
            }

            // 4. NOTICE BOARD & LATEST NEWS TICKER
            item {
                SectionHeading(
                    title = tr(lang, "Notice Board & Latest News", "सूचना पट्ट और ताज़ा समाचार"),
                    subtitle = tr(lang, "Live institutional circulars updated by Admin", "प्रशासन द्वारा प्रकाशित आधिकारिक सूचनाएँ")
                )
                Spacer(Modifier.height(10.dp))
                if (effectiveNotices.isNotEmpty()) {
                    LiveNoticeTicker(notices = effectiveNotices)
                    Spacer(Modifier.height(10.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    effectiveNotices.take(4).forEach { notice ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    StatusPill(notice.category, RoyalBlueLight, NavyPrimary)
                                    Text(notice.dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(notice.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 5. EVENTS CALENDAR & PHOTO GALLERY
            item {
                SectionHeading(
                    title = tr(lang, "Events Calendar & Campus Gallery", "कार्यक्रम कैलेंडर और फोटो गैलरी"),
                    subtitle = tr(lang, "Upcoming academic & co-curricular highlights", "आगामी विद्यालय कार्यक्रम और झलकियाँ")
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    events.forEach { evt ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NavyPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Event, contentDescription = null, tint = Color.White)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(evt.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(evt.subtitle, style = MaterialTheme.typography.labelSmall, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                    Text(evt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gallery.forEach { photo ->
                        Card(
                            modifier = Modifier.width(220.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = SchoolConfig.campusHeroDrawableRes),
                                    contentDescription = photo.title,
                                    modifier = Modifier.fillMaxWidth().height(110.dp),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(photo.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(photo.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 6. ABOUT, VISION/MISSION, FACILITIES & FACULTY LIST
            item {
                SectionHeading(
                    title = tr(lang, "About, Vision & Facilities", "परिचय, उद्देश्य और सुविधाएँ"),
                    subtitle = tr(lang, "Recognized Senior Secondary Institution (Classes 6–12)", "मान्यता प्राप्त इंटर कॉलेज (कक्षा 6 से 12)")
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr(lang, "Our Vision & Mission", "हमारा दृष्टिकोण और मिशन"), style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            text = tr(lang, SchoolConfig.VISION_MISSION_EN, SchoolConfig.VISION_MISSION_HI),
                            style = MaterialTheme.typography.bodySmall
                        )
                        HorizontalDivider()
                        facilities.forEach { fac ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(fac.title, style = MaterialTheme.typography.labelLarge)
                                    Text(fac.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider()
                        Text(tr(lang, "Experienced Faculty", "अनुभवी शिक्षकगण"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        effectiveFaculty.forEach { stf ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stf.name, style = MaterialTheme.typography.labelLarge)
                                    Text(stf.designation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(stf.subject, EmeraldLight, Color(0xFF065F46))
                            }
                        }
                    }
                }
            }

            // 7. ONLINE ADMISSION ENQUIRY / APPLICATION FORM WITH PHOTO PICKER DOCUMENT UPLOAD
            item {
                SectionHeading(
                    title = tr(
                        lang,
                        "Online Admission Form ${SchoolConfig.ACADEMIC_SESSION}",
                        "ऑनलाइन प्रवेश आवेदन ${SchoolConfig.ACADEMIC_SESSION}"
                    ),
                    subtitle = tr(lang, "Apply directly for Classes 6 to 12 with document upload", "कक्षा 6 से 12 के लिए दस्तावेज़ सहित ऑनलाइन आवेदन करें")
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = applicantName,
                            onValueChange = { applicantName = it },
                            label = { Text(tr(lang, "Student Full Name", "विद्यार्थी का पूरा नाम")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admission_student_name")
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SchoolCalculators.allClasses.forEach { cls ->
                                FilterChip(
                                    selected = applyingClass == cls,
                                    onClick = { applyingClass = cls },
                                    label = { Text(cls) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = parentName,
                            onValueChange = { parentName = it },
                            label = { Text(tr(lang, "Parent / Guardian Name", "अभिभावक का नाम")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = parentMobile,
                            onValueChange = { parentMobile = it.filter { c -> c.isDigit() }.take(15) },
                            label = { Text(tr(lang, "Parent Mobile Number", "अभिभावक मोबाइल नंबर")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = previousSchool,
                            onValueChange = { previousSchool = it },
                            label = { Text(tr(lang, "Previous School", "पिछला विद्यालय")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                uploadedDocLabel.ifBlank { tr(lang, "Attach Transfer Cert / Marksheet Photo", "टी.सी. / अंकपत्र फोटो संलग्न करें") }
                            )
                        }
                        Button(
                            onClick = {
                                if (applicantName.isBlank() || parentName.isBlank() || parentMobile.length < 10) {
                                    admissionFeedback = "Please enter student name, parent name, and 10-digit mobile number."
                                } else if (!signedIn || onSubmitAdmission == null) {
                                    admissionFeedback = "Please sign in with Google once to submit your verified online admission application."
                                    onOpenPortalLogin(PortalRole.STUDENT_PARENT)
                                } else {
                                    onSubmitAdmission(
                                        AdmissionApplication(
                                            applicantName = applicantName.trim(),
                                            applyingClass = applyingClass,
                                            parentName = parentName.trim(),
                                            parentMobile = parentMobile.trim(),
                                            previousSchool = previousSchool.trim(),
                                            documentLabel = uploadedDocLabel.ifBlank { "Attached_Admission_Form.pdf" },
                                            status = "PENDING",
                                            demoData = false
                                        )
                                    )
                                    applicantName = ""
                                    parentName = ""
                                    parentMobile = ""
                                    previousSchool = ""
                                    uploadedDocLabel = ""
                                    admissionFeedback = "Admission application saved to ${SchoolConfig.SCHOOL_NAME_EN} admissions desk!"
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_admission_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                        ) {
                            Text(tr(lang, "Submit Admission Application", "प्रवेश आवेदन जमा करें"))
                        }
                        if (admissionFeedback != null) {
                            Text(admissionFeedback!!, style = MaterialTheme.typography.bodySmall, color = Emerald, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 8. FEE STRUCTURE & DOWNLOADS
            item {
                SectionHeading(
                    title = tr(lang, "Fee Structure & Downloads", "शुल्क संरचना और डाउनलोड"),
                    subtitle = tr(lang, "Monthly transparent fee schedule (Classes 6–12)", "कक्षा 6 से 12 की पारदर्शी मासिक शुल्क सूची")
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        effectiveFees.forEach { fs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(fs.className, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Tuition ₹${fs.tuitionFee} • Exam ₹${fs.examFee} • Lab ₹${fs.labFee} • Bus ₹${fs.transportFee}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("₹${fs.monthlyTotal}/mo", style = MaterialTheme.typography.titleSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(tr(lang, "Prospectus, Forms & Syllabus Downloads", "फॉर्म, पाठ्यक्रम और कैलेंडर डाउनलोड"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        downloads.forEach { dl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        PdfAndExportGenerator.generateStudentCertificatePdf(
                                            context,
                                            StudentRecord(
                                                admissionNo = "${SchoolConfig.SCHOOL_SHORT_CODE}-DOC",
                                                name = dl.title,
                                                className = "Classes 6 to 12",
                                                section = "All",
                                                parentName = dl.description
                                            ),
                                            "Bonafide Certificate"
                                        )
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = StatusAbsent)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dl.title, style = MaterialTheme.typography.labelLarge)
                                    Text(dl.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Filled.Download, contentDescription = "Download", tint = RoyalBlue)
                            }
                        }
                    }
                }
            }

            // 9. TOPPERS / RESULTS SHOWCASE, TESTIMONIALS & ALUMNI
            item {
                SectionHeading(
                    title = tr(lang, "Board Toppers & Alumni Pride", "बोर्ड टॉपर्स और पूर्व छात्र"),
                    subtitle = tr(lang, "100% Pass Record • Merit Distinction Holders", "100% उत्तीर्ण परिणाम • मेधावी विद्यार्थी")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    toppers.forEach { top ->
                        Card(
                            modifier = Modifier.width(210.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, Gold.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(top.meta, GoldLight, Color(0xFF92400E))
                                Text(top.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(top.subtitle, style = MaterialTheme.typography.labelLarge, color = Emerald)
                                Text(top.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr(lang, "Parent Testimonial & Alumni Note", "अभिभावक और पूर्व छात्र संदेश"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(SchoolConfig.TESTIMONIAL_PARENT, style = MaterialTheme.typography.bodySmall)
                        Text(
                            SchoolConfig.TESTIMONIAL_ALUMNI,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 10. CONTACT SECTION WITH GOOGLE MAP, PHONE, EMAIL & WHATSAPP
            item {
                SectionHeading(
                    title = tr(lang, "Contact Campus Office", "विद्यालय कार्यालय संपर्क"),
                    subtitle = tr(lang, SchoolConfig.OFFICE_HOURS_EN, SchoolConfig.OFFICE_HOURS_HI)
                )
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(SchoolConfig.ADDRESS, style = MaterialTheme.typography.bodyMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { NotificationAndPaymentService.openPhoneDialer(context, SchoolConfig.PHONE_DIAL) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    NotificationAndPaymentService.openWhatsAppMessage(
                                        context,
                                        SchoolConfig.WHATSAPP_NUMBER,
                                        "Hello ${SchoolConfig.SCHOOL_NAME_EN}, I have an admission enquiry."
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { NotificationAndPaymentService.openSchoolLocationInMaps(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Google Map", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = {
                                    NotificationAndPaymentService.openEmailClient(
                                        context, SchoolConfig.CONTACT_EMAIL, "Admission & Portal Enquiry"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Email", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 11. CENTERED ELEGANT HOMEPAGE QUOTE CARD (Editable by Admin in EN & HI; bottom logo box removed)
            item {
                val quoteText = if (lang == AppLanguage.HI) {
                    homepageQuote.description.ifBlank { SchoolConfig.DEFAULT_QUOTE_HI }
                } else {
                    homepageQuote.title.ifBlank { SchoolConfig.DEFAULT_QUOTE_EN }
                }
                val quoteAttribution = if (lang == AppLanguage.HI) {
                    homepageQuote.meta.ifBlank { SchoolConfig.DEFAULT_QUOTE_ATTRIBUTION_HI }
                } else {
                    homepageQuote.subtitle.ifBlank { SchoolConfig.DEFAULT_QUOTE_ATTRIBUTION_EN }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("homepage_quote_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, Gold.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        NavyPrimary.copy(alpha = 0.05f),
                                        Gold.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatQuote,
                            contentDescription = "Inspirational Quote",
                            tint = Gold,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "“$quoteText”",
                            style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = quoteAttribution,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp).width(72.dp),
                            color = Gold.copy(alpha = 0.45f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                tr(lang, "Admin", "एडमिन"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenPortalLogin(PortalRole.ADMIN) }
                            )
                            Text(
                                tr(lang, "Staff", "स्टाफ"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenPortalLogin(PortalRole.STAFF) }
                            )
                            Text(
                                tr(lang, "Parent", "अभिभावक"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenPortalLogin(PortalRole.STUDENT_PARENT) }
                            )
                            Text(
                                tr(lang, "Map", "मानचित्र"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { NotificationAndPaymentService.openSchoolLocationInMaps(context) }
                            )
                        }
                        Text(
                            text = "© ${SchoolConfig.COPYRIGHT_YEAR} ${tr(lang, SchoolConfig.SCHOOL_NAME_EN, SchoolConfig.SCHOOL_NAME_HI)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LeadershipCard(leader: PublicContentItem, onClick: () -> Unit) {
    val portraitRes = when (leader.imageKey) {
        "founder" -> SchoolConfig.founderPortraitRes
        "manager" -> SchoolConfig.managerPortraitRes
        else -> SchoolConfig.principalPortraitRes
    }
    Card(
        modifier = Modifier
            .width(196.dp)
            .clickable(onClick = onClick)
            .testTag("leader_card_${leader.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = portraitRes),
                contentDescription = leader.title,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Text(
                text = leader.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusPill(leader.subtitle, NavyLightContainer, NavyPrimary)
            Text(
                text = leader.meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PortalRoleCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(118.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent)
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun LeadershipProfileDetailScreen(
    leader: PublicContentItem,
    onBack: () -> Unit
) {
    val portraitRes = when (leader.imageKey) {
        "founder" -> SchoolConfig.founderPortraitRes
        "manager" -> SchoolConfig.managerPortraitRes
        else -> SchoolConfig.principalPortraitRes
    }
    Scaffold(
        topBar = {
            Surface(color = NavyPrimary, contentColor = Color.White) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("leader_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(leader.subtitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = portraitRes),
                contentDescription = leader.title,
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Text(leader.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            StatusPill(leader.subtitle, GoldLight, Color(0xFF92400E))
            Text(leader.meta, style = MaterialTheme.typography.titleSmall, color = RoyalBlue)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Message to Students & Parents", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    Text(leader.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Back to Public Website")
            }
        }
    }
}

@Composable
private fun LiveNoticeTicker(notices: List<NoticeItem>) {
    var tickerIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(notices.size) {
        while (notices.isNotEmpty()) {
            delay(3800L)
            tickerIndex = (tickerIndex + 1) % notices.size
        }
    }
    val activeTicker = notices[tickerIndex % notices.size]
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GoldLight,
        border = BorderStroke(1.dp, Gold)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Campaign, contentDescription = null, tint = Gold)
            Text(
                text = "LIVE: ${activeTicker.title}",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF78350F),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
