package com.example

import com.example.auth.AccessControl
import com.example.auth.PhoneAuthHelper
import com.example.config.SchoolConfig
import com.example.data.AttendanceRecord
import com.example.data.ExamResult
import com.example.data.StaffAttendanceRecord
import com.example.data.StaffModule
import com.example.data.StaffRecord
import com.example.data.StudentRecord
import com.example.domain.SchoolCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolBusinessLogicTest {

    @Test
    fun feeCalculation_handlesConcessionPartialAndFullPayment() {
        val partial = SchoolCalculators.calculateFee(totalFee = 3500, concession = 500, paidAmount = 2000)
        assertEquals(3000, partial.netPayable)
        assertEquals(1000, partial.remainingDue)
        assertEquals("PARTIAL", partial.status)

        val paid = SchoolCalculators.calculateFee(totalFee = 3500, concession = 500, paidAmount = 3000)
        assertEquals(0, paid.remainingDue)
        assertEquals("PAID", paid.status)

        val due = SchoolCalculators.calculateFee(totalFee = 2500, concession = 0, paidAmount = 0)
        assertEquals(2500, due.remainingDue)
        assertEquals("DUE", due.status)

        // Concession cannot exceed total fee
        val clamped = SchoolCalculators.calculateFee(totalFee = 2000, concession = 5000, paidAmount = 0)
        assertEquals(0, clamped.netPayable)
        assertEquals("PAID", clamped.status)
    }

    @Test
    fun attendancePercentage_excludesHolidaysAndSundays() {
        val records = listOf(
            AttendanceRecord(status = "PRESENT"),
            AttendanceRecord(status = "PRESENT"),
            AttendanceRecord(status = "PRESENT"),
            AttendanceRecord(status = "ABSENT"),
            AttendanceRecord(status = "HOLIDAY"),
            AttendanceRecord(status = "SUNDAY")
        )
        // 3 present out of 4 working days = 75.0%
        assertEquals(75.0, SchoolCalculators.calculateAttendancePercentage(records), 0.01)
        assertEquals(0.0, SchoolCalculators.calculateAttendancePercentage(emptyList()), 0.01)
    }

    @Test
    fun staffPermissionChecks_enforceAssignedClassesAndModuleFlags() {
        val restrictedTeacher = StaffRecord(
            name = "Sandeep Tripathi",
            assignedClasses = listOf("Class 7", "Class 8"),
            permAttendance = true,
            permNotices = true,
            permStudents = true,
            permResults = false,
            permFees = false,
            permCompleteClassData = false,
            active = true
        )

        assertTrue(SchoolCalculators.canStaffPerformAction(restrictedTeacher, "Class 8", StaffModule.ATTENDANCE))
        assertFalse(SchoolCalculators.canStaffPerformAction(restrictedTeacher, "Class 10", StaffModule.ATTENDANCE))
        assertFalse(SchoolCalculators.canStaffPerformAction(restrictedTeacher, "Class 8", StaffModule.FEES))
        assertFalse(SchoolCalculators.canStaffPerformAction(restrictedTeacher, "Class 8", StaffModule.RESULTS))
        assertFalse(SchoolCalculators.canStaffPerformAction(restrictedTeacher, "Class 8", StaffModule.COMPLETE_CLASS_DATA))

        val inactiveTeacher = restrictedTeacher.copy(active = false)
        assertFalse(SchoolCalculators.canStaffPerformAction(inactiveTeacher, "Class 8", StaffModule.ATTENDANCE))
    }

    @Test
    fun examPerformanceAndClassRanking_computesGradesAndTiesAccurately() {
        val calc = SchoolCalculators.calculateExamPerformance(95, 92, 90, 88, 90)
        assertEquals(455, calc.totalMarks)
        assertEquals(91.0, calc.percentage, 0.01)
        assertEquals("A+", calc.grade)

        val ranked = SchoolCalculators.assignClassRanks(
            listOf(
                ExamResult(studentId = "s1", totalMarks = 420),
                ExamResult(studentId = "s2", totalMarks = 460),
                ExamResult(studentId = "s3", totalMarks = 460),
                ExamResult(studentId = "s4", totalMarks = 390)
            )
        )
        assertEquals(1, ranked.first { it.studentId == "s2" }.rank)
        assertEquals(1, ranked.first { it.studentId == "s3" }.rank)
        assertEquals(3, ranked.first { it.studentId == "s1" }.rank)
        assertEquals(4, ranked.first { it.studentId == "s4" }.rank)
    }

    @Test
    fun csvExportAndImport_roundTripsStudents() {
        val original = listOf(
            StudentRecord(
                admissionNo = "SIC-2026-101",
                name = "Aarav Verma",
                className = "Class 10",
                section = "A",
                rollNumber = 1,
                parentName = "Rajesh Verma",
                parentMobile = "9876543210",
                feeConcession = 500
            )
        )
        val csv = SchoolCalculators.exportStudentsToCsv(original)
        val imported = SchoolCalculators.parseStudentsFromCsv(csv)
        assertEquals(1, imported.size)
        assertEquals("Aarav Verma", imported.first().name)
        assertEquals("Class 10", imported.first().className)
        assertEquals(500, imported.first().feeConcession)
    }

    @Test
    fun accessControl_adminEmailStrictlyLockedToAuthorizedPrincipal() {
        assertTrue(AccessControl.isAuthorizedAdminEmail("vikasmauraji15@gmail.com"))
        assertTrue(AccessControl.isAuthorizedAdminEmail("  VikasMauraji15@GMAIL.com "))
        assertFalse(AccessControl.isAuthorizedAdminEmail("other.teacher@gmail.com"))
        assertFalse(AccessControl.isAuthorizedAdminEmail("vikasmauraji15@gmail.com@gmail.com"))
        assertFalse(AccessControl.isAuthorizedAdminEmail(null))
        assertFalse(AccessControl.isAuthorizedAdminEmail(""))
    }

    @Test
    fun accessControl_staffPasswordHashing_usesUniqueSaltAndVerifiesCorrectly() {
        val h1 = AccessControl.hashStaffPassword(SchoolConfig.DEMO_STAFF_DEFAULT_PASSWORD)
        val h2 = AccessControl.hashStaffPassword(SchoolConfig.DEMO_STAFF_DEFAULT_PASSWORD)

        assertNotEquals(h1.saltHex, h2.saltHex)
        assertNotEquals(h1.hashHex, h2.hashHex)
        assertTrue(AccessControl.verifyStaffPassword(SchoolConfig.DEMO_STAFF_DEFAULT_PASSWORD, h1.saltHex, h1.hashHex))
        assertFalse(AccessControl.verifyStaffPassword("WrongPass!", h1.saltHex, h1.hashHex))
        assertFalse(AccessControl.verifyStaffPassword("", h1.saltHex, h1.hashHex))
    }

    @Test
    fun accessControl_mobileNormalization_stripsFormattingAndCountryCode() {
        assertEquals("9876543210", AccessControl.normalizeMobile("+91 98765-43210"))
        assertEquals("9876543210", AccessControl.normalizeMobile("09876543210"))
        assertEquals("9876543210", AccessControl.normalizeMobile("9876543210"))
    }

    @Test
    fun accessControl_parentOtp_verifiesExpiresAndLocksAfterFiveFailures() {
        val now = 1_700_000_000_000L
        val challenge = AccessControl.generateOtpChallenge("9876543210", nowMs = now)
        assertEquals(6, challenge.otpCode.length)

        // Valid OTP succeeds
        val (ok, _) = AccessControl.verifyOtp(challenge, challenge.otpCode, nowMs = now + 10_000L)
        assertTrue(ok is AccessControl.OtpVerificationResult.Verified)

        // Expired OTP fails
        val (expired, _) = AccessControl.verifyOtp(challenge, challenge.otpCode, nowMs = now + 400_000L)
        assertTrue(expired is AccessControl.OtpVerificationResult.Expired)

        // 5 wrong attempts lock the challenge
        var current = challenge
        val wrongOtp = if (challenge.otpCode == "000000") "111111" else "000000"
        repeat(4) { attempt ->
            val (res, next) = AccessControl.verifyOtp(current, wrongOtp, nowMs = now + 1000L)
            assertTrue(res is AccessControl.OtpVerificationResult.Invalid)
            assertEquals(4 - attempt, (res as AccessControl.OtpVerificationResult.Invalid).remainingAttempts)
            current = next
        }
        val (locked, _) = AccessControl.verifyOtp(current, wrongOtp, nowMs = now + 1000L)
        assertTrue(locked is AccessControl.OtpVerificationResult.Locked)
    }

    @Test
    fun accessControl_staffLockout_triggersAfterFiveFailures() {
        val now = 1_700_000_000_000L
        var state: AccessControl.StaffLockoutState? = null
        repeat(4) {
            state = AccessControl.recordStaffFailure(state, nowMs = now)
            assertFalse(AccessControl.isStaffLockedOut(state, nowMs = now))
        }
        state = AccessControl.recordStaffFailure(state, nowMs = now)
        assertTrue(AccessControl.isStaffLockedOut(state, nowMs = now + 5_000L))
        assertFalse(AccessControl.isStaffLockedOut(state, nowMs = now + 70_000L))
    }

    @Test
    fun staffAttendancePercentage_handlesPresentAbsentLeaveAndExcludesHolidays() {
        val records = listOf(
            StaffAttendanceRecord(status = "PRESENT"),
            StaffAttendanceRecord(status = "PRESENT"),
            StaffAttendanceRecord(status = "PRESENT"),
            StaffAttendanceRecord(status = "LEAVE"),
            StaffAttendanceRecord(status = "ABSENT"),
            StaffAttendanceRecord(status = "HOLIDAY"),
            StaffAttendanceRecord(status = "SUNDAY")
        )
        // 3 present out of 5 working days (PRESENT + LEAVE + ABSENT) = 60.0%
        assertEquals(60.0, SchoolCalculators.calculateStaffAttendancePercentage(records), 0.01)
        assertEquals(0.0, SchoolCalculators.calculateStaffAttendancePercentage(emptyList()), 0.01)
    }

    @Test
    fun schoolConfig_andDemoOtpHelper_haveExpectedCentralizedDefaults() {
        assertEquals(7, SchoolConfig.classes.size)
        assertEquals(7, SchoolConfig.defaultFeeStructures().size)
        assertEquals(3, SchoolConfig.defaultLeadershipProfiles().size)
        assertEquals(
            "Education is the most powerful weapon which you can use to change the world.",
            SchoolConfig.DEFAULT_QUOTE_EN
        )
        assertTrue(SchoolConfig.DEFAULT_QUOTE_HI.isNotBlank())
        assertEquals("9876543210", SchoolConfig.DEMO_PARENT_MOBILE)
        assertEquals("123456", SchoolConfig.DEMO_PARENT_OTP)
        assertTrue(PhoneAuthHelper.isDemoParentMobile("9876543210"))
        assertTrue(PhoneAuthHelper.isDemoParentMobile("+91 98765-43210"))
        assertFalse(PhoneAuthHelper.isDemoParentMobile("9876543211"))
        assertFalse(PhoneAuthHelper.isDemoParentMobile(""))
    }
}
