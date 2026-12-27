package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DirectoryEntryType
import com.example.data.model.SchoolDirectoryEntry
import com.example.data.model.SchoolJoinRequest
import com.example.data.model.SchoolMember
import com.example.data.model.SchoolWorkspace
import com.example.data.model.StaffActionType
import com.example.data.model.StaffActivity
import com.example.data.model.StaffMessage
import com.example.data.model.StaffMessageTopic
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffroomHubScreen(
    profile: UserProfile,
    currentUserId: String,
    schoolWorkspace: SchoolWorkspace?,
    members: List<SchoolMember>,
    activities: List<StaffActivity>,
    messages: List<StaffMessage>,
    joinRequests: List<SchoolJoinRequest>,
    directory: List<SchoolDirectoryEntry>,
    onBack: () -> Unit,
    onOpenSchoolSwitcher: (initialTab: Int) -> Unit,
    onOpenAddDirectory: (DirectoryEntryType) -> Unit,
    onApproveRequest: (SchoolJoinRequest, Boolean) -> Unit,
    onDeclineRequest: (SchoolJoinRequest) -> Unit,
    onRemoveMember: (uid: String, name: String) -> Unit,
    onUpdateJoinPolicy: (Boolean) -> Unit,
    onPostMessage: (StaffMessageTopic, String, Boolean) -> Unit,
    onTogglePinMessage: (StaffMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onShowFeedback: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isApproved = schoolWorkspace != null && currentUserId in schoolWorkspace.memberUids
    val isAdmin = schoolWorkspace?.isAdmin(currentUserId) == true
    val canAddPeople = profile.effectiveCanManageStudents

    var activeTab by remember { mutableIntStateOf(0) }
    var actionFilter by remember { mutableStateOf<StaffActionType?>(null) }
    var topicFilter by remember { mutableStateOf<StaffMessageTopic?>(null) }
    var messageDraft by remember { mutableStateOf("") }
    var messageTopic by remember { mutableStateOf(StaffMessageTopic.GENERAL) }
    var pinDraft by remember { mutableStateOf(false) }

    val timeFmt = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.getDefault()) }

    val filteredActivities = remember(activities, actionFilter) {
        if (actionFilter == null) activities else activities.filter { it.typeEnum == actionFilter }
    }
    val filteredMessages = remember(messages, topicFilter) {
        if (topicFilter == null) messages else messages.filter { it.topicEnum == topicFilter }
    }

    val tabTitles = if (isAdmin) {
        listOf("Activity", "Board", "Requests")
    } else {
        listOf("Activity", "Board")
    }
    if (!isAdmin && activeTab >= tabTitles.size) activeTab = 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Staffroom Hub", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (isApproved) "${schoolWorkspace.schoolName} • ${schoolWorkspace.schoolCode}"
                            else "Link or create your isolated school",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("staffroom_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onOpenSchoolSwitcher(0) },
                        modifier = Modifier.testTag("staffroom_switch_school_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch or manage schools")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. School Code & Isolation Banner
            item {
                if (!isApproved) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Separate Your School Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Create your school's private hub so only approved staff can see learners, registers, activity logs, and staffroom messages. Or enter your school's code to request access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onOpenSchoolSwitcher(2) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("staffroom_create_school_cta")
                                ) {
                                    Text("Create School")
                                }
                                OutlinedButton(
                                    onClick = { onOpenSchoolSwitcher(1) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("staffroom_join_school_cta")
                                ) {
                                    Text("Join Code")
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "ISOLATED SCHOOL CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        schoolWorkspace.schoolCode,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${schoolWorkspace.county} • ${schoolWorkspace.categoryEnum.shortLabel} • ${schoolWorkspace.memberUids.size} staff",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("School Code", schoolWorkspace.schoolCode))
                                            onShowFeedback("Copied ${schoolWorkspace.schoolCode}")
                                        },
                                        modifier = Modifier.testTag("copy_school_code_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy school code")
                                    }
                                    IconButton(
                                        onClick = {
                                            val shareText = "Join ${schoolWorkspace.schoolName} on ElimuHub using School Code: ${schoolWorkspace.schoolCode}"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share School Code"))
                                        },
                                        modifier = Modifier.testTag("share_school_code_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share school code")
                                    }
                                }
                            }

                            if (isAdmin) {
                                val approvalOn = schoolWorkspace.joinPolicy != "OPEN"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (approvalOn) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (approvalOn) "Approval Gate Active" else "Open Join Mode",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                if (approvalOn) "New teachers must be approved before viewing school records"
                                                else "Anyone with the school code joins immediately",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = approvalOn,
                                            onCheckedChange = onUpdateJoinPolicy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Directory Quick Actions for Principal / ICT Teacher
            if (canAddPeople) {
                item {
                    val teacherCount = directory.count { it.typeEnum == DirectoryEntryType.TEACHER }
                    val parentCount = directory.count { it.typeEnum == DirectoryEntryType.PARENT }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("School Directory", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "$teacherCount teachers • $parentCount parents",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenAddDirectory(DirectoryEntryType.TEACHER) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Teacher", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenAddDirectory(DirectoryEntryType.PARENT) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Parent", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 3. Active Staff Strip
            if (isApproved && members.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Active Staff (${members.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            members.forEach { member ->
                                val memberIsOwner = schoolWorkspace.ownerUid == member.userId
                                val memberIsAdmin = schoolWorkspace.isAdmin(member.userId)
                                val initials = member.displayName
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercase() }
                                    .ifBlank { "S" }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = if (isAdmin && !memberIsOwner) 4.dp else 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                initials,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    member.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (memberIsAdmin) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(
                                                        Icons.Rounded.VerifiedUser,
                                                        contentDescription = "School admin",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                member.roleEnum.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isAdmin && !memberIsOwner && member.userId != currentUserId) {
                                            IconButton(
                                                onClick = { onRemoveMember(member.userId, member.displayName) }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PersonRemove,
                                                    contentDescription = "Remove ${member.displayName}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Tabs: Activity | Board | Requests
            if (isApproved) {
                item {
                    TabRow(selectedTabIndex = activeTab) {
                        tabTitles.forEachIndexed { idx, title ->
                            Tab(
                                selected = activeTab == idx,
                                onClick = { activeTab = idx },
                                modifier = Modifier.testTag("staffroom_tab_${title.lowercase()}"),
                                text = {
                                    if (title == "Requests" && joinRequests.isNotEmpty()) {
                                        BadgedBox(
                                            badge = { Badge { Text("${joinRequests.size}") } }
                                        ) {
                                            Text(title, maxLines = 1)
                                        }
                                    } else {
                                        Text(title, maxLines = 1)
                                    }
                                }
                            )
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        // Activity Feed Filters
                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = actionFilter == null,
                                    onClick = { actionFilter = null },
                                    label = { Text("All") }
                                )
                                StaffActionType.entries.forEach { t ->
                                    FilterChip(
                                        selected = actionFilter == t,
                                        onClick = { actionFilter = if (actionFilter == t) null else t },
                                        label = { Text(t.label) }
                                    )
                                }
                            }
                        }
                        if (filteredActivities.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No staff activity yet",
                                    subtitle = "Assessments, attendance marks, learner updates, and SMS dispatches appear here live for oversight.",
                                    icon = Icons.Rounded.History
                                )
                            }
                        } else {
                            items(filteredActivities, key = { it.id }) { act ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .padding(top = 6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "${act.actorName} • ${act.actorRole}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    act.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Just now",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                act.summary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            if (act.targetGrade.isNotBlank()) {
                                                Text(
                                                    "${act.typeEnum.label} • ${act.targetGrade}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Message Board Composer
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StaffMessageTopic.entries.forEach { t ->
                                            FilterChip(
                                                selected = messageTopic == t,
                                                onClick = { messageTopic = t },
                                                label = { Text(t.label) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = messageDraft,
                                        onValueChange = { messageDraft = it.take(1000) },
                                        label = { Text("Share an update with your school staff...") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("staff_message_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isAdmin) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(checked = pinDraft, onCheckedChange = { pinDraft = it })
                                                Text("Pin notice", style = MaterialTheme.typography.labelMedium)
                                            }
                                        } else {
                                            Spacer(Modifier.width(1.dp))
                                        }
                                        Button(
                                            onClick = {
                                                onPostMessage(messageTopic, messageDraft, pinDraft && isAdmin)
                                                messageDraft = ""
                                                pinDraft = false
                                            },
                                            enabled = messageDraft.trim().isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("staff_message_send_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Post")
                                        }
                                    }
                                }
                            }
                        }

                        // Topic filter chips
                        item {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = topicFilter == null,
                                    onClick = { topicFilter = null },
                                    label = { Text("All Topics") }
                                )
                                StaffMessageTopic.entries.forEach { t ->
                                    FilterChip(
                                        selected = topicFilter == t,
                                        onClick = { topicFilter = if (topicFilter == t) null else t },
                                        label = { Text(t.label) }
                                    )
                                }
                            }
                        }

                        if (filteredMessages.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No messages yet",
                                    subtitle = "Start a staffroom conversation visible only to approved teachers in ${schoolWorkspace.schoolName}.",
                                    icon = Icons.Rounded.Forum
                                )
                            }
                        } else {
                            items(filteredMessages, key = { it.id }) { msg ->
                                val canDelete = isAdmin || msg.authorUid == currentUserId
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (msg.pinned) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (msg.pinned) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${msg.authorName} • ${msg.authorRole}",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text(
                                                    "${msg.topicEnum.label} • ${msg.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Just now"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isAdmin) {
                                                IconButton(onClick = { onTogglePinMessage(msg) }) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = if (msg.pinned) "Unpin" else "Pin",
                                                        tint = if (msg.pinned) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (canDelete) {
                                                IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete message",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (joinRequests.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No pending requests",
                                    subtitle = "When teachers request to join using code ${schoolWorkspace.schoolCode}, their requests appear here for your approval.",
                                    icon = Icons.Rounded.AdminPanelSettings
                                )
                            }
                        } else {
                            items(joinRequests, key = { it.requesterUid }) { req ->
                                JoinRequestApprovalCard(
                                    request = req,
                                    onApprove = { makeAdmin -> onApproveRequest(req, makeAdmin) },
                                    onDecline = { onDeclineRequest(req) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinRequestApprovalCard(
    request: SchoolJoinRequest,
    onApprove: (makeAdmin: Boolean) -> Unit,
    onDecline: () -> Unit
) {
    var grantAdmin by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(request.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Requested: ${request.roleEnum.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        "Pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (request.note.isNotBlank()) {
                Text(
                    "\"${request.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = grantAdmin, onCheckedChange = { grantAdmin = it })
                Text("Grant school admin access", style = MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Decline")
                }
                Button(
                    onClick = { onApprove(grantAdmin) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_request_${request.requesterUid}")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Approve")
                }
            }
        }
    }
}
