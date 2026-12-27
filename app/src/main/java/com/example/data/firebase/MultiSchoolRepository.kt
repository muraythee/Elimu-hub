package com.example.data.firebase

import com.example.data.model.Announcement
import com.example.data.model.Assignment
import com.example.data.model.AttendanceRecord
import com.example.data.model.CbcAssessment
import com.example.data.model.JoinRequestStatus
import com.example.data.model.LearningResource
import com.example.data.model.SchoolCategory
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolJoinRequest
import com.example.data.model.SchoolMember
import com.example.data.model.SchoolWorkspace
import com.example.data.model.StaffActionType
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class MultiSchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in first.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun schoolDoc(code: String) = db.collection("schools").document(code)

    // --- LIVE STREAMS ---

    fun observeJoinRequests(schoolCode: String, isAdmin: Boolean): Flow<List<SchoolJoinRequest>> = flow {
        val code = SchoolRepository.normalizeSchoolCode(schoolCode)
        if (code.length < 3 || !isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            schoolDoc(code).collection("joinRequests")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    snap.toObjects(
                        SchoolJoinRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.statusEnum == JoinRequestStatus.PENDING }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeMyJoinRequest(schoolCode: String, uid: String): Flow<SchoolJoinRequest?> = flow {
        val code = SchoolRepository.normalizeSchoolCode(schoolCode)
        if (code.length < 3 || uid.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            schoolDoc(code).collection("joinRequests").document(uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        SchoolJoinRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { emit(null) }
        )
    }

    fun observeSchoolStudents(schoolCode: String, uid: String): Flow<List<Student>> =
        observeSharedList(schoolCode, uid, "students", Student::class.java) { list ->
            list.sortedBy { it.fullName.lowercase(Locale.getDefault()) }
        }

    fun observeSchoolAssessments(schoolCode: String, uid: String): Flow<List<CbcAssessment>> =
        observeSharedList(schoolCode, uid, "assessments", CbcAssessment::class.java) { list ->
            list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeSchoolAttendance(schoolCode: String, uid: String): Flow<List<AttendanceRecord>> =
        observeSharedList(schoolCode, uid, "attendance", AttendanceRecord::class.java) { list ->
            list.sortedWith(compareByDescending<AttendanceRecord> { it.dateKey }.thenBy { it.studentName })
        }

    fun observeSchoolAssignments(schoolCode: String, uid: String): Flow<List<Assignment>> =
        observeSharedList(schoolCode, uid, "assignments", Assignment::class.java) { list ->
            list.sortedBy { it.dueDate }
        }

    fun observeSchoolResources(schoolCode: String, uid: String): Flow<List<LearningResource>> =
        observeSharedList(schoolCode, uid, "resources", LearningResource::class.java) { list ->
            list.sortedWith(
                compareByDescending<LearningResource> { it.offlinePinned }
                    .thenBy { it.learningArea }
                    .thenBy { it.title }
            )
        }

    fun observeSchoolAnnouncements(schoolCode: String, uid: String): Flow<List<Announcement>> =
        observeSharedList(schoolCode, uid, "announcements", Announcement::class.java) { list ->
            list.sortedWith(
                compareByDescending<Announcement> { it.pinned }
                    .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }

    fun observeSchoolDirectory(schoolCode: String, uid: String): Flow<List<SchoolDirectoryEntry>> =
        observeSharedList(schoolCode, uid, "directory", SchoolDirectoryEntry::class.java) { list ->
            list.sortedWith(
                compareBy<SchoolDirectoryEntry> { it.entryType }
                    .thenBy { it.fullName.lowercase(Locale.getDefault()) }
            )
        }

    private fun <T : Any> observeSharedList(
        schoolCode: String,
        uid: String,
        collectionName: String,
        clazz: Class<T>,
        transform: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val code = SchoolRepository.normalizeSchoolCode(schoolCode)
        if (code.length < 3) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            schoolDoc(code).collection(collectionName)
                .whereArrayContains("memberUids", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    transform(
                        snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
        )
    }

    // --- LOOKUP, CREATE, REQUEST, APPROVE, REMOVE, SWITCH ---

    suspend fun lookupSchoolPreview(rawSchoolCode: String): Result<SchoolWorkspace?> = try {
        requireUid()
        val code = SchoolRepository.normalizeSchoolCode(rawSchoolCode)
        require(code.length >= 3) { "Enter at least 3 letters or digits." }
        val snap = schoolDoc(code).get().await()
        Result.success(if (snap.exists()) snap.toObject(SchoolWorkspace::class.java) else null)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun createSchoolWorkspace(
        profile: UserProfile,
        rawSchoolCode: String,
        schoolName: String,
        county: String,
        schoolCategory: SchoolCategory,
        joinPolicy: String = "APPROVAL_REQUIRED"
    ): Result<String> {
        var path = "schools"
        return try {
            val uid = requireUid()
            val code = SchoolRepository.normalizeSchoolCode(rawSchoolCode)
            require(code.length >= 3) { "School code must be at least 3 letters or digits." }
            val sRef = schoolDoc(code)
            path = sRef.path
            val existing = sRef.get().await()
            if (existing.exists()) {
                val existingWs = existing.toObject(SchoolWorkspace::class.java)
                if (existingWs != null && uid in existingWs.memberUids) {
                    // Already a member — just switch active lens
                    switchActiveSchool(code).getOrThrow()
                    return Result.success(code)
                }
                throw IllegalStateException("School code $code already exists. Request to join it instead.")
            }

            val cleanName = schoolName.trim().ifBlank { profile.schoolName }.ifBlank { "ElimuHub School" }.take(120)
            val cleanCounty = county.trim().ifBlank { profile.county }.ifBlank { "Nakuru" }.take(60)
            val displayName = profile.displayName.trim().ifBlank { "Principal" }.take(100)
            val safePolicy = if (joinPolicy == "OPEN") "OPEN" else "APPROVAL_REQUIRED"
            val secRoles = profile.secondaryRoleEnums.take(5).map { it.name }
            val nextJoined = (profile.joinedSchoolCodes + code).distinct().take(15)

            val batch = db.batch()
            batch.set(
                sRef,
                mapOf(
                    "schoolCode" to code,
                    "schoolName" to cleanName,
                    "county" to cleanCounty,
                    "schoolCategory" to schoolCategory.name,
                    "joinPolicy" to safePolicy,
                    "ownerUid" to uid,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sRef.collection("members").document(uid),
                mapOf(
                    "userId" to uid,
                    "schoolCode" to code,
                    "displayName" to displayName,
                    "workspaceRole" to profile.roleEnum.name,
                    "secondaryRoles" to secRoles,
                    "lastAction" to "Created isolated school workspace",
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sRef.collection("activities").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to displayName,
                    "actorRole" to profile.roleEnum.shortBadge.take(40),
                    "schoolCode" to code,
                    "actionType" to StaffActionType.SCHOOL.name,
                    "summary" to "Created $cleanName ($code) • ${schoolCategory.shortLabel}",
                    "targetGrade" to "",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "schoolCode" to code,
                    "schoolName" to cleanName,
                    "county" to cleanCounty,
                    "schoolCategory" to schoolCategory.name,
                    "joinedSchoolCodes" to nextJoined,
                    "pendingSchoolCode" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestToJoinSchool(
        profile: UserProfile,
        rawSchoolCode: String,
        requestedRole: WorkspaceRole,
        note: String
    ): Result<String> {
        var path = "schools/joinRequests"
        return try {
            val uid = requireUid()
            val code = SchoolRepository.normalizeSchoolCode(rawSchoolCode)
            require(code.length >= 3) { "School code must be at least 3 letters or digits." }
            val sRef = schoolDoc(code)
            val sSnap = sRef.get().await()
            require(sSnap.exists()) { "No school found with code $code. Check the code or create a new school." }
            val school = sSnap.toObject(SchoolWorkspace::class.java)
                ?: throw IllegalStateException("Could not load school info.")
            if (uid in school.memberUids) {
                switchActiveSchool(code).getOrThrow()
                return Result.success("JOINED:$code")
            }

            // If school explicitly uses OPEN policy, allow immediate join
            if (school.joinPolicy == "OPEN") {
                require(school.memberUids.size < 60) { "This school has reached the 60-member limit." }
                val newUids = (school.memberUids + uid).distinct()
                val batch = db.batch()
                batch.update(
                    sRef,
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    sRef.collection("members").document(uid),
                    mapOf(
                        "userId" to uid,
                        "schoolCode" to code,
                        "displayName" to profile.displayName.ifBlank { "Educator" }.take(100),
                        "workspaceRole" to requestedRole.name,
                        "secondaryRoles" to profile.secondaryRoleEnums.take(5).map { it.name },
                        "lastAction" to "Joined school hub",
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "memberUids" to newUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "schoolCode" to code,
                        "schoolName" to school.schoolName,
                        "county" to school.county,
                        "schoolCategory" to school.schoolCategory,
                        "joinedSchoolCodes" to (profile.joinedSchoolCodes + code).distinct().take(15),
                        "pendingSchoolCode" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                return Result.success("JOINED:$code")
            }

            val reqRef = sRef.collection("joinRequests").document(uid)
            path = reqRef.path
            val batch = db.batch()
            batch.set(
                reqRef,
                mapOf(
                    "requesterUid" to uid,
                    "schoolCode" to code,
                    "displayName" to profile.displayName.trim().ifBlank { "Educator" }.take(100),
                    "requestedRole" to requestedRole.name,
                    "note" to note.trim().take(200),
                    "status" to JoinRequestStatus.PENDING.name,
                    "reviewedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "pendingSchoolCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success("PENDING:$code")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelJoinRequest(rawSchoolCode: String): Result<Unit> = try {
        val uid = requireUid()
        val code = SchoolRepository.normalizeSchoolCode(rawSchoolCode)
        val batch = db.batch()
        if (code.length >= 3) {
            batch.delete(schoolDoc(code).collection("joinRequests").document(uid))
        }
        batch.update(
            userDoc(uid),
            mapOf(
                "pendingSchoolCode" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun approveJoinRequest(
        adminProfile: UserProfile,
        school: SchoolWorkspace,
        request: SchoolJoinRequest,
        makeAdmin: Boolean
    ): Result<Unit> {
        val code = school.schoolCode
        val targetUid = request.requesterUid
        return try {
            val adminUid = requireUid()
            require(school.isAdmin(adminUid)) { "Only school admins can approve join requests." }
            require(school.memberUids.size < 60 || targetUid in school.memberUids) {
                "School member limit (60) reached."
            }
            val nextMembers = (school.memberUids + targetUid).distinct().take(60)
            val nextAdmins = if (makeAdmin) {
                (school.adminUids + school.ownerUid + targetUid).distinct().take(20)
            } else {
                (school.adminUids + school.ownerUid).distinct().take(20)
            }

            val sRef = schoolDoc(code)
            val batch = db.batch()
            batch.update(
                sRef,
                mapOf(
                    "memberUids" to nextMembers,
                    "adminUids" to nextAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                sRef.collection("joinRequests").document(targetUid),
                mapOf(
                    "status" to JoinRequestStatus.APPROVED.name,
                    "reviewedBy" to adminProfile.displayName.trim().ifBlank { "Principal" }.take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sRef.collection("members").document(targetUid),
                mapOf(
                    "userId" to targetUid,
                    "schoolCode" to code,
                    "displayName" to request.displayName.trim().ifBlank { "Staff Member" }.take(100),
                    "workspaceRole" to request.roleEnum.name,
                    "secondaryRoles" to emptyList<String>(),
                    "lastAction" to "Approved by ${adminProfile.displayName.ifBlank { "Principal" }}",
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "memberUids" to nextMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                sRef.collection("activities").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorName" to adminProfile.displayName.ifBlank { "Principal" }.take(100),
                    "actorRole" to adminProfile.roleEnum.shortBadge.take(40),
                    "schoolCode" to code,
                    "actionType" to StaffActionType.SCHOOL.name,
                    "summary" to "Approved ${request.displayName} (${request.roleEnum.label})",
                    "targetGrade" to "",
                    "memberUids" to nextMembers,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Backfill approved member UID onto existing school-scoped docs in chunked batches
            backfillUidToSchoolDocs(code, adminUid, targetUid, add = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "schools/$code/joinRequests/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun declineJoinRequest(
        adminProfile: UserProfile,
        schoolCode: String,
        requesterUid: String
    ): Result<Unit> = try {
        val code = SchoolRepository.normalizeSchoolCode(schoolCode)
        schoolDoc(code).collection("joinRequests").document(requesterUid).update(
            mapOf(
                "status" to JoinRequestStatus.DECLINED.name,
                "reviewedBy" to adminProfile.displayName.trim().ifBlank { "Principal" }.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun removeSchoolMember(
        adminProfile: UserProfile,
        school: SchoolWorkspace,
        targetUid: String
    ): Result<Unit> {
        val code = school.schoolCode
        return try {
            val adminUid = requireUid()
            require(school.isAdmin(adminUid)) { "Only school admins can remove members." }
            require(targetUid != school.ownerUid) { "The school founder cannot be removed." }

            val nextMembers = school.memberUids.filter { it != targetUid }.ifEmpty { listOf(school.ownerUid) }
            val nextAdmins = school.adminUids.filter { it != targetUid }.ifEmpty { listOf(school.ownerUid) }
            val sRef = schoolDoc(code)
            val batch = db.batch()
            batch.update(
                sRef,
                mapOf(
                    "memberUids" to nextMembers,
                    "adminUids" to nextAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(sRef.collection("members").document(targetUid))
            batch.commit().await()

            backfillUidToSchoolDocs(code, adminUid, targetUid, add = false)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "schools/$code/members/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun updateSchoolJoinPolicy(schoolCode: String, requireApproval: Boolean): Result<Unit> = try {
        val code = SchoolRepository.normalizeSchoolCode(schoolCode)
        schoolDoc(code).update(
            mapOf(
                "joinPolicy" to if (requireApproval) "APPROVAL_REQUIRED" else "OPEN",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun switchActiveSchool(rawSchoolCode: String): Result<SchoolWorkspace> = try {
        val uid = requireUid()
        val code = SchoolRepository.normalizeSchoolCode(rawSchoolCode)
        val snap = schoolDoc(code).get().await()
        val school = snap.toObject(SchoolWorkspace::class.java)
            ?: throw IllegalStateException("School $code not found.")
        require(uid in school.memberUids) { "Your account is not yet approved for $code." }
        userDoc(uid).update(
            mapOf(
                "schoolCode" to code,
                "schoolName" to school.schoolName,
                "county" to school.county,
                "schoolCategory" to school.schoolCategory,
                "joinedSchoolCodes" to FieldValue.arrayUnion(code),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(school)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Copies any existing personal records under /users/{uid}/... into the active
     * school workspace /schools/{code}/... using deterministic IDs so re-running is safe.
     */
    suspend fun importLegacyRecordsToSchool(school: SchoolWorkspace): Result<Int> = try {
        val uid = requireUid()
        val code = school.schoolCode
        require(uid in school.memberUids) { "Join and get approved in $code before importing." }
        val userRoot = userDoc(uid)
        val schoolRoot = schoolDoc(code)
        val collections = listOf(
            "students",
            "assessments",
            "attendance",
            "assignments",
            "resources",
            "announcements",
            "directory"
        )
        var imported = 0
        val pendingWrites = mutableListOf<Pair<DocumentReference, Map<String, Any?>>>()

        collections.forEach { col ->
            val snap = userRoot.collection(col).get().await()
            snap.documents.forEach { doc ->
                val data = doc.data?.toMutableMap() ?: return@forEach
                data["schoolCode"] = code
                data["memberUids"] = school.memberUids.take(60)
                data["updatedAt"] = FieldValue.serverTimestamp()
                if (data["createdAt"] == null) data["createdAt"] = FieldValue.serverTimestamp()
                pendingWrites.add(schoolRoot.collection(col).document(doc.id) to data)
                imported++
            }
        }

        pendingWrites.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit().await()
        }
        Result.success(imported)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "schools/${school.schoolCode}/import")
        Result.failure(e)
    }

    private suspend fun backfillUidToSchoolDocs(
        schoolCode: String,
        adminUid: String,
        targetUid: String,
        add: Boolean
    ) {
        val sRef = schoolDoc(schoolCode)
        val collections = listOf(
            "members",
            "students",
            "assessments",
            "attendance",
            "assignments",
            "resources",
            "announcements",
            "directory",
            "activities",
            "messages"
        )
        val refs = mutableListOf<DocumentReference>()
        collections.forEach { col ->
            try {
                val snap = sRef.collection(col)
                    .whereArrayContains("memberUids", adminUid)
                    .get().await()
                snap.documents.forEach { doc -> refs.add(doc.reference) }
            } catch (_: Exception) {
                // Skip empty/inaccessible collection safely
            }
        }
        val op = if (add) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
        refs.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref ->
                batch.update(ref, mapOf("memberUids" to op, "updatedAt" to FieldValue.serverTimestamp()))
            }
            try {
                batch.commit().await()
            } catch (_: Exception) {
                // Best-effort chunk
            }
        }
    }
}
