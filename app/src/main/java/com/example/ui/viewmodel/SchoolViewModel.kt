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
import com.example.data.model.LearningResource
import com.example.data.model.ResourceType
import com.example.data.model.Student
import com.example.data.model.SyncMetadata
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.map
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

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(currentUserId).toUiStateFlow(tag = "students")

    val assessmentsState: StateFlow<UiState<List<CbcAssessment>>> =
        repository.observeAssessments(currentUserId).toUiStateFlow(tag = "assessments")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance(currentUserId).toUiStateFlow(tag = "attendance")

    val assignmentsState: StateFlow<UiState<List<Assignment>>> =
        repository.observeAssignments(currentUserId).toUiStateFlow(tag = "assignments")

    val resourcesState: StateFlow<UiState<List<LearningResource>>> =
        repository.observeResources(currentUserId).toUiStateFlow(tag = "resources")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements(currentUserId).toUiStateFlow(tag = "announcements")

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

    private fun actorName(): String =
        currentProfile()?.displayName?.ifBlank { defaultUserName } ?: defaultUserName.ifBlank { "ElimuHub Educator" }

    private fun activeTerm(): String = currentProfile()?.currentTerm ?: "Term 1"
    private fun activeYear(): String = currentProfile()?.academicYear ?: "2026"

    private fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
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
        preloadSample: Boolean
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
                academicYear = "2026",
                preloadSampleData = preloadSample
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Welcome to $schoolName!")
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err, "Could not complete school setup"))
            }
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
                fullName, upiNumber, gradeLevel, stream, pathway, parentName, parentPhone, feeBalanceKes, gender
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("$fullName added to roster")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not add learner"))
            }
        }
    }

    fun deleteStudent(studentId: String, name: String) {
        viewModelScope.launch {
            repository.deleteStudent(studentId)
                .onSuccess { emitMessage("Removed $name from roster") }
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
                assessedBy = actorName()
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Saved ${level.code} assessment for ${student.fullName}")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not save CBC assessment"))
            }
        }
    }

    fun deleteAssessment(id: String) {
        viewModelScope.launch {
            repository.deleteAssessment(id)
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
                note = note
            ).onSuccess {
                emitMessage("${student.fullName}: ${status.label}")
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
                title, learningArea, strand, gradeLevel, dueDate, type, description, maxScore, actorName(), total
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Assignment published")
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
            repository.updateAssignmentStatus(assignment, nextStatus, nextCount)
                .onSuccess { emitMessage("Marked as ${nextStatus.label}") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not update assignment")) }
        }
    }

    fun deleteAssignment(assignmentId: String) {
        viewModelScope.launch {
            repository.deleteAssignment(assignmentId)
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
                title, learningArea, gradeLevel, strand, resourceType, summary, contentBody, actorName(), offlinePinned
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
            repository.toggleResourceOfflinePin(resource.id, next)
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
            val res = repository.addAnnouncement(title, body, category, audience, actorName(), pinned)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Announcement posted")
                onSuccess()
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it, "Could not post notice"))
            }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
                .onSuccess { emitMessage("Announcement deleted") }
                .onFailure { emitMessage(friendlyFirestoreMessage(it, "Could not delete announcement")) }
        }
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
