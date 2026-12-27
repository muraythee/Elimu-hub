package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.firebase.SchoolRepository
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolWorkspace
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole

@Composable
fun SchoolSwitcherDialog(
    profile: UserProfile,
    activeSchool: SchoolWorkspace?,
    lookupResult: Result<SchoolWorkspace?>?,
    isBusy: Boolean,
    initialTab: Int = 0,
    onLookup: (String) -> Unit,
    onClearLookup: () -> Unit,
    onSwitchSchool: (String) -> Unit,
    onRequestJoin: (code: String, role: WorkspaceRole, note: String) -> Unit,
    onCancelPending: () -> Unit,
    onCreateSchool: (code: String, name: String, county: String, category: SchoolCategory, requireApproval: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Switch", "Join", "Create")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schools & Workspaces") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = {
                                selectedTab = idx
                                onClearLookup()
                            },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("school_tab_${label.lowercase()}")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> SwitchSchoolTab(
                        profile = profile,
                        activeSchool = activeSchool,
                        isBusy = isBusy,
                        onSwitch = onSwitchSchool,
                        onCancelPending = onCancelPending,
                        onGoJoin = { selectedTab = 1 },
                        onGoCreate = { selectedTab = 2 }
                    )
                    1 -> JoinSchoolTab(
                        profile = profile,
                        lookupResult = lookupResult,
                        isBusy = isBusy,
                        onLookup = onLookup,
                        onRequestJoin = onRequestJoin
                    )
                    else -> CreateSchoolTab(
                        profile = profile,
                        isBusy = isBusy,
                        onCreate = onCreateSchool
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun SwitchSchoolTab(
    profile: UserProfile,
    activeSchool: SchoolWorkspace?,
    isBusy: Boolean,
    onSwitch: (String) -> Unit,
    onCancelPending: () -> Unit,
    onGoJoin: () -> Unit,
    onGoCreate: () -> Unit
) {
    val codes = profile.joinedSchoolCodes.distinct()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (profile.pendingSchoolCode.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Pending: ${profile.pendingSchoolCode}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            "Waiting for Principal approval",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    TextButton(onClick = onCancelPending) { Text("Cancel") }
                }
            }
        }

        if (codes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "No linked isolated school yet",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "Create your school workspace to isolate learners, attendance, and staffroom chat—or join your school using its code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onGoJoin, modifier = Modifier.weight(1f)) {
                            Text("Join Code")
                        }
                        Button(onClick = onGoCreate, modifier = Modifier.weight(1f)) {
                            Text("Create")
                        }
                    }
                }
            }
        } else {
            Text(
                "Approved schools linked to your account:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            codes.forEach { code ->
                val isActive = activeSchool?.schoolCode == code || profile.schoolCode == code
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isActive && !isBusy) { onSwitch(code) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = code,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isActive) {
                                    activeSchool?.schoolName?.ifBlank { profile.schoolName } ?: "Active workspace"
                                } else "Tap to switch active school",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActive) {
                            Text(
                                "Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinSchoolTab(
    profile: UserProfile,
    lookupResult: Result<SchoolWorkspace?>?,
    isBusy: Boolean,
    onLookup: (String) -> Unit,
    onRequestJoin: (code: String, role: WorkspaceRole, note: String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(profile.roleEnum) }
    var note by remember { mutableStateOf("") }
    val normalized = SchoolRepository.normalizeSchoolCode(codeInput)
    val roleChoices = remember {
        listOf(
            WorkspaceRole.TEACHER,
            WorkspaceRole.CLASS_TEACHER,
            WorkspaceRole.ICT_TEACHER,
            WorkspaceRole.DEPUTY_PRINCIPAL_PRIMARY,
            WorkspaceRole.DEPUTY_PRINCIPAL_JSS,
            WorkspaceRole.DEPUTY_PRINCIPAL_SENIOR,
            WorkspaceRole.HOD_SENIOR_MASTER,
            WorkspaceRole.PRINCIPAL,
            WorkspaceRole.PARENT
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Search a School Code to confirm the school name before sending your join request.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it.take(40) },
                label = { Text("School Code") },
                placeholder = { Text("e.g. RV-2041") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("join_lookup_code_input")
            )
            OutlinedButton(
                onClick = { onLookup(normalized) },
                enabled = normalized.length >= 3 && !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Find school", modifier = Modifier.size(18.dp))
            }
        }

        if (isBusy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        lookupResult?.onSuccess { ws ->
            if (ws == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No school found with code $normalized. Double-check the code or switch to Create.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                val requiresApproval = ws.joinPolicy != "OPEN"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (requiresApproval) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                ws.schoolName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "${ws.county} County • ${ws.categoryEnum.shortLabel} • ${ws.schoolCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (requiresApproval) "Principal approval required to view records"
                            else "Open join — instant access to this school",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text("Requested Role", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roleChoices.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.shortBadge) }
                        )
                    }
                }

                if (requiresApproval) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(160) },
                        label = { Text("Note for Principal (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = { onRequestJoin(ws.schoolCode, selectedRole, note) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_join_school_button")
                ) {
                    Text(if (requiresApproval) "Request to Join ${ws.schoolCode}" else "Join ${ws.schoolCode}")
                }
            }
        }?.onFailure { err ->
            Text(
                err.message ?: "Lookup failed. Try again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CreateSchoolTab(
    profile: UserProfile,
    isBusy: Boolean,
    onCreate: (code: String, name: String, county: String, category: SchoolCategory, requireApproval: Boolean) -> Unit
) {
    var code by remember { mutableStateOf(SchoolRepository.normalizeSchoolCode(profile.schoolCode).ifBlank { "RV-${(1000..9999).random()}" }) }
    var name by remember { mutableStateOf(profile.schoolName) }
    var county by remember { mutableStateOf(profile.county) }
    var category by remember { mutableStateOf(profile.schoolCategoryEnum) }
    var requireApproval by remember { mutableStateOf(true) }
    val normalized = SchoolRepository.normalizeSchoolCode(code)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Launch a private, isolated workspace solely for your school. Other schools cannot see your learners or messages.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.take(40) },
            label = { Text("Unique School Code") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_school_code_input")
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(120) },
            label = { Text("Official School Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = county,
            onValueChange = { county = it.take(60) },
            label = { Text("County") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SchoolCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.shortLabel) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Require Principal approval", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Recommended — keeps new staff requests gated until approved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = requireApproval,
                onCheckedChange = { requireApproval = it }
            )
        }
        Button(
            onClick = { onCreate(normalized, name, county, category, requireApproval) },
            enabled = normalized.length >= 3 && name.trim().length >= 2 && !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_school_submit_button")
        ) {
            Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create Isolated School")
        }
    }
}
