package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcSeedData
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.attendanceColors

@Composable
fun AttendanceScreen(
    profile: UserProfile,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    onMarkAttendance: (Student, String, AttendanceStatus) -> Unit
) {
    val canEdit = profile.roleEnum.canEditAcademicRecords
    val dateOptions = remember { (0..4).map { CbcSeedData.dateOffset(-it) } }
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    val activeChild = remember(students, profile.selectedStudentId) {
        students.firstOrNull { it.id == profile.selectedStudentId } ?: students.firstOrNull()
    }

    val recordsForDate = remember(attendance, selectedDate) {
        attendance.filter { it.dateKey == selectedDate }.associateBy { it.studentId }
    }

    val presentCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.PRESENT }
    val lateCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.LATE }
    val absentCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.ABSENT }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Attendance Register", style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (canEdit) "One-tap roll-call — saves offline and syncs live to parents."
                    else "Real-time daily attendance tracker for ${activeChild?.fullName ?: "your child"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (canEdit) {
            // Date Selector
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dateOptions.forEachIndexed { idx, d ->
                        FilterChip(
                            selected = selectedDate == d,
                            onClick = { selectedDate = d },
                            label = { Text(if (idx == 0) "Today ($d)" else d) }
                        )
                    }
                }
            }

            // Summary strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceCountChip("Present", presentCount, AttendanceStatus.PRESENT, Modifier.weight(1f))
                    AttendanceCountChip("Late", lateCount, AttendanceStatus.LATE, Modifier.weight(1f))
                    AttendanceCountChip("Absent", absentCount, AttendanceStatus.ABSENT, Modifier.weight(1f))
                }
            }

            item {
                SectionHeader(title = "Class Roll Call ($selectedDate)")
            }

            if (students.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No learners in roster",
                        subtitle = "Add learners from the Sync & School tab to begin taking daily attendance.",
                        icon = Icons.Rounded.FactCheck
                    )
                }
            } else {
                items(students, key = { it.id }) { student ->
                    val currentStatus = recordsForDate[student.id]?.statusEnum
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${student.gradeLevel} ${student.stream} • ${student.upiNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (currentStatus != null) {
                                    AttendanceStatusPill(status = currentStatus)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AttendanceStatus.entries.forEach { st ->
                                    val (bg, fg) = attendanceColors(st)
                                    val selected = currentStatus == st
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = if (selected) BorderStroke(1.5.dp, fg) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable { onMarkAttendance(student, selectedDate, st) }
                                            .testTag("att_${student.id}_${st.shortCode}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Parent / Student Real-Time Attendance View
            val childHistory = attendance.filter { it.studentId == activeChild?.id }
            val presentDays = childHistory.count { it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE }
            val rate = if (childHistory.isEmpty()) 0 else (presentDays * 100) / childHistory.size

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$rate%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(activeChild?.fullName ?: "Learner", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$presentDays of ${childHistory.size} recorded school days attended",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${activeChild?.gradeLevel ?: ""} • ${profile.currentTerm}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Daily History")
            }

            if (childHistory.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No attendance records yet",
                        subtitle = "Records will appear here in real time as soon as teachers complete roll call.",
                        icon = Icons.Rounded.CalendarMonth
                    )
                }
            } else {
                items(childHistory, key = { it.id }) { record ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(record.dateKey, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        record.note.ifBlank { "Recorded by ${record.recordedBy}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AttendanceStatusPill(status = record.statusEnum)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceCountChip(
    label: String,
    count: Int,
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = attendanceColors(status)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$count", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}
