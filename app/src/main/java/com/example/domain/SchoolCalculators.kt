package com.example.domain

import com.example.config.SchoolConfig
import com.example.data.AttendanceRecord
import com.example.data.ExamResult
import com.example.data.StaffAttendanceRecord
import com.example.data.StaffModule
import com.example.data.StaffRecord
import com.example.data.StudentRecord
import kotlin.math.max
import kotlin.math.roundToInt

data class FeeCalculationResult(
    val netPayable: Int,
    val paidAmount: Int,
    val remainingDue: Int,
    val status: String
)

data class ExamCalculationResult(
    val totalMarks: Int,
    val maxMarks: Int,
    val percentage: Double,
    val grade: String
)

object SchoolCalculators {

    val allClasses: List<String> get() = SchoolConfig.classes

    /**
     * Computes net fee after concession, remaining due, and status (PAID / PARTIAL / DUE).
     */
    fun calculateFee(totalFee: Int, concession: Int, paidAmount: Int): FeeCalculationResult {
        val safeTotal = max(0, totalFee)
        val safeConcession = concession.coerceIn(0, safeTotal)
        val netPayable = safeTotal - safeConcession
        val safePaid = paidAmount.coerceIn(0, netPayable)
        val remaining = max(0, netPayable - safePaid)
        val status = when {
            remaining == 0 -> "PAID"
            safePaid > 0 -> "PARTIAL"
            else -> "DUE"
        }
        return FeeCalculationResult(
            netPayable = netPayable,
            paidAmount = safePaid,
            remainingDue = remaining,
            status = status
        )
    }

    /**
     * Calculates attendance percentage strictly over working days (PRESENT + ABSENT).
     * HOLIDAY and SUNDAY records are excluded from the denominator.
     */
    fun calculateAttendancePercentage(records: List<AttendanceRecord>): Double {
        val workingDays = records.count { it.status == "PRESENT" || it.status == "ABSENT" }
        if (workingDays == 0) return 0.0
        val presentDays = records.count { it.status == "PRESENT" }
        return ((presentDays.toDouble() / workingDays.toDouble()) * 1000.0).roundToInt() / 10.0
    }

    /**
     * Calculates staff attendance percentage over working days (PRESENT + ABSENT + LEAVE).
     * HOLIDAY and SUNDAY records are excluded from the denominator.
     */
    fun calculateStaffAttendancePercentage(records: List<StaffAttendanceRecord>): Double {
        val workingDays = records.count {
            it.status == "PRESENT" || it.status == "ABSENT" || it.status == "LEAVE"
        }
        if (workingDays == 0) return 0.0
        val presentDays = records.count { it.status == "PRESENT" }
        return ((presentDays.toDouble() / workingDays.toDouble()) * 1000.0).roundToInt() / 10.0
    }

    /**
     * Calculates exam total, percentage (rounded to 1 decimal), and letter grade.
     */
    fun calculateExamPerformance(
        math: Int,
        science: Int,
        english: Int,
        hindi: Int,
        social: Int,
        maxPerSubject: Int = 100
    ): ExamCalculationResult {
        val safeMath = math.coerceIn(0, maxPerSubject)
        val safeSci = science.coerceIn(0, maxPerSubject)
        val safeEng = english.coerceIn(0, maxPerSubject)
        val safeHin = hindi.coerceIn(0, maxPerSubject)
        val safeSoc = social.coerceIn(0, maxPerSubject)
        val total = safeMath + safeSci + safeEng + safeHin + safeSoc
        val maxMarks = maxPerSubject * 5
        val pct = ((total.toDouble() / maxMarks.toDouble()) * 1000.0).roundToInt() / 10.0
        val grade = when {
            pct >= 90.0 -> "A+"
            pct >= 80.0 -> "A"
            pct >= 70.0 -> "B+"
            pct >= 60.0 -> "B"
            pct >= 50.0 -> "C"
            pct >= 33.0 -> "D"
            else -> "F"
        }
        return ExamCalculationResult(total, maxMarks, pct, grade)
    }

    /**
     * Computes dense/competition ranks within a class & exam sorted by totalMarks descending.
     */
    fun assignClassRanks(results: List<ExamResult>): List<ExamResult> {
        val sorted = results.sortedByDescending { it.totalMarks }
        var currentRank = 0
        var lastScore = -1
        return sorted.mapIndexed { index, res ->
            if (res.totalMarks != lastScore) {
                currentRank = index + 1
                lastScore = res.totalMarks
            }
            res.copy(rank = currentRank)
        }
    }

    /**
     * Promotes a class to the next session grade (Class 6 -> Class 7 ... Class 12 -> Alumni/Promoted).
     */
    fun nextClassName(currentClass: String): String {
        val idx = allClasses.indexOf(currentClass)
        return if (idx in 0 until allClasses.lastIndex) allClasses[idx + 1] else currentClass
    }

    /**
     * Staff permission & assigned-class authorization guard.
     */
    fun canStaffAccessClass(staff: StaffRecord, className: String): Boolean {
        return staff.active && staff.assignedClasses.contains(className)
    }

    fun canStaffAccessModule(staff: StaffRecord, module: StaffModule): Boolean {
        if (!staff.active) return false
        return when (module) {
            StaffModule.ATTENDANCE -> staff.permAttendance
            StaffModule.NOTICES -> staff.permNotices
            StaffModule.STUDENTS -> staff.permStudents
            StaffModule.RESULTS -> staff.permResults
            StaffModule.FEES -> staff.permFees
            StaffModule.COMPLETE_CLASS_DATA -> staff.permCompleteClassData
        }
    }

    fun canStaffPerformAction(staff: StaffRecord, className: String, module: StaffModule): Boolean {
        return canStaffAccessClass(staff, className) && canStaffAccessModule(staff, module)
    }

    /**
     * Exports students to RFC-4180 CSV text.
     */
    fun exportStudentsToCsv(students: List<StudentRecord>): String {
        val header = "AdmissionNo,Name,Class,Section,RollNo,ParentName,ParentMobile,Concession,Status,ClassCaptain"
        val rows = students.map { s ->
            listOf(
                s.admissionNo, s.name, s.className, s.section, s.rollNumber.toString(),
                s.parentName, s.parentMobile, s.feeConcession.toString(), s.status, s.classCaptain.toString()
            ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    /**
     * Parses CSV rows into StudentRecord objects for Admin bulk import.
     */
    fun parseStudentsFromCsv(csv: String, session: String = "2026-27"): List<StudentRecord> {
        val lines = csv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) return emptyList()
        return lines.drop(1).mapIndexedNotNull { idx, line ->
            val cols = line.split(",").map { it.trim().trim('"') }
            if (cols.size < 7) return@mapIndexedNotNull null
            val admNo = cols[0].ifBlank { "${SchoolConfig.SCHOOL_SHORT_CODE}-IMP-${idx + 1}" }
            val name = cols[1]
            val cls = cols[2].ifBlank { "Class 6" }
            val sec = cols[3].ifBlank { "A" }
            val roll = cols[4].toIntOrNull()?.coerceIn(1, 500) ?: (idx + 1)
            val parent = cols[5].ifBlank { "Guardian" }
            val mobile = cols[6].filter { it.isDigit() }.take(15).padEnd(10, '0')
            val concession = cols.getOrNull(7)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            if (name.isBlank()) return@mapIndexedNotNull null
            StudentRecord(
                admissionNo = admNo,
                name = name,
                className = cls,
                section = sec,
                rollNumber = roll,
                parentName = parent,
                parentMobile = mobile,
                feeConcession = concession,
                status = "ACTIVE",
                academicSession = session,
                demoData = false
            )
        }
    }
}
