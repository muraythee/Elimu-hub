package com.example.data.export

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CbcAssessment
import com.example.data.model.Student
import com.example.data.model.UserProfile

/**
 * Zero-permission parent SMS dispatch helper.
 * Uses Android's standard ACTION_SENDTO (smsto:) intent so no SEND_SMS permission is required.
 */
object ParentSmsHelper {

    fun buildSmsBody(
        profile: UserProfile,
        student: Student,
        assessments: List<CbcAssessment>,
        attendance: List<AttendanceRecord>
    ): String {
        val studentAssessments = assessments.filter { it.studentId == student.id }
        val studentAttendance = attendance.filter { it.studentId == student.id }
        val present = studentAttendance.count {
            it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE
        }
        val overall = CbcCurriculum.aggregateLevel(studentAssessments)
        val topAreas = studentAssessments
            .groupBy { it.learningArea }
            .entries
            .take(4)
            .joinToString(", ") { (area, list) ->
                val shortArea = CbcCurriculum.learningAreas.firstOrNull { it.name == area }?.shortName
                    ?: area.take(6)
                val avg = list.map { it.numericScore.toInt() }.average().toInt()
                val lvl = CbcCurriculum.aggregateLevel(list).code
                "$shortArea: $lvl ($avg%)"
            }

        val guardianName = student.parentName.ifBlank { "Parent/Guardian" }
        val lines = buildList {
            add("${profile.schoolName} (${profile.currentTerm} ${profile.academicYear})")
            add("Dear $guardianName,")
            if (studentAssessments.isEmpty()) {
                add("${student.fullName} (${student.gradeLevel}): No CBC scores logged yet.")
            } else {
                add("${student.fullName} (${student.gradeLevel}) CBC Overall: ${overall.code} - ${overall.shortTitle}.")
                if (topAreas.isNotBlank()) add("Areas: $topAreas.")
            }
            if (studentAttendance.isNotEmpty()) {
                add("Attendance: $present/${studentAttendance.size} days present.")
            }
            add("Sent via ElimuHub • ${profile.displayName}")
        }
        return lines.joinToString("\n")
    }

    /**
     * Opens the device's default SMS app with recipient phone and pre-filled message body.
     * Falls back to ACTION_SEND share sheet if no SMS handler is installed.
     */
    fun openSmsComposer(context: Context, phone: String, body: String): Boolean {
        val cleanPhone = phone.replace(Regex("[^+0-9]"), "")
        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:${Uri.encode(cleanPhone)}")
            putExtra("sms_body", body)
        }
        return try {
            context.startActivity(smsIntent)
            true
        } catch (_: ActivityNotFoundException) {
            shareResultText(context, cleanPhone.ifBlank { "Parent" }, body)
            false
        }
    }

    fun shareResultText(context: Context, label: String, body: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "CBC Result - $label")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, "Send CBC result to $label")
        context.startActivity(chooser)
    }
}
