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
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcSeedData
import com.example.data.export.RegisterExcelExporter
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.attendanceColors

@Composable
fun AttendanceScreen(
    profile: UserProfile,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    onMarkAttendance: (Student, String, AttendanceStatus) -> Unit,
    onExportFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val canEdit = profile.effectiveCanEditAcademicRecords
    val canExport = profile.effectiveCanExportRegister
    val isClassTeacher = profile.hasRole(WorkspaceRole.CLASS_TEACHER)

    val dateOptions = remember { (0..4).map { CbcSeedData.dateOffset(-it) } }
    var selectedDate by remember { mutableStateOf(dateOptions.first()) }
    var showRegisterGrid by remember { mutableStateOf(false) }
    var selectedClassFilter by remember { mutableStateOf("All Classes") }

    val classOptions = remember(students) {
        listOf("All Classes") + students.map { it.gradeLevel }.distinct().sorted()
    }
    val filteredStudents = remember(students, selectedClassFilter) {
        if (selectedClassFilter == "All Classes") students
        else students.filter { it.gradeLevel == selectedClassFilter }
    }
    val filteredAttendance = remember(attendance, filteredStudents) {
        val ids = filteredStudents.map { it.id }.toSet()
        attendance.filter { it.studentId in ids }
    }

    val activeChild = remember(students, profile.selectedStudentId) {
        students.firstOrNull { it.id == profile.selectedStudentId } ?: students.firstOrNull()
    }

    val recordsForDate = remember(filteredAttendance, selectedDate) {
        filteredAttendance.filter { it.dateKey == selectedDate }.associateBy { it.studentId }
    }

    val presentCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.PRESENT }
    val lateCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.LATE }
    val absentCount = recordsForDate.values.count { it.statusEnum == AttendanceStatus.ABSENT }

    val registerDates = remember(filteredAttendance, selectedDate) {
        RegisterExcelExporter.buildRegisterDates(filteredAttendance, selectedDate)
    }
    val registerRows = remember(filteredStudents, filteredAttendance, registerDates) {
        RegisterExcelExporter.buildRegisterRows(filteredStudents, filteredAttendance, registerDates)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text(
                    if (isClassTeacher) "Class Teacher Digital Register" else "Attendance Register",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    if (canEdit) "One-tap roll-call & Excel-ready Kenyan school register format."
                    else "Real-time daily attendance tracker for ${activeChild?.fullName ?: "your child"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (canEdit) {
            // Mode Switcher & Excel Export Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showRegisterGrid,
                            onClick = { showRegisterGrid = false },
                            leadingIcon = { Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Daily Roll Call") },
                            modifier = Modifier.testTag("att_mode_rollcall")
                        )
                        FilterChip(
                            selected = showRegisterGrid,
                            onClick = { showRegisterGrid = true },
                            leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Register Sheet (Excel)") },
                            modifier = Modifier.testTag("att_mode_register")
                        )
                    }

                    // Class filter
                    if (classOptions.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            classOptions.forEach { classLabel ->
                                FilterChip(
                                    selected = selectedClassFilter == classLabel,
                                    onClick = { selectedClassFilter = classLabel },
                                    label = { Text(classLabel) }
                                )
                            }
                        }
                    }

                    if (canExport && filteredStudents.isNotEmpty()) {
                        Button(
                            onClick = {
                                RegisterExcelExporter.exportAndShareExcelCsv(
                                    context = context,
                                    profile = profile,
                                    classFilter = selectedClassFilter,
                                    students = filteredStudents,
                                    attendance = filteredAttendance,
                                    fallbackDate = selectedDate
                                ).onSuccess { fileName ->
                                    onExportFeedback("Exported $fileName — open in Excel or Google Sheets")
                                }.onFailure { err ->
                                    onExportFeedback(err.localizedMessage ?: "Failed to export attendance register")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_excel_register_button")
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export Register to Excel (.csv)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (showRegisterGrid) {
                // Digital Register Matrix (Kenyan School Format Preview)
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_register_sheet")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column {
                                Text(
                                    "${profile.schoolName.uppercase()} • $selectedClassFilter",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${profile.currentTerm} ${profile.academicYear} • Teacher: ${profile.displayName} • P=Present, L=Late, A=Absent, E=Excused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (registerRows.isEmpty()) {
                                Text(
                                    "No learners match $selectedClassFilter.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    // Table Header
                                    Row(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RegisterHeaderCell("#", 32.dp)
                                        RegisterHeaderCell("UPI", 78.dp)
                                        RegisterHeaderCell("Learner Name", 136.dp, TextAlign.Start)
                                        RegisterHeaderCell("Sex", 34.dp)
                                        registerDates.forEach { d ->
                                            RegisterHeaderCell(d.takeLast(5), 48.dp)
                                        }
                                        RegisterHeaderCell("P", 32.dp)
                                        RegisterHeaderCell("A", 32.dp)
                                        RegisterHeaderCell("%", 46.dp)
                                    }

                                    registerRows.forEach { row ->
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RegisterBodyCell("${row.serialNo}", 32.dp)
                                            RegisterBodyCell(row.student.upiNumber.takeLast(8), 78.dp)
                                            RegisterBodyCell(row.student.fullName, 136.dp, TextAlign.Start, bold = true)
                                            RegisterBodyCell(row.student.gender, 34.dp)
                                            registerDates.forEach { d ->
                                                val st = row.statusByDate[d]
                                                Box(
                                                    modifier = Modifier.width(48.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (st != null) {
                                                        val (bg, fg) = attendanceColors(st)
                                                        Surface(shape = RoundedCornerShape(6.dp), color = bg) {
                                                            Text(
                                                                st.shortCode,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = fg,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text("-", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                            RegisterBodyCell("${row.presentCount + row.lateCount}", 32.dp, bold = true)
                                            RegisterBodyCell("${row.absentCount}", 32.dp)
                                            RegisterBodyCell("${row.attendancePercent}%", 46.dp, bold = true)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }

                                    // Daily Footer Totals Row
                                    Row(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RegisterBodyCell("", 32.dp)
                                        RegisterBodyCell("", 78.dp)
                                        RegisterBodyCell("Daily Present (P+L)", 136.dp, TextAlign.Start, bold = true)
                                        RegisterBodyCell("", 34.dp)
                                        registerDates.forEach { d ->
                                            val total = registerRows.count {
                                                val s = it.statusByDate[d]
                                                s == AttendanceStatus.PRESENT || s == AttendanceStatus.LATE
                                            }
                                            RegisterBodyCell("$total", 48.dp, bold = true)
                                        }
                                        RegisterBodyCell("${registerRows.sumOf { it.presentCount + it.lateCount }}", 32.dp, bold = true)
                                        RegisterBodyCell("${registerRows.sumOf { it.absentCount }}", 32.dp, bold = true)
                                        val meanPct = if (registerRows.isEmpty()) 0 else registerRows.map { it.attendancePercent }.average().toInt()
                                        RegisterBodyCell("$meanPct%", 46.dp, bold = true)
                                    }
                                }
                            }
                            Text(
                                "Excel export includes full school header, Girls/Boys daily totals, Guardian phone numbers, and Class Teacher / Principal signature lines.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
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

                if (filteredStudents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No learners in roster",
                            subtitle = "Add learners from Sync, Roles & Governance to begin taking daily attendance.",
                            icon = Icons.Rounded.FactCheck
                        )
                    }
                } else {
                    items(filteredStudents, key = { it.id }) { student ->
                        val currentStatus = recordsForDate[student.id]?.statusEnum
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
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
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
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
private fun RegisterHeaderCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 2.dp)
    )
}

@Composable
private fun RegisterBodyCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    align: TextAlign = TextAlign.Center,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 2.dp)
    )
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
