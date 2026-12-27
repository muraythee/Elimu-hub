package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.export.ParentSmsHelper
import com.example.data.model.AttendanceRecord
import com.example.data.model.CbcAssessment
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.example.ui.components.CbcLevelBadge
import com.example.ui.components.EmptyStateCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSmsDispatchScreen(
    profile: UserProfile,
    students: List<Student>,
    assessments: List<CbcAssessment>,
    attendance: List<AttendanceRecord>,
    sentStudentIds: Set<String>,
    initialStudentId: String? = null,
    onBack: () -> Unit,
    onMarkSent: (Student) -> Unit,
    onToggleSent: (Student) -> Unit,
    onSaveParentPhone: (studentId: String, studentName: String, phone: String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val grades = remember(students) { students.map { it.gradeLevel }.distinct().sorted() }
    var selectedGrade by remember { mutableStateOf<String?>(null) }
    var editingPhoneStudent by remember { mutableStateOf<Student?>(null) }

    val visibleStudents = remember(students, selectedGrade, initialStudentId) {
        val base = if (selectedGrade == null) students else students.filter { it.gradeLevel == selectedGrade }
        if (initialStudentId != null) {
            base.sortedByDescending { it.id == initialStudentId }
        } else base
    }

    val sentCount = students.count { it.id in sentStudentIds }
    val totalCount = students.size
    val progress = if (totalCount == 0) 0f else sentCount.toFloat() / totalCount.toFloat()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Send Results via SMS", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${profile.currentTerm} ${profile.academicYear} • Opens your SMS app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("parent_sms_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Progress Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Parent SMS Progress",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "$sentCount of $totalCount texted",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Text(
                            "Zero SMS permissions required. Tapping SMS opens your phone's default messaging app pre-filled with the parent's number and CBC summary.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Grade filter chips
            if (grades.size > 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedGrade == null,
                            onClick = { selectedGrade = null },
                            label = { Text("All (${students.size})") }
                        )
                        grades.forEach { g ->
                            FilterChip(
                                selected = selectedGrade == g,
                                onClick = { selectedGrade = if (selectedGrade == g) null else g },
                                label = { Text(g) }
                            )
                        }
                    }
                }
            }

            if (visibleStudents.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No learners found",
                        subtitle = "Add learners with guardian phone numbers to send CBC summaries via SMS.",
                        icon = Icons.Rounded.Sms
                    )
                }
            } else {
                items(visibleStudents, key = { it.id }) { student ->
                    val studentAssessments = remember(assessments, student.id) {
                        assessments.filter { it.studentId == student.id }
                    }
                    val overall = remember(studentAssessments) {
                        CbcCurriculum.aggregateLevel(studentAssessments)
                    }
                    val smsBody = remember(profile, student, assessments, attendance) {
                        ParentSmsHelper.buildSmsBody(profile, student, assessments, attendance)
                    }
                    val isSent = student.id in sentStudentIds
                    val hasPhone = student.parentPhone.any { it.isDigit() } && student.parentPhone.filter { it.isDigit() }.length >= 7

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (student.id == initialStudentId || isSent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        student.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${student.gradeLevel} ${student.stream} • ${student.parentName.ifBlank { "Guardian" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CbcLevelBadge(level = overall, compact = true)
                            }

                            // Guardian Phone Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = if (hasPhone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (hasPhone) student.parentPhone else "No parent phone saved",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (hasPhone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { editingPhoneStudent = student }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (hasPhone) "Edit" else "Add Phone")
                                }
                            }

                            // Compact SMS preview
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = smsBody,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            // Actions row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!hasPhone) {
                                            editingPhoneStudent = student
                                        } else {
                                            ParentSmsHelper.openSmsComposer(context, student.parentPhone, smsBody)
                                            onMarkSent(student)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sms_send_${student.id}")
                                ) {
                                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (hasPhone) "SMS" else "Add Phone")
                                }
                                OutlinedButton(
                                    onClick = {
                                        ParentSmsHelper.shareResultText(context, student.fullName, smsBody)
                                        onMarkSent(student)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share result", modifier = Modifier.size(16.dp))
                                }
                                FilterChip(
                                    selected = isSent,
                                    onClick = { onToggleSent(student) },
                                    leadingIcon = {
                                        if (isSent) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    },
                                    label = { Text(if (isSent) "Sent" else "Mark") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingPhoneStudent?.let { stu ->
        var phoneDraft by remember(stu.id) { mutableStateOf(stu.parentPhone.ifBlank { "+254 7" }) }
        AlertDialog(
            onDismissRequest = { editingPhoneStudent = null },
            title = { Text("Guardian Phone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Save the parent/guardian mobile number for ${stu.fullName}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = phoneDraft,
                        onValueChange = { phoneDraft = it.take(30) },
                        label = { Text("Phone (+254)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveParentPhone(stu.id, stu.fullName, phoneDraft.trim())
                        editingPhoneStudent = null
                    },
                    enabled = phoneDraft.count { it.isDigit() } >= 7
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPhoneStudent = null }) { Text("Cancel") }
            }
        )
    }
}
