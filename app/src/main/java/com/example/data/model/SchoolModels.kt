package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceRole(val label: String, val subtitle: String) {
    ADMIN("Administrator", "School-wide oversight, staff & learners"),
    TEACHER("Teacher", "CBC grading, attendance & assignments"),
    PARENT("Parent", "Track child's live attendance & grades"),
    STUDENT("Student", "Assignments, textbooks & my CBC progress");

    val canEditAcademicRecords: Boolean
        get() = this == ADMIN || this == TEACHER

    val canManageSchool: Boolean
        get() = this == ADMIN

    companion object {
        fun fromRaw(raw: String?): WorkspaceRole =
            entries.firstOrNull { it.name == raw } ?: TEACHER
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
    val schoolName: String = "Rift Valley CBC Academy",
    val schoolCode: String = "RV-2041",
    val county: String = "Nakuru",
    val workspaceRole: String = WorkspaceRole.TEACHER.name,
    val currentTerm: String = "Term 1",
    val academicYear: String = "2026",
    val selectedStudentId: String = "",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: WorkspaceRole get() = WorkspaceRole.fromRaw(workspaceRole)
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
