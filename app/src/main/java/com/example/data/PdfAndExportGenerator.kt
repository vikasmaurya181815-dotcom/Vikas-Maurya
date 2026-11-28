package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.config.SchoolConfig
import com.example.domain.SchoolCalculators
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real, printable Android PDF documents (Fee Receipts, Report Cards, Student ID Cards,
 * Bonafide / TC / Character Certificates, Salary Slips, Staff HR Documents) and CSV exports,
 * shared via FileProvider.
 */
object PdfAndExportGenerator {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun drawSchoolHeader(
        canvas: android.graphics.Canvas,
        title: String,
        subtitle: String
    ): Float {
        val headerBg = Paint().apply { color = Color.parseColor(SchoolConfig.NAVY_PRIMARY_HEX) }
        canvas.drawRect(0f, 0f, 595f, 96f, headerBg)

        val accentBar = Paint().apply { color = Color.parseColor(SchoolConfig.GOLD_ACCENT_HEX) }
        canvas.drawRect(0f, 96f, 595f, 102f, accentBar)

        val schoolPaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val tagPaint = Paint().apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 11f
            isAntiAlias = true
        }
        val docPaint = Paint().apply {
            color = Color.parseColor("#FEF3C7")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText(SchoolConfig.schoolNameUpper, 36f, 38f, schoolPaint)
        canvas.drawText("${SchoolConfig.TAGLINE_EN} • Session ${SchoolConfig.ACADEMIC_SESSION}", 36f, 58f, tagPaint)
        canvas.drawText("$title — $subtitle", 36f, 82f, docPaint)
        return 132f
    }

    fun generateFeeReceiptPdf(context: Context, fee: FeeRecord): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        var y = drawSchoolHeader(canvas, "OFFICIAL FEE RECEIPT", fee.receiptNumber.ifBlank { "PROVISIONAL" })

        val labelPaint = Paint().apply { color = Color.parseColor("#475569"); textSize = 12f; isAntiAlias = true }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

        val rows = listOf(
            "Student Name" to fee.studentName,
            "Class" to fee.className,
            "Billing Month" to fee.monthKey,
            "Parent Mobile" to fee.parentMobile,
            "Total Fee" to "Rs. ${fee.totalFee}",
            "Concession / Discount" to "- Rs. ${fee.concession}",
            "Amount Paid" to "Rs. ${fee.paidAmount}",
            "Remaining Balance Due" to "Rs. ${fee.remainingDue}",
            "Payment Status" to fee.status,
            "Payment Mode" to fee.paymentMode,
            "Payment Date" to fee.paymentDate.ifBlank { "Pending" },
            "Razorpay Ref" to fee.razorpayRef.ifBlank { "N/A" }
        )

        rows.forEach { (k, v) ->
            canvas.drawText(k, 40f, y, labelPaint)
            canvas.drawText(v, 280f, y, valuePaint)
            y += 10f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 26f
        }

        y += 30f
        canvas.drawText("Authorized Signatory (Accounts Office)", 340f, y, labelPaint)
        canvas.drawText("System-generated verified receipt • ${SchoolConfig.SCHOOL_NAME_EN}", 40f, 800f, labelPaint)

        doc.finishPage(page)
        val file = File(exportsDir(context), "Receipt_${fee.studentName.replace(" ", "_")}_${fee.monthKey}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share / Print Fee Receipt")
        return file
    }

    fun generateReportCardPdf(context: Context, result: ExamResult): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        var y = drawSchoolHeader(canvas, "ACADEMIC REPORT CARD", result.examName)

        val bold = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
        }
        val body = Paint().apply { color = Color.parseColor("#334155"); textSize = 12f; isAntiAlias = true }
        val line = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

        canvas.drawText("Student: ${result.studentName}", 40f, y, bold)
        canvas.drawText("Class: ${result.className}-${result.section}", 350f, y, bold)
        y += 28f
        canvas.drawLine(40f, y, 555f, y, line)
        y += 26f

        canvas.drawText("SUBJECT", 40f, y, bold)
        canvas.drawText("MAX MARKS", 280f, y, bold)
        canvas.drawText("OBTAINED", 420f, y, bold)
        y += 14f
        canvas.drawLine(40f, y, 555f, y, line)
        y += 26f

        val subjects = listOf(
            "Mathematics" to result.math,
            "Science" to result.science,
            "English" to result.english,
            "Hindi" to result.hindi,
            "Social Science" to result.social
        )
        subjects.forEach { (sub, marks) ->
            canvas.drawText(sub, 40f, y, body)
            canvas.drawText("100", 295f, y, body)
            canvas.drawText(marks.toString(), 435f, y, bold)
            y += 12f
            canvas.drawLine(40f, y, 555f, y, line)
            y += 24f
        }

        y += 16f
        val boxBg = Paint().apply { color = Color.parseColor("#EFF6FF") }
        canvas.drawRect(40f, y - 16f, 555f, y + 60f, boxBg)
        canvas.drawText("Total Marks: ${result.totalMarks} / ${result.maxMarks}", 56f, y + 8f, bold)
        canvas.drawText("Percentage: ${result.percentage}%", 320f, y + 8f, bold)
        canvas.drawText("Grade: ${result.grade}", 56f, y + 38f, bold)
        canvas.drawText("Class Rank: #${result.rank}", 320f, y + 38f, bold)

        canvas.drawText("Class Teacher Signature", 60f, 740f, body)
        canvas.drawText("Principal Signature (${SchoolConfig.PRINCIPAL_NAME})", 340f, 740f, body)

        doc.finishPage(page)
        val file = File(exportsDir(context), "ReportCard_${result.studentName.replace(" ", "_")}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share / Print Report Card")
        return file
    }

    fun generateStudentCertificatePdf(
        context: Context,
        student: StudentRecord,
        certType: String
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        var y = drawSchoolHeader(canvas, certType.uppercase(), student.admissionNo)

        val heading = Paint().apply {
            color = Color.parseColor(SchoolConfig.NAVY_PRIMARY_HEX); textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
        }
        val body = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 14f; isAntiAlias = true }
        val small = Paint().apply { color = Color.parseColor("#64748B"); textSize = 12f; isAntiAlias = true }

        canvas.drawText("TO WHOMSOEVER IT MAY CONCERN", 145f, y + 10f, heading)
        y += 56f

        val lines = when (certType) {
            "ID Card" -> listOf(
                "OFFICIAL STUDENT IDENTITY CARD",
                "Name: ${student.name}",
                "Admission No: ${student.admissionNo}",
                "Class & Section: ${student.className} - ${student.section} (Roll #${student.rollNumber})",
                "Parent / Guardian: ${student.parentName}",
                "Emergency Contact: ${student.parentMobile}",
                "Transport Route: ${student.transportRoute.ifBlank { "Self" }}",
                if (student.classCaptain) "Designation: CLASS CAPTAIN" else "Session: ${student.academicSession}"
            )
            "Transfer Certificate" -> listOf(
                "This is to certify that ${student.name}, S/o / D/o ${student.parentName},",
                "bearing Admission No. ${student.admissionNo}, was a bonafide student of",
                "${student.className}-${student.section} at ${SchoolConfig.SCHOOL_NAME_EN} during Session ${student.academicSession}.",
                "All school dues have been cleared and the student is granted a Transfer Certificate.",
                "Conduct and Character: Exemplary & Good."
            )
            "Character Certificate" -> listOf(
                "This is to certify that ${student.name}, S/o / D/o ${student.parentName},",
                "studying in ${student.className}-${student.section} (Adm. No. ${student.admissionNo}),",
                "bears a good moral character and disciplined academic record at ${SchoolConfig.SCHOOL_NAME_EN}.",
                "We wish them great success in all future endeavors."
            )
            else -> listOf(
                "This is to certify that ${student.name}, S/o / D/o ${student.parentName},",
                "is a bonafide regular student of ${SchoolConfig.SCHOOL_NAME_EN} studying in",
                "${student.className}-${student.section} (Roll No. ${student.rollNumber}, Adm. No. ${student.admissionNo})",
                "for the Academic Session ${student.academicSession}."
            )
        }

        lines.forEach { lineText ->
            canvas.drawText(lineText, 44f, y, body)
            y += 30f
        }

        canvas.drawText("Principal • ${SchoolConfig.SCHOOL_NAME_EN}", 360f, 740f, small)
        canvas.drawText("Verified Digital Record • ${student.admissionNo}", 44f, 795f, small)

        doc.finishPage(page)
        val safeName = "${certType.replace(" ", "_")}_${student.name.replace(" ", "_")}.pdf"
        val file = File(exportsDir(context), safeName)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share $certType PDF")
        return file
    }

    fun generateSalarySlipPdf(context: Context, slip: SalarySlip): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        var y = drawSchoolHeader(canvas, "STAFF SALARY SLIP", slip.monthKey)

        val bold = Paint().apply {
            color = Color.parseColor("#0F172A"); textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
        }
        val body = Paint().apply { color = Color.parseColor("#334155"); textSize = 13f; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f }

        val rows = listOf(
            "Staff Name" to slip.staffName,
            "Pay Month" to slip.monthKey,
            "Basic Pay" to "Rs. ${slip.basicPay}",
            "Allowances (HRA/DA)" to "+ Rs. ${slip.allowance}",
            "Deductions (PF/Leave)" to "- Rs. ${slip.deduction}",
            "Net Payable Salary" to "Rs. ${slip.netPay}",
            "Paid Date" to slip.paidDate.ifBlank { "Pending" },
            "Disbursement Status" to slip.status
        )
        rows.forEach { (k, v) ->
            canvas.drawText(k, 44f, y, body)
            canvas.drawText(v, 300f, y, bold)
            y += 10f
            canvas.drawLine(44f, y, 550f, y, linePaint)
            y += 26f
        }
        canvas.drawText("Principal & Accounts Officer • ${SchoolConfig.SCHOOL_NAME_EN}", 230f, 750f, body)

        doc.finishPage(page)
        val file = File(exportsDir(context), "SalarySlip_${slip.staffName.replace(" ", "_")}_${slip.monthKey}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share Salary Slip PDF")
        return file
    }

    fun generateStaffDocumentPdf(
        context: Context,
        staff: StaffRecord,
        document: StaffDocumentRecord
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val docLabel = document.docType.replace("_", " ")
        var y = drawSchoolHeader(canvas, docLabel, staff.staffCode)

        val heading = Paint().apply {
            color = Color.parseColor(SchoolConfig.NAVY_PRIMARY_HEX); textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); isAntiAlias = true
        }
        val body = Paint().apply { color = Color.parseColor("#1E293B"); textSize = 13f; isAntiAlias = true }
        val small = Paint().apply { color = Color.parseColor("#64748B"); textSize = 11f; isAntiAlias = true }

        canvas.drawText(document.title.ifBlank { docLabel }, 44f, y + 6f, heading)
        y += 42f

        val lines = when (document.docType) {
            "ID_CARD" -> listOf(
                "OFFICIAL STAFF IDENTITY CARD",
                "Staff Name: ${staff.name}",
                "Staff ID: ${staff.staffCode}",
                "Designation: ${staff.designation}",
                "Department / Subject: ${staff.subject}",
                "Assigned Classes: ${staff.assignedClasses.joinToString(", ").ifBlank { "General" }}",
                "Date of Joining: ${staff.joiningDate.ifBlank { document.issuedDate }}",
                "Contact Mobile: ${staff.mobile}",
                "Email: ${staff.email.ifBlank { SchoolConfig.CONTACT_EMAIL }}"
            )
            "EXPERIENCE_CERTIFICATE" -> listOf(
                "TO WHOMSOEVER IT MAY CONCERN",
                "This is to certify that ${staff.name} (Staff ID: ${staff.staffCode})",
                "has served at ${SchoolConfig.SCHOOL_NAME_EN} as ${staff.designation}",
                "in the Department of ${staff.subject} since ${staff.joiningDate.ifBlank { document.issuedDate }}.",
                "Their professional conduct, teaching excellence, and dedication",
                "toward students have been exemplary.",
                "Issued Date: ${document.issuedDate}"
            )
            else -> listOf(
                "OFFICIAL APPOINTMENT LETTER",
                "Dear ${staff.name} (Staff ID: ${staff.staffCode}),",
                "We are pleased to confirm your appointment at ${SchoolConfig.SCHOOL_NAME_EN}",
                "as ${staff.designation} (${staff.subject}).",
                "Joining Date: ${staff.joiningDate.ifBlank { document.issuedDate }}",
                "Assigned Classes: ${staff.assignedClasses.joinToString(", ").ifBlank { "As Assigned" }}",
                "Monthly Basic Pay: Rs. ${staff.monthlySalary}",
                "Issued By: ${document.uploadedBy} on ${document.issuedDate}"
            )
        }
        lines.forEach { text ->
            canvas.drawText(text, 44f, y, body)
            y += 28f
        }
        if (document.fileUri.isNotBlank()) {
            y += 12f
            canvas.drawText("Attachment Reference: ${document.fileUri.take(65)}", 44f, y, small)
        }

        canvas.drawText("Principal • ${SchoolConfig.SCHOOL_NAME_EN}", 340f, 740f, small)
        canvas.drawText("Verified HR Document • ${staff.staffCode}", 44f, 795f, small)

        doc.finishPage(page)
        val safeFile = "${document.docType}_${staff.staffCode}.pdf"
        val file = File(exportsDir(context), safeFile)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share ${document.title}")
        return file
    }

    fun exportStudentsCsvAndShare(context: Context, students: List<StudentRecord>): File {
        val csv = SchoolCalculators.exportStudentsToCsv(students)
        val file = File(exportsDir(context), "${SchoolConfig.CSV_EXPORT_PREFIX}_Students_${SchoolConfig.COPYRIGHT_YEAR}.csv")
        file.writeText(csv)
        shareFile(context, file, "text/csv", "Export Students CSV / Excel")
        return file
    }
}
