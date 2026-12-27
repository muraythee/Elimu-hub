package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.NetworkMonitor
import com.example.data.firebase.RuralPreferences
import com.example.data.firebase.SchoolRepository
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.Assignment
import com.example.data.model.AssignmentStatus
import com.example.data.model.AssignmentType
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AudienceType
import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.DirectoryEntryType
import com.example.data.model.JoinRequestStatus
import com.example.data.model.LearningResource
import com.example.data.model.ResourceType
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolJoinRequest
import com.example.data.model.SchoolMember
import com.example.data.model.SchoolWorkspace
import com.example.data.model.StaffActionType
import com.example.data.model.StaffActivity
import com.example.data.model.StaffMessage
import com.example.data.model.StaffMessageTopic
import com.example.data.model.Student
import com.example.data.model.SyncMetadata
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SchoolViewModel(
    private val repository: SchoolRepository,
    private val networkMonitor: NetworkMonitor,
    private val ruralPrefs: RuralPreferences,
    val currentUserId: String,
    val defaultUserName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, "Stream error in $tag", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Failed to load $tag")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow(tag = "profile")

    private val activeSchoolCodeFlow: Flow<String> = profileState
        .map { state ->
            val raw = (state as? UiState.Success)?.data?.schoolCode.orEmpty()
            SchoolRepository.normalizeSchoolCode(raw)
        }
        .distinctUntilChanged()

    private val pendingSchoolCodeFlow: Flow<String> = profileState
        .map { state ->
            val raw = (state as? UiState.Success)?.data?.pendingSchoolCode.orEmpty()
            SchoolRepository.normalizeSchoolCode(raw)
        }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val schoolWorkspaceState: StateFlow<SchoolWorkspace?> = activeSchoolCodeFlow
        .flatMapLatest { code ->
            if (code.length < 3) flowOf(null)
            else repository.observeSchoolWorkspace(code, currentUserId)
                .onEach { ws ->
                    if (ws != null && currentUserId in ws.memberUids && ws.memberUids.size > 1) {
                        viewModelScope.launch {
                            repository.syncOwnDocsWithNewPeer(code, ws.memberUids)
                        }
                    }
                }
                .catch { emit(null) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    // Emits non-blank schoolCode only when current user is an approved member of that school.
    private val activeApprovedCodeFlow: Flow<String?> = schoolWorkspaceState
        .map { ws ->
            if (ws != null && currentUserId in ws.memberUids && ws.schoolCode.length >= 3) {
                ws.schoolCode
            } else {
                null
            }
        }
        .distinctUntilChanged()

    val isApprovedInActiveSchool: StateFlow<Boolean> = activeApprovedCodeFlow
        .map { it != null }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = false
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val studentsState: StateFlow<UiState<List<Student>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolStudents(code, currentUserId)
            else repository.observeStudents(currentUserId)
        }
        .toUiStateFlow(tag = "students")

    @OptIn(ExperimentalCoroutinesApi::class)
    val assessmentsState: StateFlow<UiState<List<CbcAssessment>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolAssessments(code, currentUserId)
            else repository.observeAssessments(currentUserId)
        }
        .toUiStateFlow(tag = "assessments")

    @OptIn(ExperimentalCoroutinesApi::class)
    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolAttendance(code, currentUserId)
            else repository.observeAttendance(currentUserId)
        }
        .toUiStateFlow(tag = "attendance")

    @OptIn(ExperimentalCoroutinesApi::class)
    val assignmentsState: StateFlow<UiState<List<Assignment>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolAssignments(code, currentUserId)
            else repository.observeAssignments(currentUserId)
        }
        .toUiStateFlow(tag = "assignments")

    @OptIn(ExperimentalCoroutinesApi::class)
    val resourcesState: StateFlow<UiState<List<LearningResource>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolResources(code, currentUserId)
            else repository.observeResources(currentUserId)
        }
        .toUiStateFlow(tag = "resources")

    @OptIn(ExperimentalCoroutinesApi::class)
    val announcementsState: StateFlow<UiState<List<Announcement>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolAnnouncements(code, currentUserId)
            else repository.observeAnnouncements(currentUserId)
        }
        .toUiStateFlow(tag = "announcements")

    @OptIn(ExperimentalCoroutinesApi::class)
    val directoryState: StateFlow<UiState<List<SchoolDirectoryEntry>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code != null) repository.multiSchool.observeSchoolDirectory(code, currentUserId)
            else repository.observeDirectory(currentUserId)
        }
        .toUiStateFlow(tag = "directory")

    @OptIn(ExperimentalCoroutinesApi::class)
    val schoolMembersState: StateFlow<UiState<List<SchoolMember>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code == null) flowOf(emptyList())
            else repository.observeSchoolMembers(code, currentUserId)
        }
        .toUiStateFlow(initial = UiState.Success(emptyList()), tag = "school_members")

    @OptIn(ExperimentalCoroutinesApi::class)
    val schoolActivitiesState: StateFlow<UiState<List<StaffActivity>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code == null) flowOf(emptyList())
            else repository.observeSchoolActivities(code, currentUserId)
        }
        .toUiStateFlow(initial = UiState.Success(emptyList()), tag = "school_activities")

    @OptIn(ExperimentalCoroutinesApi::class)
    val staffMessagesState: StateFlow<UiState<List<StaffMessage>>> = activeApprovedCodeFlow
        .flatMapLatest { code ->
            if (code == null) flowOf(emptyList())
            else repository.observeStaffMessages(code, currentUserId)
        }
        .toUiStateFlow(initial = UiState.Success(emptyList()), tag = "staff_messages")

    @OptIn(ExperimentalCoroutinesApi::class)
    val joinRequestsState: StateFlow<List<SchoolJoinRequest>> = schoolWorkspaceState
        .map { ws ->
            val isAdmin = ws != null && ws.isAdmin(currentUserId)
            Pair(if (isAdmin) ws?.schoolCode.orEmpty() else "", isAdmin)
        }
        .distinctUntilChanged()
        .flatMapLatest { (code, isAdmin) ->
            if (!isAdmin || code.length < 3) flowOf(emptyList())
            else repository.multiSchool.observeJoinRequests(code, isAdmin = true)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val myJoinRequestState: StateFlow<SchoolJoinRequest?> = pendingSchoolCodeFlow
        .flatMapLatest { pendingCode ->
            if (pendingCode.length < 3) flowOf(null)
            else repository.multiSchool.observeMyJoinRequest(pendingCode, currentUserId)
                .onEach { req ->
                    // When an admin approves the request, automatically switch into the school.
                    if (req != null && req.statusEnum == JoinRequestStatus.APPROVED) {
                        viewModelScope.launch {
                            val currentCode = SchoolRepository.normalizeSchoolCode(currentProfile()?.schoolCode.orEmpty())
                            if (currentCode != pendingCode) {
                                repository.multiSchool.switchActiveSchool(pendingCode)
                                    .onSuccess { ws ->
                                        repository.multiSchool.cancelJoinRequest(pendingCode)
                                        emitMessage("Approved! Welcome to ${ws.schoolName}")
                                    }
                            } else {
                                repository.multiSchool.cancelJoinRequest(pendingCode)
                            }
                        }
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    private val _schoolLookupResult = MutableStateFlow<Result<SchoolWorkspace?>?>(null)
    val schoolLookupResult: StateFlow<Result<SchoolWorkspace?>?> = _schoolLookupResult.asStateFlow()

    private val _sentSmsStudentIds = MutableStateFlow(ruralPrefs.getSentSmsKeys("Term 1", "2026"))
    val sentSmsStudentIds: StateFlow<Set<String>> = _sentSmsStudentIds.asStateFlow()

    init {
        viewModelScope.launch {
            profileState.collect { state ->
                val p = (state as? UiState.Success)?.data ?: return@collect
                _sentSmsStudentIds.value = ruralPrefs.getSentSmsKeys(p.currentTerm, p.academicYear)
            }
        }
    }

    val syncMetadata: StateFlow<SyncMetadata> = combine(
        networkMonitor.isOnline,
        repository.syncState
    ) { isOnline, pending ->
        SyncMetadata(
            isOnline = isOnline,
            hasPendingWrites = pending.hasPendingWrites,
            isFromCache = pending.isFromCache,
            pendingCount = pending.pendingDocuments
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SyncMetadata()
    )

    private val _dataSaverEnabled = MutableStateFlow(ruralPrefs.dataSaverEnabled)
    val dataSaverEnabled: StateFlow<Boolean> = _dataSaverEnabled.asStateFlow()

    private val _lastSyncedEpochMs = MutableStateFlow(ruralPrefs.lastSyncedEpochMs)
    val lastSyncedEpochMs: StateFlow<Long> = _lastSyncedEpochMs.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun activeApprovedSchool(): SchoolWorkspace? =
        schoolWorkspaceState.value?.takeIf { currentUserId in it.memberUids && it.schoolCode.length >= 3 }

    private fun actorName(): String =
        currentProfile()?.displayName?.ifBlank { defaultUserName } ?: defaultUserName.ifBlank { "ElimuHub Educator" }

    private fun activeTerm(): String = currentProfile()?.currentTerm ?: "Term 1"
    private fun activeYear(): String = currentProfile()?.academicYear ?: "2026"

    private fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private fun logActivity(actionType: StaffActionType, summary: String, targetGrade: String = "") {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.logStaffActivity(profile, actionType, summary, targetGrade)
        }
    }

    fun setDataSaver(enabled: Boolean) {
        ruralPrefs.dataSaverEnabled = enabled
        _dataSaverEnabled.value = enabled
        emitMessage(if (enabled) "Low-data mode enabled for rural connectivity" else "Standard media mode enabled")
    }

    fun syncNow() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.syncPendingWrites()
            _isBusy.value = false
            res.onSuccess {
                val now = System.currentTimeMillis()
                ruralPrefs.lastSyncedEpochMs = now
                _lastSyncedEpochMs.value = now
                emitMessage("All school records synced with the cloud")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Still offline — queued locally"))
            }
        }
    }

    fun completeOnboarding(
        displayName: String,
        schoolName: String,
        county: String,
        schoolCategory: com.example.data.model.SchoolCategory,
        contactPhone: String,
        contactEmail: String,
        role: WorkspaceRole,
        secondaryRoles: List<WorkspaceRole> = emptyList(),
        term: String,
        academicYear: String = "2026",
        joinSchoolCode: String = "",
        preloadSample: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createOrSetupProfile(
                displayName = displayName,
                schoolName = schoolName,
                county = county,
                schoolCategory = schoolCategory,
                contactPhone = contactPhone,
                contactEmail = contactEmail,
                role = role,
                secondaryRoles = secondaryRoles,
                currentTerm = term,
                academicYear = academicYear.trim().ifBlank { "2026" },
                preloadSampleData = preloadSample
            )
            res.onSuccess {
                val cleanJoinCode = joinSchoolCode.trim().uppercase()
                if (cleanJoinCode.isNotBlank()) {
                    val profileForJoin = UserProfile(
                        id = currentUserId,
                        userId = currentUserId,
                        displayName = displayName,
                        schoolName = schoolName,
                        county = county,
                        schoolCategory = schoolCategory.name,
                        contactPhone = contactPhone,
                        contactEmail = contactEmail,
                        workspaceRole = role.name,
                        secondaryRoles = secondaryRoles.map { it.name },
                        currentTerm = term,
                        academicYear = academicYear.trim().ifBlank { "2026" }
                    )
                    val joinRes = repository.multiSchool.requestToJoinSchool(
                        profile = profileForJoin,
                        rawSchoolCode = cleanJoinCode,
                        requestedRole = role,
                        note = "Joined during registration"
                    )
                    joinRes.onSuccess { status ->
                        if (status.startsWith("JOINED:")) {
                            emitMessage("Welcome to $schoolName — connected to $cleanJoinCode")
                        } else {
                            emitMessage("Welcome! Join request sent to school $cleanJoinCode")
                        }
                    }.onFailure {
                        emitMessage("Welcome to $schoolName! You can retry joining $cleanJoinCode from Switch School.")
                    }
                } else {
                    emitMessage("Welcome to $schoolName!")
                }
                onComplete()
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not complete school setup"))
            }
            _isBusy.value = false
        }
    }

    fun updateSchoolCategory(category: com.example.data.model.SchoolCategory) {
        viewModelScope.launch {
            repository.switchSchoolCategory(category)
                .onSuccess { emitMessage("School registered as ${category.label} (${category.gradeRange})") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update school category")) }
        }
    }

    fun updateContactDetails(phone: String, email: String) {
        viewModelScope.launch {
            repository.updateContactDetails(phone, email)
                .onSuccess { emitMessage("Contact phone and email saved") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not save contact details")) }
        }
    }

    fun switchRole(role: WorkspaceRole) {
        viewModelScope.launch {
            val currentSecondary = currentProfile()?.secondaryRoleEnums ?: emptyList()
            repository.switchWorkspaceRole(role, currentSecondary)
                .onSuccess { emitMessage("Switched primary role to ${role.label}") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not switch role")) }
        }
    }

    fun toggleSecondaryRole(role: WorkspaceRole) {
        viewModelScope.launch {
            val profile = currentProfile() ?: return@launch
            val primary = profile.roleEnum
            if (role == primary || role !in primary.compatibleSecondaryRoles) {
                emitMessage("${role.label} cannot be paired with ${primary.label}")
                return@launch
            }
            val current = profile.secondaryRoleEnums.toMutableList()
            val added = if (role in current) {
                current.remove(role)
                false
            } else {
                if (current.size >= 5) {
                    emitMessage("Maximum of 5 additional roles reached")
                    return@launch
                }
                current.add(role)
                true
            }
            repository.updateSecondaryRoles(primary, current)
                .onSuccess {
                    emitMessage(
                        if (added) "Added ${role.label} as an additional role"
                        else "Removed ${role.label} from additional roles"
                    )
                }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update additional roles")) }
        }
    }

    fun selectStudent(studentId: String) {
        viewModelScope.launch {
            repository.updateSelectedStudent(studentId)
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Failed to update selection")) }
        }
    }

    fun updateTerm(term: String) {
        viewModelScope.launch {
            repository.updateTerm(term)
                .onSuccess { emitMessage("Active term updated to $term") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Failed to update term")) }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedSampleWorkspace(
                teacherName = actorName(),
                term = activeTerm(),
                academicYear = activeYear()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Loaded CBC starter learners, assessments & digital textbooks")
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Failed to load starter data"))
            }
        }
    }

    fun addStudent(
        fullName: String,
        upiNumber: String,
        gradeLevel: String,
        stream: String,
        pathway: String,
        parentName: String,
        parentPhone: String,
        feeBalanceKes: Long,
        gender: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addStudent(
                fullName, upiNumber, gradeLevel, stream, pathway, parentName, parentPhone, feeBalanceKes, gender,
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("$fullName added to roster")
                logActivity(StaffActionType.LEARNER, "Enrolled learner $fullName ($gradeLevel $stream)", gradeLevel)
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not add learner"))
            }
        }
    }

    fun updateStudentPhone(studentId: String, studentName: String, parentPhone: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateStudentPhone(studentId, parentPhone, activeSchool = activeApprovedSchool())
                .onSuccess {
                    emitMessage("Saved guardian phone for $studentName")
                    onSuccess()
                }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update phone number")) }
        }
    }

    fun deleteStudent(studentId: String, name: String) {
        viewModelScope.launch {
            repository.deleteStudent(studentId, activeSchool = activeApprovedSchool())
                .onSuccess {
                    emitMessage("Removed $name from roster")
                    logActivity(StaffActionType.LEARNER, "Removed learner $name from roster")
                }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not remove learner")) }
        }
    }

    fun recordAssessment(
        student: Student,
        learningArea: String,
        strand: String,
        subStrand: String,
        level: CbcLevel,
        numericScore: Int,
        coreCompetency: String,
        evidenceNote: String,
        teacherRemark: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addAssessment(
                student = student,
                learningArea = learningArea,
                strand = strand,
                subStrand = subStrand,
                level = level,
                numericScore = numericScore,
                term = activeTerm(),
                academicYear = activeYear(),
                coreCompetency = coreCompetency,
                evidenceNote = evidenceNote,
                teacherRemark = teacherRemark,
                assessedBy = actorName(),
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Saved ${level.code} assessment for ${student.fullName}")
                logActivity(
                    StaffActionType.ASSESSMENT,
                    "Recorded ${level.code} ($numericScore%) in $learningArea for ${student.fullName}",
                    student.gradeLevel
                )
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not save CBC assessment"))
            }
        }
    }

    fun deleteAssessment(id: String) {
        viewModelScope.launch {
            repository.deleteAssessment(id, activeSchool = activeApprovedSchool())
                .onSuccess { emitMessage("Assessment deleted") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not delete assessment")) }
        }
    }

    fun markAttendance(student: Student, dateKey: String, status: AttendanceStatus, note: String = "") {
        viewModelScope.launch {
            repository.markAttendance(
                student = student,
                dateKey = dateKey,
                status = status,
                term = activeTerm(),
                recordedBy = actorName(),
                note = note,
                activeSchool = activeApprovedSchool()
            ).onSuccess {
                emitMessage("${student.fullName}: ${status.label}")
                logActivity(
                    StaffActionType.ATTENDANCE,
                    "Marked ${student.fullName} ${status.label} ($dateKey)",
                    student.gradeLevel
                )
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Failed to update attendance"))
            }
        }
    }

    fun addAssignment(
        title: String,
        learningArea: String,
        strand: String,
        gradeLevel: String,
        dueDate: String,
        type: AssignmentType,
        description: String,
        maxScore: Int,
        onSuccess: () -> Unit = {}
    ) {
        val total = (studentsState.value as? UiState.Success)?.data?.size?.coerceAtLeast(1) ?: 28
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addAssignment(
                title, learningArea, strand, gradeLevel, dueDate, type, description, maxScore, actorName(), total,
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Assignment published")
                logActivity(StaffActionType.ASSIGNMENT, "Published '$title' ($learningArea)", gradeLevel)
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not publish assignment"))
            }
        }
    }

    fun toggleAssignmentSubmission(assignment: Assignment) {
        val nextStatus = when (assignment.statusEnum) {
            AssignmentStatus.ACTIVE -> AssignmentStatus.SUBMITTED
            AssignmentStatus.SUBMITTED -> AssignmentStatus.GRADED
            AssignmentStatus.GRADED -> AssignmentStatus.ACTIVE
        }
        val nextCount = when (nextStatus) {
            AssignmentStatus.ACTIVE -> (assignment.submittedCount - 1L).coerceAtLeast(0L)
            AssignmentStatus.SUBMITTED -> (assignment.submittedCount + 1L).coerceAtMost(assignment.totalCount)
            AssignmentStatus.GRADED -> assignment.totalCount
        }
        viewModelScope.launch {
            repository.updateAssignmentStatus(assignment, nextStatus, nextCount, activeSchool = activeApprovedSchool())
                .onSuccess { emitMessage("Marked as ${nextStatus.label}") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update assignment")) }
        }
    }

    fun deleteAssignment(assignmentId: String) {
        viewModelScope.launch {
            repository.deleteAssignment(assignmentId, activeSchool = activeApprovedSchool())
                .onSuccess { emitMessage("Assignment removed") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not remove assignment")) }
        }
    }

    fun addResource(
        title: String,
        learningArea: String,
        gradeLevel: String,
        strand: String,
        resourceType: ResourceType,
        summary: String,
        contentBody: String,
        offlinePinned: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addResource(
                title, learningArea, gradeLevel, strand, resourceType, summary, contentBody, actorName(), offlinePinned,
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Resource added to digital library")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not add resource"))
            }
        }
    }

    fun toggleResourcePin(resource: LearningResource) {
        val next = !resource.offlinePinned
        viewModelScope.launch {
            repository.toggleResourceOfflinePin(resource.id, next, activeSchool = activeApprovedSchool())
                .onSuccess {
                    emitMessage(
                        if (next) "Pinned '${resource.title}' for offline reading"
                        else "Unpinned from offline shelf"
                    )
                }.onFailure {
                    emitMessage(friendlyFirestoreMessage(it, "Could not update offline pin"))
                }
        }
    }

    fun addAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        audience: AudienceType,
        pinned: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addAnnouncement(
                title, body, category, audience, actorName(), pinned,
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Announcement posted")
                logActivity(StaffActionType.NOTICE, "Posted school notice: $title")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not post notice"))
            }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id, activeSchool = activeApprovedSchool())
                .onSuccess { emitMessage("Announcement deleted") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not delete announcement")) }
        }
    }

    // --- DIRECTORY (TEACHERS & PARENTS) ---

    fun addDirectoryEntry(
        entryType: DirectoryEntryType,
        fullName: String,
        roleOrRelation: String,
        assignment: String,
        contactPhone: String,
        contactEmail: String,
        staffCode: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addDirectoryEntry(
                entryType = entryType,
                fullName = fullName,
                roleOrRelation = roleOrRelation,
                assignment = assignment,
                contactPhone = contactPhone,
                contactEmail = contactEmail,
                staffCode = staffCode,
                addedBy = actorName(),
                activeSchool = activeApprovedSchool()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Added ${entryType.label.lowercase()}: $fullName")
                logActivity(
                    StaffActionType.SCHOOL,
                    "Added ${entryType.label.lowercase()} $fullName ($roleOrRelation)"
                )
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not add ${entryType.label.lowercase()}"))
            }
        }
    }

    fun deleteDirectoryEntry(entryId: String, name: String) {
        viewModelScope.launch {
            repository.deleteDirectoryEntry(entryId, activeSchool = activeApprovedSchool())
                .onSuccess { emitMessage("Removed $name from directory") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not remove entry")) }
        }
    }

    // --- MULTI-SCHOOL ISOLATION, APPROVAL & SWITCHING ---

    fun lookupSchool(rawCode: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _schoolLookupResult.value = repository.multiSchool.lookupSchoolPreview(rawCode)
            _isBusy.value = false
        }
    }

    fun clearSchoolLookup() {
        _schoolLookupResult.value = null
    }

    fun createSchool(
        rawSchoolCode: String,
        schoolName: String,
        county: String,
        category: SchoolCategory,
        requireApproval: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.createSchoolWorkspace(
                profile = profile,
                rawSchoolCode = rawSchoolCode,
                schoolName = schoolName,
                county = county,
                schoolCategory = category,
                joinPolicy = if (requireApproval) "APPROVAL_REQUIRED" else "OPEN"
            )
            _isBusy.value = false
            res.onSuccess { code ->
                emitMessage("Created isolated school $code")
                _schoolLookupResult.value = null
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not create school"))
            }
        }
    }

    fun requestJoinSchool(
        rawSchoolCode: String,
        requestedRole: WorkspaceRole,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.requestToJoinSchool(
                profile = profile,
                rawSchoolCode = rawSchoolCode,
                requestedRole = requestedRole,
                note = note
            )
            _isBusy.value = false
            res.onSuccess { status ->
                if (status.startsWith("JOINED:")) {
                    val code = status.removePrefix("JOINED:")
                    emitMessage("Connected to school $code")
                } else {
                    val code = status.removePrefix("PENDING:")
                    emitMessage("Join request sent to $code for Principal approval")
                }
                _schoolLookupResult.value = null
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not send join request"))
            }
        }
    }

    fun cancelJoinRequest() {
        val pending = currentProfile()?.pendingSchoolCode.orEmpty()
        if (pending.isBlank()) return
        viewModelScope.launch {
            repository.multiSchool.cancelJoinRequest(pending)
                .onSuccess { emitMessage("Cancelled join request for $pending") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not cancel request")) }
        }
    }

    fun approveJoinRequest(request: SchoolJoinRequest, makeAdmin: Boolean = false) {
        val admin = currentProfile() ?: return
        val school = activeApprovedSchool() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.approveJoinRequest(admin, school, request, makeAdmin)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Approved ${request.displayName} into ${school.schoolName}")
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not approve request"))
            }
        }
    }

    fun declineJoinRequest(request: SchoolJoinRequest) {
        val admin = currentProfile() ?: return
        val school = activeApprovedSchool() ?: return
        viewModelScope.launch {
            repository.multiSchool.declineJoinRequest(admin, school.schoolCode, request.requesterUid)
                .onSuccess { emitMessage("Declined request from ${request.displayName}") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not decline request")) }
        }
    }

    fun removeSchoolMember(targetUid: String, displayName: String) {
        val admin = currentProfile() ?: return
        val school = activeApprovedSchool() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.removeSchoolMember(admin, school, targetUid)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Removed $displayName from ${school.schoolName}")
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not remove member"))
            }
        }
    }

    fun updateJoinPolicy(requireApproval: Boolean) {
        val school = activeApprovedSchool() ?: return
        viewModelScope.launch {
            repository.multiSchool.updateSchoolJoinPolicy(school.schoolCode, requireApproval)
                .onSuccess {
                    emitMessage(
                        if (requireApproval) "Approval required to join ${school.schoolCode}"
                        else "Open join enabled for ${school.schoolCode}"
                    )
                }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update join policy")) }
        }
    }

    fun switchSchool(rawSchoolCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.switchActiveSchool(rawSchoolCode)
            _isBusy.value = false
            res.onSuccess { ws ->
                emitMessage("Switched to ${ws.schoolName}")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not switch school"))
            }
        }
    }

    fun importLegacyRecords() {
        val school = activeApprovedSchool() ?: run {
            emitMessage("Create or join an approved school workspace first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.multiSchool.importLegacyRecordsToSchool(school)
            _isBusy.value = false
            res.onSuccess { count ->
                emitMessage(
                    if (count > 0) "Imported $count personal records into ${school.schoolName}"
                    else "No personal records found to import"
                )
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not import records"))
            }
        }
    }

    fun joinSchool(rawSchoolCode: String, onSuccess: () -> Unit = {}) {
        val profile = currentProfile() ?: return
        requestJoinSchool(rawSchoolCode, profile.roleEnum, "", onSuccess)
    }

    fun postStaffMessage(
        topic: StaffMessageTopic,
        body: String,
        pinned: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.postStaffMessage(profile, topic, body, pinned)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Posted to Staffroom board")
                logActivity(StaffActionType.MESSAGE, "Posted in ${topic.label}: ${body.trim().take(80)}")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not post message"))
            }
        }
    }

    fun toggleStaffMessagePin(message: StaffMessage) {
        val code = currentProfile()?.schoolCode ?: return
        viewModelScope.launch {
            repository.toggleStaffMessagePin(code, message.id, !message.pinned)
                .onSuccess { emitMessage(if (!message.pinned) "Message pinned" else "Message unpinned") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update pin")) }
        }
    }

    fun deleteStaffMessage(messageId: String) {
        val code = currentProfile()?.schoolCode ?: return
        viewModelScope.launch {
            repository.deleteStaffMessage(code, messageId)
                .onSuccess { emitMessage("Message removed") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not remove message")) }
        }
    }

    fun recordRegisterExported(label: String = "Exported digital register to Excel CSV") {
        logActivity(StaffActionType.REGISTER, label)
    }

    // --- PARENT SMS DISPATCH TRACKING ---

    fun markSmsSent(student: Student) {
        val term = activeTerm()
        val year = activeYear()
        ruralPrefs.markSmsSent(student.id, term, year)
        _sentSmsStudentIds.value = ruralPrefs.getSentSmsKeys(term, year)
        logActivity(StaffActionType.SMS, "Prepared CBC SMS result for ${student.fullName}'s guardian", student.gradeLevel)
    }

    fun toggleSmsSent(student: Student) {
        val term = activeTerm()
        val year = activeYear()
        val current = _sentSmsStudentIds.value
        if (student.id in current) {
            ruralPrefs.clearSmsSent(student.id, term, year)
            emitMessage("Unmarked SMS for ${student.fullName}")
        } else {
            ruralPrefs.markSmsSent(student.id, term, year)
            emitMessage("Marked ${student.fullName}'s parent as texted")
            logActivity(StaffActionType.SMS, "Marked parent SMS sent for ${student.fullName}", student.gradeLevel)
        }
        _sentSmsStudentIds.value = ruralPrefs.getSentSmsKeys(term, year)
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }

    private companion object {
        const val TAG = "SchoolVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
