package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.CbcAssessment
import com.example.data.model.CbcLevel
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.ui.components.CbcLevelBadge
import com.example.ui.components.CompetencyDistributionBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.cbcColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CbcAssessmentScreen(
    profile: UserProfile,
    students: List<Student>,
    assessments: List<CbcAssessment>,
    dataSaverEnabled: Boolean,
    onRecordAssessment: (
        student: Student,
        learningArea: String,
        strand: String,
        subStrand: String,
        level: CbcLevel,
        numericScore: Int,
        coreCompetency: String,
        evidenceNote: String,
        teacherRemark: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteAssessment: (String) -> Unit,
    onOpenReportCard: (String?) -> Unit
) {
    val canEdit = profile.roleEnum.canEditAcademicRecords
    var selectedStudentFilter by remember { mutableStateOf<String?>(null) }
    var selectedAreaFilter by remember { mutableStateOf("All") }
    var showCreateSheet by remember { mutableStateOf(false) }

    val filtered = remember(assessments, selectedStudentFilter, selectedAreaFilter, profile.selectedStudentId, profile.roleEnum) {
        val base = if (!canEdit && profile.selectedStudentId.isNotBlank()) {
            assessments.filter { it.studentId == profile.selectedStudentId }
        } else if (selectedStudentFilter != null) {
            assessments.filter { it.studentId == selectedStudentFilter }
        } else assessments
        if (selectedAreaFilter == "All") base else base.filter { it.learningArea == selectedAreaFilter }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // CBC Assessment Banner
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (!dataSaverEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_cbc_assessment_1797759581217),
                                    contentDescription = "CBC competency steps illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CBC Assessment Studio",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text(
                                        text = "EE • ME • AE • BE across learning areas & strands",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onOpenReportCard(selectedStudentFilter ?: profile.selectedStudentId.ifBlank { students.firstOrNull()?.id }) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("generate_report_card_button")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Report Card")
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            CompetencyDistributionBar(assessments = filtered)
                        }
                    }
                }
            }

            // Legend strip explaining official Kenyan CBC rubric
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CbcLevel.entries.forEach { lvl ->
                        val (bg, fg, _) = cbcColors(lvl)
                        Surface(shape = RoundedCornerShape(12.dp), color = bg) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    "${lvl.code} • ${lvl.rangeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Text(
                                    lvl.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            // Learner Filter (for Teacher / Admin)
            if (canEdit && students.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Filter by Learner", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedStudentFilter == null,
                                onClick = { selectedStudentFilter = null },
                                label = { Text("All Learners") }
                            )
                            students.forEach { stu ->
                                FilterChip(
                                    selected = selectedStudentFilter == stu.id,
                                    onClick = { selectedStudentFilter = stu.id },
                                    label = { Text(stu.fullName.substringBefore(" ")) }
                                )
                            }
                        }
                    }
                }
            }

            // Learning Area filter
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedAreaFilter == "All",
                        onClick = { selectedAreaFilter = "All" },
                        label = { Text("All Areas") }
                    )
                    CbcCurriculum.learningAreas.forEach { area ->
                        FilterChip(
                            selected = selectedAreaFilter == area.name,
                            onClick = { selectedAreaFilter = area.name },
                            label = { Text(area.shortName) }
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Strand Evaluations (${filtered.size})")
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No CBC assessments recorded",
                        subtitle = if (canEdit) "Tap + Evaluate to assess a learner using EE, ME, AE, or BE competency levels." else "No assessments published for this filter yet.",
                        icon = Icons.Rounded.Assessment
                    )
                }
            } else {
                items(filtered, key = { it.id }) { assessment ->
                    AssessmentCard(
                        assessment = assessment,
                        canEdit = canEdit,
                        onOpenReport = { onOpenReportCard(assessment.studentId) },
                        onDelete = { onDeleteAssessment(assessment.id) }
                    )
                }
            }
        }

        if (canEdit && students.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .testTag("add_assessment_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Evaluate learner")
            }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            EvaluateLearnerSheetContent(
                students = students,
                initialStudentId = selectedStudentFilter,
                onSubmit = { student, area, strand, subStrand, level, score, competency, evidence, remark ->
                    onRecordAssessment(
                        student, area, strand, subStrand, level, score, competency, evidence, remark
                    ) {
                        showCreateSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun AssessmentCard(
    assessment: CbcAssessment,
    canEdit: Boolean,
    onOpenReport: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReport)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(assessment.learningArea, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${assessment.studentName} • ${assessment.gradeLevel} • ${assessment.term}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CbcLevelBadge(level = assessment.levelEnum)
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (assessment.subStrand.isNotBlank()) {
                        "${assessment.strand} › ${assessment.subStrand}"
                    } else assessment.strand,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${assessment.numericScore}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (assessment.evidenceNote.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Evidence: ${assessment.evidenceNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (assessment.teacherRemark.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "\"${assessment.teacherRemark}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = assessment.coreCompetency.ifBlank { "CBC Competency" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete assessment",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluateLearnerSheetContent(
    students: List<Student>,
    initialStudentId: String?,
    onSubmit: (
        student: Student,
        learningArea: String,
        strand: String,
        subStrand: String,
        level: CbcLevel,
        numericScore: Int,
        coreCompetency: String,
        evidenceNote: String,
        teacherRemark: String
    ) -> Unit
) {
    var selectedStudent by remember {
        mutableStateOf(students.firstOrNull { it.id == initialStudentId } ?: students.first())
    }
    var selectedArea by remember { mutableStateOf(CbcCurriculum.learningAreas.first().name) }
    val strandOptions = remember(selectedArea) { CbcCurriculum.strandsFor(selectedArea) }
    var selectedStrand by remember(selectedArea) { mutableStateOf(strandOptions.first()) }
    var subStrand by remember { mutableStateOf("") }
    var scoreFloat by remember { mutableFloatStateOf(78f) }
    var selectedLevel by remember { mutableStateOf(CbcLevel.fromScore(78)) }
    var selectedCompetency by remember { mutableStateOf(CbcCurriculum.coreCompetencies.first()) }
    var evidenceNote by remember { mutableStateOf("") }
    var teacherRemark by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Evaluate CBC Competency", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Score learner performance across strands using official KICD competency rubrics.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Student picker
        Text("Learner", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            students.forEach { stu ->
                FilterChip(
                    selected = selectedStudent.id == stu.id,
                    onClick = { selectedStudent = stu },
                    label = { Text("${stu.fullName.substringBefore(" ")} (${stu.gradeLevel})") }
                )
            }
        }

        // Learning area
        Text("Learning Area", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CbcCurriculum.learningAreas.forEach { area ->
                FilterChip(
                    selected = selectedArea == area.name,
                    onClick = { selectedArea = area.name },
                    label = { Text(area.shortName) }
                )
            }
        }

        // Strand
        Text("Strand", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            strandOptions.forEach { s ->
                FilterChip(
                    selected = selectedStrand == s,
                    onClick = { selectedStrand = s },
                    label = { Text(s) }
                )
            }
        }

        OutlinedTextField(
            value = subStrand,
            onValueChange = { subStrand = it },
            label = { Text("Sub-Strand / Specific Outcome (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Official 4-level CBC Rubric Selector
        Text("Competency Level", style = MaterialTheme.typography.labelMedium)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CbcLevel.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { lvl ->
                        val (bg, fg, bar) = cbcColors(lvl)
                        val isSelected = selectedLevel == lvl
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) bg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) bar else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedLevel = lvl
                                    scoreFloat = when (lvl) {
                                        CbcLevel.EE -> 88f
                                        CbcLevel.ME -> 72f
                                        CbcLevel.AE -> 50f
                                        CbcLevel.BE -> 32f
                                    }
                                }
                                .testTag("rubric_option_${lvl.code.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "${lvl.code} • ${lvl.rangeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) fg else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    lvl.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) fg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Score slider synced with rubric
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Formative Score", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${scoreFloat.roundToInt()}% (${selectedLevel.code})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = scoreFloat,
                onValueChange = {
                    scoreFloat = it
                    selectedLevel = CbcLevel.fromScore(it.roundToInt())
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary)
            )
        }

        // Core Competency
        Text("Primary Core Competency", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CbcCurriculum.coreCompetencies.forEach { comp ->
                FilterChip(
                    selected = selectedCompetency == comp,
                    onClick = { selectedCompetency = comp },
                    label = { Text(comp.substringBefore(" &")) }
                )
            }
        }

        OutlinedTextField(
            value = evidenceNote,
            onValueChange = { evidenceNote = it },
            label = { Text("Observed Evidence / Practical Work Note") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = teacherRemark,
            onValueChange = { teacherRemark = it },
            label = { Text("Facilitator Remark (optional — auto-fills if blank)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val remark = teacherRemark.trim().ifBlank {
                    CbcCurriculum.defaultRemarkFor(selectedLevel, selectedArea)
                }
                onSubmit(
                    selectedStudent,
                    selectedArea,
                    selectedStrand,
                    subStrand,
                    selectedLevel,
                    scoreFloat.roundToInt(),
                    selectedCompetency,
                    evidenceNote,
                    remark
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_assessment_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save ${selectedLevel.code} Assessment")
        }
        Spacer(Modifier.height(20.dp))
    }
}
