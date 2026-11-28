package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import android.app.Activity
import androidx.credentials.CredentialManager
import com.example.auth.AccessControl
import com.example.auth.PhoneAuthHelper
import com.example.auth.onGoogleSignInClicked
import com.example.config.SchoolConfig
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.tr
import com.example.data.*
import com.example.domain.SchoolCalculators
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SchoolBrandLogo(sizeDp: Int = 40) {
    Image(
        painter = painterResource(id = SchoolConfig.logoDrawableRes),
        contentDescription = "${SchoolConfig.SCHOOL_NAME_EN} Crest",
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(10.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun PortalUtilityBar(
    title: String,
    subtitle: String,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    signedIn: Boolean,
    onSignOut: (() -> Unit)? = null,
    onOpenPublicSite: (() -> Unit)? = null,
    onOpenLogin: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    Surface(
        color = NavyPrimary,
        contentColor = Color.White,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SchoolBrandLogo(sizeDp = 38)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBFDBFE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Bilingual EN / HI Toggle
            FilledTonalButton(
                onClick = onToggleLanguage,
                modifier = Modifier
                    .testTag("language_toggle_button")
                    .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (lang == AppLanguage.EN) "हिं" else "EN",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onToggleDarkMode,
                modifier = Modifier.testTag("dark_mode_toggle_button")
            ) {
                Icon(
                    imageVector = if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = "Toggle Theme",
                    tint = Color.White
                )
            }
            if (onOpenPublicSite != null) {
                IconButton(
                    onClick = onOpenPublicSite,
                    modifier = Modifier.testTag("open_public_site_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = "Public Website",
                        tint = Color.White
                    )
                }
            }
            if (signedIn && onSignOut != null) {
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = Color(0xFFFCA5A5)
                    )
                }
            } else if (!signedIn && onOpenLogin != null) {
                Button(
                    onClick = onOpenLogin,
                    modifier = Modifier.testTag("top_login_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.White)
                ) {
                    Text(tr(lang, "Login", "लॉगिन"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun ClassCaptainBadge(modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = GoldLight,
        border = BorderStroke(1.dp, Gold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Class Captain",
                tint = Gold,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = tr(lang, "Class Captain", "कक्षा कप्तान"),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF92400E),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DemoDataBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = RoyalBlueLight,
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.4f))
    ) {
        Text(
            text = "DEMO DATA",
            style = MaterialTheme.typography.labelSmall,
            color = NavyPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusPill(text: String, containerColor: Color, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Portal Login Modal with 3 strict role tabs:
 * 1. Admin — Google Sign-In locked exclusively to AccessControl.ADMIN_EMAIL
 * 2. Staff — Admin-created Staff ID + Password (verified via PBKDF2)
 * 3. Student / Parent — Registered Mobile Number + 6-digit OTP (unknown mobiles see "Contact your class teacher.")
 */
@Composable
fun PortalLoginDialog(
    initialRole: PortalRole,
    schoolSessionConnected: Boolean,
    connectedAdminEmail: String = "",
    onDismiss: () -> Unit,
    onAdminGoogleAuthenticated: () -> Unit,
    onContinueAsAdmin: () -> Unit = {},
    onStaffLogin: suspend (staffId: String, password: String) -> String? = { _, _ -> "Connect school session first." },
    onFindLinkedStudents: (mobile: String) -> List<StudentRecord> = { emptyList() },
    onCompleteParentLogin: (mobile: String) -> String? = { AccessControl.UNKNOWN_USER_MESSAGE }
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedRole by remember { mutableStateOf(initialRole) }
    var staffIdInput by remember { mutableStateOf("") }
    var staffPasswordInput by remember { mutableStateOf("") }
    var showStaffPassword by remember { mutableStateOf(false) }

    var parentMobileInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var phoneChallenge by remember { mutableStateOf<PhoneAuthHelper.PhoneChallengeState?>(null) }
    var matchedChildrenCount by remember { mutableIntStateOf(0) }
    var sendingOtp by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SchoolBrandLogo(sizeDp = 36)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, SchoolConfig.PORTAL_TITLE_EN, SchoolConfig.PORTAL_TITLE_HI),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr(lang, "Strict Role-Based Access Control", "सुरक्षित भूमिका-आधारित लॉगिन"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Exactly 3 Role Tabs
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        PortalRole.ADMIN to tr(lang, "Admin", "प्रशासन"),
                        PortalRole.STAFF to tr(lang, "Staff", "शिक्षक"),
                        PortalRole.STUDENT_PARENT to tr(lang, "Student", "छात्र")
                    )
                    tabs.forEachIndexed { idx, (role, label) ->
                        SegmentedButton(
                            selected = selectedRole == role,
                            onClick = {
                                selectedRole = role
                                errorMsg = null
                                phoneChallenge = null
                                otpInput = ""
                                sendingOtp = false
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("login_tab_${role.code.lowercase()}")
                        ) {
                            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                when (selectedRole) {
                    PortalRole.ADMIN -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NavyPrimary)
                                Text(
                                    text = tr(
                                        lang,
                                        "Admin access is restricted exclusively to the authorized Principal Google account. Unknown Google accounts receive no access.",
                                        "एडमिन प्रवेश केवल अधिकृत प्रधानाचार्य Google खाते के लिए सुरक्षित है। अन्य खातों को प्रवेश नहीं मिलेगा।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (schoolSessionConnected && AccessControl.isAuthorizedAdminEmail(connectedAdminEmail)) {
                            Button(
                                onClick = {
                                    onContinueAsAdmin()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("continue_as_admin_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = tr(lang, "Open Admin Panel", "एडमिन पैनल खोलें"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMsg = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAdminGoogleAuthenticated()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMsg = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                            errorMsg = "Sign-in cancelled. Choose the authorized Admin Google account."
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = tr(lang, "Sign in with Google (Admin)", "Google से साइन इन करें (एडमिन)"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    PortalRole.STAFF -> {
                        if (!schoolSessionConnected) {
                            Surface(
                                color = GoldLight,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Gold)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tr(lang, "School Database Connection Required", "विद्यालय डेटाबेस कनेक्शन आवश्यक"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            lang,
                                            "Connect the authorized school Admin Google account on this device first to verify Staff ID & Password against Firestore.",
                                            "स्टाफ आईडी व पासवर्ड सत्यापित करने के लिए पहले इस डिवाइस पर अधिकृत स्कूल एडमिन खाता कनेक्ट करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMsg = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAdminGoogleAuthenticated()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMsg = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                            errorMsg = "Sign-in cancelled."
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                            ) {
                                Text(tr(lang, "Connect School Account (Google)", "स्कूल खाता कनेक्ट करें (Google)"))
                            }
                        } else {
                            OutlinedTextField(
                                value = staffIdInput,
                                onValueChange = { staffIdInput = it; errorMsg = null },
                                label = { Text(tr(lang, "Staff ID (Created by Admin)", "स्टाफ आईडी (एडमिन द्वारा प्रदत्त)")) },
                                placeholder = { Text("e.g. ${SchoolConfig.SCHOOL_SHORT_CODE}-T01") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_id_input")
                            )
                            OutlinedTextField(
                                value = staffPasswordInput,
                                onValueChange = { staffPasswordInput = it; errorMsg = null },
                                label = { Text(tr(lang, "Staff Password", "स्टाफ पासवर्ड")) },
                                singleLine = true,
                                visualTransformation = if (showStaffPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showStaffPassword = !showStaffPassword }) {
                                        Icon(
                                            imageVector = if (showStaffPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_password_input")
                            )
                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMsg = null
                                    scope.launch {
                                        val err = onStaffLogin(staffIdInput.trim(), staffPasswordInput)
                                        isLoading = false
                                        if (err == null) {
                                            onDismiss()
                                        } else {
                                            errorMsg = err
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("staff_login_submit_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.Login, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr(lang, "Login as Staff", "स्टाफ लॉगिन करें"))
                                }
                            }
                        }
                    }

                    PortalRole.STUDENT_PARENT -> {
                        if (!schoolSessionConnected) {
                            Surface(
                                color = GoldLight,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Gold)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tr(lang, "School Database Connection Required", "विद्यालय डेटाबेस कनेक्शन आवश्यक"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            lang,
                                            "Connect the school account on this device first to verify your registered mobile number & OTP. Unknown accounts see \"Contact your class teacher.\"",
                                            "अपना पंजीकृत मोबाइल नंबर और OTP सत्यापित करने के लिए पहले विद्यालय खाता कनेक्ट करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    isLoading = true
                                    errorMsg = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAdminGoogleAuthenticated()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMsg = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                            errorMsg = "Sign-in cancelled."
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                            ) {
                                Text(tr(lang, "Connect School Account (Google)", "स्कूल खाता कनेक्ट करें (Google)"))
                            }
                        } else {
                            val isDemoMobile = PhoneAuthHelper.isDemoParentMobile(parentMobileInput)
                            val launchPhoneAuth: () -> Unit = {
                                val linked = onFindLinkedStudents(parentMobileInput)
                                if (linked.isEmpty()) {
                                    phoneChallenge = null
                                    sendingOtp = false
                                    errorMsg = AccessControl.UNKNOWN_USER_MESSAGE
                                } else {
                                    matchedChildrenCount = linked.size
                                    errorMsg = null
                                    sendingOtp = true
                                    val normalized = AccessControl.normalizeMobile(parentMobileInput)
                                    PhoneAuthHelper.startPhoneVerification(
                                        activity = context as? Activity,
                                        normalizedMobile = normalized,
                                        onStateUpdated = { state ->
                                            sendingOtp = false
                                            phoneChallenge = state
                                            if (state.isAutoVerified) {
                                                val err = onCompleteParentLogin(state.normalizedMobile)
                                                if (err == null) onDismiss() else errorMsg = err
                                            }
                                        },
                                        onError = { msg ->
                                            sendingOtp = false
                                            errorMsg = msg
                                        }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = parentMobileInput,
                                onValueChange = {
                                    parentMobileInput = it.filter { ch -> ch.isDigit() }.take(15)
                                    errorMsg = null
                                    phoneChallenge = null
                                    otpInput = ""
                                    sendingOtp = false
                                },
                                label = { Text(tr(lang, "Registered Mobile Number", "पंजीकृत मोबाइल नंबर")) },
                                placeholder = { Text("10-digit parent mobile") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("parent_mobile_input")
                            )

                            // Strictly show Demo OTP hint ONLY for the designated demo number 9876543210
                            if (isDemoMobile) {
                                Surface(
                                    color = GoldLight,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Gold),
                                    modifier = Modifier.fillMaxWidth().testTag("demo_otp_hint_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Key, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Demo OTP: ${SchoolConfig.DEMO_PARENT_OTP}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color(0xFF92400E),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            val activeChallenge = phoneChallenge
                            if (activeChallenge == null) {
                                Button(
                                    onClick = launchPhoneAuth,
                                    enabled = !sendingOtp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("send_parent_otp_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                                ) {
                                    if (sendingOtp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Filled.Sms, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(tr(lang, "Send OTP (Firebase Phone Auth)", "OTP भेजें"))
                                    }
                                }
                            } else {
                                Surface(
                                    color = EmeraldLight,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = tr(
                                                lang,
                                                "Firebase Phone Auth ready for ${activeChallenge.normalizedMobile} ($matchedChildrenCount linked student${if (matchedChildrenCount > 1) "s" else ""}).",
                                                "${activeChallenge.normalizedMobile} के लिए OTP सत्यापन तैयार ($matchedChildrenCount विद्यार्थी जुड़े हैं)।"
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF065F46),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (activeChallenge.statusMessage.isNotBlank()) {
                                            Text(
                                                text = activeChallenge.statusMessage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF065F46)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = otpInput,
                                    onValueChange = { otpInput = it.filter { ch -> ch.isDigit() }.take(6); errorMsg = null },
                                    label = { Text(tr(lang, "Enter 6-Digit OTP", "6-अंकों का OTP दर्ज करें")) },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("parent_otp_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            otpInput = ""
                                            launchPhoneAuth()
                                        },
                                        enabled = !sendingOtp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(tr(lang, "Resend", "पुनः भेजें"))
                                    }
                                    Button(
                                        onClick = {
                                            val (ok, msg) = PhoneAuthHelper.verifyOtpCode(activeChallenge, otpInput)
                                            if (ok) {
                                                val err = onCompleteParentLogin(activeChallenge.normalizedMobile)
                                                if (err == null) {
                                                    onDismiss()
                                                } else {
                                                    errorMsg = err
                                                }
                                            } else {
                                                errorMsg = msg
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("verify_parent_otp_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                                    ) {
                                        Text(tr(lang, "Verify & Login", "सत्यापित करें"))
                                    }
                                }
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = StatusAbsent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("login_error_banner")
                    ) {
                        Text(
                            text = errorMsg!!,
                            color = StatusAbsent,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Text(
                    text = tr(
                        lang,
                        "Unknown mobile numbers and unknown Google accounts receive no access.",
                        "अज्ञात मोबाइल नंबर और अज्ञात Google खातों को कोई प्रवेश नहीं मिलेगा।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Full-screen access blocker displayed immediately when an unknown Google account signs in.
 * Zero Firestore listeners are attached for unauthorized accounts.
 */
@Composable
fun UnauthorizedAccessScreen(
    signedInEmail: String,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Scaffold(
        topBar = {
            PortalUtilityBar(
                title = SchoolConfig.SCHOOL_NAME_EN,
                subtitle = tr(lang, "Access Restricted", "प्रवेश प्रतिबंधित"),
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onToggleLanguage = onToggleLanguage,
                signedIn = true,
                onSignOut = onSignOut
            )
        }
    ) { pad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("unauthorized_google_screen"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, StatusAbsent.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(StatusAbsent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = "Access Denied",
                            tint = StatusAbsent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = tr(lang, "Access Denied", "प्रवेश अस्वीकृत"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = StatusAbsent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AccessControl.UNKNOWN_USER_MESSAGE,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (signedInEmail.isNotBlank()) {
                        Text(
                            text = "Account '$signedInEmail' is not authorized for school portal access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unauthorized_sign_out_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Sign Out & Return to Website", "साइन आउट करें और वेबसाइट पर लौटें"))
                    }
                }
            }
        }
    }
}

/**
 * Monthly Attendance Calendar with exact requested color states:
 * Present = Green, Absent = Red, Holiday = Purple, Sunday = Grey, Future = Dashed White.
 */
@Composable
fun AttendanceColorCalendar(
    monthKey: String,
    dayStatusMap: Map<Int, String>,
    selectedDay: Int,
    todayDayOfMonth: Int = 28,
    showLeaveLegend: Boolean = false,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Int) -> Unit
) {
    val lang = LocalAppLanguage.current
    val daysInMonth = when (monthKey.takeLast(2)) {
        "02" -> 28
        "04", "06", "09", "11" -> 30
        else -> 31
    }
    val monthLabel = when (monthKey) {
        "2026-09" -> "September 2026"
        "2026-10" -> "October 2026"
        "2026-11" -> "November 2026"
        "2026-12" -> "December 2026"
        else -> monthKey
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Month")
                }
                Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next Month")
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CalendarLegendDot(StatusPresent, tr(lang, "Present", "उपस्थित"))
                CalendarLegendDot(StatusAbsent, tr(lang, "Absent", "अनुपस्थित"))
                if (showLeaveLegend) {
                    CalendarLegendDot(Gold, tr(lang, "Leave", "छुट्टी"))
                }
                CalendarLegendDot(StatusHoliday, tr(lang, "Holiday", "अवकाश"))
                CalendarLegendDot(StatusSunday, tr(lang, "Sun", "रवि"))
            }

            val weeks = (1..daysInMonth).chunked(7)
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { day ->
                        val status = dayStatusMap[day]
                        val isFuture = monthKey > "2026-11" || (monthKey == "2026-11" && day > todayDayOfMonth)
                        val isSunday = status == "SUNDAY" || (monthKey == "2026-11" && day in setOf(1, 8, 15, 22, 29))
                        val bg = when {
                            isFuture -> Color.Transparent
                            status == "PRESENT" -> StatusPresent
                            status == "ABSENT" -> StatusAbsent
                            status == "LEAVE" -> Gold
                            status == "HOLIDAY" -> StatusHoliday
                            isSunday -> StatusSunday
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = when {
                            isFuture -> MaterialTheme.colorScheme.onSurfaceVariant
                            status in listOf("PRESENT", "ABSENT", "LEAVE", "HOLIDAY") || isSunday -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val isSelected = selectedDay == day
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .then(
                                    if (isSelected) Modifier.border(2.5.dp, Gold, RoundedCornerShape(10.dp))
                                    else if (isFuture) Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    else Modifier
                                )
                                .clickable { onSelectDay(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Native Compose Canvas Line Chart (Monthly Attendance Trend).
 */
@Composable
fun NativeTrendLineChart(
    title: String,
    points: List<Pair<String, Double>>,
    lineColor: Color = RoyalBlue,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (points.isEmpty()) {
                Text("No trend data yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val padX = 24f
                    val padY = 18f
                    val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                    val chartH = (size.height - padY * 2).coerceAtLeast(1f)
                    val stepX = if (points.size > 1) chartW / (points.size - 1) else chartW

                    // Horizontal guide lines
                    for (i in 0..3) {
                        val y = padY + chartH * (i / 3f)
                        drawLine(
                            color = Color(0xFF94A3B8).copy(alpha = 0.25f),
                            start = Offset(padX, y),
                            end = Offset(size.width - padX, y),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                    }

                    val coords = points.mapIndexed { idx, (_, value) ->
                        val normalized = (value.coerceIn(0.0, 100.0) / 100.0).toFloat()
                        Offset(
                            x = padX + idx * stepX,
                            y = padY + chartH * (1f - normalized)
                        )
                    }

                    val path = Path().apply {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    coords.forEach { pt ->
                        drawCircle(color = Color.White, radius = 10f, center = pt)
                        drawCircle(color = lineColor, radius = 6f, center = pt)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    points.forEach { (label, value) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${value.toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Native Compose Canvas Bar Chart (Class Strength / Fee Collection / Results).
 */
@Composable
fun NativeBarChart(
    title: String,
    items: List<Pair<String, Float>>,
    barColor: Color = Emerald,
    valueSuffix: String = "",
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            val maxVal = (items.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = items.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.52f).coerceAtMost(56f)
                items.forEachIndexed { idx, (_, value) ->
                    val ratio = (value / maxVal).coerceIn(0f, 1f)
                    val barH = (size.height - 12f) * ratio
                    val left = idx * slotW + (slotW - barW) / 2f
                    val top = size.height - barH
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.65f))),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH.coerceAtLeast(6f)),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                items.forEach { (label, value) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${value.toInt()}$valueSuffix", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AccessDeniedCard(
    title: String,
    message: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("access_denied_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StatusAbsent.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Access Denied",
                tint = StatusAbsent,
                modifier = Modifier.size(40.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = StatusAbsent, fontWeight = FontWeight.Bold)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Interactive Razorpay Test Mode Checkout Dialog for online student fee payment.
 */
@Composable
fun RazorpayTestCheckoutDialog(
    fee: FeeRecord,
    onDismiss: () -> Unit,
    onPaymentConfirmed: (Int, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var payAmountText by remember { mutableStateOf(fee.remainingDue.toString()) }
    var selectedMethod by remember { mutableStateOf("UPI (test@razorpay)") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Payments, contentDescription = null, tint = RoyalBlue)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Razorpay Checkout (Test Mode)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Key: ${NotificationAndPaymentService.razorpayKeyId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider()
                Text("${fee.studentName} • ${fee.className} (${fee.monthKey})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Remaining Due: ₹${fee.remainingDue}", style = MaterialTheme.typography.titleSmall, color = StatusAbsent)

                OutlinedTextField(
                    value = payAmountText,
                    onValueChange = { payAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr(lang, "Amount to Pay (₹)", "भुगतान राशि (₹)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                listOf("UPI (test@razorpay)", "Debit / Credit Card (4111 ••••)", "NetBanking (Test Bank)").forEach { method ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedMethod = method }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedMethod == method, onClick = { selectedMethod = method })
                        Spacer(Modifier.width(6.dp))
                        Text(method, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(tr(lang, "Cancel", "रद्द करें"))
                    }
                    Button(
                        onClick = {
                            val amt = (payAmountText.toIntOrNull() ?: fee.remainingDue).coerceIn(1, fee.remainingDue.coerceAtLeast(1))
                            val ref = "pay_test_${System.currentTimeMillis().toString().takeLast(8)}"
                            onPaymentConfirmed(amt, ref)
                        },
                        modifier = Modifier.weight(1f).testTag("confirm_razorpay_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color.White)
                    ) {
                        Text(tr(lang, "Pay Now", "भुगतान करें"))
                    }
                }
            }
        }
    }
}

/**
 * Full Student Profile Modal shared between Admin and Staff portals.
 */
@Composable
fun StudentProfileDetailDialog(
    student: StudentRecord,
    attendanceRecords: List<AttendanceRecord>,
    feeRecords: List<FeeRecord>,
    examResults: List<ExamResult>,
    allowAdminActions: Boolean,
    onToggleCaptain: () -> Unit,
    onGeneratePdf: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val attPct = SchoolCalculators.calculateAttendancePercentage(attendanceRecords)
    val totalDue = feeRecords.sumOf { it.remainingDue }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${student.className}-${student.section} • Roll #${student.rollNumber} • ${student.admissionNo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                if (student.classCaptain) ClassCaptainBadge()

                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Guardian: ${student.parentName} (${student.parentMobile})", style = MaterialTheme.typography.bodySmall)
                        Text("Transport: ${student.transportRoute.ifBlank { "Self" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Address: ${student.address.ifBlank { "Campus Locality" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Monthly Concession: ₹${student.feeConcession} • Status: ${student.status}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MiniMetricBox("Attendance", "${attPct}%", Emerald, Modifier.weight(1f))
                    MiniMetricBox("Pending Fee", "₹$totalDue", if (totalDue > 0) StatusAbsent else Emerald, Modifier.weight(1f))
                    MiniMetricBox("Exams", "${examResults.size}", RoyalBlue, Modifier.weight(1f))
                }

                if (examResults.isNotEmpty()) {
                    Text("Latest Exam Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    examResults.forEach { res ->
                        Text(
                            "• ${res.examName}: ${res.totalMarks}/${res.maxMarks} (${res.percentage}% • Grade ${res.grade} • Rank #${res.rank})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (allowAdminActions) {
                    Button(
                        onClick = onToggleCaptain,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.White)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (student.classCaptain) "Remove Class Captain Badge" else "Assign as Class Captain")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onGeneratePdf("ID Card") }, modifier = Modifier.weight(1f)) {
                            Text("ID Card PDF", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onGeneratePdf("Bonafide Certificate") }, modifier = Modifier.weight(1f)) {
                            Text("Bonafide PDF", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onGeneratePdf("Transfer Certificate") }, modifier = Modifier.weight(1f)) {
                            Text("TC PDF", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onGeneratePdf("Character Certificate") }, modifier = Modifier.weight(1f)) {
                            Text("Character PDF", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniMetricBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.1f)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
