package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.cbc.CbcSeedData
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
import com.example.data.model.LearningResource
import com.example.data.model.ResourceType
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolMember
import com.example.data.model.SchoolWorkspace
import com.example.data.model.StaffActionType
import com.example.data.model.StaffActivity
import com.example.data.model.StaffMessage
import com.example.data.model.StaffMessageTopic
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class PendingSyncState(
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false,
    val pendingDocuments: Int = 0
)

class SchoolRepository(
    val db: FirebaseFirestore,
    val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createOfflineEnabledFirestore(context.applicationContext)
    )

    val multiSchool = MultiSchoolRepository(db, auth)

    private val _syncState = MutableStateFlow(PendingSyncState())
    val syncState: StateFlow<PendingSyncState> = _syncState.asStateFlow()

    private val pendingByCollection = mutableMapOf<String, Int>()
    private var lastFromCache = false

    private fun updateCollectionSync(collection: String, pendingDocs: Int, fromCache: Boolean) {
        synchronized(pendingByCollection) {
            pendingByCollection[collection] = pendingDocs
            lastFromCache = fromCache
            val total = pendingByCollection.values.sum()
            _syncState.value = PendingSyncState(
                hasPendingWrites = total > 0,
                isFromCache = fromCache,
                pendingDocuments = total
            )
        }
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun targetCollection(
        uid: String,
        activeSchool: SchoolWorkspace?,
        name: String
    ) = if (activeSchool != null && uid in activeSchool.memberUids && activeSchool.schoolCode.length >= 3) {
        db.collection("schools").document(activeSchool.schoolCode).collection(name)
    } else {
        userDoc(uid).collection(name)
    }

    private fun withSchoolMeta(
        uid: String,
        activeSchool: SchoolWorkspace?,
        base: Map<String, Any>
    ): Map<String, Any> {
        if (activeSchool == null || uid !in activeSchool.memberUids || activeSchool.schoolCode.length < 3) {
            return base
        }
        return base + mapOf(
            "schoolCode" to activeSchool.schoolCode,
            "memberUids" to activeSchool.memberUids.take(60)
        )
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- REALTIME STREAMS (WITH OFFLINE CACHE & PENDING METADATA) ---

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "UID required" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "profile",
                        if (snapshot.metadata.hasPendingWrites()) 1 else 0,
                        snapshot.metadata.isFromCache
                    )
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeStudents(uid: String): Flow<List<Student>> = flow {
        val path = "users/$uid/students"
        emitAll(
            userDoc(uid).collection("students")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "students",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        Student::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase(Locale.getDefault()) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAssessments(uid: String): Flow<List<CbcAssessment>> = flow {
        val path = "users/$uid/assessments"
        emitAll(
            userDoc(uid).collection("assessments")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "assessments",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        CbcAssessment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAttendance(uid: String): Flow<List<AttendanceRecord>> = flow {
        val path = "users/$uid/attendance"
        emitAll(
            userDoc(uid).collection("attendance")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "attendance",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<AttendanceRecord> { it.dateKey }
                            .thenBy { it.studentName }
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAssignments(uid: String): Flow<List<Assignment>> = flow {
        val path = "users/$uid/assignments"
        emitAll(
            userDoc(uid).collection("assignments")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "assignments",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        Assignment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dueDate }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeResources(uid: String): Flow<List<LearningResource>> = flow {
        val path = "users/$uid/resources"
        emitAll(
            userDoc(uid).collection("resources")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "resources",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        LearningResource::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LearningResource> { it.offlinePinned }
                            .thenBy { it.learningArea }
                            .thenBy { it.title }
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAnnouncements(uid: String): Flow<List<Announcement>> = flow {
        val path = "users/$uid/announcements"
        emitAll(
            userDoc(uid).collection("announcements")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "announcements",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        Announcement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Announcement> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDirectory(uid: String): Flow<List<SchoolDirectoryEntry>> = flow {
        val path = "users/$uid/directory"
        emitAll(
            userDoc(uid).collection("directory")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    updateCollectionSync(
                        "directory",
                        snapshot.documents.count { it.metadata.hasPendingWrites() },
                        snapshot.metadata.isFromCache
                    )
                    snapshot.toObjects(
                        SchoolDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<SchoolDirectoryEntry> { it.entryType }
                            .thenBy { it.fullName.lowercase(Locale.getDefault()) }
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- SHARED LIVE SCHOOL WORKSPACE (KEYED BY SCHOOL CODE, NON-PII ONLY) ---

    private fun schoolDoc(schoolCode: String) = db.collection("schools").document(schoolCode)

    fun observeSchoolWorkspace(schoolCode: String, uid: String): Flow<SchoolWorkspace?> = flow {
        val clean = normalizeSchoolCode(schoolCode)
        if (clean.length < 3) {
            emit(null)
            return@flow
        }
        val path = "schools/$clean"
        emitAll(
            schoolDoc(clean)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        SchoolWorkspace::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeSchoolMembers(schoolCode: String, uid: String): Flow<List<SchoolMember>> = flow {
        val clean = normalizeSchoolCode(schoolCode)
        if (clean.length < 3) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$clean/members"
        emitAll(
            schoolDoc(clean).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        SchoolMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.lastActiveAt ?: it.updatedAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSchoolActivities(schoolCode: String, uid: String): Flow<List<StaffActivity>> = flow {
        val clean = normalizeSchoolCode(schoolCode)
        if (clean.length < 3) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$clean/activities"
        emitAll(
            schoolDoc(clean).collection("activities")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(80)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStaffMessages(schoolCode: String, uid: String): Flow<List<StaffMessage>> = flow {
        val clean = normalizeSchoolCode(schoolCode)
        if (clean.length < 3) {
            emit(emptyList())
            return@flow
        }
        val path = "schools/$clean/messages"
        emitAll(
            schoolDoc(clean).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<StaffMessage> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- SYNC CONTROLS FOR RURAL OFFLINE MODE ---

    suspend fun syncPendingWrites(): Result<Unit> = try {
        db.enableNetwork().await()
        db.waitForPendingWrites().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "sync/waitForPendingWrites")
        Result.failure(e)
    }

    // --- PROFILE & ONBOARDING ---

    suspend fun createOrSetupProfile(
        displayName: String,
        schoolName: String,
        county: String,
        schoolCategory: com.example.data.model.SchoolCategory,
        contactPhone: String,
        contactEmail: String,
        role: WorkspaceRole,
        secondaryRoles: List<WorkspaceRole> = emptyList(),
        currentTerm: String,
        academicYear: String,
        preloadSampleData: Boolean
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "ElimuHub Educator" }.take(100)
            val cleanSchool = schoolName.trim().ifBlank {
                if (schoolCategory == com.example.data.model.SchoolCategory.SENIOR_SECONDARY) {
                    "Rift Valley Senior School"
                } else "Rift Valley Comprehensive School"
            }.take(120)
            val cleanCounty = county.trim().ifBlank { "Nakuru" }.take(60)
            path = "users/$uid"

            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "schoolName" to cleanSchool,
                "schoolCode" to "RV-${(1000..9999).random()}",
                "county" to cleanCounty,
                "schoolCategory" to schoolCategory.name,
                "contactPhone" to contactPhone.trim().take(40),
                "contactEmail" to contactEmail.trim().take(120),
                "workspaceRole" to role.name,
                "secondaryRoles" to secondaryRoles
                    .filter { it != role && it in role.compatibleSecondaryRoles }
                    .distinct()
                    .take(5)
                    .map { it.name },
                "currentTerm" to if (currentTerm in listOf("Term 1", "Term 2", "Term 3")) currentTerm else "Term 1",
                "academicYear" to academicYear.take(10).ifBlank { "2026" },
                "selectedStudentId" to if (preloadSampleData) "stu_amani" else "",
                "seeded" to preloadSampleData,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).set(payload).await()

            if (preloadSampleData) {
                seedSampleWorkspace(uid, cleanName, currentTerm, academicYear).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchSchoolCategory(category: com.example.data.model.SchoolCategory): Result<Unit> =
        updateProfileFields(mapOf("schoolCategory" to category.name))

    suspend fun updateContactDetails(phone: String, email: String): Result<Unit> =
        updateProfileFields(
            mapOf(
                "contactPhone" to phone.trim().take(40),
                "contactEmail" to email.trim().take(120)
            )
        )

    suspend fun switchWorkspaceRole(
        role: WorkspaceRole,
        currentSecondary: List<WorkspaceRole> = emptyList()
    ): Result<Unit> {
        val allowedSecondary = currentSecondary
            .filter { it != role && it in role.compatibleSecondaryRoles }
            .distinct()
            .take(5)
            .map { it.name }
        return updateProfileFields(
            mapOf(
                "workspaceRole" to role.name,
                "secondaryRoles" to allowedSecondary
            )
        )
    }

    suspend fun updateSecondaryRoles(
        primaryRole: WorkspaceRole,
        secondaryRoles: List<WorkspaceRole>
    ): Result<Unit> {
        val sanitized = secondaryRoles
            .filter { it != primaryRole && it in primaryRole.compatibleSecondaryRoles }
            .distinct()
            .take(5)
            .map { it.name }
        return updateProfileFields(mapOf("secondaryRoles" to sanitized))
    }

    suspend fun updateSelectedStudent(studentId: String): Result<Unit> = updateProfileFields(
        mapOf("selectedStudentId" to studentId.take(128))
    )

    suspend fun updateTerm(term: String): Result<Unit> = updateProfileFields(
        mapOf("currentTerm" to if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 1")
    )

    private suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleWorkspace(
        uidOverride: String? = null,
        teacherName: String,
        term: String = "Term 1",
        academicYear: String = "2026"
    ): Result<Unit> {
        var path = "users/batch"
        return try {
            val uid = uidOverride ?: requireUserId()
            val safeTeacher = teacherName.trim().ifBlank { "Mwalimu Wanjiku" }.take(100)
            val safeTerm = if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 1"
            path = "users/$uid"
            val batch = db.batch()
            val root = userDoc(uid)

            // 1. Students
            CbcSeedData.students.forEach { s ->
                batch.set(
                    root.collection("students").document(s.id),
                    mapOf(
                        "userId" to uid,
                        "fullName" to s.fullName,
                        "upiNumber" to s.upiNumber,
                        "gradeLevel" to s.gradeLevel,
                        "stream" to s.stream,
                        "pathway" to s.pathway,
                        "parentName" to s.parentName,
                        "parentPhone" to s.parentPhone,
                        "feeBalanceKes" to s.feeBalanceKes,
                        "gender" to s.gender,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 2. CBC Assessments
            CbcSeedData.assessments.forEach { a ->
                batch.set(
                    root.collection("assessments").document(a.id),
                    mapOf(
                        "userId" to uid,
                        "studentId" to a.studentId,
                        "studentName" to a.studentName,
                        "gradeLevel" to a.gradeLevel,
                        "learningArea" to a.learningArea,
                        "strand" to a.strand,
                        "subStrand" to a.subStrand,
                        "competencyLevel" to a.competencyLevel,
                        "numericScore" to a.numericScore,
                        "term" to safeTerm,
                        "academicYear" to academicYear,
                        "coreCompetency" to a.coreCompetency,
                        "evidenceNote" to a.evidenceNote,
                        "teacherRemark" to a.teacherRemark,
                        "assessedBy" to safeTeacher,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 3. Attendance history (last 5 school days)
            val patternStatuses = listOf(
                AttendanceStatus.PRESENT,
                AttendanceStatus.PRESENT,
                AttendanceStatus.PRESENT,
                AttendanceStatus.LATE,
                AttendanceStatus.PRESENT
            )
            CbcSeedData.students.forEachIndexed { sIdx, s ->
                for (dayBack in 0..4) {
                    val dateKey = CbcSeedData.dateOffset(-dayBack)
                    val status = when {
                        sIdx == 2 && dayBack == 2 -> AttendanceStatus.ABSENT
                        sIdx == 1 && dayBack == 1 -> AttendanceStatus.LATE
                        sIdx == 4 && dayBack == 3 -> AttendanceStatus.EXCUSED
                        else -> patternStatuses[(sIdx + dayBack) % patternStatuses.size]
                    }
                    val docId = "${s.id}_$dateKey".replace("-", "_")
                    batch.set(
                        root.collection("attendance").document(docId),
                        mapOf(
                            "userId" to uid,
                            "studentId" to s.id,
                            "studentName" to s.fullName,
                            "gradeLevel" to s.gradeLevel,
                            "dateKey" to dateKey,
                            "status" to status.name,
                            "term" to safeTerm,
                            "note" to when (status) {
                                AttendanceStatus.ABSENT -> "Family trip — guardian notified"
                                AttendanceStatus.LATE -> "Morning bus delay"
                                AttendanceStatus.EXCUSED -> "Clinic visit"
                                AttendanceStatus.PRESENT -> ""
                            },
                            "recordedBy" to safeTeacher,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // 4. Assignments
            CbcSeedData.assignments.forEach { asg ->
                batch.set(
                    root.collection("assignments").document(asg.id),
                    mapOf(
                        "userId" to uid,
                        "title" to asg.title,
                        "learningArea" to asg.learningArea,
                        "strand" to asg.strand,
                        "gradeLevel" to asg.gradeLevel,
                        "dueDate" to CbcSeedData.dateOffset(asg.daysFromToday),
                        "assignmentType" to asg.assignmentType,
                        "status" to asg.status,
                        "description" to asg.description,
                        "maxScore" to asg.maxScore,
                        "createdBy" to safeTeacher,
                        "submittedCount" to asg.submittedCount,
                        "totalCount" to asg.totalCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 5. Learning Resources / Digital Textbooks
            CbcSeedData.resources.forEach { r ->
                batch.set(
                    root.collection("resources").document(r.id),
                    mapOf(
                        "userId" to uid,
                        "title" to r.title,
                        "learningArea" to r.learningArea,
                        "gradeLevel" to r.gradeLevel,
                        "strand" to r.strand,
                        "resourceType" to r.resourceType,
                        "summary" to r.summary,
                        "contentBody" to r.contentBody,
                        "chapterCount" to r.chapterCount,
                        "readingTimeMin" to r.readingTimeMin,
                        "offlinePinned" to r.offlinePinned,
                        "authorName" to r.authorName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 6. Announcements
            CbcSeedData.announcements.forEach { ann ->
                batch.set(
                    root.collection("announcements").document(ann.id),
                    mapOf(
                        "userId" to uid,
                        "title" to ann.title,
                        "body" to ann.body,
                        "category" to ann.category,
                        "targetAudience" to ann.targetAudience,
                        "authorName" to ann.authorName,
                        "pinned" to ann.pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.update(
                root,
                mapOf(
                    "seeded" to true,
                    "selectedStudentId" to "stu_amani",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- STUDENTS ---

    suspend fun addStudent(
        fullName: String,
        upiNumber: String,
        gradeLevel: String,
        stream: String,
        pathway: String,
        parentName: String,
        parentPhone: String,
        feeBalanceKes: Long,
        gender: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "users/students"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanUpi = upiNumber.trim().ifBlank { "UPI-KE-${(100000..999999).random()}" }
            require(cleanName.length >= 2) { "Learner name must be at least 2 characters." }
            val ref = targetCollection(uid, activeSchool, "students").document()
            path = ref.path
            val payload = withSchoolMeta(
                uid, activeSchool,
                mapOf(
                    "userId" to uid,
                    "fullName" to cleanName.take(100),
                    "upiNumber" to cleanUpi.take(40),
                    "gradeLevel" to gradeLevel.trim().take(30),
                    "stream" to stream.trim().ifBlank { "East" }.take(40),
                    "pathway" to pathway.trim().take(60),
                    "parentName" to parentName.trim().ifBlank { "Guardian" }.take(100),
                    "parentPhone" to parentPhone.trim().take(30),
                    "feeBalanceKes" to feeBalanceKes.coerceIn(0L, 5_000_000L),
                    "gender" to if (gender == "M") "M" else "F",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentFee(
        studentId: String,
        newBalanceKes: Long,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "students/$studentId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "students").document(studentId)
            path = ref.path
            ref.update(
                mapOf(
                    "feeBalanceKes" to newBalanceKes.coerceIn(0L, 5_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentPhone(
        studentId: String,
        parentPhone: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "students/$studentId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "students").document(studentId)
            path = ref.path
            ref.update(
                mapOf(
                    "parentPhone" to parentPhone.trim().take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(
        studentId: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "students/$studentId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "students").document(studentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CBC ASSESSMENTS ---

    suspend fun addAssessment(
        student: Student,
        learningArea: String,
        strand: String,
        subStrand: String,
        level: CbcLevel,
        numericScore: Int,
        term: String,
        academicYear: String,
        coreCompetency: String,
        evidenceNote: String,
        teacherRemark: String,
        assessedBy: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "assessments"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Please select a learner." }
            require(learningArea.trim().length >= 2) { "Learning area is required." }
            require(strand.trim().length >= 2) { "Strand is required." }
            val ref = targetCollection(uid, activeSchool, "assessments").document()
            path = ref.path
            val payload = withSchoolMeta(
                uid, activeSchool,
                mapOf(
                    "userId" to uid,
                    "studentId" to student.id,
                    "studentName" to student.fullName.take(100),
                    "gradeLevel" to student.gradeLevel.take(30),
                    "learningArea" to learningArea.trim().take(80),
                    "strand" to strand.trim().take(120),
                    "subStrand" to subStrand.trim().take(120),
                    "competencyLevel" to level.name,
                    "numericScore" to numericScore.coerceIn(0, 100).toLong(),
                    "term" to if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 1",
                    "academicYear" to academicYear.take(10).ifBlank { "2026" },
                    "coreCompetency" to coreCompetency.trim().take(80),
                    "evidenceNote" to evidenceNote.trim().take(500),
                    "teacherRemark" to teacherRemark.trim().take(500),
                    "assessedBy" to assessedBy.trim().ifBlank { "Class Facilitator" }.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssessment(
        assessmentId: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "assessments/$assessmentId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "assessments").document(assessmentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ATTENDANCE ---

    suspend fun markAttendance(
        student: Student,
        dateKey: String,
        status: AttendanceStatus,
        term: String,
        recordedBy: String,
        note: String = "",
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "attendance"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Invalid student." }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) { "Invalid date format." }
            val docId = "${student.id}_${dateKey}".replace("-", "_")
            val ref = targetCollection(uid, activeSchool, "attendance").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "studentName" to student.fullName.take(100),
                        "gradeLevel" to student.gradeLevel.take(30),
                        "status" to status.name,
                        "term" to if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 1",
                        "note" to note.trim().take(300),
                        "recordedBy" to recordedBy.trim().ifBlank { "Class Teacher" }.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    withSchoolMeta(
                        uid, activeSchool,
                        mapOf(
                            "userId" to uid,
                            "studentId" to student.id,
                            "studentName" to student.fullName.take(100),
                            "gradeLevel" to student.gradeLevel.take(30),
                            "dateKey" to dateKey,
                            "status" to status.name,
                            "term" to if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 1",
                            "note" to note.trim().take(300),
                            "recordedBy" to recordedBy.trim().ifBlank { "Class Teacher" }.take(100),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ASSIGNMENTS ---

    suspend fun addAssignment(
        title: String,
        learningArea: String,
        strand: String,
        gradeLevel: String,
        dueDate: String,
        assignmentType: AssignmentType,
        description: String,
        maxScore: Int,
        createdBy: String,
        totalCount: Int,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "assignments"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Title must be at least 2 characters." }
            require(description.trim().isNotEmpty()) { "Instructions are required." }
            val safeDue = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dueDate)) dueDate else CbcSeedData.dateOffset(3)
            val ref = targetCollection(uid, activeSchool, "assignments").document()
            path = ref.path
            ref.set(
                withSchoolMeta(
                    uid, activeSchool,
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(140),
                        "learningArea" to learningArea.trim().take(80),
                        "strand" to strand.trim().take(120),
                        "gradeLevel" to gradeLevel.trim().take(30),
                        "dueDate" to safeDue,
                        "assignmentType" to assignmentType.name,
                        "status" to AssignmentStatus.ACTIVE.name,
                        "description" to description.trim().take(1000),
                        "maxScore" to maxScore.coerceIn(1, 1000).toLong(),
                        "createdBy" to createdBy.trim().ifBlank { "Class Teacher" }.take(100),
                        "submittedCount" to 0L,
                        "totalCount" to totalCount.coerceIn(1, 1000).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssignmentStatus(
        assignment: Assignment,
        newStatus: AssignmentStatus,
        newSubmittedCount: Long,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "assignments/${assignment.id}"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "assignments").document(assignment.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus.name,
                    "submittedCount" to newSubmittedCount.coerceIn(0L, assignment.totalCount.coerceAtLeast(1L)),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAssignment(
        assignmentId: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "assignments/$assignmentId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "assignments").document(assignmentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LEARNING RESOURCES ---

    suspend fun addResource(
        title: String,
        learningArea: String,
        gradeLevel: String,
        strand: String,
        resourceType: ResourceType,
        summary: String,
        contentBody: String,
        authorName: String,
        offlinePinned: Boolean = true,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "resources"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Title is required." }
            require(contentBody.trim().length >= 10) { "Content body must be at least 10 characters." }
            val ref = targetCollection(uid, activeSchool, "resources").document()
            path = ref.path
            ref.set(
                withSchoolMeta(
                    uid, activeSchool,
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(140),
                        "learningArea" to learningArea.trim().take(80),
                        "gradeLevel" to gradeLevel.trim().take(30),
                        "strand" to strand.trim().take(120),
                        "resourceType" to resourceType.name,
                        "summary" to summary.trim().ifBlank { title.trim() }.take(400),
                        "contentBody" to contentBody.trim().take(12000),
                        "chapterCount" to 1L,
                        "readingTimeMin" to (contentBody.trim().split(Regex("\\s+")).size / 140).coerceIn(3, 90).toLong(),
                        "offlinePinned" to offlinePinned,
                        "authorName" to authorName.trim().ifBlank { "ElimuHub Teacher" }.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleResourceOfflinePin(
        resourceId: String,
        offlinePinned: Boolean,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "resources/$resourceId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "resources").document(resourceId)
            path = ref.path
            ref.update(
                mapOf(
                    "offlinePinned" to offlinePinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ANNOUNCEMENTS ---

    suspend fun addAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        audience: AudienceType,
        authorName: String,
        pinned: Boolean = false,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "announcements"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Headline is required." }
            require(body.trim().length >= 2) { "Message body is required." }
            val ref = targetCollection(uid, activeSchool, "announcements").document()
            path = ref.path
            ref.set(
                withSchoolMeta(
                    uid, activeSchool,
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(140),
                        "body" to body.trim().take(2000),
                        "category" to category.name,
                        "targetAudience" to audience.name,
                        "authorName" to authorName.trim().ifBlank { "Administration" }.take(100),
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(
        announcementId: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "announcements/$announcementId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "announcements").document(announcementId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SCHOOL DIRECTORY (TEACHERS & PARENTS) ---

    suspend fun addDirectoryEntry(
        entryType: DirectoryEntryType,
        fullName: String,
        roleOrRelation: String,
        assignment: String,
        contactPhone: String,
        contactEmail: String,
        staffCode: String,
        addedBy: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "directory"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            val cleanRole = roleOrRelation.trim().ifBlank {
                if (entryType == DirectoryEntryType.TEACHER) "Subject Teacher" else "Guardian"
            }.take(80)
            val cleanAssignment = assignment.trim().ifBlank {
                if (entryType == DirectoryEntryType.TEACHER) "General Studies" else "School Community"
            }.take(120)
            val ref = targetCollection(uid, activeSchool, "directory").document()
            path = ref.path
            ref.set(
                withSchoolMeta(
                    uid, activeSchool,
                    mapOf(
                        "userId" to uid,
                        "entryType" to entryType.name,
                        "fullName" to cleanName.take(100),
                        "roleOrRelation" to cleanRole,
                        "assignment" to cleanAssignment,
                        "contactPhone" to contactPhone.trim().take(40),
                        "contactEmail" to contactEmail.trim().take(120),
                        "staffCode" to staffCode.trim().take(40),
                        "addedBy" to addedBy.trim().ifBlank { "Administration" }.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectoryEntry(
        entryId: String,
        activeSchool: SchoolWorkspace? = null
    ): Result<Unit> {
        var path = "directory/$entryId"
        return try {
            val uid = requireUserId()
            val ref = targetCollection(uid, activeSchool, "directory").document(entryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SHARED LIVE SCHOOL HUB OPERATIONS ---

    suspend fun joinOrCreateSchool(
        profile: UserProfile,
        rawSchoolCode: String,
        schoolName: String,
        county: String
    ): Result<String> {
        var path = "schools"
        return try {
            val uid = requireUserId()
            val code = normalizeSchoolCode(rawSchoolCode)
            require(code.length >= 3) { "School code must be at least 3 letters or numbers." }
            val sRef = schoolDoc(code)
            path = sRef.path
            val existing = sRef.get().await()
            val cleanSchoolName = schoolName.trim().ifBlank { profile.schoolName }.ifBlank { "ElimuHub School" }.take(120)
            val cleanCounty = county.trim().ifBlank { profile.county }.ifBlank { "Nakuru" }.take(60)
            val displayName = profile.displayName.trim().ifBlank { "Educator" }.take(100)
            val secRoles = profile.secondaryRoleEnums.take(5).map { it.name }

            val batch = db.batch()
            val memberUidsAfter: List<String>

            if (!existing.exists()) {
                memberUidsAfter = listOf(uid)
                batch.set(
                    sRef,
                    mapOf(
                        "schoolCode" to code,
                        "schoolName" to cleanSchoolName,
                        "county" to cleanCounty,
                        "ownerUid" to uid,
                        "memberUids" to memberUidsAfter,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val currentUids = existing.toObject(SchoolWorkspace::class.java)?.memberUids ?: emptyList()
                val alreadyMember = uid in currentUids
                require(alreadyMember || currentUids.size < 60) { "This school workspace has reached the 60-staff limit." }
                memberUidsAfter = if (alreadyMember) currentUids else (currentUids + uid).distinct()
                if (!alreadyMember) {
                    batch.update(
                        sRef,
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val mRef = sRef.collection("members").document(uid)
            val memberExists = mRef.get().await().exists()
            if (memberExists) {
                batch.update(
                    mRef,
                    mapOf(
                        "displayName" to displayName,
                        "workspaceRole" to profile.roleEnum.name,
                        "secondaryRoles" to secRoles,
                        "lastAction" to "Active in Staffroom Hub",
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "memberUids" to memberUidsAfter,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    mRef,
                    mapOf(
                        "userId" to uid,
                        "schoolCode" to code,
                        "displayName" to displayName,
                        "workspaceRole" to profile.roleEnum.name,
                        "secondaryRoles" to secRoles,
                        "lastAction" to if (!existing.exists()) "Created school workspace" else "Joined school hub",
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "memberUids" to memberUidsAfter,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val actRef = sRef.collection("activities").document()
            batch.set(
                actRef,
                mapOf(
                    "actorUid" to uid,
                    "actorName" to displayName,
                    "actorRole" to profile.roleEnum.shortBadge.take(40),
                    "schoolCode" to code,
                    "actionType" to StaffActionType.SCHOOL.name,
                    "summary" to (if (!existing.exists()) "Opened live Staffroom Hub ($code)" else "Joined Staffroom Hub"),
                    "targetGrade" to "",
                    "memberUids" to memberUidsAfter,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.update(
                userDoc(uid),
                mapOf(
                    "schoolCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * When an existing member observes a newly joined peer UID on /schools/{code},
     * append that single UID to their own member doc, activities, and messages so
     * the newcomer sees existing staff history under zero-trust arrayContains rules.
     */
    suspend fun syncOwnDocsWithNewPeer(schoolCode: String, newMemberUids: List<String>) {
        val uid = auth.currentUser?.uid ?: return
        val code = normalizeSchoolCode(schoolCode)
        if (code.length < 3 || uid !in newMemberUids) return
        try {
            val sRef = schoolDoc(code)
            val mRef = sRef.collection("members").document(uid)
            val mSnap = mRef.get().await()
            if (mSnap.exists()) {
                val cur = mSnap.toObject(SchoolMember::class.java)?.memberUids ?: emptyList()
                val missing = newMemberUids.filter { it !in cur }
                if (missing.isNotEmpty()) {
                    mRef.update(
                        mapOf(
                            "memberUids" to newMemberUids.take(60),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Backfill recent activities/messages authored by caller one peer UID at a time
            val actSnap = sRef.collection("activities")
                .whereArrayContains("memberUids", uid)
                .get().await()
            actSnap.documents
                .filter { it.getString("actorUid") == uid }
                .take(40)
                .forEach { doc ->
                    val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val firstMissing = newMemberUids.firstOrNull { it !in existingUids }
                    if (firstMissing != null) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to FieldValue.arrayUnion(firstMissing),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

            val msgSnap = sRef.collection("messages")
                .whereArrayContains("memberUids", uid)
                .get().await()
            msgSnap.documents
                .filter { it.getString("authorUid") == uid }
                .take(40)
                .forEach { doc ->
                    val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val firstMissing = newMemberUids.firstOrNull { it !in existingUids }
                    if (firstMissing != null) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to FieldValue.arrayUnion(firstMissing),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort peer sync; retried next snapshot
        }
    }

    suspend fun logStaffActivity(
        profile: UserProfile,
        actionType: StaffActionType,
        summary: String,
        targetGrade: String = ""
    ) {
        val uid = auth.currentUser?.uid ?: return
        val code = normalizeSchoolCode(profile.schoolCode)
        if (code.length < 3) return
        val cleanSummary = summary.trim().take(240)
        if (cleanSummary.length < 2) return
        try {
            val sRef = schoolDoc(code)
            val sSnap = sRef.get().await()
            if (!sSnap.exists()) return
            val memberUids = sSnap.toObject(SchoolWorkspace::class.java)?.memberUids ?: return
            if (uid !in memberUids) return

            val displayName = profile.displayName.trim().ifBlank { "Educator" }.take(100)
            val batch = db.batch()
            val actRef = sRef.collection("activities").document()
            batch.set(
                actRef,
                mapOf(
                    "actorUid" to uid,
                    "actorName" to displayName,
                    "actorRole" to profile.roleEnum.shortBadge.take(40),
                    "schoolCode" to code,
                    "actionType" to actionType.name,
                    "summary" to cleanSummary,
                    "targetGrade" to targetGrade.trim().take(40),
                    "memberUids" to memberUids.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val mRef = sRef.collection("members").document(uid)
            val mExists = mRef.get().await().exists()
            if (mExists) {
                batch.update(
                    mRef,
                    mapOf(
                        "displayName" to displayName,
                        "workspaceRole" to profile.roleEnum.name,
                        "secondaryRoles" to profile.secondaryRoleEnums.take(5).map { it.name },
                        "lastAction" to cleanSummary.take(180),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "memberUids" to memberUids.take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    mRef,
                    mapOf(
                        "userId" to uid,
                        "schoolCode" to code,
                        "displayName" to displayName,
                        "workspaceRole" to profile.roleEnum.name,
                        "secondaryRoles" to profile.secondaryRoleEnums.take(5).map { it.name },
                        "lastAction" to cleanSummary.take(180),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "memberUids" to memberUids.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Activity feed logging is non-blocking best-effort
        }
    }

    suspend fun postStaffMessage(
        profile: UserProfile,
        topic: StaffMessageTopic,
        body: String,
        pinned: Boolean = false
    ): Result<Unit> {
        var path = "schools/messages"
        return try {
            val uid = requireUserId()
            val code = normalizeSchoolCode(profile.schoolCode)
            require(code.length >= 3) { "Join or create a School Code first." }
            val cleanBody = body.trim()
            require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
            val sRef = schoolDoc(code)
            path = sRef.collection("messages").path
            val sSnap = sRef.get().await()
            require(sSnap.exists()) { "Create or join your school workspace first." }
            val latestMembers = sSnap.toObject(SchoolWorkspace::class.java)?.memberUids ?: emptyList()
            require(uid in latestMembers) { "Your account must be approved in $code before posting." }

            val displayName = profile.displayName.trim().ifBlank { "Educator" }.take(100)
            val mRef = sRef.collection("messages").document()
            path = mRef.path
            mRef.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to displayName,
                    "authorRole" to profile.roleEnum.shortBadge.take(40),
                    "schoolCode" to code,
                    "topic" to topic.name,
                    "body" to cleanBody.take(1000),
                    "pinned" to pinned,
                    "memberUids" to latestMembers.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStaffMessagePin(schoolCode: String, messageId: String, pinned: Boolean): Result<Unit> {
        val code = normalizeSchoolCode(schoolCode)
        var path = "schools/$code/messages/$messageId"
        return try {
            requireUserId()
            val ref = schoolDoc(code).collection("messages").document(messageId)
            path = ref.path
            ref.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMessage(schoolCode: String, messageId: String): Result<Unit> {
        val code = normalizeSchoolCode(schoolCode)
        var path = "schools/$code/messages/$messageId"
        return try {
            requireUserId()
            val ref = schoolDoc(code).collection("messages").document(messageId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        @Volatile
        private var configuredDb: FirebaseFirestore? = null

        fun normalizeSchoolCode(raw: String): String =
            raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "").take(40)

        fun createOfflineEnabledFirestore(context: Context): FirebaseFirestore {
            configuredDb?.let { return it }
            synchronized(this) {
                configuredDb?.let { return it }
                val databaseId = context.getString(R.string.firestore_database_id)
                val instance = FirebaseFirestore.getInstance(databaseId)
                try {
                    val settings = firestoreSettings {
                        setLocalCacheSettings(
                            persistentCacheSettings {
                                // 100 MB durable disk cache for rural offline areas
                                setSizeBytes(100L * 1024L * 1024L)
                            }
                        )
                    }
                    instance.firestoreSettings = settings
                } catch (_: IllegalStateException) {
                    // Settings already applied
                }
                configuredDb = instance
                return instance
            }
        }
    }
}
