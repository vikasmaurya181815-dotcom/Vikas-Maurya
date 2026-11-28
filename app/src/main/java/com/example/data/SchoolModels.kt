package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PortalRole(val code: String) {
    ADMIN("ADMIN"),
    STAFF("STAFF"),
    STUDENT_PARENT("STUDENT_PARENT");

    companion object {
        fun fromCode(raw: String): PortalRole =
            entries.firstOrNull { it.code == raw } ?: ADMIN
    }
}

enum class StaffModule {
    ATTENDANCE,
    RESULTS,
    STUDENTS,
    NOTICES,
    FEES,
    COMPLETE_CLASS_DATA
}

@Keep
@IgnoreExtraProperties
data class UserPortalProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeRole: String = "ADMIN",
    val activeStaffId: String = "",
    val activeParentMobile: String = "",
    val demoSeeded: Boolean = false,
    val academicSession: String = "2026-27",
    val twoFactorEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.ifBlank { "Principal Admin" }.take(120),
        "email" to email.take(160),
        "activeRole" to activeRole,
        "activeStaffId" to activeStaffId.take(80),
        "activeParentMobile" to activeParentMobile.take(20),
        "demoSeeded" to demoSeeded,
        "academicSession" to academicSession.ifBlank { "2026-27" }.take(30),
        "twoFactorEnabled" to twoFactorEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val admissionNo: String = "",
    val name: String = "",
    val className: String = "Class 10",
    val section: String = "A",
    val rollNumber: Int = 1,
    val parentName: String = "",
    val parentMobile: String = "",
    val address: String = "",
    val photoUri: String = "",
    val feeConcession: Int = 0,
    val status: String = "ACTIVE",
    val classCaptain: Boolean = false,
    val academicSession: String = "2026-27",
    val transportRoute: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "admissionNo" to admissionNo.take(40),
        "name" to name.take(100),
        "className" to className.take(20),
        "section" to section.take(10),
        "rollNumber" to rollNumber.coerceIn(1, 500),
        "parentName" to parentName.take(100),
        "parentMobile" to parentMobile.take(15),
        "address" to address.take(240),
        "photoUri" to photoUri.take(500),
        "feeConcession" to feeConcession.coerceIn(0, 100000),
        "status" to status,
        "classCaptain" to classCaptain,
        "academicSession" to academicSession.take(30),
        "transportRoute" to transportRoute.take(120),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StaffRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffCode: String = "",
    val name: String = "",
    val mobile: String = "",
    val email: String = "",
    val address: String = "",
    val photoUri: String = "",
    val joiningDate: String = "",
    val lastLoginAt: String = "",
    val designation: String = "Teacher",
    val subject: String = "",
    val assignedClasses: List<String> = emptyList(),
    val permAttendance: Boolean = true,
    val permNotices: Boolean = true,
    val permStudents: Boolean = true,
    val permResults: Boolean = false,
    val permFees: Boolean = false,
    val permCompleteClassData: Boolean = false,
    val monthlySalary: Int = 32000,
    val leaveBalanceCasual: Int = 12,
    val leaveBalanceSick: Int = 8,
    val leaveBalanceEarned: Int = 10,
    val linkedAuthUid: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val active: Boolean = true,
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "staffCode" to staffCode.take(30),
        "name" to name.take(100),
        "mobile" to mobile.take(15),
        "email" to email.take(160),
        "address" to address.take(240),
        "photoUri" to photoUri.take(500),
        "joiningDate" to joiningDate.take(20),
        "lastLoginAt" to lastLoginAt.take(40),
        "designation" to designation.take(80),
        "subject" to subject.take(60),
        "assignedClasses" to assignedClasses.take(20),
        "permAttendance" to permAttendance,
        "permNotices" to permNotices,
        "permStudents" to permStudents,
        "permResults" to permResults,
        "permFees" to permFees,
        "permCompleteClassData" to permCompleteClassData,
        "monthlySalary" to monthlySalary.coerceIn(0, 500000),
        "leaveBalanceCasual" to leaveBalanceCasual.coerceIn(0, 100),
        "leaveBalanceSick" to leaveBalanceSick.coerceIn(0, 100),
        "leaveBalanceEarned" to leaveBalanceEarned.coerceIn(0, 100),
        "linkedAuthUid" to linkedAuthUid.take(128),
        "passwordHash" to passwordHash.take(160),
        "passwordSalt" to passwordSalt.take(64),
        "active" to active,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val section: String = "A",
    val dateStr: String = "",
    val monthKey: String = "",
    val status: String = "PRESENT",
    val markedBy: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.take(80),
        "studentName" to studentName.take(100),
        "className" to className.take(20),
        "section" to section.take(10),
        "dateStr" to dateStr.take(10),
        "monthKey" to monthKey.take(7),
        "status" to status,
        "markedBy" to markedBy.take(100),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FeeStructure(
    @DocumentId val id: String = "",
    val userId: String = "",
    val className: String = "",
    val tuitionFee: Int = 2000,
    val examFee: Int = 300,
    val labFee: Int = 200,
    val transportFee: Int = 500,
    val academicSession: String = "2026-27",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val monthlyTotal: Int get() = tuitionFee + examFee + labFee + transportFee

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "className" to className.take(20),
        "tuitionFee" to tuitionFee.coerceIn(0, 100000),
        "examFee" to examFee.coerceIn(0, 50000),
        "labFee" to labFee.coerceIn(0, 50000),
        "transportFee" to transportFee.coerceIn(0, 50000),
        "academicSession" to academicSession.take(30),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val parentMobile: String = "",
    val monthKey: String = "",
    val totalFee: Int = 0,
    val concession: Int = 0,
    val paidAmount: Int = 0,
    val remainingDue: Int = 0,
    val status: String = "DUE",
    val paymentMode: String = "NONE",
    val paymentDate: String = "",
    val receiptNumber: String = "",
    val slipUri: String = "",
    val razorpayRef: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.take(80),
        "studentName" to studentName.take(100),
        "className" to className.take(20),
        "parentMobile" to parentMobile.take(15),
        "monthKey" to monthKey.take(7),
        "totalFee" to totalFee.coerceIn(0, 200000),
        "concession" to concession.coerceIn(0, 200000),
        "paidAmount" to paidAmount.coerceIn(0, 200000),
        "remainingDue" to remainingDue.coerceIn(0, 200000),
        "status" to status,
        "paymentMode" to paymentMode,
        "paymentDate" to paymentDate.take(20),
        "receiptNumber" to receiptNumber.take(40),
        "slipUri" to slipUri.take(500),
        "razorpayRef" to razorpayRef.take(80),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val section: String = "A",
    val examName: String = "",
    val math: Int = 0,
    val science: Int = 0,
    val english: Int = 0,
    val hindi: Int = 0,
    val social: Int = 0,
    val totalMarks: Int = 0,
    val maxMarks: Int = 500,
    val percentage: Double = 0.0,
    val grade: String = "B",
    val rank: Int = 1,
    val published: Boolean = true,
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.take(80),
        "studentName" to studentName.take(100),
        "className" to className.take(20),
        "section" to section.take(10),
        "examName" to examName.take(80),
        "math" to math.coerceIn(0, 100),
        "science" to science.coerceIn(0, 100),
        "english" to english.coerceIn(0, 100),
        "hindi" to hindi.coerceIn(0, 100),
        "social" to social.coerceIn(0, 100),
        "totalMarks" to totalMarks.coerceIn(0, 500),
        "maxMarks" to maxMarks.coerceIn(1, 500),
        "percentage" to percentage.coerceIn(0.0, 100.0),
        "grade" to grade.take(5),
        "rank" to rank.coerceIn(0, 500),
        "published" to published,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class NoticeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val targetScope: String = "ALL",
    val targetClass: String = "",
    val category: String = "NOTICE",
    val dateStr: String = "",
    val authorName: String = "",
    val authorRole: String = "ADMIN",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.take(160),
        "body" to body.take(1500),
        "targetScope" to targetScope,
        "targetClass" to targetClass.take(30),
        "category" to category,
        "dateStr" to dateStr.take(20),
        "authorName" to authorName.take(100),
        "authorRole" to authorRole.take(30),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val className: String = "",
    val subject: String = "",
    val title: String = "",
    val description: String = "",
    val materialType: String = "HOMEWORK",
    val dueDate: String = "",
    val attachmentLabel: String = "",
    val teacherName: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "className" to className.take(20),
        "subject" to subject.take(60),
        "title" to title.take(160),
        "description" to description.take(1000),
        "materialType" to materialType,
        "dueDate" to dueDate.take(20),
        "attachmentLabel" to attachmentLabel.take(200),
        "teacherName" to teacherName.take(100),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val applicantName: String = "",
    val applyingClass: String = "",
    val parentName: String = "",
    val parentMobile: String = "",
    val previousSchool: String = "",
    val documentLabel: String = "",
    val status: String = "PENDING",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "applicantName" to applicantName.take(100),
        "applyingClass" to applyingClass.take(20),
        "parentName" to parentName.take(100),
        "parentMobile" to parentMobile.take(15),
        "previousSchool" to previousSchool.take(160),
        "documentLabel" to documentLabel.take(300),
        "status" to status,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterRole: String = "STUDENT",
    val leaveType: String = "CASUAL",
    val daysCount: Int = 1,
    val fromDate: String = "",
    val toDate: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "requesterId" to requesterId.take(80),
        "requesterName" to requesterName.take(100),
        "requesterRole" to requesterRole,
        "leaveType" to leaveType.ifBlank { "CASUAL" },
        "daysCount" to daysCount.coerceIn(1, 60),
        "fromDate" to fromDate.take(20),
        "toDate" to toDate.take(20),
        "reason" to reason.take(500),
        "status" to status,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PublicContentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contentType: String = "LEADERSHIP",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val meta: String = "",
    val imageKey: String = "",
    val displayOrder: Int = 0,
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "contentType" to contentType,
        "title" to title.take(300),
        "subtitle" to subtitle.take(160),
        "description" to description.take(1500),
        "meta" to meta.take(300),
        "imageKey" to imageKey.take(500),
        "displayOrder" to displayOrder.coerceIn(0, 1000),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val className: String = "",
    val dayOfWeek: String = "Monday",
    val periodNumber: Int = 1,
    val timeRange: String = "08:00 - 08:45",
    val subject: String = "",
    val teacherName: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "className" to className.take(20),
        "dayOfWeek" to dayOfWeek.take(20),
        "periodNumber" to periodNumber.coerceIn(1, 12),
        "timeRange" to timeRange.take(40),
        "subject" to subject.take(60),
        "teacherName" to teacherName.take(100),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SalarySlip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val monthKey: String = "",
    val basicPay: Int = 0,
    val allowance: Int = 0,
    val deduction: Int = 0,
    val netPay: Int = 0,
    val paidDate: String = "",
    val status: String = "PAID",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "staffId" to staffId.take(80),
        "staffName" to staffName.take(100),
        "monthKey" to monthKey.take(7),
        "basicPay" to basicPay.coerceIn(0, 500000),
        "allowance" to allowance.coerceIn(0, 200000),
        "deduction" to deduction.coerceIn(0, 200000),
        "netPay" to netPay.coerceIn(0, 700000),
        "paidDate" to paidDate.take(20),
        "status" to status,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StaffAttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val dateStr: String = "",
    val monthKey: String = "",
    val status: String = "PRESENT",
    val markedBy: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "staffId" to staffId.take(80),
        "staffName" to staffName.take(100),
        "dateStr" to dateStr.take(10),
        "monthKey" to monthKey.take(7),
        "status" to status,
        "markedBy" to markedBy.take(100),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StaffDocumentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val docType: String = "APPOINTMENT_LETTER",
    val title: String = "",
    val fileUri: String = "",
    val issuedDate: String = "",
    val uploadedBy: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "staffId" to staffId.take(80),
        "staffName" to staffName.take(100),
        "docType" to docType,
        "title" to title.take(160),
        "fileUri" to fileUri.take(500),
        "issuedDate" to issuedDate.take(20),
        "uploadedBy" to uploadedBy.take(100),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StaffNotificationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val staffId: String = "",
    val category: String = "NOTICE",
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "staffId" to staffId.take(80),
        "category" to category,
        "title" to title.take(160),
        "message" to message.take(600),
        "read" to read,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FeedbackRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val parentMobile: String = "",
    val category: String = "General",
    val message: String = "",
    val status: String = "OPEN",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId.take(80),
        "studentName" to studentName.take(100),
        "parentMobile" to parentMobile.take(15),
        "category" to category.take(50),
        "message" to message.take(1000),
        "status" to status,
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val actorRole: String = "ADMIN",
    val action: String = "",
    val targetEntity: String = "",
    val details: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "actorName" to actorName.take(100),
        "actorRole" to actorRole.take(30),
        "action" to action.take(80),
        "targetEntity" to targetEntity.take(80),
        "details" to details.take(500),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp()
    )
}
