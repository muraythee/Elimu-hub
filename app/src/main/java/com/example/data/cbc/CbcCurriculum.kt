package com.example.data.cbc

import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.SchoolCategory

data class LearningAreaInfo(
    val name: String,
    val shortName: String,
    val strands: List<String>
)

data class TimetableSlot(
    val time: String,
    val subject: String,
    val strand: String,
    val room: String
)

data class BomSeat(
    val seatNumber: Int,
    val title: String,
    val countLabel: String,
    val description: String
)

data class SeniorPathwayInfo(
    val name: String,
    val tracks: List<String>
)

object CbcCurriculum {
    val terms = listOf("Term 1", "Term 2", "Term 3")

    val gradeLevels = listOf(
        "Grade 1", "Grade 2", "Grade 3",
        "Grade 4", "Grade 5", "Grade 6",
        "Grade 7", "Grade 8", "Grade 9",
        "Grade 10", "Grade 11", "Grade 12"
    )

    fun gradeLevelsFor(category: SchoolCategory): List<String> = when (category) {
        SchoolCategory.COMPREHENSIVE -> listOf(
            "Grade 1", "Grade 2", "Grade 3",
            "Grade 4", "Grade 5", "Grade 6",
            "Grade 7", "Grade 8", "Grade 9"
        )
        SchoolCategory.SENIOR_SECONDARY -> listOf("Grade 10", "Grade 11", "Grade 12")
    }

    val seniorPathways = listOf(
        SeniorPathwayInfo(
            name = "STEM",
            tracks = listOf("Pure Sciences", "Applied Sciences", "Technical Studies", "Career Technologies")
        ),
        SeniorPathwayInfo(
            name = "Social Sciences",
            tracks = listOf("Languages & Literature", "Humanities", "Business Studies")
        ),
        SeniorPathwayInfo(
            name = "Arts & Sports Science",
            tracks = listOf("Visual Arts", "Performing Arts", "Sports Science")
        )
    )

    // Lean 9-member Board of Management under the Basic Education Act, 2026 (reduced from 17)
    val bomSeats2026 = listOf(
        BomSeat(1, "Parents Association Chair", "1 Seat", "Chairperson of the school Parents Teachers Association (PTA)."),
        BomSeat(2, "Elected Parent Representative", "1 Seat", "Second representative elected directly by school parents."),
        BomSeat(3, "Sponsor Representative", "1 Seat", "Faith-based or institutional sponsor (reduced from 3 seats)."),
        BomSeat(4, "Special Needs Education Rep", "1 Seat", "Represents learners with disabilities and inclusion needs."),
        BomSeat(5, "Professional Representative", "1 Seat", "Qualified in finance, law, engineering, accounting, or education."),
        BomSeat(6, "Alumni Representative", "1 Seat", "Nominated by the Alumni Association (new 2026 Act seat)."),
        BomSeat(7, "NGAO Nominee", "1 Seat", "National Government Administration Officer local oversight."),
        BomSeat(8, "CDE / Ministry Representative", "1 Seat", "County or Sub-County Director of Education designate."),
        BomSeat(9, "Principal (Secretary to BOM)", "Ex-Officio", "Head of Institution serving as accounting officer & secretary.")
    )

    val kenyanCounties = listOf(
        "Nairobi", "Nakuru", "Kiambu", "Kisumu", "Mombasa", "Uasin Gishu",
        "Machakos", "Nyeri", "Meru", "Kakamega", "Kilifi", "Kericho",
        "Kajiado", "Turkana", "Bungoma", "Nandi", "Embu", "Garissa"
    )

    val streams = listOf("East", "West", "North", "Mara", "Savannah", "Acacia")

    fun pathwayForGrade(grade: String): String = when (grade) {
        "Grade 1", "Grade 2", "Grade 3" -> "Lower Primary (Comprehensive)"
        "Grade 4", "Grade 5", "Grade 6" -> "Upper Primary (Comprehensive)"
        "Grade 7", "Grade 8", "Grade 9" -> "Junior School (Comprehensive)"
        else -> "Senior School • STEM Pathway"
    }

    val coreCompetencies = listOf(
        "Communication & Collaboration",
        "Critical Thinking & Problem Solving",
        "Creativity & Imagination",
        "Citizenship",
        "Digital Literacy",
        "Learning to Learn",
        "Self-Efficacy"
    )

    val coreValues = listOf(
        "Respect",
        "Responsibility",
        "Integrity",
        "Unity",
        "Patriotism"
    )

    val learningAreas = listOf(
        LearningAreaInfo(
            name = "Mathematics",
            shortName = "Math",
            strands = listOf(
                "Numbers & Operations",
                "Algebra & Patterns",
                "Measurements",
                "Geometry",
                "Data Handling & Probability"
            )
        ),
        LearningAreaInfo(
            name = "English",
            shortName = "Eng",
            strands = listOf(
                "Listening & Speaking",
                "Reading & Comprehension",
                "Grammar in Use",
                "Writing & Composition"
            )
        ),
        LearningAreaInfo(
            name = "Kiswahili",
            shortName = "Kisw",
            strands = listOf(
                "Kusikiliza na Kuzungumza",
                "Kusoma",
                "Sarufi",
                "Kuandika"
            )
        ),
        LearningAreaInfo(
            name = "Integrated Science",
            shortName = "Sci",
            strands = listOf(
                "Scientific Investigation",
                "Mixtures, Elements & Compounds",
                "Living Things & Environment",
                "Force & Energy"
            )
        ),
        LearningAreaInfo(
            name = "Social Studies",
            shortName = "Soc",
            strands = listOf(
                "People & Population",
                "Natural & Historic Environment",
                "Citizenship & Governance",
                "Community Service Learning"
            )
        ),
        LearningAreaInfo(
            name = "Agriculture & Nutrition",
            shortName = "Agri",
            strands = listOf(
                "Conservation of Resources",
                "Food Production Processes",
                "Hygiene & Nutrition",
                "Production Techniques"
            )
        ),
        LearningAreaInfo(
            name = "Pre-Technical Studies",
            shortName = "Pre-Tech",
            strands = listOf(
                "Foundations of Pre-Technical",
                "Communication & Drawing",
                "Materials & Tools",
                "Entrepreneurship"
            )
        ),
        LearningAreaInfo(
            name = "Creative Arts & Sports",
            shortName = "CAS",
            strands = listOf(
                "Visual Arts",
                "Music & Performing Arts",
                "Physical Education & Sports"
            )
        ),
        LearningAreaInfo(
            name = "Religious Education",
            shortName = "RE",
            strands = listOf(
                "Creation & Stewardship",
                "Sacred Texts & Values",
                "Living Together in Harmony"
            )
        ),
        LearningAreaInfo(
            name = "Computer Studies (ICT)",
            shortName = "ICT",
            strands = listOf(
                "Digital Literacy & Citizenship",
                "Programming & Logic",
                "Data & Cloud Systems"
            )
        ),
        LearningAreaInfo(
            name = "Core Sciences (Senior)",
            shortName = "Core Sci",
            strands = listOf(
                "Pure Sciences Investigation",
                "Applied Lab Technology",
                "Renewable Energy Systems"
            )
        ),
        LearningAreaInfo(
            name = "Business & Economics",
            shortName = "Business",
            strands = listOf(
                "Financial Literacy",
                "Entrepreneurship & Trade",
                "Devolved Economic Policy"
            )
        )
    )

    fun strandsFor(learningArea: String): List<String> =
        learningAreas.firstOrNull { it.name == learningArea }?.strands
            ?: listOf("Core Concepts", "Applied Practice")

    val todayTimetable = listOf(
        TimetableSlot("08:00 – 08:40", "Mathematics", "Algebra & Patterns", "Room 7E"),
        TimetableSlot("08:40 – 09:20", "English", "Reading & Comprehension", "Room 7E"),
        TimetableSlot("09:20 – 10:00", "Integrated Science", "Scientific Investigation", "Sci Lab 1"),
        TimetableSlot("10:30 – 11:10", "Kiswahili", "Sarufi na Insha", "Room 7E"),
        TimetableSlot("11:10 – 11:50", "Agriculture & Nutrition", "Kitchen Garden Drip Lines", "School Plot"),
        TimetableSlot("14:00 – 14:40", "Creative Arts & Sports", "Traditional Rhythm & Field", "Sports Field")
    )

    fun defaultRemarkFor(level: CbcLevel, learningArea: String): String = when (level) {
        CbcLevel.EE -> "Demonstrates exemplary mastery and leadership in $learningArea activities."
        CbcLevel.ME -> "Consistently meets expected competency outcomes in $learningArea."
        CbcLevel.AE -> "Showing steady growth in $learningArea; guided revision recommended."
        CbcLevel.BE -> "Requires individualized support and foundational practice in $learningArea."
    }

    fun aggregateLevel(assessments: List<CbcAssessment>): CbcLevel {
        if (assessments.isEmpty()) return CbcLevel.ME
        val avgScore = assessments.map { it.numericScore.toInt() }.average().toInt()
        return CbcLevel.fromScore(avgScore)
    }

    fun distribution(assessments: List<CbcAssessment>): Map<CbcLevel, Int> {
        val counts = mutableMapOf(
            CbcLevel.EE to 0,
            CbcLevel.ME to 0,
            CbcLevel.AE to 0,
            CbcLevel.BE to 0
        )
        assessments.forEach { a ->
            val lvl = a.levelEnum
            counts[lvl] = (counts[lvl] ?: 0) + 1
        }
        return counts
    }
}
