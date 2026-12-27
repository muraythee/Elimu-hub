package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.LearningResource
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolWorkspace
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
    schoolWorkspace: SchoolWorkspace? = null,
    isApprovedInSchool: Boolean = false,
    pendingJoinCount: Int = 0,
    onSelectStudent: (String) -> Unit,
    onOpenAssessments: () -> Unit,
    onOpenReportCard: (String?) -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSyncCenter: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenStaffroomHub: () -> Unit = {},
    onOpenParentSms: () -> Unit = {},
    onOpenSchoolSwitcher: (Int) -> Unit = {},
    onCancelPendingJoin: () -> Unit = {},
    onImportLegacyRecords: () -> Unit = {},
    onQuickAddStudent: () -> Unit = {},
    onQuickAddTeacher: () -> Unit = {},
    onQuickAddParent: () -> Unit = {},
    onLoadSampleData: () -> Unit,
    onAddAnnouncement: (String, String, AnnouncementCategory, AudienceType, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    val role = profile.roleEnum
    val activeStudent = remember(students, profile.selectedStudentId) {
        students.firstOrNull { it.id == profile.selectedStudentId } ?: students.firstOrNull()
    }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showAllNotices by remember { mutableStateOf(false) }

    val attendanceRate = remember(attendance) {
        if (attendance.isEmpty()) 0
        else (attendance.count { it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE } * 100) / attendance.size
    }
    val pinnedBooks = remember(resources) { resources.count { it.offlinePinned } }
    val activeTasks = remember(assignments) { assignments.count { it.statusEnum == AssignmentStatus.ACTIVE } }
    val totalFees = remember(students) { students.sumOf { it.feeBalanceKes } }
    val visibleNotices = if (showAllNotices) announcements else announcements.take(3)

    val onHero = MaterialTheme.colorScheme.onPrimary
    val onHeroAction = MaterialTheme.colorScheme.onSecondary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Spacious Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                            )
                        )
                    )
            ) {
                if (!dataSaverEnabled) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_campus_1797759578203),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.10f,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${profile.schoolName} • ${profile.currentTerm}",
                            style = MaterialTheme.typography.labelMedium,
                            color = onHero.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = onHero.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clickable { onOpenSchoolSwitcher(0) }
                                .testTag("hero_school_switcher_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch school",
                                    tint = onHero,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = schoolWorkspace?.schoolCode?.ifBlank { profile.schoolCode }
                                        ?: profile.schoolCode.ifBlank { "Link School" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onHero,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (role) {
                            WorkspaceRole.PRINCIPAL -> "Principal's Hub"
                            WorkspaceRole.DEPUTY_PRINCIPAL_PRIMARY -> "Primary Wing Hub"
                            WorkspaceRole.DEPUTY_PRINCIPAL_JSS -> "Junior School Hub"
                            WorkspaceRole.DEPUTY_PRINCIPAL_SENIOR -> "Senior School Hub"
                            WorkspaceRole.BOM_MEMBER -> "Board of Management"
                            WorkspaceRole.PTA_MEMBER -> "PTA Liaison Hub"
                            WorkspaceRole.CEB_OFFICER -> "County Oversight"
                            WorkspaceRole.DEAN_OF_STUDENTS -> "Dean of Students"
                            WorkspaceRole.ICT_TEACHER -> "ICT Coordination"
                            WorkspaceRole.HOD_SENIOR_MASTER -> "Department Lead"
                            WorkspaceRole.SENIOR_TEACHER -> "Senior Teacher Hub"
                            WorkspaceRole.CLASS_TEACHER -> "Class Teacher Desk"
                            WorkspaceRole.TEACHER -> "Habari, ${profile.displayName.substringBefore(" ")}"
                            WorkspaceRole.ADMIN -> "School Admin Hub"
                            WorkspaceRole.PARENT -> "Child Progress"
                            WorkspaceRole.STUDENT -> "Habari, ${activeStudent?.fullName?.substringBefore(" ") ?: "Learner"}"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = onHero,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (profile.secondaryRoleEnums.isNotEmpty()) {
                            profile.combinedRoleSummary
                        } else {
                            "${profile.county} County • ${role.label}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = onHero.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                when {
                                    profile.effectiveCanEditAcademicRecords -> onOpenAssessments()
                                    profile.effectiveIsLearnerOrParentOnly -> onOpenReportCard(activeStudent?.id)
                                    else -> onOpenSyncCenter()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = onHeroAction
                            ),
                            modifier = Modifier.testTag("hero_primary_action")
                        ) {
                            Icon(
                                when {
                                    profile.effectiveCanEditAcademicRecords -> Icons.Rounded.Assessment
                                    profile.effectiveIsLearnerOrParentOnly -> Icons.Rounded.Description
                                    else -> Icons.Rounded.Gavel
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    profile.effectiveCanEditAcademicRecords -> "Assess Learner"
                                    profile.effectiveIsLearnerOrParentOnly -> "Report Card"
                                    else -> "School & Roles"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                when (role) {
                                    WorkspaceRole.STUDENT, WorkspaceRole.ICT_TEACHER -> onOpenLibrary()
                                    WorkspaceRole.BOM_MEMBER, WorkspaceRole.PTA_MEMBER, WorkspaceRole.CEB_OFFICER -> onOpenReportCard(activeStudent?.id)
                                    else -> onOpenAttendance()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, onHero.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = onHero)
                        ) {
                            Text(
                                when (role) {
                                    WorkspaceRole.STUDENT, WorkspaceRole.ICT_TEACHER -> "Textbooks"
                                    WorkspaceRole.BOM_MEMBER, WorkspaceRole.PTA_MEMBER, WorkspaceRole.CEB_OFFICER -> "Reports"
                                    else -> "Register"
                                }
                            )
                        }
                    }
                }
            }
        }

        // Pending join approval banner
        if (profile.pendingSchoolCode.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pending approval: ${profile.pendingSchoolCode}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "Waiting for Principal approval to access shared school records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        TextButton(onClick = onCancelPendingJoin) { Text("Cancel") }
                    }
                }
            }
        }

        // Empty workspace prompt (+ one-tap legacy import when inside an approved isolated school)
        if (students.isEmpty() && assessments.isEmpty()) {
            item {
                if (isApprovedInSchool) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Start ${schoolWorkspace?.schoolName ?: "Your School"}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Import your personal records into this isolated school workspace or enroll learners.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onImportLegacyRecords,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Import My Records")
                                }
                                OutlinedButton(
                                    onClick = onQuickAddStudent,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Student")
                                }
                            }
                        }
                    }
                } else {
                    EmptyStateCard(
                        title = "No CBC learners yet",
                        subtitle = "Load Kenyan CBC sample learners, strand assessments, attendance, and offline textbooks to start right away.",
                        actionLabel = "Load CBC Sample School",
                        onAction = onLoadSampleData,
                        icon = Icons.Rounded.Groups
                    )
                }
            }
        }

        // Clean 4-Tile Quick Actions Row
        item {
            val primaryTileLabel = when {
                profile.effectiveCanEditAcademicRecords -> "Assess"
                profile.effectiveIsLearnerOrParentOnly -> "Report"
                else -> "School"
            }
            val primaryTileIcon = when {
                profile.effectiveCanEditAcademicRecords -> Icons.Rounded.Assessment
                profile.effectiveIsLearnerOrParentOnly -> Icons.Rounded.Description
                else -> Icons.Rounded.Gavel
            }
            val primaryTileAction: () -> Unit = when {
                profile.effectiveCanEditAcademicRecords -> onOpenAssessments
                profile.effectiveIsLearnerOrParentOnly -> ({ onOpenReportCard(activeStudent?.id) })
                else -> onOpenSyncCenter
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = primaryTileIcon,
                    label = primaryTileLabel,
                    onClick = primaryTileAction,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_action_primary"
                )
                QuickActionTile(
                    icon = Icons.Rounded.FactCheck,
                    label = "Register",
                    onClick = onOpenAttendance,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_action_register"
                )
                QuickActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Assistant",
                    onClick = onOpenAssistant,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    testTag = "open_ai_assistant_card"
                )
                QuickActionTile(
                    icon = Icons.Rounded.MenuBook,
                    label = "Library",
                    onClick = onOpenLibrary,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_action_library"
                )
            }
        }

        // Staffroom Hub & Parent SMS Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable(onClick = onOpenStaffroomHub)
                        .testTag("open_staffroom_hub_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (pendingJoinCount > 0) "Staffroom ($pendingJoinCount)" else "Staffroom",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clickable(onClick = onOpenParentSms)
                        .testTag("open_parent_sms_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Parent SMS",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3-Way Quick-Add Card for Principal, Deputies, Admin & ICT Teacher
        if (profile.effectiveCanManageStudents) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Quick Add People",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onQuickAddStudent,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_quick_add_student")
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Student", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onQuickAddTeacher,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_quick_add_teacher")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Teacher", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onQuickAddParent,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_quick_add_parent")
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Parent", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Parent / Student active learner selector
        if (profile.effectiveIsLearnerOrParentOnly && students.isNotEmpty()) {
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

        // Airy 2-Card Primary KPI Row + Slim Secondary Glance Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (role) {
                    WorkspaceRole.PRINCIPAL,
                    WorkspaceRole.DEPUTY_PRINCIPAL_PRIMARY,
                    WorkspaceRole.DEPUTY_PRINCIPAL_JSS,
                    WorkspaceRole.DEPUTY_PRINCIPAL_SENIOR,
                    WorkspaceRole.ADMIN -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Learners",
                                value = "${students.size}",
                                subtitle = profile.schoolCategoryEnum.shortLabel,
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
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.Assessment,
                            leftLabel = "${assessments.size} CBC logs",
                            rightIcon = Icons.Rounded.Payments,
                            rightLabel = formatKes(totalFees),
                            onLeftClick = onOpenAssessments,
                            onRightClick = onOpenSyncCenter
                        )
                    }
                    WorkspaceRole.BOM_MEMBER,
                    WorkspaceRole.PTA_MEMBER,
                    WorkspaceRole.CEB_OFFICER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Enrollment",
                                value = "${students.size}",
                                subtitle = profile.schoolCategoryEnum.shortLabel,
                                icon = Icons.Rounded.Groups,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenSyncCenter
                            )
                            MetricCard(
                                title = "Attendance",
                                value = "$attendanceRate%",
                                subtitle = "Compliance rate",
                                icon = Icons.Rounded.FactCheck,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                        }
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.Gavel,
                            leftLabel = "9 BOM seats",
                            rightIcon = Icons.Rounded.Payments,
                            rightLabel = formatKes(totalFees),
                            onLeftClick = onOpenSyncCenter,
                            onRightClick = onOpenSyncCenter
                        )
                    }
                    WorkspaceRole.ICT_TEACHER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Learners",
                                value = "${students.size}",
                                subtitle = "Roster editable",
                                icon = Icons.Rounded.Groups,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenSyncCenter
                            )
                            MetricCard(
                                title = "Pinned Books",
                                value = "$pinnedBooks",
                                subtitle = "Offline ready",
                                icon = Icons.Rounded.MenuBook,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenLibrary
                            )
                        }
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.Computer,
                            leftLabel = "${resources.size} digital assets",
                            rightIcon = Icons.Rounded.Assessment,
                            rightLabel = if (dataSaverEnabled) "Data Saver ON" else "${assessments.size} logs",
                            onLeftClick = onOpenLibrary,
                            onRightClick = onOpenSyncCenter
                        )
                    }
                    WorkspaceRole.DEAN_OF_STUDENTS -> {
                        val jssCount = students.count { it.gradeLevel in listOf("Grade 7", "Grade 8", "Grade 9") }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Attendance",
                                value = "$attendanceRate%",
                                subtitle = "Welfare pulse",
                                icon = Icons.Rounded.FactCheck,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                            MetricCard(
                                title = "G9→G10",
                                value = "$jssCount",
                                subtitle = "Pathway advisees",
                                icon = Icons.Rounded.Psychology,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssessments
                            )
                        }
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.Assessment,
                            leftLabel = "${assessments.size} profiles",
                            rightIcon = Icons.Rounded.AssignmentTurnedIn,
                            rightLabel = "$activeTasks open tasks",
                            onLeftClick = onOpenAssessments,
                            onRightClick = onOpenAssignments
                        )
                    }
                    WorkspaceRole.HOD_SENIOR_MASTER,
                    WorkspaceRole.SENIOR_TEACHER,
                    WorkspaceRole.CLASS_TEACHER,
                    WorkspaceRole.TEACHER -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Evaluations",
                                value = "${assessments.size}",
                                subtitle = "${CbcCurriculum.learningAreas.size} learning areas",
                                icon = Icons.Rounded.Assessment,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAssessments
                            )
                            MetricCard(
                                title = "Attendance",
                                value = "$attendanceRate%",
                                subtitle = "Digital register",
                                icon = Icons.Rounded.FactCheck,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAttendance
                            )
                        }
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.AssignmentTurnedIn,
                            leftLabel = "$activeTasks open tasks",
                            rightIcon = Icons.Rounded.MenuBook,
                            rightLabel = "$pinnedBooks offline books",
                            onLeftClick = onOpenAssignments,
                            onRightClick = onOpenLibrary
                        )
                    }
                    WorkspaceRole.PARENT, WorkspaceRole.STUDENT -> {
                        val childAssessments = assessments.filter { it.studentId == activeStudent?.id }
                        val childAttendance = attendance.filter { it.studentId == activeStudent?.id }
                        val childPresent = childAttendance.count {
                            it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.LATE
                        }
                        val childRate = if (childAttendance.isEmpty()) 0 else (childPresent * 100) / childAttendance.size
                        val overall = CbcCurriculum.aggregateLevel(childAssessments)

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(
                                title = "Overall CBC",
                                value = overall.code,
                                subtitle = overall.shortTitle,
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
                        GlanceSummaryStrip(
                            leftIcon = Icons.Rounded.AssignmentTurnedIn,
                            leftLabel = "$activeTasks due tasks",
                            rightIcon = if (role == WorkspaceRole.PARENT) Icons.Rounded.Payments else Icons.Rounded.MenuBook,
                            rightLabel = if (role == WorkspaceRole.PARENT) formatKes(activeStudent?.feeBalanceKes ?: 0L) else "$pinnedBooks pinned books",
                            onLeftClick = onOpenAssignments,
                            onRightClick = { if (role == WorkspaceRole.STUDENT) onOpenLibrary() }
                        )
                    }
                }
            }
        }

        // CBC Competency Distribution Card
        item {
            val targetAssessments = if (profile.effectiveIsLearnerOrParentOnly) {
                assessments.filter { it.studentId == activeStudent?.id }
            } else assessments

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (profile.effectiveIsLearnerOrParentOnly) {
                                    "${activeStudent?.fullName?.substringBefore(" ") ?: "Learner"}'s Mastery"
                                } else {
                                    "CBC Competency Pulse"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${targetAssessments.size} evaluations • ${profile.currentTerm}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (targetAssessments.isNotEmpty()) {
                            CbcLevelBadge(level = CbcCurriculum.aggregateLevel(targetAssessments))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    CompetencyDistributionBar(assessments = targetAssessments)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickPillAction(
                            icon = Icons.Rounded.Description,
                            label = "Report Card",
                            onClick = { onOpenReportCard(activeStudent?.id) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickPillAction(
                            icon = Icons.Rounded.MenuBook,
                            label = "Library",
                            onClick = onOpenLibrary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Sleek 1-Row BOM Reference Banner
        if (profile.effectiveCanViewGovernance) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSyncCenter)
                        .testTag("bom_snapshot_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "9-Member BOM Governance",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Basic Education Act, 2026 • Tap to review",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open governance details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Senior School 3 CBC Pathways Snapshot
        if (profile.schoolCategoryEnum == SchoolCategory.SENIOR_SECONDARY) {
            item {
                SectionHeader(
                    title = "Senior Pathways (G10–G12)",
                    actionLabel = "Details",
                    onAction = onOpenSyncCenter
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CbcCurriculum.seniorPathways.forEach { pathway ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(214.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Workspaces,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(pathway.name, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    pathway.tracks.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Child Attendance (for Parent/Student)
        if (profile.effectiveIsLearnerOrParentOnly && activeStudent != null) {
            val childAttendance = attendance.filter { it.studentId == activeStudent.id }.take(3)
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
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Today's Timetable Preview (Teachers / Student)
        if (role in setOf(
                WorkspaceRole.TEACHER,
                WorkspaceRole.CLASS_TEACHER,
                WorkspaceRole.SENIOR_TEACHER,
                WorkspaceRole.ICT_TEACHER,
                WorkspaceRole.HOD_SENIOR_MASTER,
                WorkspaceRole.STUDENT
            )
        ) {
            item {
                SectionHeader(title = "Today's Timetable")
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CbcCurriculum.todayTimetable.forEach { slot ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(196.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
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
                                Spacer(Modifier.height(8.dp))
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

        // School Notices (clean top 3 with Show All toggle)
        item {
            SectionHeader(
                title = "School Notices",
                actionLabel = if (profile.effectiveCanEditAcademicRecords) "Post Notice" else null,
                onAction = if (profile.effectiveCanEditAcademicRecords) ({ showAnnouncementDialog = true }) else null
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
            items(visibleNotices, key = { it.id }) { notice ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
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
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (profile.effectiveCanEditAcademicRecords) {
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
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Posted by ${notice.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (announcements.size > 3) {
                item {
                    TextButton(
                        onClick = { showAllNotices = !showAllNotices },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_all_notices")
                    ) {
                        Text(if (showAllNotices) "Show fewer notices" else "Show all ${announcements.size} notices")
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
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    testTag: String = ""
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlanceSummaryStrip(
    leftIcon: ImageVector,
    leftLabel: String,
    rightIcon: ImageVector,
    rightLabel: String,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLeftClick)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(leftIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    leftLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRightClick)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(rightIcon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    rightLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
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
