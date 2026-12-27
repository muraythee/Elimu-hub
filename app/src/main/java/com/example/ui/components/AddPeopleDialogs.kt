package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.DirectoryEntryType
import com.example.data.model.SchoolCategory
import com.example.data.model.Student

@Composable
fun QuickAddStudentDialog(
    schoolCategory: SchoolCategory,
    onDismiss: () -> Unit,
    onAdd: (
        fullName: String,
        upiNumber: String,
        gradeLevel: String,
        stream: String,
        parentName: String,
        parentPhone: String,
        feeBalanceKes: Long,
        gender: String
    ) -> Unit
) {
    val gradeOptions = remember(schoolCategory) { CbcCurriculum.gradeLevelsFor(schoolCategory) }
    var name by remember { mutableStateOf("") }
    var upi by remember { mutableStateOf("") }
    var grade by remember {
        mutableStateOf(
            if (schoolCategory == SchoolCategory.SENIOR_SECONDARY) "Grade 10" else "Grade 7"
        )
    }
    var stream by remember { mutableStateOf("East") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("+254 7") }
    var feeText by remember { mutableStateOf("0") }
    var gender by remember { mutableStateOf("F") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ${schoolCategory.shortLabel} Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_student_name")
                )
                OutlinedTextField(
                    value = upi,
                    onValueChange = { upi = it },
                    label = { Text("NEMIS UPI (auto if blank)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gradeOptions.forEach { g ->
                        FilterChip(
                            selected = grade == g,
                            onClick = { grade = g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(
                    value = stream,
                    onValueChange = { stream = it },
                    label = { Text("Stream") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent / Guardian Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("Guardian Phone (+254)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_add_student_phone")
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() } },
                    label = { Text("Fee Balance (KES)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == "F", onClick = { gender = "F" }, label = { Text("Female") })
                    FilterChip(selected = gender == "M", onClick = { gender = "M" }, label = { Text("Male") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        name,
                        upi,
                        grade,
                        stream,
                        parentName,
                        parentPhone,
                        feeText.toLongOrNull() ?: 0L,
                        gender
                    )
                },
                enabled = name.trim().length >= 2,
                modifier = Modifier.testTag("quick_add_student_submit")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Enroll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddDirectoryEntryDialog(
    initialType: DirectoryEntryType,
    existingStudents: List<Student>,
    onDismiss: () -> Unit,
    onAdd: (
        entryType: DirectoryEntryType,
        fullName: String,
        roleOrRelation: String,
        assignment: String,
        contactPhone: String,
        contactEmail: String,
        staffCode: String
    ) -> Unit
) {
    var entryType by remember(initialType) { mutableStateOf(initialType) }
    var fullName by remember { mutableStateOf("") }
    var roleOrRelation by remember(entryType) {
        mutableStateOf(
            if (entryType == DirectoryEntryType.TEACHER) "Subject Teacher" else "Mother"
        )
    }
    var assignment by remember(entryType) { mutableStateOf("") }
    var phone by remember { mutableStateOf("+254 7") }
    var email by remember { mutableStateOf("") }
    var staffCode by remember { mutableStateOf("") }

    val roleSuggestions = remember(entryType) {
        if (entryType == DirectoryEntryType.TEACHER) {
            listOf("Class Teacher", "Subject Teacher", "Deputy Principal", "HoD", "ICT Teacher", "Dean")
        } else {
            listOf("Mother", "Father", "Guardian", "PTA Rep", "BOM Parent")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entryType == DirectoryEntryType.TEACHER) "Add Teacher" else "Add Parent / Guardian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DirectoryEntryType.entries.forEach { t ->
                        FilterChip(
                            selected = entryType == t,
                            onClick = { entryType = t },
                            label = { Text(t.label) },
                            modifier = Modifier.testTag("directory_type_${t.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it.take(100) },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_name_input")
                )
                Text(
                    if (entryType == DirectoryEntryType.TEACHER) "Role" else "Relationship",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roleSuggestions.forEach { label ->
                        FilterChip(
                            selected = roleOrRelation == label,
                            onClick = { roleOrRelation = label },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = assignment,
                    onValueChange = { assignment = it.take(120) },
                    label = {
                        Text(
                            if (entryType == DirectoryEntryType.TEACHER) "Subject / Grade (e.g. Math, Grade 7)"
                            else "Child Name / Grade"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_assignment_input")
                )
                if (entryType == DirectoryEntryType.PARENT && existingStudents.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingStudents.take(8).forEach { stu ->
                            val label = "${stu.fullName} (${stu.gradeLevel})"
                            FilterChip(
                                selected = assignment == label,
                                onClick = { assignment = label },
                                label = { Text(stu.fullName.substringBefore(" ")) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(40) },
                    label = { Text("Phone Number (+254)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.take(120) },
                    label = { Text("Email (Yahoo, Outlook, school, or Gmail)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = staffCode,
                    onValueChange = { staffCode = it.take(40) },
                    label = {
                        Text(
                            if (entryType == DirectoryEntryType.TEACHER) "TSC / Staff Code (optional)"
                            else "ID / Ref Code (optional)"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        entryType,
                        fullName,
                        roleOrRelation,
                        assignment.ifBlank {
                            if (entryType == DirectoryEntryType.TEACHER) "General Teaching" else "School Parent"
                        },
                        phone,
                        email,
                        staffCode
                    )
                },
                enabled = fullName.trim().length >= 2,
                modifier = Modifier.testTag("directory_submit_button")
            ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun JoinSchoolCodeDialog(
    currentCode: String,
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var codeDraft by remember(currentCode) { mutableStateOf(currentCode) }
    val normalized = codeDraft.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(40)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link School Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter your school's shared code so teachers and the Principal connect to the same live activity feed and staffroom board.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                OutlinedTextField(
                    value = codeDraft,
                    onValueChange = { codeDraft = it.take(40) },
                    label = { Text("School Code (e.g. RV-2041)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_school_code_input")
                )
                Text(
                    "Normalized code: ${normalized.ifBlank { "—" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(normalized) },
                enabled = normalized.length >= 3,
                modifier = Modifier.testTag("join_school_code_confirm")
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
