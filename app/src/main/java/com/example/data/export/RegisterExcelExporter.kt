package com.example.data.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.Student
import com.example.data.model.UserProfile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RegisterSummaryRow(
    val serialNo: Int,
    val student: Student,
    val statusByDate: Map<String, AttendanceStatus>,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val attendancePercent: Int
)

object RegisterExcelExporter {

    /**
     * Neutralizes spreadsheet formula injection (=, +, -, @, tab, CR) and quotes RFC 4180 CSV cells.
     */
    private fun csvCell(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        val safe = if (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$cleaned"
        } else {
            cleaned
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildRegisterDates(attendance: List<AttendanceRecord>, fallbackDate: String): List<String> {
        val distinct = attendance.map { it.dateKey }.filter { it.isNotBlank() }.distinct().sorted()
        return if (distinct.isEmpty()) listOf(fallbackDate) else distinct
    }

    fun buildRegisterRows(
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        dates: List<String>
    ): List<RegisterSummaryRow> {
        val byStudent = attendance.groupBy { it.studentId }
        val totalDays = dates.size.coerceAtLeast(1)
        return students.sortedBy { it.fullName.lowercase(Locale.getDefault()) }.mapIndexed { index, student ->
            val records = byStudent[student.id].orEmpty()
            val statusByDate = records.associate { it.dateKey to it.statusEnum }
            val present = dates.count { statusByDate[it] == AttendanceStatus.PRESENT }
            val late = dates.count { statusByDate[it] == AttendanceStatus.LATE }
            val absent = dates.count { statusByDate[it] == AttendanceStatus.ABSENT }
            val excused = dates.count { statusByDate[it] == AttendanceStatus.EXCUSED }
            val pct = ((present + late) * 100) / totalDays
            RegisterSummaryRow(
                serialNo = index + 1,
                student = student,
                statusByDate = statusByDate,
                presentCount = present,
                lateCount = late,
                absentCount = absent,
                excusedCount = excused,
                attendancePercent = pct
            )
        }
    }

    /**
     * Generates a Kenyan school class attendance register formatted for Microsoft Excel / Google Sheets
     * (UTF-8 with BOM so Excel detects encoding automatically).
     */
    fun buildExcelCsvContent(
        profile: UserProfile,
        classFilter: String,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        fallbackDate: String
    ): String {
        val dates = buildRegisterDates(attendance, fallbackDate)
        val rows = buildRegisterRows(students, attendance, dates)
        val sb = StringBuilder()
        // UTF-8 BOM for Microsoft Excel compatibility
        sb.append('\uFEFF')

        val exportDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val totalBoys = students.count { it.gender.equals("M", ignoreCase = true) }
        val totalGirls = students.count { it.gender.equals("F", ignoreCase = true) }

        // Kenyan School Register Header Block
        sb.appendLine(csvCell("KENYA SCHOOL DIGITAL CLASS ATTENDANCE REGISTER"))
        sb.appendLine(listOf("School Name", profile.schoolName, "School Code", profile.schoolCode).joinToString(",") { csvCell(it) })
        sb.appendLine(listOf("Category", "${profile.schoolCategoryEnum.label} (${profile.schoolCategoryEnum.gradeRange})", "County", profile.county).joinToString(",") { csvCell(it) })
        sb.appendLine(listOf("Class / Grade", classFilter, "Term / Year", "${profile.currentTerm} ${profile.academicYear}").joinToString(",") { csvCell(it) })
        sb.appendLine(listOf("Class Teacher / Exported By", profile.displayName, "Role(s)", profile.combinedRoleSummary).joinToString(",") { csvCell(it) })
        sb.appendLine(listOf("Enrollment Summary", "Total: ${students.size} (Girls: $totalGirls, Boys: $totalBoys)", "Exported On", exportDate).joinToString(",") { csvCell(it) })
        sb.appendLine(csvCell("Key: P = Present | L = Late | A = Absent | E = Excused | Blank = Not Marked"))
        sb.appendLine()

        // Column Headers
        val headers = buildList {
            add("S/No")
            add("NEMIS UPI / Adm No")
            add("Learner Full Name")
            add("Gender")
            add("Grade & Stream")
            dates.forEach { d -> add(d) }
            add("Total Present (P)")
            add("Total Late (L)")
            add("Total Absent (A)")
            add("Total Excused (E)")
            add("Days Open")
            add("Attendance %")
            add("Guardian Name")
            add("Guardian Phone")
        }
        sb.appendLine(headers.joinToString(",") { csvCell(it) })

        // Learner Rows
        rows.forEach { row ->
            val cols = buildList {
                add(row.serialNo.toString())
                add(row.student.upiNumber)
                add(row.student.fullName)
                add(row.student.gender)
                add("${row.student.gradeLevel} ${row.student.stream}")
                dates.forEach { d -> add(row.statusByDate[d]?.shortCode ?: "") }
                add(row.presentCount.toString())
                add(row.lateCount.toString())
                add(row.absentCount.toString())
                add(row.excusedCount.toString())
                add(dates.size.toString())
                add("${row.attendancePercent}%")
                add(row.student.parentName)
                add(row.student.parentPhone)
            }
            sb.appendLine(cols.joinToString(",") { csvCell(it) })
        }

        sb.appendLine()

        // Daily Totals Footer (Kenyan Register Summary Section)
        val presentDaily = buildList {
            add("")
            add("")
            add("DAILY TOTAL PRESENT (P)")
            add("")
            add("")
            dates.forEach { d ->
                add(rows.count { it.statusByDate[d] == AttendanceStatus.PRESENT }.toString())
            }
            add(rows.sumOf { it.presentCount }.toString())
            add("")
            add("")
            add("")
            add(dates.size.toString())
            add("")
            add("")
            add("")
        }
        sb.appendLine(presentDaily.joinToString(",") { csvCell(it) })

        val absentDaily = buildList {
            add("")
            add("")
            add("DAILY TOTAL ABSENT (A)")
            add("")
            add("")
            dates.forEach { d ->
                add(rows.count { it.statusByDate[d] == AttendanceStatus.ABSENT }.toString())
            }
            add("")
            add("")
            add(rows.sumOf { it.absentCount }.toString())
            add("")
            add("")
            add("")
            add("")
            add("")
        }
        sb.appendLine(absentDaily.joinToString(",") { csvCell(it) })

        val girlsPresentDaily = buildList {
            add("")
            add("")
            add("GIRLS PRESENT (F)")
            add("F")
            add("")
            dates.forEach { d ->
                add(rows.count { it.student.gender.equals("F", true) && (it.statusByDate[d] == AttendanceStatus.PRESENT || it.statusByDate[d] == AttendanceStatus.LATE) }.toString())
            }
        }
        sb.appendLine(girlsPresentDaily.joinToString(",") { csvCell(it) })

        val boysPresentDaily = buildList {
            add("")
            add("")
            add("BOYS PRESENT (M)")
            add("M")
            add("")
            dates.forEach { d ->
                add(rows.count { it.student.gender.equals("M", true) && (it.statusByDate[d] == AttendanceStatus.PRESENT || it.statusByDate[d] == AttendanceStatus.LATE) }.toString())
            }
        }
        sb.appendLine(boysPresentDaily.joinToString(",") { csvCell(it) })

        val meanPct = if (rows.isEmpty()) 0 else rows.map { it.attendancePercent }.average().toInt()
        sb.appendLine()
        sb.appendLine(listOf("Class Mean Attendance", "$meanPct%", "Days Recorded", dates.size.toString()).joinToString(",") { csvCell(it) })
        sb.appendLine(listOf("Class Teacher Signature", "______________________", "Principal / HOI Verification", "______________________").joinToString(",") { csvCell(it) })
        return sb.toString()
    }

    fun exportAndShareExcelCsv(
        context: Context,
        profile: UserProfile,
        classFilter: String,
        students: List<Student>,
        attendance: List<AttendanceRecord>,
        fallbackDate: String
    ): Result<String> = runCatching {
        val dir = File(context.cacheDir, "registers").apply { mkdirs() }
        val safeClass = classFilter.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_').ifBlank { "All_Classes" }
        val safeTerm = profile.currentTerm.replace(Regex("[^a-zA-Z0-9]+"), "_")
        val fileName = "ElimuHub_Register_${safeClass}_${safeTerm}_${profile.academicYear}.csv"
        val outFile = File(dir, fileName)
        val csv = buildExcelCsvContent(profile, classFilter, students, attendance, fallbackDate)
        outFile.writeText(csv, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${profile.schoolName} — $classFilter Attendance Register (${profile.currentTerm} ${profile.academicYear})")
            putExtra(
                Intent.EXTRA_TEXT,
                "Kenyan CBC digital class attendance register for $classFilter (${profile.currentTerm} ${profile.academicYear}). Open directly in Microsoft Excel or Google Sheets."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Register to Excel / Sheets"))
        fileName
    }
}
