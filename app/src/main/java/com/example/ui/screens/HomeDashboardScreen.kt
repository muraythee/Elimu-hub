package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.Assignment
import com.example.data.model.AssignmentStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AudienceType
import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.LearningResource
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.components.AttendanceStatusPill
import com.example.ui.components.CbcLevelBadge
import com.example.ui.components.CompetencyDistributionBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatKes

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    students: List<Student>,
    assessments: List<CbcAssessment>,
    attendance: List<AttendanceRecord>,
    assignments: List<Assignment>,
    resources: List<LearningResource>,
    announcements: List<Announcement>,
    dataSaverEnabled: Boolean,
    onSelectStudent: (String) -> Unit,
    onOpenAssessments: () -> Unit,
    onOpenReportCard: (String?) -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSyncCenter: () -> Unit,
    onLoadSampleData: () -> Unit,
    onAddAnnouncement: (String, String, AnnouncementCategory, AudienceType, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    val role = profile.roleEnum
    val activeStudent = remember(students, profile.selectedStudentId) {
        students.firstOrNull { it.id == profile.selectedStudentId } ?: students.firstOrNull()
    }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    val attendanceRate = remember(attendance) {
        if (attendance.isEmpty()) 0
        else (attendance.count { it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE } * 100) / attendance.size
    }
    val pinnedBooks = remember(resources) { resources.count { it.offlinePinned } }
    val activeTasks = remember(assignments) { assignments.count { it.statusEnum == AssignmentStatus.ACTIVE } }
    val totalFees = remember(students) { students.sumOf { it.feeBalanceKes } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Role Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                            )
                        )
                    )
            ) {
                if (!dataSaverEnabled) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_campus_1797759578203),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "${profile.schoolName} • ${profile.currentTerm} ${profile.academicYear}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (role) {
                            WorkspaceRole.ADMIN -> "School Command Center"
                            WorkspaceRole.TEACHER -> "Habari, ${profile.displayName.substringBefore(" ")}"
                            WorkspaceRole.PARENT -> "Child Progress Tracker"
                            WorkspaceRole.STUDENT -> "Welcome back, ${activeStudent?.fullName?.substringBefore(" ") ?: "Learner"}"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (role) {
                            WorkspaceRole.ADMIN -> "${profile.county} County • Code ${profile.schoolCode} • Real-time CBC oversight"
                            WorkspaceRole.TEACHER -> "Evaluate learners across strands, log attendance & publish CBC report cards."
                            WorkspaceRole.PARENT -> "Live attendance, competency grades, and teacher remarks in one place."
                            WorkspaceRole.STUDENT -> "Stay on top of assignments, CBC mastery, and offline digital textbooks."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                when (role) {
                                    WorkspaceRole.TEACHER, WorkspaceRole.ADMIN -> onOpenAssessments()
                                    WorkspaceRole.PARENT, WorkspaceRole.STUDENT -> onOpenReportCard(activeStudent?.id)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("hero_primary_action")
                        ) {
                            Icon(
                                if (role.canEditAcademicRecords) Icons.Rounded.Assessment else Icons.Rounded.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (role.canEditAcademicRecords) "Assess Learner" else "Report Card"
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (role == WorkspaceRole.STUDENT) onOpenLibrary()
                                else onOpenAttendance()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (role == WorkspaceRole.STUDENT) "Textbooks" else "Attendance")
                        }
                    }
                }
            }
        }

        // Empty workspace prompt
        if (students.isEmpty() && assessments.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No CBC learners yet",
                    subtitle = "Load realistic Kenyan CBC sample learners, strand assessments, attendance, and offline textbooks to explore right away.",
                    actionLabel = "Load CBC Sample School",
                    onAction = onLoadSampleData,
                    icon = Icons.Rounded.Groups
                )
            }
        }

        // Parent / Student active learner selector
        if ((role == WorkspaceRole.PARENT || role == WorkspaceRole.STUDENT) && students.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (role == WorkspaceRole.PARENT) "Tracking Child" else "Learner Profile",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        students.forEach { s ->
                            FilterChip(
                                selected = activeStudent?.id == s.id,
                                onClick = { onSelectStudent(s.id) },
                                label = { Text("${s.fullName.substringBefore(" ")} • ${s.gradeLevel}") }
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (tailored per role)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (role) {
                    WorkspaceRole.ADMIN -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "Learners",
                                value = "${students.size}",
                                subtitle = "Active NEMIS profiles",
                                icon = Icons.Rounded.Groups,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenSyncCenter
                            )
                            MetricCard(
                                title = "Attendance",
                                value = "$attendanceRate%",
                                subtitle = "Avg daily rate",
                                icon = Icons.Rounded.FactCheck,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "Assessments",
                                value = "${assessments.size}",
                                subtitle = "CBC strand logs",
                                icon = Icons.Rounded.Assessment,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssessments
                            )
                            MetricCard(
                                title = "Fee Balances",
                                value = formatKes(totalFees),
                                subtitle = "Across enrolled learners",
                                icon = Icons.Rounded.Payments,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    WorkspaceRole.TEACHER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "CBC Evaluations",
                                value = "${assessments.size}",
                                subtitle = "Across ${CbcCurriculum.learningAreas.size} areas",
                                icon = Icons.Rounded.Assessment,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssessments
                            )
                            MetricCard(
                                title = "Attendance",
                                value = "$attendanceRate%",
                                subtitle = "Recorded live",
                                icon = Icons.Rounded.FactCheck,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "Open Tasks",
                                value = "$activeTasks",
                                subtitle = "Assignments active",
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssignments
                            )
                            MetricCard(
                                title = "Offline Books",
                                value = "$pinnedBooks",
                                subtitle = "Ready without Wi-Fi",
                                icon = Icons.Rounded.MenuBook,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenLibrary
                            )
                        }
                    }
                    WorkspaceRole.PARENT, WorkspaceRole.STUDENT -> {
                        val childAssessments = assessments.filter { it.studentId == activeStudent?.id }
                        val childAttendance = attendance.filter { it.studentId == activeStudent?.id }
                        val childPresent = childAttendance.count {
                            it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE
                        }
                        val childRate = if (childAttendance.isEmpty()) 0 else (childPresent * 100) / childAttendance.size
                        val overall = CbcCurriculum.aggregateLevel(childAssessments)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "Overall CBC",
                                value = overall.code,
                                subtitle = overall.title,
                                icon = Icons.Rounded.TrendingUp,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenReportCard(activeStudent?.id) }
                            )
                            MetricCard(
                                title = "Attendance",
                                value = "$childRate%",
                                subtitle = "$childPresent of ${childAttendance.size} days",
                                icon = Icons.Rounded.FactCheck,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricCard(
                                title = "Due Tasks",
                                value = "$activeTasks",
                                subtitle = "Tap to view homework",
                                icon = Icons.Rounded.AssignmentTurnedIn,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssignments
                            )
                            MetricCard(
                                title = if (role == WorkspaceRole.PARENT) "Fee Balance" else "Offline Books",
                                value = if (role == WorkspaceRole.PARENT) formatKes(activeStudent?.feeBalanceKes ?: 0L) else "$pinnedBooks",
                                subtitle = if (role == WorkspaceRole.PARENT) "Term 1 statement" else "Pinned textbooks",
                                icon = if (role == WorkspaceRole.PARENT) Icons.Rounded.Payments else Icons.Rounded.MenuBook,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                                onClick = { if (role == WorkspaceRole.STUDENT) onOpenLibrary() }
                            )
                        }
                    }
                }
            }
        }

        // CBC Competency Distribution Card
        item {
            val targetAssessments = if (role == WorkspaceRole.PARENT || role == WorkspaceRole.STUDENT) {
                assessments.filter { it.studentId == activeStudent?.id }
            } else assessments

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (role == WorkspaceRole.PARENT || role == WorkspaceRole.STUDENT) {
                                    "${activeStudent?.fullName?.substringBefore(" ") ?: "Learner"}'s CBC Mastery"
                                } else {
                                    "School CBC Competency Pulse"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${targetAssessments.size} strand evaluations • ${profile.currentTerm}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (targetAssessments.isNotEmpty()) {
                            CbcLevelBadge(level = CbcCurriculum.aggregateLevel(targetAssessments))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    CompetencyDistributionBar(assessments = targetAssessments)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickPillAction(
                            icon = Icons.Rounded.Description,
                            label = "Report Card",
                            onClick = { onOpenReportCard(activeStudent?.id) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickPillAction(
                            icon = Icons.Rounded.MenuBook,
                            label = "Digital Library",
                            onClick = onOpenLibrary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Recent Child Attendance (for Parent/Student)
        if ((role == WorkspaceRole.PARENT || role == WorkspaceRole.STUDENT) && activeStudent != null) {
            val childAttendance = attendance.filter { it.studentId == activeStudent.id }.take(4)
            if (childAttendance.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Attendance",
                        actionLabel = "See All",
                        onAction = onOpenAttendance
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            childAttendance.forEach { record ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(record.dateKey, style = MaterialTheme.typography.titleSmall)
                                            if (record.note.isNotBlank()) {
                                                Text(
                                                    record.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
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

        // Today's Timetable Preview (Teacher / Student)
        if (role == WorkspaceRole.TEACHER || role == WorkspaceRole.STUDENT) {
            item {
                SectionHeader(title = "Today's Timetable")
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CbcCurriculum.todayTimetable.forEach { slot ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.width(190.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        slot.time,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    slot.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${slot.strand} • ${slot.room}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // School Announcements & Notices
        item {
            SectionHeader(
                title = "School Notices",
                actionLabel = if (role.canEditAcademicRecords) "Post Notice" else null,
                onAction = if (role.canEditAcademicRecords) ({ showAnnouncementDialog = true }) else null
            )
        }

        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No announcements yet",
                    subtitle = "Post updates for parents, teachers, and students.",
                    icon = Icons.Rounded.Campaign
                )
            }
        } else {
            items(announcements.take(6), key = { it.id }) { notice ->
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (notice.pinned) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${notice.categoryEnum.label} • ${notice.audienceEnum.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (role.canEditAcademicRecords) {
                                IconButton(onClick = { onDeleteAnnouncement(notice.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete notice",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(notice.title, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            notice.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Posted by ${notice.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAnnouncementDialog) {
        PostAnnouncementDialog(
            onDismiss = { showAnnouncementDialog = false },
            onSubmit = { title, body, category, audience, pinned ->
                onAddAnnouncement(title, body, category, audience, pinned) {
                    showAnnouncementDialog = false
                }
            }
        )
    }
}

@Composable
private fun QuickPillAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun PostAnnouncementDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, AnnouncementCategory, AudienceType, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AnnouncementCategory.ACADEMIC) }
    var audience by remember { mutableStateOf(AudienceType.ALL) }
    var pinned by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post School Notice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnnouncementCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AudienceType.entries.forEach { aud ->
                        FilterChip(
                            selected = audience == aud,
                            onClick = { audience = aud },
                            label = { Text(aud.label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pin to top", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, body, category, audience, pinned) },
                enabled = title.trim().length >= 2 && body.trim().length >= 2
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
