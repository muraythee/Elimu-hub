package com.example.data.cbc

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class SeedStudent(
    val id: String,
    val fullName: String,
    val upiNumber: String,
    val gradeLevel: String,
    val stream: String,
    val pathway: String,
    val parentName: String,
    val parentPhone: String,
    val feeBalanceKes: Long,
    val gender: String
)

data class SeedAssessment(
    val id: String,
    val studentId: String,
    val studentName: String,
    val gradeLevel: String,
    val learningArea: String,
    val strand: String,
    val subStrand: String,
    val competencyLevel: String,
    val numericScore: Long,
    val coreCompetency: String,
    val evidenceNote: String,
    val teacherRemark: String
)

data class SeedAssignment(
    val id: String,
    val title: String,
    val learningArea: String,
    val strand: String,
    val gradeLevel: String,
    val daysFromToday: Int,
    val assignmentType: String,
    val status: String,
    val description: String,
    val maxScore: Long,
    val submittedCount: Long,
    val totalCount: Long
)

data class SeedResource(
    val id: String,
    val title: String,
    val learningArea: String,
    val gradeLevel: String,
    val strand: String,
    val resourceType: String,
    val summary: String,
    val contentBody: String,
    val chapterCount: Long,
    val readingTimeMin: Long,
    val offlinePinned: Boolean,
    val authorName: String
)

data class SeedAnnouncement(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val targetAudience: String,
    val authorName: String,
    val pinned: Boolean
)

object CbcSeedData {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun dateOffset(daysFromToday: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return isoFormat.format(cal.time)
    }

    val students = listOf(
        SeedStudent("stu_amani", "Amani Ochieng", "UPI-KE-482910", "Grade 7", "East", "Junior School", "Grace Ochieng", "+254 712 440 812", 4500L, "F"),
        SeedStudent("stu_brian", "Brian Kiprotich", "UPI-KE-482914", "Grade 7", "East", "Junior School", "Samuel Kiprotich", "+254 722 391 205", 0L, "M"),
        SeedStudent("stu_wanjiku", "Wanjiku Mwangi", "UPI-KE-482921", "Grade 7", "West", "Junior School", "Esther Mwangi", "+254 700 819 640", 7200L, "F"),
        SeedStudent("stu_fatuma", "Fatuma Hassan", "UPI-KE-482935", "Grade 8", "Mara", "Junior School", "Hassan Ali", "+254 733 512 908", 0L, "F"),
        SeedStudent("stu_david", "David Mutua", "UPI-KE-482942", "Grade 5", "Acacia", "Upper Primary", "Peter Mutua", "+254 791 203 114", 3100L, "M"),
        SeedStudent("stu_neema", "Neema Barasa", "UPI-KE-482958", "Grade 4", "North", "Upper Primary", "Rose Barasa", "+254 715 882 340", 1800L, "F")
    )

    val assessments = listOf(
        // Amani Ochieng (Grade 7) — strong learner across all core CBC areas
        SeedAssessment("asm_01", "stu_amani", "Amani Ochieng", "Grade 7", "Mathematics", "Algebra & Patterns", "Linear Expressions", "EE", 89, "Critical Thinking & Problem Solving", "Formed and solved farm fencing equations without error.", "Consistently excels in mathematical reasoning and peer tutoring."),
        SeedAssessment("asm_02", "stu_amani", "Amani Ochieng", "Grade 7", "English", "Reading & Comprehension", "Inference & Summary", "EE", 84, "Communication & Collaboration", "Produced an insightful summary of the oral narrative passage.", "Reads fluently and extracts main ideas with confidence."),
        SeedAssessment("asm_03", "stu_amani", "Amani Ochieng", "Grade 7", "Kiswahili", "Sarufi", "Ngeli za Nomino", "ME", 74, "Communication & Collaboration", "Applied correct agreement markers in dialogue exercise.", "Good mastery of Kiswahili sentence structure; practice insha transitions."),
        SeedAssessment("asm_04", "stu_amani", "Amani Ochieng", "Grade 7", "Integrated Science", "Scientific Investigation", "SI Units & Measurement", "EE", 91, "Digital Literacy", "Accurately measured irregular solid volume via displacement.", "Exemplary laboratory precision and clear data tabulation."),
        SeedAssessment("asm_05", "stu_amani", "Amani Ochieng", "Grade 7", "Social Studies", "Citizenship & Governance", "Kenyan Constitution", "ME", 71, "Citizenship", "Presented group chart on county government roles.", "Demonstrates civic awareness and respectful teamwork."),
        SeedAssessment("asm_06", "stu_amani", "Amani Ochieng", "Grade 7", "Agriculture & Nutrition", "Conservation of Resources", "Drip Irrigation", "EE", 87, "Creativity & Imagination", "Built a working bottle drip system for sukuma wiki bed.", "Innovative practical application using recycled materials."),

        // Brian Kiprotich (Grade 7)
        SeedAssessment("asm_07", "stu_brian", "Brian Kiprotich", "Grade 7", "Mathematics", "Numbers & Operations", "Fractions & Decimals", "ME", 68, "Learning to Learn", "Completed multi-step market budgeting task correctly.", "Solid numerical fluency; review decimal division shortcuts."),
        SeedAssessment("asm_08", "stu_brian", "Brian Kiprotich", "Grade 7", "English", "Writing & Composition", "Friendly Letter", "AE", 54, "Communication & Collaboration", "Idea flow is clear; punctuation and paragraphing need polish.", "Approaching expectations—daily reading journal will boost vocabulary."),
        SeedAssessment("asm_09", "stu_brian", "Brian Kiprotich", "Grade 7", "Integrated Science", "Force & Energy", "Simple Electrical Circuits", "EE", 82, "Creativity & Imagination", "Assembled series and parallel circuits with clean labels.", "Strong hands-on inquiry skills and curiosity."),
        SeedAssessment("asm_10", "stu_brian", "Brian Kiprotich", "Grade 7", "Creative Arts & Sports", "Physical Education & Sports", "Athletics & Relay", "EE", 90, "Self-Efficacy", "Led warm-up drills and demonstrated smooth baton handoff.", "Outstanding sportsmanship and coordination."),

        // Wanjiku Mwangi (Grade 7)
        SeedAssessment("asm_11", "stu_wanjiku", "Wanjiku Mwangi", "Grade 7", "Mathematics", "Geometry", "Angles & Polygons", "AE", 49, "Critical Thinking & Problem Solving", "Identified acute/obtuse angles; needs support measuring reflex angles.", "Extra guided practice with protractor alignment scheduled."),
        SeedAssessment("asm_12", "stu_wanjiku", "Wanjiku Mwangi", "Grade 7", "Kiswahili", "Kuandika", "Insha ya Masimulizi", "EE", 85, "Creativity & Imagination", "Crafted vivid story incorporating methali naturally.", "Expressive writer with rich Kiswahili vocabulary."),
        SeedAssessment("asm_13", "stu_wanjiku", "Wanjiku Mwangi", "Grade 7", "Pre-Technical Studies", "Materials & Tools", "Workshop Safety", "ME", 72, "Self-Efficacy", "Followed all PPE guidelines during wood-sanding activity.", "Reliable and attentive to safety protocols."),

        // Fatuma Hassan (Grade 8)
        SeedAssessment("asm_14", "stu_fatuma", "Fatuma Hassan", "Grade 8", "Integrated Science", "Mixtures, Elements & Compounds", "Periodic Patterns", "EE", 88, "Critical Thinking & Problem Solving", "Classified first 20 elements accurately in group lab.", "Top-tier analytical understanding of matter."),
        SeedAssessment("asm_15", "stu_fatuma", "Fatuma Hassan", "Grade 8", "Social Studies", "Community Service Learning", "Local Water Project", "EE", 86, "Citizenship", "Coordinated borehole hygiene awareness poster drive.", "Natural community leader showing strong empathy."),

        // David Mutua (Grade 5) & Neema Barasa (Grade 4)
        SeedAssessment("asm_16", "stu_david", "David Mutua", "Grade 5", "Mathematics", "Measurements", "Area & Perimeter", "BE", 36, "Learning to Learn", "Confuses perimeter and area formulas on composite shapes.", "One-on-one remedial clinic scheduled using grid manipulatives."),
        SeedAssessment("asm_17", "stu_david", "David Mutua", "Grade 5", "Agriculture & Nutrition", "Food Production Processes", "Seedling Nursery", "ME", 66, "Self-Efficacy", "Maintained daily watering log for cabbage seedlings.", "Shows patience and pride in practical farm care."),
        SeedAssessment("asm_18", "stu_neema", "Neema Barasa", "Grade 4", "English", "Listening & Speaking", "Oral Storytelling", "ME", 76, "Communication & Collaboration", "Retold folklore clearly with expressive tone.", "Confident speaker who engages her classmates warmly.")
    )

    val assignments = listOf(
        SeedAssignment(
            "asg_01", "Kitchen Garden Drip Log", "Agriculture & Nutrition", "Conservation of Resources",
            "Grade 7", 4, "PROJECT", "ACTIVE",
            "Build or sketch a water-saving bottle drip line and record soil moisture observations for 5 consecutive days.",
            40, 19, 28
        ),
        SeedAssignment(
            "asg_02", "Linear Equations Word Problems", "Mathematics", "Algebra & Patterns",
            "Grade 7", 2, "WRITTEN", "ACTIVE",
            "Complete Exercise 4.2 (Questions 1–8) translating real-life Rift Valley market prices into simple linear expressions.",
            30, 22, 28
        ),
        SeedAssignment(
            "asg_03", "Insha: Siku ya Michezo Shuleni", "Kiswahili", "Kuandika",
            "Grade 7", -1, "WRITTEN", "SUBMITTED",
            "Andika insha ya masimulizi ya maneno 250–300 ukielezea matukio ya siku ya michezo shuleni.",
            25, 26, 28
        ),
        SeedAssignment(
            "asg_04", "SI Units & Density Lab Sheet", "Integrated Science", "Scientific Investigation",
            "Grade 7", 6, "PRACTICAL", "ACTIVE",
            "Record mass (g) and displaced volume (mL) of three local stones, then calculate density with proper units.",
            40, 14, 28
        ),
        SeedAssignment(
            "asg_05", "Community Civic Poster", "Social Studies", "Citizenship & Governance",
            "Grade 8", -3, "PROJECT", "GRADED",
            "Create a visual guide showing how devolved county services support schools, clinics, and clean water.",
            50, 30, 30
        )
    )

    val resources = listOf(
        SeedResource(
            "res_01",
            "Integrated Science: Lab Safety & SI Units",
            "Integrated Science",
            "Grade 7",
            "Scientific Investigation",
            "TEXTBOOK",
            "Essential guide to laboratory apparatus, safe handling, and measuring length, mass, time, and volume.",
            """Chapter 1: Foundations of Scientific Investigation

1. Why Standard Units Matter
Across Kenya and the world, scientists share results using the International System of Units (SI):
• Length → metre (m)
• Mass → kilogram (kg)
• Time → second (s)
• Temperature → kelvin (K) or °C in everyday labs
• Volume → cubic metre (m³) or millilitre (mL)

2. Essential Lab Safety Rules
• Always wear protective gear during heating or chemical tests.
• Never taste, sniff directly, or touch unknown substances.
• Tie back long hair and keep aisles clear of bags.
• Report broken glass or spills to your facilitator immediately.

3. Worked Example: Measuring Volume of a Stone
Step 1: Fill a measuring cylinder with water to 50 mL.
Step 2: Gently slide a small stone inside without splashing.
Step 3: Read the meniscus at eye level — say 68 mL.
Step 4: Volume of stone = 68 mL − 50 mL = 18 cm³.

4. Quick Practice Exercise
a) Convert 2.45 kg to grams. (Answer: 2,450 g)
b) Why should you read a measuring cylinder at eye level? (To avoid parallax error.)
c) List two ways you apply scientific observation on a local farm.""",
            chapterCount = 4,
            readingTimeMin = 18,
            offlinePinned = true,
            authorName = "KICD Open Press"
        ),
        SeedResource(
            "res_02",
            "Mathematics: Algebra & Real-Life Patterns",
            "Mathematics",
            "Grade 7",
            "Algebra & Patterns",
            "TEXTBOOK",
            "Step-by-step introduction to variables, forming linear expressions from market scenarios, and balancing equations.",
            """Unit 2: Turning Everyday Problems into Algebra

1. What is an Algebraic Expression?
A letter (variable) represents an unknown number. For example, if one crate of mangoes holds m mangoes, then 3 crates plus 5 extra mangoes is written as:
  3m + 5

2. Simplifying Like Terms
Combine terms that have the exact same variable:
  4x + 2y + 3x − y = 7x + y

3. Worked Example: School Shamba Fencing
A rectangular garden is twice as long as it is wide. Let the width be w metres.
• Length = 2w metres
• Perimeter = w + 2w + w + 2w = 6w
If the farmer has 36 m of wire:
  6w = 36  →  w = 6 m, and Length = 12 m.

4. Check Your Understanding
a) Simplify: 9p − 4p + 7q
b) If a bus fare is KES k and 12 learners travel, write the total cost.
c) Solve: 2a + 5 = 19 (Answer: a = 7)""",
            chapterCount = 5,
            readingTimeMin = 22,
            offlinePinned = true,
            authorName = "Elimu CBC Editorial"
        ),
        SeedResource(
            "res_03",
            "Kiswahili: Mwongozo wa Ngeli na Insha",
            "Kiswahili",
            "Grade 7",
            "Sarufi",
            "GUIDE",
            "Mifano rahisi ya upatanisho wa kisarufi (A-WA, KI-VI, LI-YA) na mbinu za kuandika insha yenye mvuto.",
            """Sura ya 3: Upatanisho wa Kisarufi na Uandishi

1. Ngeli Muhimu za Kimsingi
• A-WA (viumbe wenye uhai): Mtoto anasoma → Watoto wanasoma.
• KI-VI (vitu vidogo / vifaa): Kitabu kimepotea → Vitabu vimepotea.
• LI-YA (matunda, sehemu): Jani limeanguka → Majani yameanguka.

2. Mpangilio wa Insha ya Masimulizi
• Utangulizi: Vuta msomaji kwa mandhari wazi (wakati, mahali, wahusika).
• Kiini: Eleza matukio hatua kwa hatua ukitumia viunganishi kama 'hatimaye', 'ghafla', na 'baadaye'.
• Hitimisho: Malizia kwa funzo, methali, au hisia za wahusika.

3. Methali za Kuimarisha Insha
• Haba na haba hujaza kibaba.
• Mcheza kwao hutuzwa.
• Umoja ni nguvu, utengano ni udhaifu.

4. Zoezi la Nyumbani
Badilisha sentensi hizi ziwe kwa wingi:
a) Mwalimu mwema anafundisha darasani.
b) Kiti kirefu kimeletwa na seremala.""",
            chapterCount = 3,
            readingTimeMin = 15,
            offlinePinned = true,
            authorName = "Baraza la Kiswahili CBC"
        ),
        SeedResource(
            "res_04",
            "Agriculture: Water-Smart Kitchen Gardens",
            "Agriculture & Nutrition",
            "Grade 7",
            "Conservation of Resources",
            "WORKSHEET",
            "Practical rural farming guide for multi-storey sacks, mulching, and recycled bottle drip irrigation.",
            """Practical Module: Growing More with Less Water

1. Why Conservation Agriculture?
In arid and semi-arid counties, conserving every drop of rainwater keeps school gardens productive throughout the year.

2. Building a Bottle Drip Irrigator
Materials: Clean 1.5L plastic bottle, nail or pin, dry mulch grass.
Steps:
1. Pierce 2 tiny holes near the cap of the bottle.
2. Fill the bottle with water and replace the cap tightly.
3. Bury the bottle neck-down about 5 cm beside the sukuma wiki stem.
4. Cover surrounding soil with dry grass mulch to slow evaporation.

3. Observation Log Checklist
• Day 1: Record soil dampness (Dry / Moist / Wet)
• Day 3: Check leaf stiffness and color
• Day 5: Measure height gain in centimetres

4. Reflection Question
How does mulching help both soil moisture and weed control?""",
            chapterCount = 2,
            readingTimeMin = 12,
            offlinePinned = false,
            authorName = "Kenya Agri-Schools Trust"
        ),
        SeedResource(
            "res_05",
            "Social Studies: Kenya's Devolved Governance",
            "Social Studies",
            "Grade 8",
            "Citizenship & Governance",
            "NOTES",
            "Clear visual breakdown of national vs. county government responsibilities under the 2010 Constitution.",
            """Revision Notes: Levels of Government in Kenya

1. National Government Functions
• National defence and foreign affairs
• Primary, secondary & university curriculum standards (KICD/KNEC)
• National trunk roads and energy policy
• Currency and monetary policy

2. County Government Functions
• Pre-primary education (ECDE) and village polytechnics
• County health facilities, pharmacies, and sanitation
• Local agriculture extension services and county roads
• Community water supply and markets

3. Why Devolution Matters for Learners
Devolution brings decision-making closer to villages and wards—allowing citizens to participate in public budgeting (Barazas) to prioritize libraries, solar classrooms, and clean water.

4. Discussion Activity
Identify two county-funded projects near your school and explain how they benefit families.""",
            chapterCount = 3,
            readingTimeMin = 14,
            offlinePinned = true,
            authorName = "Civic Educators Kenya"
        ),
        SeedResource(
            "res_06",
            "English: Active Reading & Summary Skills",
            "English",
            "Grade 7",
            "Reading & Comprehension",
            "NOTES",
            "Techniques for skimming, scanning, context clues, and writing crisp 3-sentence summaries.",
            """Reading Strategy Toolkit

1. Skimming vs. Scanning
• Skimming: Reading headings and first sentences quickly to grasp the big idea.
• Scanning: Running your eyes down the page to locate a specific date, name, or number.

2. Context Clues for Unfamiliar Words
Read the sentence before and after a new word to look for:
• Synonyms or restatements
• Contrasts (words like 'however' or 'although')
• Practical examples inside the paragraph

3. The 3-Step Summary Rule
Step 1: Who or what is the passage mainly about?
Step 2: What is the key action, conflict, or discovery?
Step 3: What is the final outcome or lesson?

4. Practice Prompt
Pick any news article or short story from the library and summarize it in fewer than 40 words.""",
            chapterCount = 3,
            readingTimeMin = 11,
            offlinePinned = false,
            authorName = "KICD Open Press"
        )
    )

    val announcements = listOf(
        SeedAnnouncement(
            "ann_01",
            "Term 1 CBC Portfolio Showcase",
            "Parents and guardians are warmly invited this Friday from 9:00 AM to inspect learners' practical projects, garden logs, and updated CBC competency report cards.",
            "CBC", "PARENTS", "Head Teacher", pinned = true
        ),
        SeedAnnouncement(
            "ann_02",
            "Offline Textbook Sync Week",
            "Before closing for mid-term break, please tap 'Pin Offline' on your Mathematics, English, Kiswahili, and Science readers while connected to school Wi-Fi.",
            "ACADEMIC", "STUDENTS", "Library Coordinator", pinned = true
        ),
        SeedAnnouncement(
            "ann_03",
            "County Bursary & Fee Balance Reminder",
            "Forms for Term 1 County Education Bursary support are available at the Administrator's office. Please reconcile balances before Week 10.",
            "FEES", "PARENTS", "Bursar Office", pinned = false
        ),
        SeedAnnouncement(
            "ann_04",
            "Junior School Science Fair Preparation",
            "Grade 7 & 8 facilitators: please log formative scores for Scientific Investigation strands before Thursday 4:00 PM so report cards stay current.",
            "EVENT", "TEACHERS", "Academic Dean", pinned = false
        )
    )
}
