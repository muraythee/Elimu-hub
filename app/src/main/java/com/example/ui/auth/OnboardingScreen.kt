package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.RoleCategory
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolIdentity
import com.example.data.model.WorkspaceRole

@Composable
fun OnboardingScreen(
    initialDisplayName: String,
    initialSchoolName: String = "",
    initialContactHint: String = "",
    isBusy: Boolean,
    onComplete: (
        displayName: String,
        schoolName: String,
        county: String,
        schoolCategory: SchoolCategory,
        contactPhone: String,
        contactEmail: String,
        role: WorkspaceRole,
        secondaryRoles: List<WorkspaceRole>,
        term: String,
        preloadSample: Boolean
    ) -> Unit
) {
    val cleanInitialSchool = remember(initialSchoolName) {
        SchoolIdentity.normalizeSchoolNameDisplay(initialSchoolName)
    }
    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "Mwalimu Wanjiku" }) }
    var schoolCategory by remember { mutableStateOf(SchoolCategory.COMPREHENSIVE) }
    var schoolName by remember {
        mutableStateOf(cleanInitialSchool.ifBlank { "Rift Valley Comprehensive School" })
    }
    var schoolNameEdited by remember { mutableStateOf(cleanInitialSchool.isNotBlank()) }
    var selectedCounty by remember { mutableStateOf("Nakuru") }
    var contactPhone by remember {
        mutableStateOf(
            if (initialContactHint.isNotBlank() && !initialContactHint.contains("@")) {
                initialContactHint.trim().take(40)
            } else {
                "+254 7"
            }
        )
    }
    var contactEmail by remember {
        mutableStateOf(
            if (initialContactHint.contains("@")) {
                initialContactHint.trim().take(120)
            } else {
                ""
            }
        )
    }
    var activeCategory by remember { mutableStateOf(RoleCategory.EXECUTIVE) }
    var selectedRole by remember { mutableStateOf(WorkspaceRole.PRINCIPAL) }
    var selectedSecondaryRoles by remember { mutableStateOf<List<WorkspaceRole>>(emptyList()) }
    var selectedTerm by remember { mutableStateOf("Term 1") }
    var preloadSample by remember { mutableStateOf(true) }

    val rolesInCategory = remember(activeCategory) {
        WorkspaceRole.entries.filter { it.category == activeCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Register your school workspace",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Structured for Kenya's Basic Education Act, 2026: register as a Comprehensive or Senior School and pick any leadership, governance, or teaching role.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // School Category Registration
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "School Registration Type (2026 Act)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                SchoolCategory.entries.forEach { category ->
                    SchoolCategoryCard(
                        category = category,
                        selected = schoolCategory == category,
                        onClick = {
                            schoolCategory = category
                            if (!schoolNameEdited) {
                                schoolName = if (category == SchoolCategory.COMPREHENSIVE) {
                                    "Rift Valley Comprehensive School"
                                } else {
                                    "Rift Valley Senior School"
                                }
                            }
                        }
                    )
                }
            }

            // Grouped Role Selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Starting Role (${selectedRole.label})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = activeCategory == cat,
                            onClick = { activeCategory = cat },
                            label = {
                                Text(
                                    when (cat) {
                                        RoleCategory.EXECUTIVE -> "Leadership"
                                        RoleCategory.GOVERNANCE -> "BOM / PTA / CEB"
                                        RoleCategory.ACADEMIC_PASTORAL -> "Teachers & Dean"
                                        RoleCategory.COMMUNITY -> "Admin / Parent / Learner"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("onboarding_cat_${cat.name.lowercase()}")
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rolesInCategory.forEach { role ->
                        RoleOptionCard(
                            role = role,
                            icon = roleIconFor(role),
                            selected = selectedRole == role,
                            onClick = {
                                selectedRole = role
                                selectedSecondaryRoles = selectedSecondaryRoles.filter {
                                    it != role && it in role.compatibleSecondaryRoles
                                }
                            }
                        )
                    }
                }
                if (selectedRole.compatibleSecondaryRoles.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Additional / Dual Roles (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pair compatible roles with ${selectedRole.label} (e.g. Class Teacher & Subject Teacher).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectedRole.compatibleSecondaryRoles.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { extra ->
                                    val checked = extra in selectedSecondaryRoles
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            selectedSecondaryRoles = if (checked) {
                                                selectedSecondaryRoles - extra
                                            } else if (selectedSecondaryRoles.size < 5) {
                                                selectedSecondaryRoles + extra
                                            } else selectedSecondaryRoles
                                        },
                                        label = { Text(extra.label, maxLines = 1) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_secondary_${extra.name.lowercase()}")
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Your Full Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = schoolName,
                onValueChange = {
                    schoolName = it
                    schoolNameEdited = true
                },
                label = {
                    Text(
                        if (schoolCategory == SchoolCategory.COMPREHENSIVE) {
                            "Comprehensive School Name"
                        } else {
                            "Senior School Name"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_school_input"),
                shape = RoundedCornerShape(14.dp)
            )
            val handlePreview = remember(displayName, schoolName) {
                SchoolIdentity.generateUserHandle(displayName, schoolName)
            }
            Text(
                text = "Auto in-app handle: $handlePreview (case-insensitive; not an external email inbox)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Contact Phone & Non-Gmail Email
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Contact Phone & Alternate Email (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it.take(40) },
                    label = { Text("Phone Number (e.g. +254 712 345 678)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_phone_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it.take(120) },
                    label = { Text("Alternate Email (Yahoo, Outlook, or school email)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_email_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active Academic Term",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CbcCurriculum.terms.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = { selectedTerm = term },
                            label = { Text(term) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = selectedCounty,
                onValueChange = { selectedCounty = it },
                label = { Text("County (e.g. Nakuru, Kisumu, Nairobi)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preload Kenyan CBC sample school",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Adds sample learners, strand assessments (EE–BE), attendance logs, assignments, and offline textbooks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = preloadSample,
                        onCheckedChange = { preloadSample = it },
                        modifier = Modifier.testTag("onboarding_seed_switch")
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val cleanedPhone = if (contactPhone.trim() == "+254 7") "" else contactPhone.trim()
                    onComplete(
                        displayName.trim(),
                        schoolName.trim(),
                        selectedCounty.trim(),
                        schoolCategory,
                        cleanedPhone,
                        contactEmail.trim(),
                        selectedRole,
                        selectedSecondaryRoles,
                        selectedTerm,
                        preloadSample
                    )
                },
                enabled = !isBusy && schoolName.trim().length >= 2 && displayName.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Enter ElimuHub",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SchoolCategoryCard(
    category: SchoolCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("school_category_${category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (category == SchoolCategory.COMPREHENSIVE) {
                        Icons.Rounded.AccountBalance
                    } else {
                        Icons.Rounded.Workspaces
                    },
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${category.label} • ${category.gradeRange}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = category.structureSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    role: WorkspaceRole,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("role_option_${role.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = role.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = role.duties,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

fun roleIconFor(role: WorkspaceRole): ImageVector = when (role) {
    WorkspaceRole.PRINCIPAL -> Icons.Rounded.AccountBalance
    WorkspaceRole.DEPUTY_PRINCIPAL_PRIMARY,
    WorkspaceRole.DEPUTY_PRINCIPAL_JSS,
    WorkspaceRole.DEPUTY_PRINCIPAL_SENIOR -> Icons.Rounded.SupervisorAccount
    WorkspaceRole.BOM_MEMBER -> Icons.Rounded.Gavel
    WorkspaceRole.PTA_MEMBER -> Icons.Rounded.Groups
    WorkspaceRole.CEB_OFFICER -> Icons.Rounded.AccountBalance
    WorkspaceRole.DEAN_OF_STUDENTS -> Icons.Rounded.Psychology
    WorkspaceRole.ICT_TEACHER -> Icons.Rounded.Computer
    WorkspaceRole.HOD_SENIOR_MASTER -> Icons.Rounded.Workspaces
    WorkspaceRole.SENIOR_TEACHER -> Icons.Rounded.Badge
    WorkspaceRole.CLASS_TEACHER -> Icons.Rounded.Groups
    WorkspaceRole.TEACHER -> Icons.Rounded.AutoStories
    WorkspaceRole.ADMIN -> Icons.Rounded.AdminPanelSettings
    WorkspaceRole.PARENT -> Icons.Rounded.FamilyRestroom
    WorkspaceRole.STUDENT -> Icons.Rounded.School
}
