package com.example.config

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.FeeStructure
import com.example.data.PublicContentItem

/**
 * Single centralized School Configuration file.
 * To rebrand the entire portal for a different school, update ONLY this file
 * (plus strings.xml app_name if desired). No school name is hardcoded anywhere else in code.
 */
object SchoolConfig {

    // Identity & Branding
    const val SCHOOL_NAME_EN: String = "Saniya Inter College"
    const val SCHOOL_NAME_HI: String = "सानिया इंटर कॉलेज"
    val schoolNameUpper: String get() = SCHOOL_NAME_EN.uppercase()
    const val SCHOOL_SHORT_CODE: String = "SIC"
    const val ESTABLISHED_YEAR: String = "1998"
    const val ACADEMIC_SESSION: String = "2026-27"
    const val COPYRIGHT_YEAR: String = "2026"

    const val PORTAL_TITLE_EN: String = "School Portal Login"
    const val PORTAL_TITLE_HI: String = "विद्यालय पोर्टल लॉगिन"

    const val TAGLINE_EN: String = "Official School Portal • Classes 6 to 12"
    const val TAGLINE_HI: String = "आधिकारिक विद्यालय पोर्टल • कक्षा 6 से 12"

    const val HERO_MOTTO_EN: String =
        "Empowering Young Minds with Academic Excellence, Discipline & Modern STEM Education since 1998."
    const val HERO_MOTTO_HI: String =
        "1998 से उत्कृष्ट शिक्षा, अनुशासन और आधुनिक विज्ञान-तकनीक द्वारा विद्यार्थियों का उज्ज्वल भविष्य।"

    const val VISION_MISSION_EN: String =
        "$SCHOOL_NAME_EN blends strong Indian values with rigorous NCERT/Board academics for Classes 6 to 12 (Science, Commerce & Humanities). We focus on conceptual clarity, lab practicals, sports, and 100% transparent parent-school collaboration."
    const val VISION_MISSION_HI: String =
        "$SCHOOL_NAME_HI कक्षा 6 से 12 के विद्यार्थियों के लिए श्रेष्ठ बोर्ड शिक्षा, आधुनिक विज्ञान प्रयोगशालाएँ, खेलकूद और अभिभावकों के साथ पारदर्शी संवाद प्रदान करता है।"

    const val PRINCIPAL_NAME: String = "Dr. Sudha Sharma"
    const val DEMO_STAFF_DEFAULT_PASSWORD: String = "School@123"
    const val DEMO_PARENT_MOBILE: String = "9876543210"
    const val DEMO_PARENT_OTP: String = "123456"
    const val PREFS_DATASTORE_NAME: String = "school_portal_prefs"
    const val RAZORPAY_FALLBACK_KEY: String = "rzp_test_schoolportal"
    const val CSV_EXPORT_PREFIX: String = "SchoolPortal"

    // Default Homepage Quote (editable by Admin in Website CMS in both English & Hindi)
    const val DEFAULT_QUOTE_EN: String =
        "Education is the most powerful weapon which you can use to change the world."
    const val DEFAULT_QUOTE_ATTRIBUTION_EN: String = "— Nelson Mandela"
    const val DEFAULT_QUOTE_HI: String =
        "शिक्षा सबसे शक्तिशाली हथियार है जिसका उपयोग आप दुनिया को बदलने के लिए कर सकते हैं।"
    const val DEFAULT_QUOTE_ATTRIBUTION_HI: String = "— नेल्सन मंडेला"

    // Visual Assets (Drawable Resource IDs)
    val logoDrawableRes: Int = R.drawable.ic_school_crest_fg
    val campusHeroDrawableRes: Int = R.drawable.img_campus_hero
    val founderPortraitRes: Int = R.drawable.img_founder_portrait
    val managerPortraitRes: Int = R.drawable.img_manager_portrait
    val principalPortraitRes: Int = R.drawable.img_principal_portrait

    // Brand Palette (Colors + Hex strings for PDF generation)
    const val NAVY_PRIMARY_HEX: String = "#0F2557"
    const val GOLD_ACCENT_HEX: String = "#D97706"

    val navyPrimary: Color = Color(0xFF0F2557)
    val navyContainer: Color = Color(0xFF1A3A7A)
    val navyLightContainer: Color = Color(0xFFDCE6FF)
    val royalBlue: Color = Color(0xFF2563EB)
    val royalBlueLight: Color = Color(0xFFDBEAFE)
    val emerald: Color = Color(0xFF059669)
    val emeraldLight: Color = Color(0xFFD1FAE5)
    val gold: Color = Color(0xFFD97706)
    val goldLight: Color = Color(0xFFFEF3C7)

    // Contact Details
    const val ADDRESS: String = "$SCHOOL_NAME_EN, Station Road, Civil Lines, Prayagraj, UP - 211001"
    const val MAP_QUERY: String = "$SCHOOL_NAME_EN, Civil Lines, Prayagraj, Uttar Pradesh"
    const val OFFICE_HOURS_EN: String = "Civil Lines Campus • Mon–Sat 08:00 AM to 03:00 PM"
    const val OFFICE_HOURS_HI: String = "सिविल लाइंस परिसर • सोम–शनि सुबह 8 से दोपहर 3 बजे"
    const val PHONE_DIAL: String = "+919876543200"
    const val WHATSAPP_NUMBER: String = "919876543200"
    const val CONTACT_EMAIL: String = "office@schoolportal.edu.in"

    // Parent & Alumni Testimonials
    const val TESTIMONIAL_PARENT: String =
        "\"Both my children Aarav (10-A) and Ananya (8-B) receive personal attention. Live attendance alerts and instant online fee receipts make $SCHOOL_NAME_EN truly dependable.\" — Rajesh Verma, Parent"
    const val TESTIMONIAL_ALUMNI: String =
        "\"My foundation in Physics & Math at $SCHOOL_NAME_EN (Batch 2021) helped me crack IIT JEE.\" — Er. Vivek Shukla, Alumni"

    // Class List
    val classes: List<String> = listOf(
        "Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12"
    )

    // Default Monthly Fee Structure per Class
    fun defaultFeeStructures(): List<FeeStructure> = listOf(
        FeeStructure(id = "fs_class_6", className = "Class 6", tuitionFee = 1600, examFee = 200, labFee = 100, transportFee = 400, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_7", className = "Class 7", tuitionFee = 1750, examFee = 200, labFee = 150, transportFee = 400, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_8", className = "Class 8", tuitionFee = 1900, examFee = 250, labFee = 150, transportFee = 450, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_9", className = "Class 9", tuitionFee = 2200, examFee = 300, labFee = 250, transportFee = 450, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_10", className = "Class 10", tuitionFee = 2400, examFee = 350, labFee = 300, transportFee = 450, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_11", className = "Class 11", tuitionFee = 2800, examFee = 400, labFee = 400, transportFee = 500, academicSession = ACADEMIC_SESSION, demoData = true),
        FeeStructure(id = "fs_class_12", className = "Class 12", tuitionFee = 3000, examFee = 450, labFee = 450, transportFee = 500, academicSession = ACADEMIC_SESSION, demoData = true)
    )

    // Founder, Co-Founder & Principal Profiles
    fun defaultLeadershipProfiles(): List<PublicContentItem> = listOf(
        PublicContentItem(
            id = "pub_lead_1",
            contentType = "LEADERSHIP",
            title = "Shri Mahendra Pratap Singh",
            subtitle = "Founder & Chairman",
            description = "Founded $SCHOOL_NAME_EN in $ESTABLISHED_YEAR with a vision to bring disciplined, values-driven modern education from Classes 6 to 12 to every aspiring student in the region. Over two decades of dedicated service have shaped thousands of engineers, doctors, civil servants, and responsible citizens.",
            meta = "M.A., B.Ed. • 35+ Years in Education",
            imageKey = "founder",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_lead_2",
            contentType = "LEADERSHIP",
            title = "Er. Arvind Kumar Singh",
            subtitle = "Co-Founder & Managing Director",
            description = "Spearheading digital smart classrooms, STEM laboratories, and transparent parent-school communication at $SCHOOL_NAME_EN. Committed to equipping Classes 6–12 with 21st-century scientific temper and board-exam excellence.",
            meta = "B.Tech (IIT), MBA • Infrastructure & Strategy",
            imageKey = "manager",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_lead_3",
            contentType = "LEADERSHIP",
            title = PRINCIPAL_NAME,
            subtitle = "Principal",
            description = "Welcome to $SCHOOL_NAME_EN. Our mission is to nurture curiosity, academic rigor, and compassionate leadership across Classes 6 to 12. With personalized mentoring, continuous assessments, and strong parent partnerships, every student is empowered to shine.",
            meta = "Ph.D. (Education), M.Sc. Physics • State Teacher Awardee",
            imageKey = "principal",
            displayOrder = 3,
            demoData = true
        )
    )

    fun defaultHomepageQuoteItem(): PublicContentItem = PublicContentItem(
        id = "pub_homepage_quote",
        contentType = "QUOTE",
        title = DEFAULT_QUOTE_EN,
        subtitle = DEFAULT_QUOTE_ATTRIBUTION_EN,
        description = DEFAULT_QUOTE_HI,
        meta = DEFAULT_QUOTE_ATTRIBUTION_HI,
        imageKey = "",
        displayOrder = 0,
        demoData = true
    )
}
