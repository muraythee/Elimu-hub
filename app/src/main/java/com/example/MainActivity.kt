package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.configureAppCheck
import com.example.data.firebase.NetworkMonitor
import com.example.data.firebase.RuralPreferences
import com.example.data.firebase.SchoolRepository
import com.example.data.firebase.SignupDraft
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.Announcement
import com.example.data.model.Assignment
import com.example.data.model.AssignmentStatus
import com.example.data.model.AttendanceRecord
import com.example.data.model.CbcAssessment
import com.example.data.model.DirectoryEntryType
import com.example.data.model.LearningResource
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolMember
import com.example.data.model.StaffActivity
import com.example.data.model.StaffMessage
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.OnboardingScreen
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.performSignOut
import com.example.ui.components.AddDirectoryEntryDialog
import com.example.ui.components.AppearanceBottomSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfflineStatusChip
import com.example.ui.components.QuickAddStudentDialog
import com.example.ui.components.RoleBadge
import com.example.ui.components.SchoolSwitcherDialog
import com.example.ui.components.SettingsDrawerSheet
import com.example.ui.components.SignOutConfirmDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AssignmentsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.CbcAssessmentScreen
import com.example.ui.screens.CbcReportCardScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ParentSmsDispatchScreen
import com.example.ui.screens.StaffroomHubScreen
import com.example.ui.screens.SyncAndProfileScreen
import com.example.ui.theme.ColorPalettePreset
import com.example.ui.theme.ElimuHubTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CbcAiViewModel
import com.example.ui.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    ASSESS("Assess", Icons.Rounded.Assessment, Icons.Outlined.Assessment, "tab_assess"),
    ATTENDANCE("Roll Call", Icons.Rounded.FactCheck, Icons.Outlined.FactCheck, "tab_attendance"),
    TASKS("Tasks", Icons.Rounded.Assignment, Icons.Outlined.Assignment, "tab_tasks"),
    LIBRARY("Library", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "tab_library")
}

private val PRIMARY_BAR_TABS = listOf(MainTab.HOME, MainTab.ASSESS, MainTab.ATTENDANCE)

sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class ReportCard(val studentId: String?) : OverlayRoute
    data object SyncAndProfile : OverlayRoute
    data object AiAssistant : OverlayRoute
    data object StaffroomHub : OverlayRoute
    data class ParentSms(val studentId: String? = null) : OverlayRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val ruralPrefs = remember { RuralPreferences(applicationContext) }
            var themeMode by remember { mutableStateOf(ThemeMode.fromRaw(ruralPrefs.themeMode)) }
            var colorPalette by remember { mutableStateOf(ColorPalettePreset.fromRaw(ruralPrefs.colorPalette)) }
            var rainbowAutoShift by remember { mutableStateOf(ruralPrefs.rainbowAutoShift) }
            var rainbowHue by remember { mutableStateOf(ruralPrefs.rainbowHue) }

            val handleThemeMode: (ThemeMode) -> Unit = { mode ->
                themeMode = mode
                ruralPrefs.themeMode = mode.name
            }
            val handleColorPalette: (ColorPalettePreset) -> Unit = { palette ->
                colorPalette = palette
                ruralPrefs.colorPalette = palette.name
            }
            val handleRainbowAutoShift: (Boolean) -> Unit = { auto ->
                rainbowAutoShift = auto
                ruralPrefs.rainbowAutoShift = auto
            }
            val handleRainbowHue: (Float) -> Unit = { hue ->
                rainbowHue = hue
                ruralPrefs.rainbowHue = hue
            }

            ElimuHubTheme(
                themeMode = themeMode,
                colorPalette = colorPalette,
                rainbowAutoShift = rainbowAutoShift,
                rainbowHue = rainbowHue
            ) {
                AppRoot(
                    ruralPrefs = ruralPrefs,
                    themeMode = themeMode,
                    colorPalette = colorPalette,
                    rainbowAutoShift = rainbowAutoShift,
                    rainbowHue = rainbowHue,
                    onSelectThemeMode = handleThemeMode,
                    onSelectPalette = handleColorPalette,
                    onToggleRainbowAutoShift = handleRainbowAutoShift,
                    onRainbowHueChange = handleRainbowHue
                )
            }
        }
    }
}

@Composable
private fun AppRoot(
    ruralPrefs: RuralPreferences,
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    rainbowAutoShift: Boolean,
    rainbowHue: Float,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    onToggleRainbowAutoShift: (Boolean) -> Unit,
    onRainbowHueChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showLoginAppearance by remember { mutableStateOf(false) }
    var showPreAuthSignup by remember { mutableStateOf(false) }
    var preAuthBusy by remember { mutableStateOf(false) }
    var preAuthError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showPreAuthSignup = false
                preAuthBusy = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        if (showPreAuthSignup) {
            OnboardingScreen(
                initialDisplayName = "",
                initialSchoolName = ruralPrefs.lastSchoolName,
                initialContactHint = ruralPrefs.lastContactHint,
                initialDraft = remember(showPreAuthSignup) { ruralPrefs.loadSignupDraft() },
                isPreAuthMode = true,
                errorMessage = preAuthError,
                isBusy = preAuthBusy,
                onCancelToLogin = {
                    preAuthError = null
                    showPreAuthSignup = false
                },
                onDraftChanged = { draft ->
                    ruralPrefs.saveSignupDraft(draft)
                    if (draft.schoolName.isNotBlank()) {
                        ruralPrefs.lastSchoolName = draft.schoolName
                    }
                },
                onComplete = { name, school, county, category, phone, email, role, secondaryRoles, term, year, joinCode, preload ->
                    ruralPrefs.lastSchoolName = school
                    ruralPrefs.saveSignupDraft(
                        com.example.data.firebase.SignupDraft(
                            displayName = name,
                            schoolName = school,
                            county = county,
                            schoolCategory = category.name,
                            contactPhone = phone,
                            contactEmail = email,
                            workspaceRole = role.name,
                            secondaryRoles = secondaryRoles.map { it.name },
                            currentTerm = term,
                            academicYear = year,
                            joinSchoolCode = joinCode,
                            preloadSample = preload,
                            autoSubmit = true
                        )
                    )
                    preAuthError = null
                    preAuthBusy = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            preAuthBusy = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onAuthError = { msg ->
                            preAuthBusy = false
                            preAuthError = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            preAuthBusy = false
                        }
                    )
                }
            )
        } else {
            AuthScreen(
                initialSchoolName = ruralPrefs.lastSchoolName,
                initialContactHint = ruralPrefs.lastContactHint,
                onSaveSchoolName = { ruralPrefs.lastSchoolName = it },
                onSaveContactHint = { ruralPrefs.lastContactHint = it },
                onOpenAppearance = { showLoginAppearance = true },
                onStartSignUp = {
                    preAuthError = null
                    showPreAuthSignup = true
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
        if (showLoginAppearance) {
            AppearanceBottomSheet(
                themeMode = themeMode,
                colorPalette = colorPalette,
                onSelectThemeMode = onSelectThemeMode,
                onSelectPalette = onSelectPalette,
                rainbowAutoShift = rainbowAutoShift,
                rainbowHue = rainbowHue,
                onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                onRainbowHueChange = onRainbowHueChange,
                onDismiss = { showLoginAppearance = false }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedSchoolShell(
                ruralPrefs = ruralPrefs,
                currentUserId = user.uid,
                defaultUserName = user.displayName ?: user.email?.substringBefore("@") ?: "Educator",
                defaultUserEmail = user.email ?: "",
                initialSchoolName = ruralPrefs.lastSchoolName,
                initialContactHint = ruralPrefs.lastContactHint,
                themeMode = themeMode,
                colorPalette = colorPalette,
                rainbowAutoShift = rainbowAutoShift,
                rainbowHue = rainbowHue,
                onSelectThemeMode = onSelectThemeMode,
                onSelectPalette = onSelectPalette,
                onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                onRainbowHueChange = onRainbowHueChange
            )
        }
    }
}

@Composable
private fun AuthenticatedSchoolShell(
    ruralPrefs: RuralPreferences,
    currentUserId: String,
    defaultUserName: String,
    defaultUserEmail: String,
    initialSchoolName: String,
    initialContactHint: String,
    themeMode: ThemeMode,
    colorPalette: ColorPalettePreset,
    rainbowAutoShift: Boolean,
    rainbowHue: Float,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (ColorPalettePreset) -> Unit,
    onToggleRainbowAutoShift: (Boolean) -> Unit,
    onRainbowHueChange: (Float) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: SchoolViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val db = SchoolRepository.createOfflineEnabledFirestore(app)
                SchoolViewModel(
                    repository = SchoolRepository(db),
                    networkMonitor = NetworkMonitor(app),
                    ruralPrefs = RuralPreferences(app),
                    currentUserId = currentUserId,
                    defaultUserName = defaultUserName
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val studentsState by vm.studentsState.collectAsStateWithLifecycle()
    val assessmentsState by vm.assessmentsState.collectAsStateWithLifecycle()
    val attendanceState by vm.attendanceState.collectAsStateWithLifecycle()
    val assignmentsState by vm.assignmentsState.collectAsStateWithLifecycle()
    val resourcesState by vm.resourcesState.collectAsStateWithLifecycle()
    val announcementsState by vm.announcementsState.collectAsStateWithLifecycle()
    val directoryState by vm.directoryState.collectAsStateWithLifecycle()
    val schoolWorkspace by vm.schoolWorkspaceState.collectAsStateWithLifecycle()
    val isApprovedInSchool by vm.isApprovedInActiveSchool.collectAsStateWithLifecycle()
    val schoolMembersState by vm.schoolMembersState.collectAsStateWithLifecycle()
    val schoolActivitiesState by vm.schoolActivitiesState.collectAsStateWithLifecycle()
    val staffMessagesState by vm.staffMessagesState.collectAsStateWithLifecycle()
    val joinRequests by vm.joinRequestsState.collectAsStateWithLifecycle()
    val schoolLookupResult by vm.schoolLookupResult.collectAsStateWithLifecycle()
    val sentSmsIds by vm.sentSmsStudentIds.collectAsStateWithLifecycle()
    val syncMetadata by vm.syncMetadata.collectAsStateWithLifecycle()
    val dataSaver by vm.dataSaverEnabled.collectAsStateWithLifecycle()
    val lastSynced by vm.lastSyncedEpochMs.collectAsStateWithLifecycle()
    val aiVm: CbcAiViewModel = viewModel(key = "${currentUserId}_ai")
    val aiState by aiVm.uiState.collectAsStateWithLifecycle()

    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var schoolSwitcherTab by remember { mutableStateOf<Int?>(null) }
    var showQuickAddStudent by remember { mutableStateOf(false) }
    var addDirectoryType by remember { mutableStateOf<DirectoryEntryType?>(null) }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.padding(top = 12.dp))
                    Text("Loading ElimuHub workspace…", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    title = "Could not open workspace",
                    subtitle = pState.message,
                    actionLabel = "Sign Out",
                    onAction = { performSignOut(context, scope) }
                )
            }
        }
        is UiState.Success -> {
            val profile: UserProfile? = pState.data
            if (profile == null) {
                val pendingDraft = remember { ruralPrefs.loadSignupDraft() }
                var autoSubmitting by remember { mutableStateOf(false) }

                LaunchedEffect(pendingDraft?.autoSubmit) {
                    if (pendingDraft != null && pendingDraft.autoSubmit && !autoSubmitting) {
                        autoSubmitting = true
                        val resolvedName = pendingDraft.displayName.ifBlank { defaultUserName }
                        val resolvedEmail = pendingDraft.contactEmail.ifBlank { defaultUserEmail }
                        val resolvedSchool = pendingDraft.schoolName.ifBlank { initialSchoolName.ifBlank { "ElimuHub School" } }
                        val resolvedRole = WorkspaceRole.fromRaw(pendingDraft.workspaceRole)
                        val resolvedSecondary = pendingDraft.secondaryRoles
                            .mapNotNull { raw -> WorkspaceRole.entries.firstOrNull { it.name == raw } }
                            .filter { it != resolvedRole && it in resolvedRole.compatibleSecondaryRoles }
                        vm.completeOnboarding(
                            displayName = resolvedName,
                            schoolName = resolvedSchool,
                            county = pendingDraft.county.ifBlank { "Nakuru" },
                            schoolCategory = SchoolCategory.fromRaw(pendingDraft.schoolCategory),
                            contactPhone = pendingDraft.contactPhone,
                            contactEmail = resolvedEmail,
                            role = resolvedRole,
                            secondaryRoles = resolvedSecondary,
                            term = pendingDraft.currentTerm.ifBlank { "Term 1" },
                            academicYear = pendingDraft.academicYear.ifBlank { "2026" },
                            joinSchoolCode = pendingDraft.joinSchoolCode,
                            preloadSample = pendingDraft.preloadSample,
                            onComplete = {
                                ruralPrefs.clearSignupDraft()
                            }
                        )
                    }
                }

                OnboardingScreen(
                    initialDisplayName = defaultUserName,
                    initialSchoolName = initialSchoolName,
                    initialContactHint = initialContactHint,
                    initialEmail = defaultUserEmail,
                    initialDraft = pendingDraft,
                    isPreAuthMode = false,
                    isBusy = isBusy || autoSubmitting,
                    onDraftChanged = { ruralPrefs.saveSignupDraft(it) },
                    onComplete = { name, school, county, category, phone, email, role, secondaryRoles, term, year, joinCode, preload ->
                        ruralPrefs.lastSchoolName = school
                        vm.completeOnboarding(
                            displayName = name,
                            schoolName = school,
                            county = county,
                            schoolCategory = category,
                            contactPhone = phone,
                            contactEmail = email,
                            role = role,
                            secondaryRoles = secondaryRoles,
                            term = term,
                            academicYear = year,
                            joinSchoolCode = joinCode,
                            preloadSample = preload,
                            onComplete = {
                                ruralPrefs.clearSignupDraft()
                            }
                        )
                    }
                )
            } else {
                val students: List<Student> = (studentsState as? UiState.Success)?.data ?: emptyList()
                val assessments: List<CbcAssessment> = (assessmentsState as? UiState.Success)?.data ?: emptyList()
                val attendance: List<AttendanceRecord> = (attendanceState as? UiState.Success)?.data ?: emptyList()
                val assignments: List<Assignment> = (assignmentsState as? UiState.Success)?.data ?: emptyList()
                val resources: List<LearningResource> = (resourcesState as? UiState.Success)?.data ?: emptyList()
                val announcements: List<Announcement> = (announcementsState as? UiState.Success)?.data ?: emptyList()
                val directory: List<SchoolDirectoryEntry> = (directoryState as? UiState.Success)?.data ?: emptyList()
                val schoolMembers: List<SchoolMember> = (schoolMembersState as? UiState.Success)?.data ?: emptyList()
                val schoolActivities: List<StaffActivity> = (schoolActivitiesState as? UiState.Success)?.data ?: emptyList()
                val staffMessages: List<StaffMessage> = (staffMessagesState as? UiState.Success)?.data ?: emptyList()
                val isSchoolAdmin = schoolWorkspace?.isAdmin(currentUserId) == true

                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                var showSignOutConfirm by remember { mutableStateOf(false) }

                val activeTasksCount = remember(assignments) {
                    assignments.count { it.statusEnum == AssignmentStatus.ACTIVE }
                }
                val pinnedBooksCount = remember(resources) {
                    resources.count { it.offlinePinned }
                }

                BackHandler(enabled = drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                }
                BackHandler(
                    enabled = !drawerState.isOpen &&
                        overlay == OverlayRoute.None &&
                        (currentTab == MainTab.TASKS || currentTab == MainTab.LIBRARY)
                ) {
                    currentTab = MainTab.HOME
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = overlay == OverlayRoute.None,
                        drawerContent = {
                            SettingsDrawerSheet(
                                profile = profile,
                                syncMetadata = syncMetadata,
                                dataSaverEnabled = dataSaver,
                                themeMode = themeMode,
                                colorPalette = colorPalette,
                                rainbowAutoShift = rainbowAutoShift,
                                rainbowHue = rainbowHue,
                                onSelectThemeMode = onSelectThemeMode,
                                onSelectPalette = onSelectPalette,
                                onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                                onRainbowHueChange = onRainbowHueChange,
                                isTasksSelected = overlay == OverlayRoute.None && currentTab == MainTab.TASKS,
                                isLibrarySelected = overlay == OverlayRoute.None && currentTab == MainTab.LIBRARY,
                                activeTasksCount = activeTasksCount,
                                pinnedBooksCount = pinnedBooksCount,
                                onOpenTasks = {
                                    scope.launch { drawerState.close() }
                                    overlay = OverlayRoute.None
                                    currentTab = MainTab.TASKS
                                },
                                onOpenLibrary = {
                                    scope.launch { drawerState.close() }
                                    overlay = OverlayRoute.None
                                    currentTab = MainTab.LIBRARY
                                },
                                onOpenSchoolSwitcher = {
                                    scope.launch { drawerState.close() }
                                    schoolSwitcherTab = 0
                                },
                                onOpenStaffroomHub = {
                                    scope.launch { drawerState.close() }
                                    overlay = OverlayRoute.StaffroomHub
                                },
                                onOpenFullSettings = {
                                    scope.launch { drawerState.close() }
                                    overlay = OverlayRoute.SyncAndProfile
                                },
                                onRequestSignOut = {
                                    showSignOutConfirm = true
                                }
                            )
                        }
                    ) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            if (overlay == OverlayRoute.None) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .windowInsetsPadding(
                                                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                            )
                                            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.testTag("open_settings_drawer_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Menu,
                                                    contentDescription = "Open settings menu",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.elimuhub_logo_mark),
                                                    contentDescription = "ElimuHub logo",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "ElimuHub",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            RoleBadge(
                                                role = profile.roleEnum,
                                                extraRoleCount = profile.secondaryRoleEnums.size,
                                                onClick = { overlay = OverlayRoute.SyncAndProfile }
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        OfflineStatusChip(
                                            syncMetadata = syncMetadata,
                                            onClick = { overlay = OverlayRoute.SyncAndProfile }
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            if (!useRail && overlay == OverlayRoute.None) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    PRIMARY_BAR_TABS.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail && overlay == OverlayRoute.None) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    PRIMARY_BAR_TABS.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (val route = overlay) {
                                    is OverlayRoute.ReportCard -> {
                                        CbcReportCardScreen(
                                            profile = profile,
                                            students = students,
                                            initialStudentId = route.studentId,
                                            assessments = assessments,
                                            attendance = attendance,
                                            onBack = { overlay = OverlayRoute.None },
                                            onOpenSmsDispatch = { stuId -> overlay = OverlayRoute.ParentSms(stuId) },
                                            onMarkSmsSent = { stu -> vm.markSmsSent(stu) }
                                        )
                                    }
                                    OverlayRoute.StaffroomHub -> {
                                        StaffroomHubScreen(
                                            profile = profile,
                                            currentUserId = currentUserId,
                                            schoolWorkspace = schoolWorkspace,
                                            members = schoolMembers,
                                            activities = schoolActivities,
                                            messages = staffMessages,
                                            joinRequests = joinRequests,
                                            directory = directory,
                                            onBack = { overlay = OverlayRoute.None },
                                            onOpenSchoolSwitcher = { tab -> schoolSwitcherTab = tab },
                                            onOpenAddDirectory = { type -> addDirectoryType = type },
                                            onApproveRequest = { req, makeAdmin -> vm.approveJoinRequest(req, makeAdmin) },
                                            onDeclineRequest = { req -> vm.declineJoinRequest(req) },
                                            onRemoveMember = { uid, name -> vm.removeSchoolMember(uid, name) },
                                            onUpdateJoinPolicy = { require -> vm.updateJoinPolicy(require) },
                                            onPostMessage = { topic, body, pinned -> vm.postStaffMessage(topic, body, pinned) },
                                            onTogglePinMessage = { msg -> vm.toggleStaffMessagePin(msg) },
                                            onDeleteMessage = { msgId -> vm.deleteStaffMessage(msgId) },
                                            onShowFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                    is OverlayRoute.ParentSms -> {
                                        ParentSmsDispatchScreen(
                                            profile = profile,
                                            students = students,
                                            assessments = assessments,
                                            attendance = attendance,
                                            sentStudentIds = sentSmsIds,
                                            initialStudentId = route.studentId,
                                            onBack = { overlay = OverlayRoute.None },
                                            onMarkSent = { stu -> vm.markSmsSent(stu) },
                                            onToggleSent = { stu -> vm.toggleSmsSent(stu) },
                                            onSaveParentPhone = { id, name, phone -> vm.updateStudentPhone(id, name, phone) }
                                        )
                                    }
                                    OverlayRoute.SyncAndProfile -> {
                                        SyncAndProfileScreen(
                                            profile = profile,
                                            students = students,
                                            directory = directory,
                                            schoolWorkspace = schoolWorkspace,
                                            isApprovedInSchool = isApprovedInSchool,
                                            isSchoolAdmin = isSchoolAdmin,
                                            pendingJoinCount = joinRequests.size,
                                            syncMetadata = syncMetadata,
                                            dataSaverEnabled = dataSaver,
                                            lastSyncedEpochMs = lastSynced,
                                            pinnedBooksCount = resources.count { it.offlinePinned },
                                            themeMode = themeMode,
                                            colorPalette = colorPalette,
                                            rainbowAutoShift = rainbowAutoShift,
                                            rainbowHue = rainbowHue,
                                            onSelectThemeMode = onSelectThemeMode,
                                            onSelectPalette = onSelectPalette,
                                            onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                                            onRainbowHueChange = onRainbowHueChange,
                                            onBack = { overlay = OverlayRoute.None },
                                            onSyncNow = { vm.syncNow() },
                                            onToggleDataSaver = { vm.setDataSaver(it) },
                                            onSwitchRole = { vm.switchRole(it) },
                                            onToggleSecondaryRole = { vm.toggleSecondaryRole(it) },
                                            onUpdateSchoolCategory = { vm.updateSchoolCategory(it) },
                                            onUpdateContact = { phone, email -> vm.updateContactDetails(phone, email) },
                                            onChangeTerm = { vm.updateTerm(it) },
                                            onOpenSchoolSwitcher = { tab -> schoolSwitcherTab = tab },
                                            onOpenStaffroomHub = { overlay = OverlayRoute.StaffroomHub },
                                            onUpdateJoinPolicy = { require -> vm.updateJoinPolicy(require) },
                                            onImportLegacyRecords = { vm.importLegacyRecords() },
                                            onAddStudent = { name, upi, grade, stream, pathway, pName, pPhone, fee, gender, ok ->
                                                vm.addStudent(name, upi, grade, stream, pathway, pName, pPhone, fee, gender, ok)
                                            },
                                            onDeleteStudent = { id, name -> vm.deleteStudent(id, name) },
                                            onOpenAddDirectory = { type -> addDirectoryType = type },
                                            onDeleteDirectoryEntry = { id, name -> vm.deleteDirectoryEntry(id, name) },
                                            onLoadSampleData = { vm.loadSampleData() },
                                            onSignOut = { performSignOut(context, scope) }
                                        )
                                    }
                                    OverlayRoute.AiAssistant -> {
                                        AiAssistantScreen(
                                            profile = profile,
                                            isOnline = syncMetadata.isOnline,
                                            aiState = aiState,
                                            onBack = { overlay = OverlayRoute.None },
                                            onAsk = { prompt -> aiVm.askAssistant(prompt, profile) },
                                            onClear = { aiVm.clear() }
                                        )
                                    }
                                    OverlayRoute.None -> {
                                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                                            when (tab) {
                                                MainTab.HOME -> HomeDashboardScreen(
                                                    profile = profile,
                                                    students = students,
                                                    assessments = assessments,
                                                    attendance = attendance,
                                                    assignments = assignments,
                                                    resources = resources,
                                                    announcements = announcements,
                                                    dataSaverEnabled = dataSaver,
                                                    schoolWorkspace = schoolWorkspace,
                                                    isApprovedInSchool = isApprovedInSchool,
                                                    pendingJoinCount = joinRequests.size,
                                                    onSelectStudent = { vm.selectStudent(it) },
                                                    onOpenAssessments = { currentTab = MainTab.ASSESS },
                                                    onOpenReportCard = { overlay = OverlayRoute.ReportCard(it) },
                                                    onOpenAttendance = { currentTab = MainTab.ATTENDANCE },
                                                    onOpenAssignments = { currentTab = MainTab.TASKS },
                                                    onOpenLibrary = { currentTab = MainTab.LIBRARY },
                                                    onOpenSyncCenter = { overlay = OverlayRoute.SyncAndProfile },
                                                    onOpenAssistant = { overlay = OverlayRoute.AiAssistant },
                                                    onOpenStaffroomHub = { overlay = OverlayRoute.StaffroomHub },
                                                    onOpenParentSms = { overlay = OverlayRoute.ParentSms(null) },
                                                    onOpenSchoolSwitcher = { tabIdx -> schoolSwitcherTab = tabIdx },
                                                    onCancelPendingJoin = { vm.cancelJoinRequest() },
                                                    onImportLegacyRecords = { vm.importLegacyRecords() },
                                                    onQuickAddStudent = { showQuickAddStudent = true },
                                                    onQuickAddTeacher = { addDirectoryType = DirectoryEntryType.TEACHER },
                                                    onQuickAddParent = { addDirectoryType = DirectoryEntryType.PARENT },
                                                    onLoadSampleData = { vm.loadSampleData() },
                                                    onAddAnnouncement = { t, b, c, a, p, ok ->
                                                        vm.addAnnouncement(t, b, c, a, p, ok)
                                                    },
                                                    onDeleteAnnouncement = { vm.deleteAnnouncement(it) }
                                                )
                                                MainTab.ASSESS -> CbcAssessmentScreen(
                                                    profile = profile,
                                                    students = students,
                                                    assessments = assessments,
                                                    dataSaverEnabled = dataSaver,
                                                    onRecordAssessment = { stu, area, strand, sub, lvl, score, comp, ev, rem, ok ->
                                                        vm.recordAssessment(stu, area, strand, sub, lvl, score, comp, ev, rem, ok)
                                                    },
                                                    onDeleteAssessment = { vm.deleteAssessment(it) },
                                                    onOpenReportCard = { overlay = OverlayRoute.ReportCard(it) }
                                                )
                                                MainTab.ATTENDANCE -> AttendanceScreen(
                                                    profile = profile,
                                                    students = students,
                                                    attendance = attendance,
                                                    onMarkAttendance = { stu, d, st -> vm.markAttendance(stu, d, st) },
                                                    onExportFeedback = { msg ->
                                                        if (msg.contains("CSV", ignoreCase = true) || msg.contains("Export", ignoreCase = true)) {
                                                            vm.recordRegisterExported(msg)
                                                        }
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    }
                                                )
                                                MainTab.TASKS -> AssignmentsScreen(
                                                    profile = profile,
                                                    assignments = assignments,
                                                    onAddAssignment = { t, area, str, gr, due, ty, desc, max, ok ->
                                                        vm.addAssignment(t, area, str, gr, due, ty, desc, max, ok)
                                                    },
                                                    onToggleStatus = { vm.toggleAssignmentSubmission(it) },
                                                    onDeleteAssignment = { vm.deleteAssignment(it) }
                                                )
                                                MainTab.LIBRARY -> LibraryScreen(
                                                    profile = profile,
                                                    resources = resources,
                                                    dataSaverEnabled = dataSaver,
                                                    onTogglePin = { vm.toggleResourcePin(it) },
                                                    onAddResource = { t, area, gr, str, ty, sum, body, pin, ok ->
                                                        vm.addResource(t, area, gr, str, ty, sum, body, pin, ok)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    } // end ModalNavigationDrawer
                    if (showSignOutConfirm) {
                        SignOutConfirmDialog(
                            onConfirm = {
                                showSignOutConfirm = false
                                scope.launch { drawerState.close() }
                                performSignOut(context, scope)
                            },
                            onDismiss = { showSignOutConfirm = false }
                        )
                    }
                    if (showAppearanceSheet) {
                        AppearanceBottomSheet(
                            themeMode = themeMode,
                            colorPalette = colorPalette,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectPalette = onSelectPalette,
                            rainbowAutoShift = rainbowAutoShift,
                            rainbowHue = rainbowHue,
                            onToggleRainbowAutoShift = onToggleRainbowAutoShift,
                            onRainbowHueChange = onRainbowHueChange,
                            onDismiss = { showAppearanceSheet = false }
                        )
                    }
                    schoolSwitcherTab?.let { initialTab ->
                        SchoolSwitcherDialog(
                            profile = profile,
                            activeSchool = schoolWorkspace,
                            lookupResult = schoolLookupResult,
                            isBusy = isBusy,
                            initialTab = initialTab,
                            onLookup = { code -> vm.lookupSchool(code) },
                            onClearLookup = { vm.clearSchoolLookup() },
                            onSwitchSchool = { code ->
                                vm.switchSchool(code) { schoolSwitcherTab = null }
                            },
                            onRequestJoin = { code, role, note ->
                                vm.requestJoinSchool(code, role, note) { schoolSwitcherTab = null }
                            },
                            onCancelPending = { vm.cancelJoinRequest() },
                            onCreateSchool = { code, name, county, cat, reqApproval ->
                                vm.createSchool(code, name, county, cat, reqApproval) { schoolSwitcherTab = null }
                            },
                            onDismiss = {
                                schoolSwitcherTab = null
                                vm.clearSchoolLookup()
                            }
                        )
                    }
                    if (showQuickAddStudent) {
                        QuickAddStudentDialog(
                            schoolCategory = profile.schoolCategoryEnum,
                            onDismiss = { showQuickAddStudent = false },
                            onAdd = { name, upi, grade, stream, parentName, parentPhone, fee, gender ->
                                vm.addStudent(
                                    name, upi, grade, stream,
                                    CbcCurriculum.pathwayForGrade(grade),
                                    parentName, parentPhone, fee, gender
                                ) { showQuickAddStudent = false }
                            }
                        )
                    }
                    addDirectoryType?.let { initialType ->
                        AddDirectoryEntryDialog(
                            initialType = initialType,
                            existingStudents = students,
                            onDismiss = { addDirectoryType = null },
                            onAdd = { type, name, roleOrRel, assign, phone, email, code ->
                                vm.addDirectoryEntry(type, name, roleOrRel, assign, phone, email, code) {
                                    addDirectoryType = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
