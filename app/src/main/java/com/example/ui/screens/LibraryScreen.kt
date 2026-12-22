package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cbc.CbcCurriculum
import com.example.data.model.LearningResource
import com.example.data.model.ResourceType
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    profile: UserProfile,
    resources: List<LearningResource>,
    dataSaverEnabled: Boolean,
    onTogglePin: (LearningResource) -> Unit,
    onAddResource: (
        title: String,
        learningArea: String,
        gradeLevel: String,
        strand: String,
        type: ResourceType,
        summary: String,
        contentBody: String,
        offlinePinned: Boolean,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val canEdit = profile.effectiveCanEditAcademicRecords
    var selectedArea by remember { mutableStateOf("All") }
    var onlyOffline by remember { mutableStateOf(false) }
    var activeReader by remember { mutableStateOf<LearningResource?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val readerItem = activeReader
    if (readerItem != null) {
        ResourceReaderScreen(
            resource = readerItem,
            onBack = { activeReader = null },
            onTogglePin = {
                onTogglePin(readerItem)
                activeReader = readerItem.copy(offlinePinned = !readerItem.offlinePinned)
            }
        )
        return
    }

    val filtered = remember(resources, selectedArea, onlyOffline) {
        resources.filter { r ->
            (selectedArea == "All" || r.learningArea == selectedArea) &&
                (!onlyOffline || r.offlinePinned)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (!dataSaverEnabled) {
                            Image(
                                painter = painterResource(id = R.drawable.img_library_banner_1797759579334),
                                contentDescription = "Digital textbooks and study desk illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                            )
                        }
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Digital Textbooks & Resources", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${resources.count { it.offlinePinned }} of ${resources.size} readers pinned for zero-data offline study",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = onlyOffline,
                        onClick = { onlyOffline = !onlyOffline },
                        leadingIcon = {
                            Icon(Icons.Rounded.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Offline Pinned") }
                    )
                    FilterChip(
                        selected = selectedArea == "All",
                        onClick = { selectedArea = "All" },
                        label = { Text("All Areas") }
                    )
                    CbcCurriculum.learningAreas.forEach { area ->
                        FilterChip(
                            selected = selectedArea == area.name,
                            onClick = { selectedArea = area.name },
                            label = { Text(area.shortName) }
                        )
                    }
                }
            }

            item {
                SectionHeader(title = "Reading Shelf (${filtered.size})")
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No textbooks match",
                        subtitle = "Clear filters or add a new CBC study guide for learners.",
                        icon = Icons.Rounded.MenuBook
                    )
                }
            } else {
                items(filtered, key = { it.id }) { book ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeReader = book }
                            .testTag("resource_card_${book.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            "${book.gradeLevel} • ${book.typeEnum.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (book.offlinePinned) {
                                        Icon(
                                            Icons.Rounded.OfflinePin,
                                            contentDescription = "Available offline",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onTogglePin(book) }) {
                                    Icon(
                                        if (book.offlinePinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = if (book.offlinePinned) "Unpin offline" else "Pin offline",
                                        tint = if (book.offlinePinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(book.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${book.learningArea} • ${book.strand}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                book.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "${book.readingTimeMin} min read • ${book.chapterCount} sections • ${book.authorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                    .testTag("add_resource_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add resource")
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
            AddResourceSheetContent { title, area, grade, strand, type, summary, body ->
                onAddResource(title, area, grade, strand, type, summary, body, true) {
                    showAddSheet = false
                }
            }
        }
    }
}

@Composable
private fun ResourceReaderScreen(
    resource: LearningResource,
    onBack: () -> Unit,
    onTogglePin: () -> Unit
) {
    BackHandler { onBack() }
    var fontScale by remember { mutableFloatStateOf(15f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to library")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        resource.learningArea,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        resource.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1
                    )
                }
                TextButton(onClick = { fontScale = (fontScale - 1.5f).coerceAtLeast(13f) }) { Text("A-") }
                TextButton(onClick = { fontScale = (fontScale + 1.5f).coerceAtMost(22f) }) { Text("A+") }
                IconButton(onClick = onTogglePin) {
                    Icon(
                        if (resource.offlinePinned) Icons.Rounded.OfflinePin else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Pin offline",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "${resource.gradeLevel} • ${resource.strand} • ${resource.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(resource.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(resource.summary, style = MaterialTheme.typography.bodySmall)
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = resource.contentBody,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontScale.sp,
                        lineHeight = (fontScale * 1.5f).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(18.dp)
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AddResourceSheetContent(
    onSubmit: (String, String, String, String, ResourceType, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var area by remember { mutableStateOf(CbcCurriculum.learningAreas.first().name) }
    val strands = remember(area) { CbcCurriculum.strandsFor(area) }
    var strand by remember(area) { mutableStateOf(strands.first()) }
    var grade by remember { mutableStateOf("Grade 7") }
    var type by remember { mutableStateOf(ResourceType.NOTES) }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Add Digital Textbook / Notes", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Resource Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CbcCurriculum.learningAreas.forEach { a ->
                FilterChip(selected = area == a.name, onClick = { area = a.name }, label = { Text(a.shortName) })
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ResourceType.entries.forEach { t ->
                FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
            }
        }
        OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Grade Level") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short Summary") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("Lesson Notes & Practice Questions") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onSubmit(title, area, grade, strand, type, summary, body) },
            enabled = title.trim().length >= 2 && body.trim().length >= 10,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save & Pin Offline")
        }
        Spacer(Modifier.height(20.dp))
    }
}
