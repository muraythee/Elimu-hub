package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.firebase.SignupDraft
import com.example.data.model.RoleCategory
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolIdentity
import com.example.data.model.WorkspaceRole

private val QUICK_KENYA_COUNTIES = listOf(
    "Nairobi", "Nakuru", "Kiambu", "Kisumu", "Mombasa", "Uasin Gishu"
)

@Composable
fun OnboardingScreen(
    initialDisplayName: String,
    initialSchoolName: String = "",
    initialContactHint: String = "",
    initialEmail: String = "",
    initialDraft: SignupDraft? = null,
    isPreAuthMode: Boolean = false,
    errorMessage: String? = null,
    isBusy: Boolean,
    onCancelToLogin: (() -> Unit)? = null,
    onDraftChanged: (SignupDraft) -> Unit = {},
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
        academicYear: String,
        joinSchoolCode: String,
        preloadSample: Boolean
    ) -> Unit
) {
    val cleanInitialSchool = remember(initialDraft, initialSchoolName) {
        SchoolIdentity.normalizeSchoolNameDisplay(
            initialDraft?.schoolName?.ifBlank { initialSchoolName } ?: initialSchoolName
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    var stepError by remember { mutableStateOf<String?>(null) }

    var displayName by remember {
        mutableStateOf(
            initialDraft?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        )
    }
    var contactEmail by remember {
        mutableStateOf(
            when {
                !initialDraft?.contactEmail.isNullOrBlank() -> initialDraft!!.contactEmail
                initialEmail.isNotBlank() -> initialEmail
                initialContactHint.contains("@") -> initialContactHint.trim().take(120)
                else -> ""
            }
        )
    }
    var contactPhone by remember {
        mutableStateOf(
            when {
                !initialDraft?.contactPhone.isNullOrBlank() -> initialDraft!!.contactPhone
                initialContactHint.isNotBlank() && !initialContactHint.contains("@") ->
                    initialContactHint.trim().take(40)
                else -> "+254 7"
            }
        )
    }
    var selectedRole by remember {
        mutableStateOf(
            initialDraft?.workspaceRole?.let { WorkspaceRole.fromRaw(it) } ?: WorkspaceRole.PRINCIPAL
        )
    }
    var activeCategory by remember { mutableStateOf(selectedRole.category) }
    var selectedSecondaryRoles by remember {
        mutableStateOf(
            initialDraft?.secondaryRoles
                ?.mapNotNull { raw -> WorkspaceRole.entries.firstOrNull { it.name == raw } }
                ?.filter { it != selectedRole && it in selectedRole.compatibleSecondaryRoles }
                ?: emptyList()
        )
    }

    var schoolCategory by remember {
        mutableStateOf(
            initialDraft?.schoolCategory?.let { SchoolCategory.fromRaw(it) } ?: SchoolCategory.COMPREHENSIVE
        )
    }
    var schoolName by remember { mutableStateOf(cleanInitialSchool) }
    var selectedCounty by remember { mutableStateOf(initialDraft?.county?.ifBlank { "Nakuru" } ?: "Nakuru") }
    var joinSchoolCode by remember { mutableStateOf(initialDraft?.joinSchoolCode ?: "") }

    var selectedTerm by remember { mutableStateOf(initialDraft?.currentTerm?.ifBlank { "Term 1" } ?: "Term 1") }
    var academicYear by remember { mutableStateOf(initialDraft?.academicYear?.ifBlank { "2026" } ?: "2026") }
    var preloadSample by remember { mutableStateOf(initialDraft?.preloadSample ?: true) }

    val cleanedPhone = if (contactPhone.trim() == "+254 7") "" else contactPhone.trim()
    val buildDraft: (Boolean) -> SignupDraft = { autoSubmit ->
        SignupDraft(
            displayName = displayName.trim(),
            schoolName = SchoolIdentity.normalizeSchoolNameDisplay(schoolName),
            county = selectedCounty.trim().ifBlank { "Nakuru" },
            schoolCategory = schoolCategory.name,
            contactPhone = cleanedPhone,
            contactEmail = contactEmail.trim(),
            workspaceRole = selectedRole.name,
            secondaryRoles = selectedSecondaryRoles.map { it.name },
            currentTerm = selectedTerm,
            academicYear = academicYear.trim().ifBlank { "2026" },
            joinSchoolCode = joinSchoolCode.trim().uppercase(),
            preloadSample = preloadSample,
            autoSubmit = autoSubmit
        )
    }

    val handleBack: () -> Unit = {
        stepError = null
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onCancelToLogin?.invoke()
        }
    }

    BackHandler(enabled = currentStep > 0 || onCancelToLogin != null) {
        handleBack()
    }

    val rolesInCategory = remember(activeCategory) {
        WorkspaceRole.entries.filter { it.category == activeCategory }
    }

    val handlePreview = remember(displayName, schoolName) {
        SchoolIdentity.generateUserHandle(
            displayName.ifBlank { "member" },
            schoolName.ifBlank { "school" }
        )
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
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .navigationBarsPadding()
        ) {
            // Top bar with Back & Step Progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0 || onCancelToLogin != null) {
                        IconButton(
                            onClick = handleBack,
                            modifier = Modifier.testTag("signup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Go back"
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPreAuthMode) "Create your ElimuHub account" else "Complete your school setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Step ${currentStep + 1} of 3 • " + when (currentStep) {
                                0 -> "About you & role"
                                1 -> "Your school"
                                else -> "Term & review"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (currentStep + 1) / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(6.dp),
                    strokeCap = StrokeCap.Round
                )
            }

            // Step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val activeError = stepError ?: errorMessage
                if (activeError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { -it / 3 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                (slideOutHorizontally { it / 3 } + fadeOut())
                        }
                    },
                    label = "signup_step_content"
                ) { step ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (step) {
                            0 -> {
                                StepHeader(
                                    title = "Tell us about yourself",
                                    subtitle = "Enter your name, contact details, and school role so we tailor your workspace."
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = {
                                        displayName = it.take(80)
                                        stepError = null
                                    },
                                    label = { Text("Full Name *") },
                                    placeholder = { Text("e.g. James Mwangi") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_name_input")
                                )
                                OutlinedTextField(
                                    value = contactEmail,
                                    onValueChange = { contactEmail = it.take(120) },
                                    label = { Text("Email Address (Optional)") },
                                    placeholder = { Text("Yahoo, Outlook, school email, or Gmail") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_email_input")
                                )
                                OutlinedTextField(
                                    value = contactPhone,
                                    onValueChange = { contactPhone = it.take(40) },
                                    label = { Text("Mobile Phone (Optional, for SMS notices)") },
                                    placeholder = { Text("+254 712 345 678") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_phone_input")
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Your Role / Level (${selectedRole.label})",
                                        style = MaterialTheme.typography.titleSmall,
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
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "Dual / Additional Roles (Optional)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Pair extra hats with ${selectedRole.label} (e.g. Class Teacher + Subject Teacher).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            selectedRole.compatibleSecondaryRoles.chunked(2).forEach { pair ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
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
                            }

                            1 -> {
                                StepHeader(
                                    title = "Tell us about your school",
                                    subtitle = "School names ignore capital vs. small letters, and County keeps similarly named schools distinct."
                                )
                                OutlinedTextField(
                                    value = schoolName,
                                    onValueChange = {
                                        schoolName = it.take(120)
                                        stepError = null
                                    },
                                    label = { Text("School Name *") },
                                    placeholder = { Text("e.g. Rift Valley Comprehensive School") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_school_input")
                                )
                                Text(
                                    text = "Auto in-app handle: $handlePreview (case-insensitive; not an external email inbox)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Kind of School (Basic Education Act, 2026)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    SchoolCategory.entries.forEach { category ->
                                        SchoolCategoryCard(
                                            category = category,
                                            selected = schoolCategory == category,
                                            onClick = { schoolCategory = category }
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "County",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        QUICK_KENYA_COUNTIES.forEach { county ->
                                            FilterChip(
                                                selected = selectedCounty.equals(county, ignoreCase = true),
                                                onClick = { selectedCounty = county },
                                                label = { Text(county) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = selectedCounty,
                                        onValueChange = { selectedCounty = it.take(60) },
                                        label = { Text("County (or type any of the 47 counties)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_county_input")
                                    )
                                }
                                OutlinedTextField(
                                    value = joinSchoolCode,
                                    onValueChange = { joinSchoolCode = it.uppercase().take(24) },
                                    label = { Text("Existing School Code (Optional)") },
                                    placeholder = { Text("Paste code only if joining an active school") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_join_code_input")
                                )
                            }

                            else -> {
                                StepHeader(
                                    title = "Term, setup & review",
                                    subtitle = if (isPreAuthMode) {
                                        "Confirm your details below, then verify once with Google to create your account."
                                    } else {
                                        "Confirm your details below to open your ElimuHub workspace."
                                    }
                                )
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
                                    value = academicYear,
                                    onValueChange = { academicYear = it.filter { c -> c.isDigit() }.take(4) },
                                    label = { Text("Academic Year") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_year_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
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
                                                text = "Adds sample learners, EE–BE assessments, attendance logs, and offline textbooks to explore right away.",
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
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Registration Summary",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        SummaryRow("Name", displayName.trim())
                                        SummaryRow("In-app Handle", handlePreview)
                                        SummaryRow("School", SchoolIdentity.normalizeSchoolNameDisplay(schoolName))
                                        SummaryRow("Type", "${schoolCategory.label} (${schoolCategory.gradeRange})")
                                        SummaryRow("County", selectedCounty.trim().ifBlank { "Nakuru" })
                                        SummaryRow(
                                            "Role",
                                            (listOf(selectedRole) + selectedSecondaryRoles).joinToString(" + ") { it.label }
                                        )
                                        if (contactEmail.isNotBlank()) SummaryRow("Email", contactEmail.trim())
                                        if (cleanedPhone.isNotBlank()) SummaryRow("Phone", cleanedPhone)
                                        if (joinSchoolCode.isNotBlank()) SummaryRow("Joining Code", joinSchoolCode.trim().uppercase())
                                        SummaryRow("Term", "$selectedTerm • ${academicYear.ifBlank { "2026" }}")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Bottom Step Action Bar
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentStep > 0) {
                        OutlinedButton(
                            onClick = handleBack,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("signup_prev_step_button")
                        ) {
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            stepError = null
                            when (currentStep) {
                                0 -> {
                                    if (displayName.trim().isEmpty()) {
                                        stepError = "Please enter your full name to continue."
                                    } else {
                                        onDraftChanged(buildDraft(false))
                                        currentStep = 1
                                    }
                                }
                                1 -> {
                                    if (schoolName.trim().length < 2) {
                                        stepError = "Please enter your school name (at least 2 characters)."
                                    } else {
                                        onDraftChanged(buildDraft(false))
                                        currentStep = 2
                                    }
                                }
                                else -> {
                                    val normalizedSchool = SchoolIdentity.normalizeSchoolNameDisplay(schoolName)
                                    val yearClean = academicYear.trim().ifBlank { "2026" }
                                    onDraftChanged(buildDraft(isPreAuthMode))
                                    onComplete(
                                        displayName.trim(),
                                        normalizedSchool,
                                        selectedCounty.trim().ifBlank { "Nakuru" },
                                        schoolCategory,
                                        cleanedPhone,
                                        contactEmail.trim(),
                                        selectedRole,
                                        selectedSecondaryRoles,
                                        selectedTerm,
                                        yearClean,
                                        joinSchoolCode.trim().uppercase(),
                                        preloadSample
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag(
                                if (currentStep < 2) "signup_next_step_button"
                                else "onboarding_continue_button"
                            )
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = when {
                                    currentStep < 2 -> "Continue"
                                    isPreAuthMode -> "Verify & Create Account"
                                    else -> "Enter ElimuHub"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SchoolCategoryCard(
    category: SchoolCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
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
                    .size(42.dp)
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
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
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
        shape = RoundedCornerShape(14.dp),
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
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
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
                    modifier = Modifier.size(18.dp)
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
