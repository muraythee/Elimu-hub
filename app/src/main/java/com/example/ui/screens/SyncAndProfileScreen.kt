package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.Student
import com.example.data.model.SyncMetadata
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatKes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncAndProfileScreen(
    profile: UserProfile,
    students: List<Student>,
    syncMetadata: SyncMetadata,
    dataSaverEnabled: Boolean,
    lastSyncedEpochMs: Long,
    pinnedBooksCount: Int,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onSwitchRole: (WorkspaceRole) -> Unit,
    onChangeTerm: (String) -> Unit,
    onAddStudent: (String, String, String, String, String, String, String, Long, String, () -> Unit) -> Unit,
    onDeleteStudent: (String, String) -> Unit,
    onLoadSampleData: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }
    var showAddStudentDialog by remember { mutableStateOf(false) }

    val formattedSync = remember(lastSyncedEpochMs) {
        if (lastSyncedEpochMs == 0L) "Automatic real-time cache active"
        else "Last synced ${SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastSyncedEpochMs))}"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("sync_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Sync, Roles & School", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${profile.schoolName} • ${profile.county} County",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Rural Offline Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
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
                                .height(132.dp)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        )
                    }
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        !syncMetadata.isOnline -> "Offline Mode Active"
                                        syncMetadata.hasPendingWrites -> "Syncing ${syncMetadata.pendingCount} local updates..."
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
                            "100 MB persistent local storage is active. Grades, attendance, and $pinnedBooksCount pinned textbooks remain available with zero connectivity.",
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
                                .testTag("sync_now_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Pending Changes Now")
                        }
                    }
                }
            }
        }

        // Role Portal Switcher
        item {
            SectionHeader(title = "Role-Based Portal Access")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceRole.entries.forEach { role ->
                    val selected = profile.roleEnum == role
                    Surface(
                        shape = RoundedCornerShape(16.dp),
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
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(role.label, style = MaterialTheme.typography.titleSmall)
                                Text(role.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Active role", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Academic Term Selector
        item {
            SectionHeader(title = "Active CBC Term")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CbcCurriculum.terms.forEach { term ->
                    FilterChip(
                        selected = profile.currentTerm == term,
                        onClick = { onChangeTerm(term) },
                        label = { Text("$term ${profile.academicYear}") }
                    )
                }
            }
        }

        // Learner Directory Management
        item {
            SectionHeader(
                title = "Learner Roster (${students.size})",
                actionLabel = if (profile.roleEnum.canEditAcademicRecords) "Add Learner" else null,
                onAction = if (profile.roleEnum.canEditAcademicRecords) ({ showAddStudentDialog = true }) else null
            )
        }

        if (students.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = onLoadSampleData,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Load CBC Starter School Data")
                }
            }
        } else {
            items(students, key = { it.id }) { s ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${s.gradeLevel} ${s.stream} • ${s.upiNumber} • ${s.pathway}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Guardian: ${s.parentName} • Balance: ${formatKes(s.feeBalanceKes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (profile.roleEnum.canManageSchool) {
                            IconButton(onClick = { onDeleteStudent(s.id, s.fullName) }) {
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

        // Sign Out
        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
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

    if (showAddStudentDialog) {
        AddStudentDialog(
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
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, Long, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("Grade 7") }
    var stream by remember { mutableStateOf("East") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("+254 7") }
    var feeText by remember { mutableStateOf("0") }
    var gender by remember { mutableStateOf("F") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll CBC Learner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("NEMIS UPI (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stream, onValueChange = { stream = it }, label = { Text("Stream") }, singleLine = true, modifier = Modifier.weight(1f))
                }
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
