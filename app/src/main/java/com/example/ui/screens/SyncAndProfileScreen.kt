package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.DirectoryEntryType
import com.example.data.model.RoleCategory
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolIdentity
import com.example.data.model.SchoolWorkspace
import com.example.data.model.Student
import com.example.data.model.SyncMetadata
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.auth.roleIconFor
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThemeControlsCard
import com.example.ui.components.formatKes
import com.example.ui.theme.ColorPalettePreset
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSectionTab(val label: String, val tag: String) {
    SYNC_THEME("Theme & Sync", "settings_tab_theme_sync"),
    ROLES_SCHOOL("Roles & School", "settings_tab_roles_school"),
    ROSTER("Roster", "settings_tab_roster")
}

private enum class RosterFilter(val label: String) {
    STUDENTS("Students"),
    TEACHERS("Teachers"),
    PARENTS("Parents")
}

@Composable
fun SyncAndProfileScreen(
    profile: UserProfile,
    students: List<Student>,
    directory: List<SchoolDirectoryEntry> = emptyList(),
    schoolWorkspace: SchoolWorkspace? = null,
    isApprovedInSchool: Boolean = false,
    isSchoolAdmin: Boolean = false,
    pendingJoinCount: Int = 0,
    syncMetadata: SyncMetadata,
    dataSaverEnabled: Boolean,
    lastSyncedEpochMs: Long,
    pinnedBooksCount: Int,
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    rainbowAutoShift: Boolean = true,
    rainbowHue: Float = 200f,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    onToggleRainbowAutoShift: (Boolean) -> Unit = {},
    onRainbowHueChange: (Float) -> Unit = {},
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onSwitchRole: (WorkspaceRole) -> Unit,
    onToggleSecondaryRole: (WorkspaceRole) -> Unit,
    onUpdateSchoolCategory: (SchoolCategory) -> Unit,
    onUpdateContact: (String, String) -> Unit,
    onChangeTerm: (String) -> Unit,
    onOpenSchoolSwitcher: (Int) -> Unit = {},
    onOpenStaffroomHub: () -> Unit = {},
    onUpdateJoinPolicy: (Boolean) -> Unit = {},
    onImportLegacyRecords: () -> Unit = {},
    onAddStudent: (String, String, String, String, String, String, String, Long, String, () -> Unit) -> Unit,
    onDeleteStudent: (String, String) -> Unit,
    onOpenAddDirectory: (DirectoryEntryType) -> Unit = {},
    onDeleteDirectoryEntry: (String, String) -> Unit = { _, _ -> },
    onLoadSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }
    var activeTab by remember { mutableStateOf(SettingsSectionTab.SYNC_THEME) }
    var rosterFilter by remember { mutableStateOf(RosterFilter.STUDENTS) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var activeRoleCategory by remember(profile.roleEnum) { mutableStateOf(profile.roleEnum.category) }
    var showBomSeats by remember { mutableStateOf(false) }
    var phoneDraft by remember(profile.contactPhone) { mutableStateOf(profile.contactPhone) }
    var emailDraft by remember(profile.contactEmail) { mutableStateOf(profile.contactEmail) }

    val formattedSync = remember(lastSyncedEpochMs) {
        if (lastSyncedEpochMs == 0L) "Automatic real-time cache active"
        else "Last synced ${SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastSyncedEpochMs))}"
    }

    val rolesInCategory = remember(activeRoleCategory) {
        WorkspaceRole.entries.filter { it.category == activeRoleCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("sync_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings & School", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${profile.schoolName} • ${profile.county} County",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Clean 3-Tab Segmented Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsSectionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { activeTab = tab }
                            .testTag(tab.tag)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = if (tab == SettingsSectionTab.ROSTER) "Roster (${students.size})" else tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            SettingsSectionTab.SYNC_THEME -> {
                // Appearance & Color Themes Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Appearance & Colors", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Night Mode, Light Mode, or System colors",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ThemeControlsCard(
                                themeMode = themeMode,
                                colorPalette = colorPalette,
                                onSelectThemeMode = onSelectThemeMode,
                                onSelectPalette = onSelectPalette,
                                rainbowAutoShift = rainbowAutoShift,
                                rainbowHue = rainbowHue,
                                onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                                onRainbowHueChange = onRainbowHueChange
                            )
                        }
                    }
                }

                // Rural Offline Sync Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            if (!dataSaverEnabled) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_rural_sync_1797759578196),
                                    contentDescription = "Rural solar school and offline sync illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                                )
                            }
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when {
                                            !syncMetadata.isOnline -> Icons.Rounded.CloudOff
                                            syncMetadata.hasPendingWrites -> Icons.Rounded.CloudSync
                                            else -> Icons.Rounded.CloudDone
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                !syncMetadata.isOnline -> "Offline Mode Active"
                                                syncMetadata.hasPendingWrites -> "Syncing ${syncMetadata.pendingCount} updates…"
                                                else -> "Connected & Synced"
                                            },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            formattedSync,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    "100 MB offline cache active. Grades, registers, and $pinnedBooksCount pinned books stay available offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Rural Data-Saver Mode", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Hide decorative banners to save bandwidth",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = dataSaverEnabled,
                                        onCheckedChange = onToggleDataSaver,
                                        modifier = Modifier.testTag("data_saver_switch")
                                    )
                                }
                                Button(
                                    onClick = onSyncNow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("sync_now_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sync Pending Changes")
                                }
                            }
                        }
                    }
                }

                // Sign Out
                item {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            SettingsSectionTab.ROLES_SCHOOL -> {
                // Multi-School Isolation & Live Workspace Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isApprovedInSchool) "ISOLATED SCHOOL WORKSPACE" else "PERSONAL WORKSPACE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        schoolWorkspace?.schoolCode?.ifBlank { profile.schoolCode }
                                            ?: profile.schoolCode.ifBlank { "No school code linked" },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val userHandle = remember(profile.displayName, profile.schoolName) {
                                        SchoolIdentity.generateUserHandle(profile.displayName, profile.schoolName)
                                    }
                                    Text(
                                        text = "In-app handle: $userHandle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        if (isApprovedInSchool) "${schoolWorkspace?.memberUids?.size ?: 1} approved staff • ${profile.joinedSchoolCodes.size} linked school(s)"
                                        else "Create or join your school so learners and chat stay separated per school.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenSchoolSwitcher(0) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_switch_school_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Switch / Join", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenStaffroomHub,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (pendingJoinCount > 0) "Staff ($pendingJoinCount)" else "Staffroom", maxLines = 1)
                                }
                            }
                            if (isApprovedInSchool) {
                                OutlinedButton(
                                    onClick = onImportLegacyRecords,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Personal Records Into This School")
                                }
                            }
                            if (isSchoolAdmin && schoolWorkspace != null) {
                                val approvalOn = schoolWorkspace.joinPolicy != "OPEN"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (approvalOn) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Require Principal Approval", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            if (approvalOn) "New staff wait in the Requests tab before seeing records"
                                            else "Anyone with the school code joins immediately",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = approvalOn,
                                        onCheckedChange = onUpdateJoinPolicy
                                    )
                                }
                            }
                        }
                    }
                }

                // School Registration Category (Basic Education Act, 2026)
                item {
                    SectionHeader(title = "School Category (2026 Act)")
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SchoolCategory.entries.forEach { category ->
                            val selected = profile.schoolCategoryEnum == category
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSchoolCategory(category) }
                                    .testTag("switch_school_${category.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (category == SchoolCategory.COMPREHENSIVE) {
                                            Icons.Rounded.AccountBalance
                                        } else {
                                            Icons.Rounded.Workspaces
                                        },
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${category.label} • ${category.gradeRange}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            category.structureSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Registered type",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Senior School Pathways Breakdown
                if (profile.schoolCategoryEnum == SchoolCategory.SENIOR_SECONDARY) {
                    item {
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
                                Text(
                                    "Senior School CBC Pathways",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                CbcCurriculum.seniorPathways.forEach { pathway ->
                                    Column {
                                        Text(
                                            pathway.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            pathway.tracks.joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Academic Term
                item {
                    SectionHeader(title = "Active CBC Term")
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CbcCurriculum.terms.forEach { term ->
                            FilterChip(
                                selected = profile.currentTerm == term,
                                onClick = { onChangeTerm(term) },
                                label = { Text("$term ${profile.academicYear}") }
                            )
                        }
                    }
                }

                // Grouped Primary Role Switcher
                item {
                    SectionHeader(title = "Primary Role")
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoleCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = activeRoleCategory == cat,
                                    onClick = { activeRoleCategory = cat },
                                    label = {
                                        Text(
                                            when (cat) {
                                                RoleCategory.EXECUTIVE -> "Leadership"
                                                RoleCategory.GOVERNANCE -> "BOM / PTA / CEB"
                                                RoleCategory.ACADEMIC_PASTORAL -> "Teachers & Dean"
                                                RoleCategory.COMMUNITY -> "Admin / Family"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("role_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                        rolesInCategory.forEach { role ->
                            val selected = profile.roleEnum == role
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSwitchRole(role) }
                                    .testTag("switch_role_${role.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = roleIconFor(role),
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(role.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            role.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            role.duties,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Active role",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Additional / Dual Roles (Logical Combinations)
                if (profile.roleEnum.compatibleSecondaryRoles.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secondary_roles_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column {
                                    Text(
                                        "Additional / Dual Roles",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "Active: ${profile.combinedRoleSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    "Add logical duties held alongside ${profile.roleEnum.label}:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    profile.roleEnum.compatibleSecondaryRoles.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            pair.forEach { extraRole ->
                                                val isAssigned = extraRole in profile.secondaryRoleEnums
                                                FilterChip(
                                                    selected = isAssigned,
                                                    onClick = { onToggleSecondaryRole(extraRole) },
                                                    label = { Text(extraRole.label, maxLines = 1) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("secondary_role_${extraRole.name.lowercase()}")
                                                )
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Contact Phone & Alternate Email
                item {
                    SectionHeader(title = "Contact Details")
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Save your phone number (+254) and non-Gmail email (Yahoo, Outlook, or school domain).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = phoneDraft,
                                onValueChange = { phoneDraft = it.take(40) },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_phone_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = emailDraft,
                                onValueChange = { emailDraft = it.take(120) },
                                label = { Text("Alternate Email (non-Gmail supported)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_email_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = { onUpdateContact(phoneDraft.trim(), emailDraft.trim()) },
                                enabled = phoneDraft.trim() != profile.contactPhone || emailDraft.trim() != profile.contactEmail,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_contact_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save Contact Details")
                            }
                        }
                    }
                }

                // Expandable 9-Member BOM Reference Tracker
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bom_structure_card")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showBomSeats = !showBomSeats }
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "9-Member BOM Reference",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "Streamlined from 17 to 9 seats (2026 Act)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    if (showBomSeats) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showBomSeats) "Collapse BOM seats" else "Expand BOM seats"
                                )
                            }
                            AnimatedVisibility(visible = showBomSeats) {
                                Column(
                                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CbcCurriculum.bomSeats2026.forEach { seat ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        "${seat.seatNumber}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            seat.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            seat.countLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                    }
                                                    Text(
                                                        seat.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
            }

            SettingsSectionTab.ROSTER -> {
                val teacherEntries = directory.filter { it.typeEnum == DirectoryEntryType.TEACHER }
                val parentEntries = directory.filter { it.typeEnum == DirectoryEntryType.PARENT }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RosterFilter.entries.forEach { rf ->
                            val count = when (rf) {
                                RosterFilter.STUDENTS -> students.size
                                RosterFilter.TEACHERS -> teacherEntries.size
                                RosterFilter.PARENTS -> parentEntries.size
                            }
                            FilterChip(
                                selected = rosterFilter == rf,
                                onClick = { rosterFilter = rf },
                                label = { Text("${rf.label} ($count)") },
                                modifier = Modifier.testTag("roster_filter_${rf.name.lowercase()}")
                            )
                        }
                    }
                }

                if (profile.hasRole(WorkspaceRole.ICT_TEACHER)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "ICT Teacher privileges active: you can add and remove students, teachers, and parents.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                when (rosterFilter) {
                    RosterFilter.STUDENTS -> {
                        item {
                            SectionHeader(
                                title = "Students (${students.size})",
                                actionLabel = if (profile.effectiveCanManageStudents) "Add Student" else null,
                                onAction = if (profile.effectiveCanManageStudents) ({ showAddStudentDialog = true }) else null
                            )
                        }
                        if (students.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text("No learners enrolled yet", style = MaterialTheme.typography.titleMedium)
                                        OutlinedButton(
                                            onClick = onLoadSampleData,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Load CBC Starter School Data")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(students, key = { it.id }) { s ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(s.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${s.gradeLevel} ${s.stream} • ${s.upiNumber}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                "${s.parentName} • ${formatKes(s.feeBalanceKes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (profile.effectiveCanManageStudents) {
                                            IconButton(
                                                onClick = { onDeleteStudent(s.id, s.fullName) },
                                                modifier = Modifier.testTag("delete_student_${s.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove learner",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RosterFilter.TEACHERS, RosterFilter.PARENTS -> {
                        val entryType = if (rosterFilter == RosterFilter.TEACHERS) DirectoryEntryType.TEACHER else DirectoryEntryType.PARENT
                        val list = if (entryType == DirectoryEntryType.TEACHER) teacherEntries else parentEntries
                        item {
                            SectionHeader(
                                title = "${rosterFilter.label} (${list.size})",
                                actionLabel = if (profile.effectiveCanManageStudents) "Add ${entryType.label.substringBefore(" ")}" else null,
                                onAction = if (profile.effectiveCanManageStudents) ({ onOpenAddDirectory(entryType) }) else null
                            )
                        }
                        if (list.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.GroupAdd,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text("No ${rosterFilter.label.lowercase()} listed yet", style = MaterialTheme.typography.titleMedium)
                                        if (profile.effectiveCanManageStudents) {
                                            Button(
                                                onClick = { onOpenAddDirectory(entryType) },
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("Add ${entryType.label.substringBefore(" ")}")
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(list, key = { it.id }) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(entry.fullName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${entry.roleOrRelation} • ${entry.assignment}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (entry.contactPhone.isNotBlank() || entry.contactEmail.isNotBlank()) {
                                                Text(
                                                    listOf(entry.contactPhone, entry.contactEmail)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (profile.effectiveCanManageStudents) {
                                            IconButton(
                                                onClick = { onDeleteDirectoryEntry(entry.id, entry.fullName) }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove ${entry.fullName}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }

    if (showAddStudentDialog) {
        AddStudentDialog(
            schoolCategory = profile.schoolCategoryEnum,
            onDismiss = { showAddStudentDialog = false },
            onAdd = { name, upi, grade, stream, parentName, parentPhone, fee, gender ->
                onAddStudent(
                    name, upi, grade, stream, CbcCurriculum.pathwayForGrade(grade), parentName, parentPhone, fee, gender
                ) {
                    showAddStudentDialog = false
                }
            }
        )
    }
}

@Composable
private fun AddStudentDialog(
    schoolCategory: SchoolCategory,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, Long, String) -> Unit
) {
    val gradeOptions = remember(schoolCategory) { CbcCurriculum.gradeLevelsFor(schoolCategory) }
    var name by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }
    var grade by remember {
        mutableStateOf(
            if (schoolCategory == SchoolCategory.SENIOR_SECONDARY) "Grade 10" else "Grade 7"
        )
    }
    var stream by remember { mutableStateOf("East") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("+254 7") }
    var feeText by remember { mutableStateOf("0") }
    var gender by remember { mutableStateOf("F") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll ${schoolCategory.shortLabel} Learner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("NEMIS UPI (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gradeOptions.forEach { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = { grade = g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(value = stream, onValueChange = { stream = it }, label = { Text("Stream") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent / Guardian Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Guardian Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() } },
                    label = { Text("Fee Balance (KES)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == "F", onClick = { gender = "F" }, label = { Text("Female") })
                    FilterChip(selected = gender == "M", onClick = { gender = "M" }, label = { Text("Male") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, upi, grade, stream, parentName, parentPhone, feeText.toLongOrNull() ?: 0L, gender) },
                enabled = name.trim().length >= 2
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Enroll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
