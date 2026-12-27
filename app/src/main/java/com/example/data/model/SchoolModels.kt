package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SchoolCategory(
    val label: String,
    val shortLabel: String,
    val gradeRange: String,
    val structureSummary: String
) {
    COMPREHENSIVE(
        label = "Comprehensive School",
        shortLabel = "Comprehensive",
        gradeRange = "Grades 1–9",
        structureSummary = "Unified Primary (Grades 1–6) & Junior School (Grades 7–9) under 1 Principal & 2 Deputy Principals."
    ),
    SENIOR_SECONDARY(
        label = "Senior School",
        shortLabel = "Senior School",
        gradeRange = "Grades 10–12",
        structureSummary = "Specialized upper tier offering STEM, Social Sciences, and Arts & Sports Science pathways."
    );

    companion object {
        fun fromRaw(raw: String?): SchoolCategory =
            entries.firstOrNull { it.name == raw } ?: COMPREHENSIVE
    }
}

enum class RoleCategory(val label: String) {
    EXECUTIVE("Executive Leadership"),
    GOVERNANCE("Statutory Governance (2026 Act)"),
    ACADEMIC_PASTORAL("Teaching & Specialist Roles"),
    COMMUNITY("Parents, Learners & System")
}

enum class WorkspaceRole(
    val label: String,
    val shortBadge: String,
    val category: RoleCategory,
    val subtitle: String,
    val duties: String
) {
    // A. Institutional Executive Leadership (Basic Education Act, 2026)
    PRINCIPAL(
        label = "Principal (HOI)",
        shortBadge = "PRINCIPAL",
        category = RoleCategory.EXECUTIVE,
        subtitle = "Head of Institution & Secretary to the BOM",
        duties = "Accounting officer, overall curriculum leadership, teacher supervision & policy execution."
    ),
    DEPUTY_PRINCIPAL_PRIMARY(
        label = "Deputy Principal (Primary)",
        shortBadge = "DP PRIMARY",
        category = RoleCategory.EXECUTIVE,
        subtitle = "Comprehensive School • Grades 1–6 wing",
        duties = "Manages Lower & Upper Primary operations, timetabling, learner welfare & CBC designs."
    ),
    DEPUTY_PRINCIPAL_JSS(
        label = "Deputy Principal (Junior School)",
        shortBadge = "DP JSS",
        category = RoleCategory.EXECUTIVE,
        subtitle = "Comprehensive School • Grades 7–9 cadre",
        duties = "Leads distinct JSS teacher cadre, science labs, formative records & Grade 10 readiness."
    ),
    DEPUTY_PRINCIPAL_SENIOR(
        label = "Deputy Principal (Senior)",
        shortBadge = "DP SENIOR",
        category = RoleCategory.EXECUTIVE,
        subtitle = "Senior School • Grades 10–12 operations",
        duties = "Coordinates Senior School pathways, internal quality assurance & learner discipline."
    ),

    // B. Statutory Governance & Oversight Bodies (2026 Act)
    BOM_MEMBER(
        label = "BOM Member",
        shortBadge = "BOM",
        category = RoleCategory.GOVERNANCE,
        subtitle = "Lean 9-member Board of Management",
        duties = "Approves school budgets, infrastructure, strategic plans & statutory oversight."
    ),
    PTA_MEMBER(
        label = "PTA Representative",
        shortBadge = "PTA",
        category = RoleCategory.GOVERNANCE,
        subtitle = "Parents Teachers Association",
        duties = "Bridges communication between parents, school leadership & the Board of Management."
    ),
    CEB_OFFICER(
        label = "County Education Board",
        shortBadge = "CEB",
        category = RoleCategory.GOVERNANCE,
        subtitle = "County-level MoE oversight & compliance",
        duties = "Monitors school registration, standards, equity & national policy alignment."
    ),

    // C. Specialized Academic, Pastoral & Teaching Roles
    DEAN_OF_STUDENTS(
        label = "Dean of Students",
        shortBadge = "DEAN",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Guidance, counselling & pathway advisory",
        duties = "Supports psychosocial welfare, discipline & guides Grade 9→10 pathway placement."
    ),
    ICT_TEACHER(
        label = "ICT Teacher",
        shortBadge = "ICT",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Digital Coordinator & Kenya Education Cloud",
        duties = "Manages digital textbooks, offline rural sync, e-learning & digital literacy assessments."
    ),
    HOD_SENIOR_MASTER(
        label = "Senior Master / HoD",
        shortBadge = "HOD",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Head of Department / Pathway Track",
        duties = "Leads STEM, Social Sciences, or Arts & Sports departments and Heads of Tracks."
    ),
    SENIOR_TEACHER(
        label = "Senior Teacher",
        shortBadge = "SR TEACHER",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Promotional teacher leadership tier",
        duties = "Mentors teachers, leads internal quality assurance & strand moderation."
    ),
    CLASS_TEACHER(
        label = "Class Teacher",
        shortBadge = "CLASS TCHR",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Stream custodian, roll call & reports",
        duties = "Daily attendance register, parent liaison, portfolio review & CBC report card sign-off."
    ),
    TEACHER(
        label = "Subject Teacher",
        shortBadge = "TEACHER",
        category = RoleCategory.ACADEMIC_PASTORAL,
        subtitle = "Learning area delivery & CBC grading",
        duties = "Delivers KICD strands, evaluates EE–BE levels & publishes assignments."
    ),

    // D. Core Portal & Community Roles
    ADMIN(
        label = "Administrator",
        shortBadge = "ADMIN",
        category = RoleCategory.COMMUNITY,
        subtitle = "School-wide digital workspace & roster",
        duties = "Manages learners, notices, term settings, offline sync & school registration."
    ),
    PARENT(
        label = "Parent / Guardian",
        shortBadge = "PARENT",
        category = RoleCategory.COMMUNITY,
        subtitle = "Track child's live attendance & grades",
        duties = "Views daily attendance, CBC mastery levels, report cards, notices & fee balances."
    ),
    STUDENT(
        label = "Student / Learner",
        shortBadge = "STUDENT",
        category = RoleCategory.COMMUNITY,
        subtitle = "Assignments, textbooks & my CBC progress",
        duties = "Checks timetable, submits tasks, inspects pathway progress & reads offline books."
    );

    val canEditAcademicRecords: Boolean
        get() = this !in setOf(PARENT, STUDENT, BOM_MEMBER, PTA_MEMBER, CEB_OFFICER)

    val canManageSchool: Boolean
        get() = this in setOf(
            PRINCIPAL,
            DEPUTY_PRINCIPAL_PRIMARY,
            DEPUTY_PRINCIPAL_JSS,
            DEPUTY_PRINCIPAL_SENIOR,
            ADMIN
        )

    // ICT Teacher holds digital roster admin rights to add/remove learners alongside leadership.
    val canManageStudents: Boolean
        get() = canManageSchool || this == ICT_TEACHER

    val canExportClassRegister: Boolean
        get() = canEditAcademicRecords

    val canViewGovernance: Boolean
        get() = this in setOf(
            PRINCIPAL,
            DEPUTY_PRINCIPAL_PRIMARY,
            DEPUTY_PRINCIPAL_JSS,
            DEPUTY_PRINCIPAL_SENIOR,
            BOM_MEMBER,
            PTA_MEMBER,
            CEB_OFFICER,
            ADMIN
        )

    val isLearnerOrParentView: Boolean
        get() = this == PARENT || this == STUDENT

    val compatibleSecondaryRoles: List<WorkspaceRole>
        get() = when (this) {
            PRINCIPAL -> listOf(CLASS_TEACHER, TEACHER, HOD_SENIOR_MASTER, SENIOR_TEACHER, ICT_TEACHER, DEAN_OF_STUDENTS)
            DEPUTY_PRINCIPAL_PRIMARY -> listOf(CLASS_TEACHER, TEACHER, SENIOR_TEACHER, DEAN_OF_STUDENTS, ICT_TEACHER)
            DEPUTY_PRINCIPAL_JSS -> listOf(CLASS_TEACHER, TEACHER, HOD_SENIOR_MASTER, SENIOR_TEACHER, ICT_TEACHER, DEAN_OF_STUDENTS)
            DEPUTY_PRINCIPAL_SENIOR -> listOf(CLASS_TEACHER, TEACHER, HOD_SENIOR_MASTER, SENIOR_TEACHER, ICT_TEACHER, DEAN_OF_STUDENTS)
            DEAN_OF_STUDENTS -> listOf(CLASS_TEACHER, TEACHER, SENIOR_TEACHER, HOD_SENIOR_MASTER)
            ICT_TEACHER -> listOf(CLASS_TEACHER, TEACHER, HOD_SENIOR_MASTER, SENIOR_TEACHER, ADMIN)
            HOD_SENIOR_MASTER -> listOf(CLASS_TEACHER, TEACHER, SENIOR_TEACHER, ICT_TEACHER, DEAN_OF_STUDENTS)
            SENIOR_TEACHER -> listOf(CLASS_TEACHER, TEACHER, ICT_TEACHER, HOD_SENIOR_MASTER)
            CLASS_TEACHER -> listOf(TEACHER, ICT_TEACHER, SENIOR_TEACHER, DEAN_OF_STUDENTS)
            TEACHER -> listOf(CLASS_TEACHER, ICT_TEACHER, DEAN_OF_STUDENTS, SENIOR_TEACHER)
            ADMIN -> listOf(ICT_TEACHER, CLASS_TEACHER, TEACHER, BOM_MEMBER)
            BOM_MEMBER -> listOf(PTA_MEMBER, PARENT)
            PTA_MEMBER -> listOf(BOM_MEMBER, PARENT)
            PARENT -> listOf(PTA_MEMBER, BOM_MEMBER)
            CEB_OFFICER -> emptyList()
            STUDENT -> emptyList()
        }

    companion object {
        fun fromRaw(raw: String?): WorkspaceRole =
            entries.firstOrNull { it.name == raw } ?: PRINCIPAL
    }
}

enum class CbcLevel(
    val code: String,
    val title: String,
    val shortTitle: String,
    val rangeLabel: String,
    val points: Int,
    val description: String
) {
    EE(
        code = "EE",
        title = "Exceeding Expectations",
        shortTitle = "Exceeding",
        rangeLabel = "80–100%",
        points = 4,
        description = "Learner consistently demonstrates exceptional mastery beyond grade outcomes."
    ),
    ME(
        code = "ME",
        title = "Meeting Expectations",
        shortTitle = "Meeting",
        rangeLabel = "60–79%",
        points = 3,
        description = "Learner reliably achieves all expected learning outcomes for the strand."
    ),
    AE(
        code = "AE",
        title = "Approaching Expectations",
        shortTitle = "Approaching",
        rangeLabel = "40–59%",
        points = 2,
        description = "Learner shows partial mastery and benefits from targeted guided practice."
    ),
    BE(
        code = "BE",
        title = "Below Expectations",
        shortTitle = "Below",
        rangeLabel = "0–39%",
        points = 1,
        description = "Learner requires individualized remediation and foundational support."
    );

    companion object {
        fun fromRaw(raw: String?): CbcLevel =
            entries.firstOrNull { it.name == raw } ?: ME

        fun fromScore(score: Int): CbcLevel = when {
            score >= 80 -> EE
            score >= 60 -> ME
            score >= 40 -> AE
            else -> BE
        }
    }
}

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    LATE("Late", "L"),
    ABSENT("Absent", "A"),
    EXCUSED("Excused", "E");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class AssignmentType(val label: String) {
    PRACTICAL("Practical"),
    WRITTEN("Written"),
    PROJECT("Project"),
    QUIZ("Quiz");

    companion object {
        fun fromRaw(raw: String?): AssignmentType =
            entries.firstOrNull { it.name == raw } ?: WRITTEN
    }
}

enum class AssignmentStatus(val label: String) {
    ACTIVE("Active"),
    SUBMITTED("Submitted"),
    GRADED("Graded");

    companion object {
        fun fromRaw(raw: String?): AssignmentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ResourceType(val label: String) {
    TEXTBOOK("Textbook"),
    GUIDE("CBC Guide"),
    WORKSHEET("Worksheet"),
    NOTES("Study Notes");

    companion object {
        fun fromRaw(raw: String?): ResourceType =
            entries.firstOrNull { it.name == raw } ?: TEXTBOOK
    }
}

enum class AnnouncementCategory(val label: String) {
    ACADEMIC("Academic"),
    EVENT("Event"),
    FEES("Fees"),
    CBC("CBC Update"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String?): AnnouncementCategory =
            entries.firstOrNull { it.name == raw } ?: ACADEMIC
    }
}

enum class AudienceType(val label: String) {
    ALL("All"),
    TEACHERS("Teachers"),
    PARENTS("Parents"),
    STUDENTS("Students");

    companion object {
        fun fromRaw(raw: String?): AudienceType =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val schoolName: String = "Rift Valley Comprehensive School",
    val schoolCode: String = "RV-2041",
    val joinedSchoolCodes: List<String> = emptyList(),
    val pendingSchoolCode: String = "",
    val county: String = "Nakuru",
    val schoolCategory: String = SchoolCategory.COMPREHENSIVE.name,
    val contactPhone: String = "",
    val contactEmail: String = "",
    val workspaceRole: String = WorkspaceRole.PRINCIPAL.name,
    val secondaryRoles: List<String> = emptyList(),
    val currentTerm: String = "Term 1",
    val academicYear: String = "2026",
    val selectedStudentId: String = "",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val allJoinedSchoolCodes: List<String>
        get() = (joinedSchoolCodes + listOfNotNull(schoolCode.takeIf { it.isNotBlank() })).distinct()
    val roleEnum: WorkspaceRole get() = WorkspaceRole.fromRaw(workspaceRole)
    val secondaryRoleEnums: List<WorkspaceRole>
        get() {
            val primary = roleEnum
            val allowed = primary.compatibleSecondaryRoles.toSet()
            return secondaryRoles
                .mapNotNull { raw -> WorkspaceRole.entries.firstOrNull { it.name == raw } }
                .filter { it != primary && it in allowed }
                .distinct()
        }
    val allRoles: List<WorkspaceRole> get() = listOf(roleEnum) + secondaryRoleEnums
    fun hasRole(role: WorkspaceRole): Boolean = allRoles.contains(role)
    val effectiveCanEditAcademicRecords: Boolean get() = allRoles.any { it.canEditAcademicRecords }
    val effectiveCanManageSchool: Boolean get() = allRoles.any { it.canManageSchool }
    val effectiveCanManageStudents: Boolean get() = allRoles.any { it.canManageStudents }
    val effectiveCanViewGovernance: Boolean get() = allRoles.any { it.canViewGovernance }
    val effectiveCanExportRegister: Boolean get() = allRoles.any { it.canExportClassRegister }
    val effectiveIsLearnerOrParentOnly: Boolean get() = allRoles.all { it.isLearnerOrParentView }
    val combinedRoleSummary: String
        get() = allRoles.joinToString(" + ") { it.label }
    val schoolCategoryEnum: SchoolCategory get() = SchoolCategory.fromRaw(schoolCategory)
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val upiNumber: String = "",
    val gradeLevel: String = "Grade 7",
    val stream: String = "East",
    val pathway: String = "Junior School",
    val parentName: String = "",
    val parentPhone: String = "",
    val feeBalanceKes: Long = 0L,
    val gender: String = "F",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CbcAssessment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val gradeLevel: String = "Grade 7",
    val learningArea: String = "",
    val strand: String = "",
    val subStrand: String = "",
    val competencyLevel: String = CbcLevel.ME.name,
    val numericScore: Long = 70L,
    val term: String = "Term 1",
    val academicYear: String = "2026",
    val coreCompetency: String = "Critical Thinking",
    val evidenceNote: String = "",
    val teacherRemark: String = "",
    val assessedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val levelEnum: CbcLevel get() = CbcLevel.fromRaw(competencyLevel)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val gradeLevel: String = "Grade 7",
    val dateKey: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val term: String = "Term 1",
    val note: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Assignment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val learningArea: String = "",
    val strand: String = "",
    val gradeLevel: String = "Grade 7",
    val dueDate: String = "",
    val assignmentType: String = AssignmentType.WRITTEN.name,
    val status: String = AssignmentStatus.ACTIVE.name,
    val description: String = "",
    val maxScore: Long = 40L,
    val createdBy: String = "",
    val submittedCount: Long = 0L,
    val totalCount: Long = 28L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AssignmentType get() = AssignmentType.fromRaw(assignmentType)
    val statusEnum: AssignmentStatus get() = AssignmentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class LearningResource(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val learningArea: String = "",
    val gradeLevel: String = "Grade 7",
    val strand: String = "",
    val resourceType: String = ResourceType.TEXTBOOK.name,
    val summary: String = "",
    val contentBody: String = "",
    val chapterCount: Long = 1L,
    val readingTimeMin: Long = 15L,
    val offlinePinned: Boolean = false,
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: ResourceType get() = ResourceType.fromRaw(resourceType)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = AnnouncementCategory.ACADEMIC.name,
    val targetAudience: String = AudienceType.ALL.name,
    val authorName: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AnnouncementCategory get() = AnnouncementCategory.fromRaw(category)
    val audienceEnum: AudienceType get() = AudienceType.fromRaw(targetAudience)
}

data class SyncMetadata(
    val isOnline: Boolean = true,
    val hasPendingWrites: Boolean = false,
    val isFromCache: Boolean = false,
    val pendingCount: Int = 0
)

enum class DirectoryEntryType(val label: String) {
    TEACHER("Teacher"),
    PARENT("Parent / Guardian");

    companion object {
        fun fromRaw(raw: String?): DirectoryEntryType =
            entries.firstOrNull { it.name == raw } ?: TEACHER
    }
}

enum class StaffActionType(val label: String) {
    ASSESSMENT("Assessments"),
    ATTENDANCE("Attendance"),
    LEARNER("Learners"),
    ASSIGNMENT("Tasks"),
    REGISTER("Register"),
    SMS("Parent SMS"),
    NOTICE("Notices"),
    MESSAGE("Messages"),
    SCHOOL("School");

    companion object {
        fun fromRaw(raw: String?): StaffActionType =
            entries.firstOrNull { it.name == raw } ?: SCHOOL
    }
}

enum class StaffMessageTopic(val label: String) {
    GENERAL("General"),
    ACADEMICS("Academics"),
    WELFARE("Welfare"),
    URGENT("Urgent");

    companion object {
        fun fromRaw(raw: String?): StaffMessageTopic =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class JoinRequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    DECLINED("Declined");

    companion object {
        fun fromRaw(raw: String?): JoinRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class SchoolWorkspace(
    @DocumentId val id: String = "",
    val schoolCode: String = "",
    val schoolName: String = "",
    val county: String = "",
    val schoolCategory: String = SchoolCategory.COMPREHENSIVE.name,
    val joinPolicy: String = "APPROVAL_REQUIRED",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: SchoolCategory get() = SchoolCategory.fromRaw(schoolCategory)
    fun isAdmin(uid: String): Boolean = uid == ownerUid || uid in adminUids
    fun isMember(uid: String): Boolean = uid in memberUids
}

@Keep
@IgnoreExtraProperties
data class SchoolJoinRequest(
    @DocumentId val id: String = "",
    val requesterUid: String = "",
    val schoolCode: String = "",
    val displayName: String = "",
    val requestedRole: String = WorkspaceRole.TEACHER.name,
    val note: String = "",
    val status: String = JoinRequestStatus.PENDING.name,
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: WorkspaceRole get() = WorkspaceRole.fromRaw(requestedRole)
    val statusEnum: JoinRequestStatus get() = JoinRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SchoolMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schoolCode: String = "",
    val displayName: String = "",
    val workspaceRole: String = WorkspaceRole.TEACHER.name,
    val secondaryRoles: List<String> = emptyList(),
    val lastAction: String = "",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: WorkspaceRole get() = WorkspaceRole.fromRaw(workspaceRole)
}

@Keep
@IgnoreExtraProperties
data class StaffActivity(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val schoolCode: String = "",
    val actionType: String = StaffActionType.SCHOOL.name,
    val summary: String = "",
    val targetGrade: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: StaffActionType get() = StaffActionType.fromRaw(actionType)
}

@Keep
@IgnoreExtraProperties
data class StaffMessage(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val schoolCode: String = "",
    val topic: String = StaffMessageTopic.GENERAL.name,
    val body: String = "",
    val pinned: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val topicEnum: StaffMessageTopic get() = StaffMessageTopic.fromRaw(topic)
}

@Keep
@IgnoreExtraProperties
data class SchoolDirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = DirectoryEntryType.TEACHER.name,
    val fullName: String = "",
    val roleOrRelation: String = "",
    val assignment: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val staffCode: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: DirectoryEntryType get() = DirectoryEntryType.fromRaw(entryType)
}

object SchoolIdentity {
    fun normalizeSchoolNameDisplay(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(120)

    fun normalizeSchoolNameKey(raw: String): String =
        normalizeSchoolNameDisplay(raw).lowercase()

    fun generateSchoolHandleSlug(schoolName: String): String {
        val cleaned = normalizeSchoolNameKey(schoolName)
            .replace(Regex("[^a-z0-9]"), "")
            .take(28)
        return cleaned.ifBlank { "school" }
    }

    fun generateUserHandle(displayName: String, schoolName: String): String {
        val firstToken = displayName.trim()
            .lowercase()
            .split(Regex("\\s+"))
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("[^a-z0-9._-]"), "")
            ?.take(20)
            .orEmpty()
            .ifBlank { "member" }
        val slug = generateSchoolHandleSlug(schoolName)
        return "$firstToken@$slug"
    }
}
