package com.example.data

import com.example.auth.AccessControl
import com.example.config.SchoolConfig
import com.example.domain.SchoolCalculators

/**
 * Provides bundled institutional defaults for the unauthenticated public website
 * AND full realistic 40-student / 5-staff / 3-month / 2-exam seed datasets tagged demoData = true.
 */
object SeedDataFactory {

    fun defaultPublicContent(): List<PublicContentItem> =
        SchoolConfig.defaultLeadershipProfiles() +
            listOf(SchoolConfig.defaultHomepageQuoteItem()) +
            listOf(
        PublicContentItem(
            id = "pub_evt_1",
            contentType = "EVENT",
            title = "Annual Science & Robotics Exhibition",
            subtitle = "12 Dec 2026 • 10:00 AM",
            description = "Classes 6–12 working models on renewable energy, AI agriculture, and space science in the Main Auditorium.",
            meta = "Main Campus Auditorium",
            imageKey = "campus",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_evt_2",
            contentType = "EVENT",
            title = "Parent-Teacher Meeting (PTM)",
            subtitle = "19 Dec 2026 • 09:00 AM - 01:00 PM",
            description = "Review Half-Yearly 2026 report cards, attendance records, and pre-board preparation plans.",
            meta = "Respective Classrooms",
            imageKey = "campus",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_evt_3",
            contentType = "EVENT",
            title = "Inter-House Annual Sports Meet",
            subtitle = "24 Jan 2027 • 08:30 AM",
            description = "Track & field events, kabaddi, volleyball, and march-past parade celebrating sportsmanship.",
            meta = "College Sports Ground",
            imageKey = "campus",
            displayOrder = 3,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_gal_1",
            contentType = "GALLERY",
            title = "Main Academic Block & Lawn",
            subtitle = "Campus Architecture",
            description = "Spacious sunlit classrooms for Classes 6 to 12 surrounded by green gardens.",
            meta = "2026",
            imageKey = "campus",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_gal_2",
            contentType = "GALLERY",
            title = "Physics & Chemistry Smart Labs",
            subtitle = "STEM Facilities",
            description = "Equipped with modern apparatus for Classes 9–12 board practicals.",
            meta = "2026",
            imageKey = "campus",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_top_1",
            contentType = "TOPPER",
            title = "Priya Tiwari",
            subtitle = "Class 12 Science • 97.4%",
            description = "District Rank 2 in Board Examinations 2026 • Secured 99 in Mathematics & Physics.",
            meta = "2026 Board Topper",
            imageKey = "",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_top_2",
            contentType = "TOPPER",
            title = "Rohan Deshmukh",
            subtitle = "Class 10 • 96.8%",
            description = "School Topper in High School Board 2026 • Awarded Gold Medal in Science Olympiad.",
            meta = "2026 Board Topper",
            imageKey = "",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_top_3",
            contentType = "TOPPER",
            title = "Aarav Verma",
            subtitle = "Class 10-A • 94.6%",
            description = "Half-Yearly 2026 Rank 1 & Class Captain • Consistent distinction holder.",
            meta = "Current Merit List",
            imageKey = "",
            displayOrder = 3,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_dl_1",
            contentType = "DOWNLOAD",
            title = "Admission Form 2026-27 (Classes 6–12)",
            subtitle = "PDF • 420 KB",
            description = "Printable application form and document checklist for new admissions.",
            meta = "Admissions",
            imageKey = "",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_dl_2",
            contentType = "DOWNLOAD",
            title = "Academic Calendar & Holiday List 2026-27",
            subtitle = "PDF • 280 KB",
            description = "Complete schedule of exams, PTMs, vacations, and co-curricular events.",
            meta = "Academics",
            imageKey = "",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_dl_3",
            contentType = "DOWNLOAD",
            title = "Board Syllabus & Blueprint (Classes 6–12)",
            subtitle = "PDF • 610 KB",
            description = "Subject-wise chapter weightage and practical exam guidelines.",
            meta = "Syllabus",
            imageKey = "",
            displayOrder = 3,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_fac_1",
            contentType = "FACILITY",
            title = "Digital Smart Classrooms",
            subtitle = "Interactive panels & audio-visual learning",
            description = "Every classroom from Class 6 to 12 features ventilated seating and smart boards.",
            meta = "42 Classrooms",
            imageKey = "",
            displayOrder = 1,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_fac_2",
            contentType = "FACILITY",
            title = "Composite Science & Computer Labs",
            subtitle = "Physics, Chemistry, Biology & 40-PC Coding Lab",
            description = "Hands-on weekly practicals with dedicated lab instructors.",
            meta = "4 Modern Labs",
            imageKey = "",
            displayOrder = 2,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_fac_3",
            contentType = "FACILITY",
            title = "Central Library & Reading Hall",
            subtitle = "12,000+ academic, competitive & Hindi/English books",
            description = "Quiet study zone with NCERT, JEE/NEET reference books, and periodicals.",
            meta = "12,000+ Volumes",
            imageKey = "",
            displayOrder = 3,
            demoData = true
        ),
        PublicContentItem(
            id = "pub_fac_4",
            contentType = "FACILITY",
            title = "GPS-Tracked School Transport",
            subtitle = "Safe bus & van fleet covering 18 city routes",
            description = "Trained attendants and real-time route information for parents.",
            meta = "18 Routes",
            imageKey = "",
            displayOrder = 4,
            demoData = true
        )
    )

    fun defaultFeeStructures(): List<FeeStructure> = SchoolConfig.defaultFeeStructures()

    fun defaultNotices(): List<NoticeItem> = listOf(
        NoticeItem(
            id = "not_01",
            title = "Half-Yearly 2026 Results Published",
            body = "Report cards for Classes 6 to 12 are now live in the Student/Parent Portal. Parents can download PDF report cards directly.",
            targetScope = "ALL",
            targetClass = "",
            category = "NEWS",
            dateStr = "2026-11-26",
            authorName = SchoolConfig.PRINCIPAL_NAME,
            authorRole = "ADMIN",
            demoData = true
        ),
        NoticeItem(
            id = "not_02",
            title = "Admissions Open for Session 2026-27 (Classes 6–12)",
            body = "Online admission enquiry and document submission are open. Merit scholarships available for 90%+ scorers.",
            targetScope = "ALL",
            targetClass = "",
            category = "NOTICE",
            dateStr = "2026-11-24",
            authorName = "Dr. Sudha Sharma",
            authorRole = "ADMIN",
            demoData = true
        ),
        NoticeItem(
            id = "not_03",
            title = "Class 10 & 12 Pre-Board Practical Schedule",
            body = "Physics, Chemistry, and Computer Science practicals commence from 10 Dec 2026. Lab journals must be signed by 5 Dec.",
            targetScope = "CLASS",
            targetClass = "Class 10",
            category = "CIRCULAR",
            dateStr = "2026-11-22",
            authorName = "Rakesh Mishra",
            authorRole = "STAFF",
            demoData = true
        ),
        NoticeItem(
            id = "not_04",
            title = "Winter Uniform & Timing Circular",
            body = "Effective 1 December 2026, school timings will be 08:30 AM to 02:15 PM. Full navy blazer is mandatory.",
            targetScope = "ALL",
            targetClass = "",
            category = "CIRCULAR",
            dateStr = "2026-11-20",
            authorName = "Dr. Sudha Sharma",
            authorRole = "ADMIN",
            demoData = true
        )
    )

    /**
     * Lightweight faculty directory for unauthenticated Public Website display.
     * Performs ZERO password hashing so it is instant and safe for UI composition.
     */
    fun defaultPublicFaculty(): List<StaffRecord> = listOf(
        StaffRecord(
            id = "stf_01",
            staffCode = "${SchoolConfig.SCHOOL_SHORT_CODE}-T01",
            name = "Rakesh Mishra",
            mobile = "9811001101",
            email = "rakesh.mishra@schoolportal.edu.in",
            address = "42 Civil Lines, Prayagraj",
            joiningDate = "2018-07-01",
            lastLoginAt = "2026-11-27 08:42",
            designation = "PGT Mathematics & Senior Coordinator",
            subject = "Mathematics",
            assignedClasses = listOf("Class 10", "Class 12"),
            permAttendance = true,
            permNotices = true,
            permStudents = true,
            permResults = true,
            permFees = true,
            permCompleteClassData = true,
            monthlySalary = 45000,
            leaveBalanceCasual = 10,
            leaveBalanceSick = 7,
            leaveBalanceEarned = 12,
            active = true,
            demoData = true
        ),
        StaffRecord(
            id = "stf_02",
            staffCode = "${SchoolConfig.SCHOOL_SHORT_CODE}-T02",
            name = "Meenakshi Verma",
            mobile = "9811001102",
            email = "meenakshi.verma@schoolportal.edu.in",
            address = "18 Tagore Town, Prayagraj",
            joiningDate = "2019-04-15",
            lastLoginAt = "2026-11-27 09:05",
            designation = "PGT Physics",
            subject = "Science",
            assignedClasses = listOf("Class 9", "Class 11", "Class 12"),
            permAttendance = true,
            permNotices = true,
            permStudents = true,
            permResults = true,
            permFees = false,
            permCompleteClassData = false,
            monthlySalary = 42000,
            leaveBalanceCasual = 11,
            leaveBalanceSick = 8,
            leaveBalanceEarned = 10,
            active = true,
            demoData = true
        ),
        StaffRecord(
            id = "stf_03",
            staffCode = "${SchoolConfig.SCHOOL_SHORT_CODE}-T03",
            name = "Sandeep Tripathi",
            mobile = "9811001103",
            email = "sandeep.tripathi@schoolportal.edu.in",
            address = "29 Ashok Nagar, Prayagraj",
            joiningDate = "2021-07-10",
            lastLoginAt = "2026-11-26 14:18",
            designation = "TGT English",
            subject = "English",
            assignedClasses = listOf("Class 7", "Class 8"),
            permAttendance = true,
            permNotices = true,
            permStudents = true,
            permResults = false,
            permFees = false,
            permCompleteClassData = false,
            monthlySalary = 34000,
            leaveBalanceCasual = 12,
            leaveBalanceSick = 8,
            leaveBalanceEarned = 9,
            active = true,
            demoData = true
        ),
        StaffRecord(
            id = "stf_04",
            staffCode = "${SchoolConfig.SCHOOL_SHORT_CODE}-T04",
            name = "Kavita Tiwari",
            mobile = "9811001104",
            email = "kavita.tiwari@schoolportal.edu.in",
            address = "15 George Town, Prayagraj",
            joiningDate = "2022-04-01",
            lastLoginAt = "2026-11-26 11:30",
            designation = "TGT Hindi & Sanskrit",
            subject = "Hindi",
            assignedClasses = listOf("Class 6", "Class 7"),
            permAttendance = true,
            permNotices = false,
            permStudents = true,
            permResults = true,
            permFees = false,
            permCompleteClassData = false,
            monthlySalary = 32000,
            leaveBalanceCasual = 12,
            leaveBalanceSick = 6,
            leaveBalanceEarned = 10,
            active = true,
            demoData = true
        ),
        StaffRecord(
            id = "stf_05",
            staffCode = "${SchoolConfig.SCHOOL_SHORT_CODE}-T05",
            name = "Imran Siddiqui",
            mobile = "9811001105",
            email = "imran.siddiqui@schoolportal.edu.in",
            address = "74 Kareli Colony, Prayagraj",
            joiningDate = "2020-08-05",
            lastLoginAt = "2026-11-27 08:50",
            designation = "Accounts & Social Science Faculty",
            subject = "Social Science",
            assignedClasses = listOf("Class 8", "Class 9", "Class 10"),
            permAttendance = true,
            permNotices = true,
            permStudents = true,
            permResults = true,
            permFees = true,
            permCompleteClassData = false,
            monthlySalary = 38000,
            leaveBalanceCasual = 9,
            leaveBalanceSick = 8,
            leaveBalanceEarned = 10,
            active = true,
            demoData = true
        )
    )

    /**
     * Generates Firestore-ready demo staff records with salted PBKDF2 password hashes.
     * MUST be invoked on a background dispatcher (Dispatchers.Default), never on the Main thread.
     */
    fun seedStaff(): List<StaffRecord> {
        return defaultPublicFaculty().map { member ->
            val cred = AccessControl.hashStaffPassword(AccessControl.DEMO_STAFF_DEFAULT_PASSWORD)
            member.copy(passwordHash = cred.hashHex, passwordSalt = cred.saltHex)
        }
    }

    /**
     * Generates 40 realistic students across Classes 6 to 12.
     * Includes parent Rajesh Verma (9876543210) linked to TWO children:
     * - Aarav Verma (Class 10-A, Class Captain)
     * - Ananya Verma (Class 8-B)
     */
    fun seedStudents(): List<StudentRecord> {
        val raw = listOf(
            // Class 6 (6 students)
            Triple("Vihaan Gupta", "Class 6", "A") to Pair("Suresh Gupta", "9800100001"),
            Triple("Diya Yadav", "Class 6", "A") to Pair("Ramesh Yadav", "9800100002"),
            Triple("Kabir Khan", "Class 6", "A") to Pair("Salim Khan", "9800100003"),
            Triple("Saanvi Patel", "Class 6", "A") to Pair("Dinesh Patel", "9800100004"),
            Triple("Arjun Maurya", "Class 6", "B") to Pair("Prakash Maurya", "9800100005"),
            Triple("Myra Joshi", "Class 6", "B") to Pair("Alok Joshi", "9800100006"),
            // Class 7 (6 students)
            Triple("Reyansh Pandey", "Class 7", "A") to Pair("Manoj Pandey", "9800100007"),
            Triple("Aadhya Singh", "Class 7", "A") to Pair("Vikram Singh", "9800100008"),
            Triple("Zoya Ansari", "Class 7", "A") to Pair("Tariq Ansari", "9800100009"),
            Triple("Vivaan Mishra", "Class 7", "A") to Pair("Harish Mishra", "9800100010"),
            Triple("Pari Srivastava", "Class 7", "B") to Pair("Nitin Srivastava", "9800100011"),
            Triple("Devansh Shukla", "Class 7", "B") to Pair("Ashok Shukla", "9800100012"),
            // Class 8 (6 students — includes Ananya Verma linked to 9876543210)
            Triple("Ananya Verma", "Class 8", "B") to Pair("Rajesh Verma", "9876543210"),
            Triple("Ishaan Chauhan", "Class 8", "A") to Pair("Sanjay Chauhan", "9800100014"),
            Triple("Kavya Dubey", "Class 8", "A") to Pair("Rakesh Dubey", "9800100015"),
            Triple("Shaurya Tiwari", "Class 8", "A") to Pair("Vinod Tiwari", "9800100016"),
            Triple("Fatima Sheikh", "Class 8", "B") to Pair("Farhan Sheikh", "9800100017"),
            Triple("Aditya Pal", "Class 8", "B") to Pair("Brijesh Pal", "9800100018"),
            // Class 9 (6 students)
            Triple("Riya Chaturvedi", "Class 9", "A") to Pair("Deepak Chaturvedi", "9800100019"),
            Triple("Pranav Saxena", "Class 9", "A") to Pair("Ajay Saxena", "9800100020"),
            Triple("Nisha Kushwaha", "Class 9", "A") to Pair("Ramprasad Kushwaha", "9800100021"),
            Triple("Ayaan Qureshi", "Class 9", "A") to Pair("Nadeem Qureshi", "9800100022"),
            Triple("Tanvi Agarwal", "Class 9", "B") to Pair("Pankaj Agarwal", "9800100023"),
            Triple("Harshvardhan Rai", "Class 9", "B") to Pair("Sunil Rai", "9800100024"),
            // Class 10 (6 students — includes Aarav Verma linked to 9876543210)
            Triple("Aarav Verma", "Class 10", "A") to Pair("Rajesh Verma", "9876543210"),
            Triple("Sneha Dwivedi", "Class 10", "A") to Pair("Umesh Dwivedi", "9800100026"),
            Triple("Rohan Deshmukh", "Class 10", "A") to Pair("Pradeep Deshmukh", "9800100027"),
            Triple("Sana Mirza", "Class 10", "A") to Pair("Asif Mirza", "9800100028"),
            Triple("Utkarsh Jaiswal", "Class 10", "B") to Pair("Mahesh Jaiswal", "9800100029"),
            Triple("Pooja Bind", "Class 10", "B") to Pair("Kamlesh Bind", "9800100030"),
            // Class 11 (5 students)
            Triple("Siddharth Raj", "Class 11", "A") to Pair("Rajeev Kumar", "9800100031"),
            Triple("Nandini Awasthi", "Class 11", "A") to Pair("Satyendra Awasthi", "9800100032"),
            Triple("Mohd. Kaif", "Class 11", "A") to Pair("Iqbal Ahmad", "9800100033"),
            Triple("Shreya Nigam", "Class 11", "A") to Pair("Gaurav Nigam", "9800100034"),
            Triple("Abhishek Vishwakarma", "Class 11", "B") to Pair("Ramlal Vishwakarma", "9800100035"),
            // Class 12 (5 students)
            Triple("Priya Tiwari", "Class 12", "A") to Pair("Santosh Tiwari", "9800100036"),
            Triple("Karan Malhotra", "Class 12", "A") to Pair("Vivek Malhotra", "9800100037"),
            Triple("Aisha Siddiqui", "Class 12", "A") to Pair("Rashid Siddiqui", "9800100038"),
            Triple("Yashwant Singh", "Class 12", "A") to Pair("Dharmendra Singh", "9800100039"),
            Triple("Mansi Kesharwani", "Class 12", "B") to Pair("Anil Kesharwani", "9800100040")
        )

        val captainsByClass = setOf(
            "Vihaan Gupta", "Aadhya Singh", "Kavya Dubey",
            "Riya Chaturvedi", "Aarav Verma", "Siddharth Raj", "Priya Tiwari"
        )
        val routes = listOf(
            "Route 1 - Station Road", "Route 2 - Civil Lines", "Route 3 - Ashok Nagar",
            "Route 4 - Subhash Chowk", "Self / Walking"
        )
        val rollCounters = mutableMapOf<String, Int>()
        return raw.mapIndexed { idx, (studentInfo, parentInfo) ->
            val (name, cls, sec) = studentInfo
            val roll = (rollCounters[cls] ?: 0) + 1
            rollCounters[cls] = roll
            val id = "stu_${(idx + 1).toString().padStart(2, '0')}"
            StudentRecord(
                id = id,
                admissionNo = "SIC-2026-${(101 + idx)}",
                name = name,
                className = cls,
                section = sec,
                rollNumber = roll,
                parentName = parentInfo.first,
                parentMobile = parentInfo.second,
                address = "${12 + idx} Shastri Nagar, Sector ${(idx % 5) + 1}",
                photoUri = "",
                feeConcession = if (idx % 6 == 0) 500 else if (idx % 9 == 0) 300 else 0,
                status = "ACTIVE",
                classCaptain = name in captainsByClass,
                academicSession = "2026-27",
                transportRoute = routes[idx % routes.size],
                demoData = true
            )
        }
    }

    /**
     * Generates 3 months of attendance (Sep, Oct, Nov 2026) for key demo days & full November calendar
     * for Aarav Verma, Ananya Verma, and representative class records across all 40 students.
     */
    fun seedAttendance(students: List<StudentRecord>): List<AttendanceRecord> {
        val list = mutableListOf<AttendanceRecord>()
        val months = listOf(
            Triple("2026-09", listOf(1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 14, 15, 16, 17, 18), setOf(6, 13, 20, 27)),
            Triple("2026-10", listOf(1, 3, 5, 6, 7, 8, 9, 12, 13, 14, 15, 16, 19, 20, 21), setOf(4, 11, 18, 25)),
            Triple("2026-11", listOf(2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 16, 17, 18, 19, 20, 21, 23, 24, 25, 26, 27, 28), setOf(1, 8, 15, 22, 29))
        )
        val holidaysByMonth = mapOf(
            "2026-09" to setOf(5),
            "2026-10" to setOf(2, 20),
            "2026-11" to setOf(14, 24)
        )

        // Detailed 3-month attendance for the linked multi-child family + Class 10 & Class 8 rosters,
        // plus recent-day attendance across all 40 students so dashboard KPIs are accurate & fast.
        students.forEachIndexed { sIdx, student ->
            val isDetailed = student.parentMobile == "9876543210" || student.className == "Class 10"
            months.forEach { (monthKey, workDays, sundays) ->
                val holidays = holidaysByMonth[monthKey].orEmpty()
                val daysToSeed = if (isDetailed) workDays else listOf(workDays.last(), workDays[workDays.size - 2])
                daysToSeed.forEach { day ->
                    val dateStr = "$monthKey-${day.toString().padStart(2, '0')}"
                    val status = when {
                        day in holidays -> "HOLIDAY"
                        day in sundays -> "SUNDAY"
                        (sIdx + day) % 11 == 0 -> "ABSENT"
                        else -> "PRESENT"
                    }
                    list += AttendanceRecord(
                        id = "${dateStr}_${student.id}",
                        studentId = student.id,
                        studentName = student.name,
                        className = student.className,
                        section = student.section,
                        dateStr = dateStr,
                        monthKey = monthKey,
                        status = status,
                        markedBy = "Rakesh Mishra",
                        demoData = true
                    )
                }
                if (isDetailed) {
                    sundays.filter { it <= 28 }.forEach { sun ->
                        val dateStr = "$monthKey-${sun.toString().padStart(2, '0')}"
                        list += AttendanceRecord(
                            id = "${dateStr}_${student.id}",
                            studentId = student.id,
                            studentName = student.name,
                            className = student.className,
                            section = student.section,
                            dateStr = dateStr,
                            monthKey = monthKey,
                            status = "SUNDAY",
                            markedBy = "System",
                            demoData = true
                        )
                    }
                }
            }
        }
        return list
    }

    /**
     * Generates 3 months of fee records (2026-09, 2026-10, 2026-11) for all 40 students.
     */
    fun seedFeeRecords(
        students: List<StudentRecord>,
        structures: List<FeeStructure>
    ): List<FeeRecord> {
        val feeByClass = structures.associateBy { it.className }
        val months = listOf("2026-09", "2026-10", "2026-11")
        val records = mutableListOf<FeeRecord>()
        var receiptCounter = 1001

        students.forEachIndexed { idx, s ->
            val monthlyTotal = feeByClass[s.className]?.monthlyTotal ?: 2500
            months.forEachIndexed { mIdx, monthKey ->
                val net = (monthlyTotal - s.feeConcession).coerceAtLeast(0)
                val paid = when {
                    mIdx == 0 -> net // Sep mostly paid
                    mIdx == 1 && idx % 5 == 0 -> net / 2 // Oct some partial
                    mIdx == 1 -> net
                    // Nov mix of Paid, Partial, Due
                    idx % 4 == 0 -> 0
                    idx % 3 == 0 -> net / 2
                    else -> net
                }
                val calc = SchoolCalculators.calculateFee(monthlyTotal, s.feeConcession, paid)
                val mode = when {
                    calc.paidAmount == 0 -> "NONE"
                    idx % 3 == 0 -> "UPI"
                    idx % 3 == 1 -> "ONLINE"
                    else -> "CASH"
                }
                val receipt = if (calc.paidAmount > 0) "SIC-RCP-${receiptCounter++}" else ""
                val payDate = if (calc.paidAmount > 0) "$monthKey-${(10 + (idx % 12)).toString().padStart(2, '0')}" else ""
                records += FeeRecord(
                    id = "fee_${monthKey}_${s.id}",
                    studentId = s.id,
                    studentName = s.name,
                    className = s.className,
                    parentMobile = s.parentMobile,
                    monthKey = monthKey,
                    totalFee = monthlyTotal,
                    concession = s.feeConcession,
                    paidAmount = calc.paidAmount,
                    remainingDue = calc.remainingDue,
                    status = calc.status,
                    paymentMode = mode,
                    paymentDate = payDate,
                    receiptNumber = receipt,
                    slipUri = "",
                    razorpayRef = if (mode == "ONLINE") "pay_test_${receiptCounter}" else "",
                    demoData = true
                )
            }
        }
        return records
    }

    /**
     * Generates 2 exams ("Unit Test 1" and "Half-Yearly 2026") with marks, grades, and class ranks.
     */
    fun seedExamResults(students: List<StudentRecord>): List<ExamResult> {
        val exams = listOf("Unit Test 1", "Half-Yearly 2026")
        val allResults = mutableListOf<ExamResult>()
        exams.forEachIndexed { eIdx, examName ->
            val byClass = students.groupBy { it.className }
            byClass.forEach { (cls, roster) ->
                val rawClassResults = roster.mapIndexed { idx, s ->
                    val base = 68 + ((idx * 7 + eIdx * 5 + cls.hashCode().and(15)) % 28)
                    val math = (base + 3).coerceIn(45, 99)
                    val sci = (base + 1).coerceIn(42, 98)
                    val eng = (base - 1).coerceIn(48, 97)
                    val hin = (base + 2).coerceIn(50, 96)
                    val soc = (base - 2).coerceIn(46, 95)
                    val calc = SchoolCalculators.calculateExamPerformance(math, sci, eng, hin, soc)
                    ExamResult(
                        id = "res_${eIdx + 1}_${s.id}",
                        studentId = s.id,
                        studentName = s.name,
                        className = s.className,
                        section = s.section,
                        examName = examName,
                        math = math,
                        science = sci,
                        english = eng,
                        hindi = hin,
                        social = soc,
                        totalMarks = calc.totalMarks,
                        maxMarks = calc.maxMarks,
                        percentage = calc.percentage,
                        grade = calc.grade,
                        rank = 1,
                        published = true,
                        demoData = true
                    )
                }
                allResults += SchoolCalculators.assignClassRanks(rawClassResults)
            }
        }
        return allResults
    }

    fun seedHomework(): List<HomeworkItem> = listOf(
        HomeworkItem(
            id = "hw_01",
            className = "Class 10",
            subject = "Mathematics",
            title = "Quadratic Equations Exercise 4.3",
            description = "Solve Questions 1 to 10 in fair notebook and verify roots using the discriminant formula.",
            materialType = "HOMEWORK",
            dueDate = "2026-12-02",
            attachmentLabel = "Class10_Math_Ex4_3.pdf",
            teacherName = "Rakesh Mishra",
            demoData = true
        ),
        HomeworkItem(
            id = "hw_02",
            className = "Class 10",
            subject = "Science",
            title = "Board Revision Notes: Electricity & Magnetism",
            description = "Formula sheet, circuit diagrams, and 20 previous-year board numericals.",
            materialType = "STUDY_MATERIAL",
            dueDate = "2026-12-05",
            attachmentLabel = "Physics_Ch12_Notes.pdf",
            teacherName = "Meenakshi Verma",
            demoData = true
        ),
        HomeworkItem(
            id = "hw_03",
            className = "Class 8",
            subject = "English",
            title = "Essay Writing & Active-Passive Practice",
            description = "Write a 250-word essay on Digital India in Schools and complete worksheet B.",
            materialType = "ASSIGNMENT",
            dueDate = "2026-12-03",
            attachmentLabel = "Class8_English_WorksheetB.pdf",
            teacherName = "Sandeep Tripathi",
            demoData = true
        ),
        HomeworkItem(
            id = "hw_04",
            className = "Class 12",
            subject = "Mathematics",
            title = "Definite Integrals Board Question Bank",
            description = "Practice set of 30 high-weightage problems for Pre-Board Examination.",
            materialType = "STUDY_MATERIAL",
            dueDate = "2026-12-06",
            attachmentLabel = "Class12_Calculus_Bank.pdf",
            teacherName = "Rakesh Mishra",
            demoData = true
        )
    )

    fun seedTimetable(): List<TimetableSlot> {
        val slots = mutableListOf<TimetableSlot>()
        val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val periods = listOf(
            Triple(1, "08:30 - 09:15", "Mathematics" to "Rakesh Mishra"),
            Triple(2, "09:15 - 10:00", "Science" to "Meenakshi Verma"),
            Triple(3, "10:00 - 10:45", "English" to "Sandeep Tripathi"),
            Triple(4, "11:05 - 11:50", "Hindi" to "Kavita Tiwari"),
            Triple(5, "11:50 - 12:35", "Social Science" to "Imran Siddiqui")
        )
        listOf("Class 8", "Class 10", "Class 12").forEach { cls ->
            days.take(3).forEachIndexed { dIdx, day ->
                periods.forEachIndexed { pIdx, (num, range, pair) ->
                    val shifted = periods[(pIdx + dIdx) % periods.size].third
                    slots += TimetableSlot(
                        id = "tt_${cls.replace(" ", "")}_${day.take(3)}_$num",
                        className = cls,
                        dayOfWeek = day,
                        periodNumber = num,
                        timeRange = range,
                        subject = shifted.first,
                        teacherName = shifted.second,
                        demoData = true
                    )
                }
            }
        }
        return slots
    }

    fun seedSalarySlips(staff: List<StaffRecord>): List<SalarySlip> {
        val months = listOf(
            "2026-09" to "2026-09-30",
            "2026-10" to "2026-10-31",
            "2026-11" to "2026-11-28"
        )
        return staff.flatMapIndexed { idx, stf ->
            months.mapIndexed { mIdx, (monthKey, paidDate) ->
                val allowance = 3500
                val deduction = 1200
                val isPaid = mIdx < 2 || idx < 4
                SalarySlip(
                    id = "sal_${monthKey}_${stf.id}",
                    staffId = stf.id,
                    staffName = stf.name,
                    monthKey = monthKey,
                    basicPay = stf.monthlySalary,
                    allowance = allowance,
                    deduction = deduction,
                    netPay = stf.monthlySalary + allowance - deduction,
                    paidDate = if (isPaid) paidDate else "",
                    status = if (isPaid) "PAID" else "PENDING",
                    demoData = true
                )
            }
        }
    }

    fun seedStaffAttendance(staff: List<StaffRecord>): List<StaffAttendanceRecord> {
        val list = mutableListOf<StaffAttendanceRecord>()
        val novWorkDays = listOf(2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 16, 17, 18, 19, 20, 21, 23, 24, 25, 26, 27, 28)
        val novSundays = setOf(1, 8, 15, 22)
        val novHolidays = setOf(14, 24)
        staff.forEachIndexed { idx, stf ->
            novWorkDays.forEach { day ->
                val dateStr = "2026-11-${day.toString().padStart(2, '0')}"
                val status = when {
                    day in novHolidays -> "HOLIDAY"
                    (day + idx) == 19 -> "LEAVE"
                    (day + idx) % 17 == 0 -> "ABSENT"
                    else -> "PRESENT"
                }
                list += StaffAttendanceRecord(
                    id = "satt_${dateStr}_${stf.id}",
                    staffId = stf.id,
                    staffName = stf.name,
                    dateStr = dateStr,
                    monthKey = "2026-11",
                    status = status,
                    markedBy = SchoolConfig.PRINCIPAL_NAME,
                    demoData = true
                )
            }
            novSundays.forEach { sun ->
                val dateStr = "2026-11-${sun.toString().padStart(2, '0')}"
                list += StaffAttendanceRecord(
                    id = "satt_${dateStr}_${stf.id}",
                    staffId = stf.id,
                    staffName = stf.name,
                    dateStr = dateStr,
                    monthKey = "2026-11",
                    status = "SUNDAY",
                    markedBy = "System",
                    demoData = true
                )
            }
        }
        return list
    }

    fun seedStaffDocuments(staff: List<StaffRecord>): List<StaffDocumentRecord> {
        val docs = mutableListOf<StaffDocumentRecord>()
        staff.forEach { stf ->
            docs += StaffDocumentRecord(
                id = "sdoc_appt_${stf.id}",
                staffId = stf.id,
                staffName = stf.name,
                docType = "APPOINTMENT_LETTER",
                title = "Appointment Letter — ${stf.designation}",
                fileUri = "",
                issuedDate = stf.joiningDate.ifBlank { "2022-07-01" },
                uploadedBy = SchoolConfig.PRINCIPAL_NAME,
                demoData = true
            )
            docs += StaffDocumentRecord(
                id = "sdoc_id_${stf.id}",
                staffId = stf.id,
                staffName = stf.name,
                docType = "ID_CARD",
                title = "Official Staff ID Card (${stf.staffCode})",
                fileUri = "",
                issuedDate = "2026-04-01",
                uploadedBy = SchoolConfig.PRINCIPAL_NAME,
                demoData = true
            )
        }
        return docs
    }

    fun seedStaffNotifications(staff: List<StaffRecord>): List<StaffNotificationRecord> {
        val list = mutableListOf<StaffNotificationRecord>()
        staff.forEach { stf ->
            list += StaffNotificationRecord(
                id = "snot_sal_${stf.id}",
                staffId = stf.id,
                category = "SALARY",
                title = "November 2026 Salary Slip Available",
                message = "Your salary slip for 2026-11 has been generated. Download PDF from My Profile.",
                read = false,
                demoData = true
            )
            list += StaffNotificationRecord(
                id = "snot_not_${stf.id}",
                staffId = stf.id,
                category = "NOTICE",
                title = "Winter Uniform & Timing Circular",
                message = "School timings from 1 Dec 2026: 08:30 AM to 02:15 PM.",
                read = false,
                demoData = true
            )
        }
        return list
    }

    fun seedAdmissions(): List<AdmissionApplication> = listOf(
        AdmissionApplication(
            id = "adm_01",
            applicantName = "Shubham Patel",
            applyingClass = "Class 9",
            parentName = "Mahesh Patel",
            parentMobile = "9899112233",
            previousSchool = "St. Xavier Junior High School",
            documentLabel = "BirthCert_TransferCert.pdf",
            status = "PENDING",
            demoData = true
        ),
        AdmissionApplication(
            id = "adm_02",
            applicantName = "Zara Fatima",
            applyingClass = "Class 11",
            parentName = "Naved Ahmad",
            parentMobile = "9899112244",
            previousSchool = "City Convent School",
            documentLabel = "Class10_Marksheet.jpg",
            status = "APPROVED",
            demoData = true
        )
    )

    fun seedLeaveRequests(): List<LeaveRequest> = listOf(
        LeaveRequest(
            id = "lv_01",
            requesterId = "stf_03",
            requesterName = "Sandeep Tripathi",
            requesterRole = "STAFF",
            leaveType = "CASUAL",
            daysCount = 2,
            fromDate = "2026-12-04",
            toDate = "2026-12-05",
            reason = "Attending family wedding in Varanasi",
            status = "PENDING",
            demoData = true
        ),
        LeaveRequest(
            id = "lv_02",
            requesterId = "stu_25",
            requesterName = "Aarav Verma",
            requesterRole = "STUDENT",
            leaveType = "SICK",
            daysCount = 1,
            fromDate = "2026-11-18",
            toDate = "2026-11-18",
            reason = "Mild fever & doctor consultation",
            status = "APPROVED",
            demoData = true
        )
    )
}
