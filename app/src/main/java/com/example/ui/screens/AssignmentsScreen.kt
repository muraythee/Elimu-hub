package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.cbc.CbcSeedData
import com.example.data.model.Assignment
import com.example.data.model.AssignmentStatus
import com.example.data.model.AssignmentType
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CbcAeBg
import com.example.ui.theme.CbcAeFg
import com.example.ui.theme.CbcEeBg
import com.example.ui.theme.CbcEeFg
import com.example.ui.theme.CbcMeBg
import com.example.ui.theme.CbcMeFg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentsScreen(
    profile: UserProfile,
    assignments: List<Assignment>,
    onAddAssignment: (
        title: String,
        learningArea: String,
        strand: String,
        gradeLevel: String,
        dueDate: String,
        type: AssignmentType,
        description: String,
        maxScore: Int,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleStatus: (Assignment) -> Unit,
    onDeleteAssignment: (String) -> Unit
) {
    val canEdit = profile.roleEnum.canEditAcademicRecords
    var statusFilter by remember { mutableStateOf<AssignmentStatus?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val filtered = remember(assignments, statusFilter) {
        if (statusFilter == null) assignments else assignments.filter { it.statusEnum == statusFilter }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Assignments & Tasks", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (canEdit) "Create CBC written work, practical projects, and quizzes directly."
                        else "Track upcoming due dates, instructions, and submission progress.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${assignments.size})") }
                    )
                    AssignmentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No assignments here",
                        subtitle = if (canEdit) "Tap + to assign a CBC task or practical project." else "You're all caught up on tasks.",
                        icon = Icons.Rounded.Assignment
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val (bg, fg) = when (item.statusEnum) {
                        AssignmentStatus.ACTIVE -> CbcAeBg to CbcAeFg
                        AssignmentStatus.SUBMITTED -> CbcMeBg to CbcMeFg
                        AssignmentStatus.GRADED -> CbcEeBg to CbcEeFg
                    }
                    val progress = (item.submittedCount.toFloat() / item.totalCount.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                                        Text(
                                            text = item.statusEnum.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = item.typeEnum.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (canEdit) {
                                    IconButton(onClick = { onDeleteAssignment(item.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete assignment",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.learningArea} • ${item.strand} • ${item.gradeLevel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Due ${item.dueDate} • ${item.submittedCount}/${item.totalCount} submitted • ${item.maxScore} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onToggleStatus(item) }) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when (item.statusEnum) {
                                            AssignmentStatus.ACTIVE -> if (canEdit) "Mark Submitted" else "Submit Task"
                                            AssignmentStatus.SUBMITTED -> if (canEdit) "Mark Graded" else "Submitted"
                                            AssignmentStatus.GRADED -> "Reopen"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canEdit) {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .testTag("add_assignment_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add assignment")
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            AddAssignmentSheetContent(
                onSubmit = { title, area, strand, grade, due, type, desc, maxScore ->
                    onAddAssignment(title, area, strand, grade, due, type, desc, maxScore) {
                        showAddSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun AddAssignmentSheetContent(
    onSubmit: (String, String, String, String, String, AssignmentType, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(CbcCurriculum.learningAreas.first().name) }
    val strands = remember(selectedArea) { CbcCurriculum.strandsFor(selectedArea) }
    var selectedStrand by remember(selectedArea) { mutableStateOf(strands.first()) }
    var gradeLevel by remember { mutableStateOf("Grade 7") }
    var dueDate by remember { mutableStateOf(CbcSeedData.dateOffset(5)) }
    var type by remember { mutableStateOf(AssignmentType.PROJECT) }
    var description by remember { mutableStateOf("") }
    var maxScoreText by remember { mutableStateOf("40") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Publish Assignment", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Task Title") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("assignment_title_input")
        )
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
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            strands.forEach { s ->
                FilterChip(
                    selected = selectedStrand == s,
                    onClick = { selectedStrand = s },
                    label = { Text(s) }
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssignmentType.entries.forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = gradeLevel,
                onValueChange = { gradeLevel = it },
                label = { Text("Grade Level") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Due (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = maxScoreText,
            onValueChange = { maxScoreText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Max Marks") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Instructions & Rubric Notes") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onSubmit(
                    title,
                    selectedArea,
                    selectedStrand,
                    gradeLevel,
                    dueDate,
                    type,
                    description,
                    maxScoreText.toIntOrNull()?.coerceIn(1, 1000) ?: 40
                )
            },
            enabled = title.trim().length >= 2 && description.trim().isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("publish_assignment_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Publish Assignment")
        }
        Spacer(Modifier.height(20.dp))
    }
}
