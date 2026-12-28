package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SchoolIdentity
import com.example.data.model.SyncMetadata
import com.example.data.model.UserProfile
import com.example.ui.theme.ColorPalettePreset
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsDrawerSheet(
    profile: UserProfile,
    syncMetadata: SyncMetadata,
    dataSaverEnabled: Boolean,
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    rainbowAutoShift: Boolean,
    rainbowHue: Float,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    onToggleRainbowAutoShift: (Boolean) -> Unit,
    onRainbowHueChange: (Float) -> Unit,
    onOpenSchoolSwitcher: () -> Unit,
    onOpenStaffroomHub: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onRequestSignOut: () -> Unit,
    isTasksSelected: Boolean = false,
    isLibrarySelected: Boolean = false,
    activeTasksCount: Int = 0,
    pinnedBooksCount: Int = 0,
    onOpenTasks: () -> Unit = {},
    onOpenLibrary: () -> Unit = {}
) {
    val userHandle = SchoolIdentity.generateUserHandle(profile.displayName, profile.schoolName)
    val syncSubtitle = when {
        !syncMetadata.isOnline -> "Offline mode • auto-sync queued"
        syncMetadata.hasPendingWrites -> "Syncing ${syncMetadata.pendingCount} updates…"
        dataSaverEnabled -> "Connected • Data Saver on"
        else -> "Connected & synced"
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        windowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.widthIn(max = 312.dp)
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Identity Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.elimuhub_logo_mark),
                            contentDescription = "ElimuHub logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName.ifBlank { "ElimuHub Educator" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${profile.schoolName} • ${profile.county}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userHandle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable middle: Classroom + Appearance + Quick School Links
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "CLASSROOM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    DrawerLinkRow(
                        icon = Icons.Rounded.Assignment,
                        title = "Tasks",
                        subtitle = if (activeTasksCount > 0) {
                            "$activeTasksCount active ${if (activeTasksCount == 1) "task" else "tasks"}"
                        } else {
                            "Assignments & homework"
                        },
                        selected = isTasksSelected,
                        onClick = onOpenTasks,
                        testTag = "drawer_tasks"
                    )
                    DrawerLinkRow(
                        icon = Icons.Rounded.MenuBook,
                        title = "Library",
                        subtitle = if (pinnedBooksCount > 0) {
                            "$pinnedBooksCount ${if (pinnedBooksCount == 1) "book" else "books"} saved offline"
                        } else {
                            "Digital textbooks & readers"
                        },
                        selected = isLibrarySelected,
                        onClick = onOpenLibrary,
                        testTag = "drawer_library"
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "APPEARANCE & PERSONALIZATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "WORKSPACE & SCHOOL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    DrawerLinkRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Switch / Join School",
                        subtitle = if (profile.schoolCode.isNotBlank()) "Code: ${profile.schoolCode}" else "Link your school",
                        onClick = onOpenSchoolSwitcher,
                        testTag = "drawer_switch_school"
                    )
                    DrawerLinkRow(
                        icon = Icons.Rounded.Forum,
                        title = "Staffroom Hub",
                        subtitle = "Staff notes & school updates",
                        onClick = onOpenStaffroomHub,
                        testTag = "drawer_staffroom"
                    )
                    DrawerLinkRow(
                        icon = Icons.Rounded.ManageAccounts,
                        title = "Roles, Roster & Settings",
                        subtitle = "Manage staff, parents, learners & term",
                        onClick = onOpenFullSettings,
                        testTag = "drawer_full_settings"
                    )
                    DrawerLinkRow(
                        icon = when {
                            !syncMetadata.isOnline -> Icons.Rounded.CloudOff
                            syncMetadata.hasPendingWrites -> Icons.Rounded.CloudSync
                            else -> Icons.Rounded.CloudDone
                        },
                        title = "Sync & Data Saver",
                        subtitle = syncSubtitle,
                        onClick = onOpenFullSettings,
                        testTag = "drawer_sync_settings"
                    )
                }
            }

            // Pinned Sign Out Footer (always visible, never scrolls away)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                OutlinedButton(
                    onClick = onRequestSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("drawer_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    selected: Boolean = false
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val iconTint = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val titleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subtitleColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun SignOutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Sign out of ElimuHub?") },
        text = {
            Text("Your offline classroom data stays safely cached on this device and syncs when you sign back in.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_sign_out_button")
            ) {
                Text("Sign Out")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_sign_out_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
