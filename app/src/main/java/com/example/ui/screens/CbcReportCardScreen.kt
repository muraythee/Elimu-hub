package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.export.ParentSmsHelper
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.ui.components.CbcLevelBadge
import com.example.ui.components.CompetencyDistributionBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReportCardExporter

@Composable
fun CbcReportCardScreen(
    profile: UserProfile,
    students: List<Student>,
    initialStudentId: String?,
    assessments: List<CbcAssessment>,
    attendance: List<AttendanceRecord>,
    onBack: () -> Unit,
    onOpenSmsDispatch: (String?) -> Unit = {},
    onMarkSmsSent: (Student) -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var activeStudentId by remember(initialStudentId, students) {
        mutableStateOf(
            initialStudentId?.takeIf { id -> students.any { it.id == id } }
                ?: students.firstOrNull()?.id
                ?: ""
        )
    }
    val student = students.firstOrNull { it.id == activeStudentId }
    val studentAssessments = remember(assessments, activeStudentId) {
        assessments.filter { it.studentId == activeStudentId }
    }
    val studentAttendance = remember(attendance, activeStudentId) {
        attendance.filter { it.studentId == activeStudentId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("report_card_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Standard CBC Report Card", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${profile.currentTerm} • ${profile.academicYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Student selector chips
        if (students.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    students.forEach { stu ->
                        FilterChip(
                            selected = stu.id == activeStudentId,
                            onClick = { activeStudentId = stu.id },
                            label = { Text("${stu.fullName.substringBefore(" ")} • ${stu.gradeLevel}") }
                        )
                    }
                }
            }
        }

        if (student == null) {
            item {
                EmptyStateCard(
                    title = "No learner selected",
                    subtitle = "Add a learner first to generate a standard Kenyan CBC report card."
                )
            }
        } else {
            val present = studentAttendance.count { it.statusEnum == AttendanceStatus.PRESENT }
            val late = studentAttendance.count { it.statusEnum == AttendanceStatus.LATE }
            val absent = studentAttendance.count { it.statusEnum == AttendanceStatus.ABSENT }
            val excused = studentAttendance.count { it.statusEnum == AttendanceStatus.EXCUSED }
            val overall = CbcCurriculum.aggregateLevel(studentAssessments)
            val grouped = studentAssessments.groupBy { it.learningArea }

            // Export & Parent SMS Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ReportCardExporter.printReportCardPdf(context, profile, student, studentAssessments, studentAttendance)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("print_report_pdf_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Print / PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                ReportCardExporter.shareAsText(context, profile, student, studentAssessments, studentAttendance)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_report_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val smsBody = ParentSmsHelper.buildSmsBody(profile, student, assessments, attendance)
                                ParentSmsHelper.openSmsComposer(context, student.parentPhone, smsBody)
                                onMarkSmsSent(student)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_text_parent_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Text Parent")
                        }
                        OutlinedButton(
                            onClick = { onOpenSmsDispatch(student.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_sms_list_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("SMS List")
                        }
                    }
                }
            }

            // Official Report Card Document Sheet
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // Crest Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = profile.schoolName.uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "REPUBLIC OF KENYA • CBC LEARNER ASSESSMENT REPORT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Text(
                                        text = "${profile.county} County • ${profile.currentTerm} ${profile.academicYear} • Code ${profile.schoolCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }
                        }

                        // Learner Bio Strip
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        "${student.gradeLevel} ${student.stream} • ${student.pathway}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                CbcLevelBadge(level = overall)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "UPI: ${student.upiNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Guardian: ${student.parentName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(6.dp))
                            CompetencyDistributionBar(assessments = studentAssessments)

                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(6.dp))

                            // Learning Area & Strands Table
                            Text(
                                "LEARNING AREAS & STRAND PERFORMANCE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )

                            if (grouped.isEmpty()) {
                                Text(
                                    "No assessments logged for this learner yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                grouped.forEach { (area, list) ->
                                    val areaLvl = CbcCurriculum.aggregateLevel(list)
                                    val avg = list.map { it.numericScore.toInt() }.average().toInt()
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(area, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                                Text(
                                                    "$avg%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                CbcLevelBadge(level = areaLvl, compact = true)
                                            }
                                            list.forEach { a ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "• ${a.strand}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        "${a.levelEnum.code} (${a.numericScore}%)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (a.teacherRemark.isNotBlank()) {
                                                    Text(
                                                        "  ${a.teacherRemark}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(6.dp))

                            // Attendance Summary Row
                            Text(
                                "ATTENDANCE SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                AttendanceMiniStat("Present", "$present")
                                AttendanceMiniStat("Late", "$late")
                                AttendanceMiniStat("Absent", "$absent")
                                AttendanceMiniStat("Excused", "$excused")
                            }

                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(6.dp))

                            // Core Competencies & Values
                            Text(
                                "CORE COMPETENCIES & VALUES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            val demonstrated = studentAssessments.map { it.coreCompetency }.filter { it.isNotBlank() }.distinct()
                            val displayCompetencies = demonstrated.ifEmpty { CbcCurriculum.coreCompetencies.take(4) }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                displayCompetencies.forEach { comp ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(comp, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text(
                                            overall.shortTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Values observed: ${CbcCurriculum.coreValues.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider()
                            Spacer(Modifier.height(6.dp))

                            // Remarks & Sign-off
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "Class Facilitator's General Comment",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = when (overall) {
                                            CbcLevel.EE -> "${student.fullName.substringBefore(" ")} consistently exceeds grade expectations and inspires peers through practical inquiry and leadership."
                                            CbcLevel.ME -> "${student.fullName.substringBefore(" ")} meets all core CBC outcomes steadily and demonstrates commendable discipline."
                                            CbcLevel.AE -> "${student.fullName.substringBefore(" ")} is progressing well; regular home reading and practical exercises will unlock full mastery."
                                            CbcLevel.BE -> "${student.fullName.substringBefore(" ")} needs close collaboration between home and school with guided remedial sessions."
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Key: EE Exceeding (80–100%) • ME Meeting (60–79%) • AE Approaching (40–59%) • BE Below (0–39%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Facilitator", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(profile.displayName, style = MaterialTheme.typography.titleSmall)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Head Teacher Verification", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Verified • ${profile.schoolCode}", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceMiniStat(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.width(74.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
