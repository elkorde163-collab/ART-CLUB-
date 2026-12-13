package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.model.ChatMessage
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.KpiStatTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.viewmodel.ArtClubViewModel
import com.example.viewmodel.CommunityViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun CommunityHomeScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onNavigate: (AppRoute) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val metrics by communityViewModel.commMetrics.collectAsStateWithLifecycle()
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val conversations by communityViewModel.conversations.collectAsStateWithLifecycle()
    val actor = artViewModel.actorOrDefault()
    val isStaff = actor.clubRole().isStaff()

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.communityHome,
                onLanguageToggle = onToggleLanguage,
                onNotificationsClick = { onNavigate(AppRoute.Notifications) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(lux.surface)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_community_cover),
                        contentDescription = strings.communityHome,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (lux.isDark) 0.45f else 0.25f),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(strings.communityHome, style = MaterialTheme.typography.headlineSmall, color = lux.headlineGold)
                        Text(strings.commDashboard, style = MaterialTheme.typography.bodySmall, color = lux.textPrimary)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.groupChats, metrics.groupChats.toString(), Icons.Default.Groups, lux.goldAccent, Modifier.weight(1f)) {
                        onNavigate(AppRoute.GroupChats)
                    }
                    KpiStatTile(strings.privateMessages, metrics.privateChats.toString(), Icons.Default.Chat, lux.headlineGold, Modifier.weight(1f)) {
                        onNavigate(AppRoute.PrivateMessages)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiStatTile(strings.eventsActivities, metrics.upcomingEvents.toString(), Icons.Default.Event, StatusEmerald, Modifier.weight(1f)) {
                        onNavigate(AppRoute.EventsFeed)
                    }
                    KpiStatTile(strings.announcements, metrics.publishedAnnouncements.toString(), Icons.Default.Campaign, StatusAmber, Modifier.weight(1f)) {
                        onNavigate(AppRoute.Announcements)
                    }
                }
            }

            item {
                SectionHeader(title = strings.quickActions)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { onNavigate(AppRoute.GroupChats) }, modifier = Modifier.testTag("comm_group_chats_btn")) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = lux.goldAccent)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.groupChats, color = lux.headlineGold)
                    }
                    OutlinedButton(onClick = { onNavigate(AppRoute.PrivateMessages) }, modifier = Modifier.testTag("comm_private_msgs_btn")) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = lux.goldAccent)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.privateMessages, color = lux.headlineGold)
                    }
                    OutlinedButton(onClick = { onNavigate(AppRoute.Announcements) }, modifier = Modifier.testTag("comm_announcements_btn")) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = lux.goldAccent)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.announcements, color = lux.headlineGold)
                    }
                    if (isStaff) {
                        OutlinedButton(onClick = { onNavigate(AppRoute.CommunicationAssignments) }) {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, tint = lux.goldAccent)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.commAssignments, color = lux.headlineGold)
                        }
                        OutlinedButton(onClick = { onNavigate(AppRoute.ModerationCenter) }) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = StatusCrimson)
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.moderationCenter} (${metrics.openReports})", color = lux.textPrimary)
                        }
                        OutlinedButton(onClick = { onNavigate(AppRoute.CommunicationSettings) }) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = lux.goldAccent)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.commSettings, color = lux.headlineGold)
                        }
                    }
                }
            }

            if (profiles.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.navMembers)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        profiles.take(15).forEach { prof ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onNavigate(AppRoute.CommunityProfileDetail(prof.uid)) }
                            ) {
                                MemberAvatar(photoUrl = prof.photoUrl, size = 54.dp, goldRing = prof.online)
                                Spacer(Modifier.height(4.dp))
                                Text(prof.fullName, style = MaterialTheme.typography.labelSmall, color = lux.textPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = strings.groupChats, actionLabel = strings.filterAll) { onNavigate(AppRoute.GroupChats) } }
            if (conversations.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Forum, message = strings.noData) }
            } else {
                items(conversations.take(8), key = { it.id }) { conv ->
                    LuxuryCard(
                        highlightGold = conv.isPublicClubChannel,
                        onClick = {
                            if (conv.type == "GROUP") onNavigate(AppRoute.GroupConversation(conv.id))
                            else onNavigate(AppRoute.IndividualConversation(conv.id))
                        }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(conv.title, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    conv.lastMessageText.ifBlank { conv.description },
                                    color = lux.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            StatusPill(conv.groupCategory)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupChatsScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val conversations by communityViewModel.conversations.collectAsStateWithLifecycle()
    val uid = communityViewModel.currentUserId
    var categoryFilter by remember { mutableStateOf("ALL") }

    val groups = remember(conversations, categoryFilter) {
        conversations.filter {
            it.type == "GROUP" && (categoryFilter == "ALL" || it.groupCategory == categoryFilter)
        }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.groupChats, canNavigateBack = true, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigate(AppRoute.CreateGroup) },
                containerColor = lux.goldAccent,
                contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                modifier = Modifier.testTag("fab_create_group")
            ) { Icon(Icons.Default.GroupAdd, contentDescription = strings.createGroup) }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "OFFICIAL_CLUB", "DEPARTMENT", "SUPERVISOR_ONLY", "ADMINISTRATION", "CUSTOM").forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(if (cat == "ALL") strings.filterAll else cat) }
                        )
                    }
                }
            }
            if (groups.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Groups, message = strings.noData) }
            } else {
                items(groups, key = { it.id }) { conv ->
                    val muted = conv.mutedByUids.contains(uid)
                    LuxuryCard(
                        highlightGold = conv.isPublicClubChannel,
                        onClick = { onNavigate(AppRoute.GroupConversation(conv.id)) }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(conv.title, color = lux.headlineGold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    conv.lastMessageText.ifBlank { conv.description },
                                    color = lux.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            if (muted) Icon(Icons.Default.NotificationsOff, contentDescription = strings.mute, tint = StatusAmber)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivateMessagesScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val conversations by communityViewModel.conversations.collectAsStateWithLifecycle()
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val actor = artViewModel.actorOrDefault()
    val uid = communityViewModel.currentUserId
    val privateConvs = remember(conversations) { conversations.filter { it.type == "PRIVATE" || it.type == "SUPPORT" } }
    var showNewChatDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.privateMessages, canNavigateBack = true, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewChatDialog = true },
                containerColor = lux.goldAccent,
                contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                modifier = Modifier.testTag("fab_new_private_chat")
            ) { Icon(Icons.Default.Add, contentDescription = strings.privateMessages) }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (privateConvs.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Chat, message = strings.noData) }
            } else {
                items(privateConvs, key = { it.id }) { conv ->
                    LuxuryCard(onClick = { onOpenConversation(conv.id) }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(conv.title, color = lux.headlineGold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    conv.lastMessageText.ifBlank { conv.description },
                                    color = lux.textSecondary,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                            }
                            StatusPill(conv.type)
                        }
                    }
                }
            }
        }
    }

    if (showNewChatDialog) {
        val others = profiles.filter { it.uid != uid }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text(strings.privateMessages) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (others.isEmpty()) Text(strings.noData)
                    others.forEach { p ->
                        LuxuryCard(onClick = {
                            showNewChatDialog = false
                            communityViewModel.openOrStartPrivateChat(actor, p.uid, p.fullName, onReady = onOpenConversation)
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MemberAvatar(photoUrl = p.photoUrl, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(p.fullName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                                    Text(p.departmentName, color = lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showNewChatDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ConversationScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    conversationId: String,
    isGroup: Boolean,
    onBack: () -> Unit,
    onOpenGroupManagement: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val conversations by communityViewModel.conversations.collectAsStateWithLifecycle()
    val conv = remember(conversations, conversationId) { conversations.firstOrNull { it.id == conversationId } }
    val actor = artViewModel.actorOrDefault()
    val uid = communityViewModel.currentUserId
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    if (conv == null) {
        Scaffold(
            containerColor = lux.background,
            topBar = { ArtClubTopBar(title = strings.groupChats, canNavigateBack = true, onBack = onBack) }
        ) { p ->
            Column(Modifier.fillMaxSize().padding(p).padding(16.dp)) {
                EmptyStateCard(Icons.Default.Chat, strings.noData)
            }
        }
        return
    }

    val messages by remember(conv.id) { communityViewModel.messagesFlow(conv) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var inputText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var reportingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            communityViewModel.runAction {
                communityViewModel.communityRepo.sendMessage(
                    actor = actor,
                    conversation = conv,
                    text = inputText,
                    attachmentType = "IMAGE",
                    attachmentUrl = uri.toString(),
                    attachmentName = strings.pickPhoto
                )
            }
            inputText = ""
        }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            communityViewModel.runAction {
                communityViewModel.communityRepo.sendMessage(
                    actor = actor,
                    conversation = conv,
                    text = inputText,
                    attachmentType = "DOCUMENT",
                    attachmentUrl = uri.toString(),
                    attachmentName = strings.attachFile
                )
            }
            inputText = ""
        }
    }

    val isMuted = conv.mutedByUids.contains(uid)
    val isArchived = conv.archivedByUids.contains(uid)

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = conv.title,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (isGroup) {
                        IconButton(onClick = { onOpenGroupManagement(conv.id) }, modifier = Modifier.testTag("open_group_mgmt_btn")) {
                            Icon(Icons.Default.Settings, contentDescription = strings.groupManagement, tint = lux.goldAccent)
                        }
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = strings.groupManagement, tint = lux.headlineGold)
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isMuted) strings.unmute else strings.mute) },
                                onClick = {
                                    menuExpanded = false
                                    communityViewModel.runAction {
                                        communityViewModel.communityRepo.toggleMuteOrArchiveConversation(conv, mute = !isMuted)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArchived) strings.unarchive else strings.archive) },
                                onClick = {
                                    menuExpanded = false
                                    communityViewModel.runAction {
                                        communityViewModel.communityRepo.toggleMuteOrArchiveConversation(conv, archive = !isArchived)
                                    }
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (conv.pinnedMessageText.isNotBlank()) {
                Surface(
                    color = lux.surface,
                    border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = lux.goldAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(conv.pinnedMessageText, color = lux.headlineGold, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item { EmptyStateCard(icon = Icons.Default.Chat, message = strings.noData) }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        val mine = msg.senderUid == uid
                        var msgMenu by remember { mutableStateOf(false) }
                        val formattedTime = remember(msg.createdAt) {
                            msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: ""
                        }

                        Surface(
                            color = if (mine) lux.bubbleMine else lux.bubbleOther,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (msg.pinned) lux.goldAccent else lux.goldAccent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { msgMenu = true }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        MemberAvatar(photoUrl = msg.senderPhotoUrl, size = 28.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(msg.senderName, color = lux.goldAccent, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (formattedTime.isNotBlank()) {
                                            Text("$formattedTime ", style = MaterialTheme.typography.labelSmall, color = lux.textSecondary)
                                        }
                                        if (msg.edited) {
                                            Text("(${strings.edit}) ", style = MaterialTheme.typography.labelSmall, color = lux.textSecondary)
                                        }
                                        if (mine) {
                                            Icon(Icons.Default.DoneAll, contentDescription = null, tint = lux.headlineGold, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                if (msg.replyToSnippet.isNotBlank()) {
                                    Surface(
                                        color = lux.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            "↳ ${msg.replyToSnippet}",
                                            color = lux.textSecondary,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                                if (msg.forwardedFrom.isNotBlank()) {
                                    Text(
                                        "↪ ${strings.forwardedFrom} ${msg.forwardedFrom}",
                                        color = lux.headlineGold,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (msg.text.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(msg.text, color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (msg.attachmentType == "IMAGE" && msg.attachmentUrl.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    AsyncImage(
                                        model = msg.attachmentUrl,
                                        contentDescription = msg.attachmentName.ifBlank { strings.pickPhoto },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else if (msg.attachmentUrl.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("📎 ${msg.attachmentType}: ${msg.attachmentName}", color = lux.headlineGold, style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("❤️", "👍", "🔥", "🎨").forEach { emoji ->
                                        val count = msg.reactions[emoji]?.size ?: 0
                                        Surface(
                                            color = lux.surface,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.clickable {
                                                communityViewModel.runAction {
                                                    communityViewModel.communityRepo.toggleMessageReaction(conv.id, msg, emoji)
                                                }
                                            }
                                        ) {
                                            Text(
                                                if (count > 0) "$emoji $count" else emoji,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = lux.textPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(expanded = msgMenu, onDismissRequest = { msgMenu = false }) {
                                    DropdownMenuItem(text = { Text(strings.reply) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, null) }, onClick = { replyingTo = msg; msgMenu = false })
                                    DropdownMenuItem(text = { Text(strings.forward) }, leadingIcon = { Icon(Icons.Default.Forward, null) }, onClick = { forwardingMsg = msg; msgMenu = false })
                                    DropdownMenuItem(text = { Text(if (msg.pinned) strings.unpin else strings.pin) }, leadingIcon = { Icon(Icons.Default.PushPin, null) }, onClick = {
                                        msgMenu = false
                                        communityViewModel.runAction { communityViewModel.communityRepo.pinMessage(conv.id, msg, !msg.pinned) }
                                    })
                                    if (mine && !msg.deleted) {
                                        DropdownMenuItem(text = { Text(strings.edit) }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { editingMsg = msg; msgMenu = false })
                                        DropdownMenuItem(text = { Text(strings.delete) }, leadingIcon = { Icon(Icons.Default.Delete, null) }, onClick = {
                                            msgMenu = false
                                            communityViewModel.runAction { communityViewModel.communityRepo.editOrDeleteMessage(conv.id, msg, null, true) }
                                        })
                                    }
                                    DropdownMenuItem(text = { Text(strings.reportMessage) }, leadingIcon = { Icon(Icons.Default.Flag, null) }, onClick = { reportingMsg = msg; msgMenu = false })
                                }
                            }
                        }
                    }
                }
            }

            if (replyingTo != null) {
                Surface(color = lux.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.reply}: ${replyingTo?.text?.take(40)}", color = lux.headlineGold, style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { replyingTo = null }) { Text(strings.cancel) }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(lux.surface)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = strings.pickPhoto, tint = lux.goldAccent)
                }
                IconButton(onClick = { docPicker.launch("*/*") }) {
                    Icon(Icons.Default.AttachFile, contentDescription = strings.attachFile, tint = lux.headlineGold)
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.sendMessageHint) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val txt = inputText
                        val rep = replyingTo
                        inputText = ""
                        replyingTo = null
                        communityViewModel.runAction {
                            communityViewModel.communityRepo.sendMessage(
                                actor = actor,
                                conversation = conv,
                                text = txt,
                                replyToId = rep?.id.orEmpty(),
                                replyToSnippet = rep?.text.orEmpty()
                            )
                        }
                    },
                    modifier = Modifier.testTag("send_message_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.sendMessageHint, tint = lux.goldAccent)
                }
            }
        }
    }

    editingMsg?.let { m ->
        var newTxt by remember(m.id) { mutableStateOf(m.text) }
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text(strings.edit) },
            text = { OutlinedTextField(value = newTxt, onValueChange = { newTxt = it }) },
            confirmButton = {
                TextButton(onClick = {
                    communityViewModel.runAction { communityViewModel.communityRepo.editOrDeleteMessage(conv.id, m, newTxt, false) }
                    editingMsg = null
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { editingMsg = null }) { Text(strings.cancel) } }
        )
    }

    reportingMsg?.let { m ->
        var reason by remember(m.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportingMsg = null },
            title = { Text(strings.reportMessage) },
            text = { OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(strings.reasonLabel) }) },
            confirmButton = {
                TextButton(onClick = {
                    communityViewModel.runAction("✔") {
                        communityViewModel.communityRepo.reportContent(actor, "MESSAGE", m.id, conv.id, m.senderUid, m.senderName, m.text, reason)
                    }
                    reportingMsg = null
                }) { Text(strings.reportMessage, color = StatusCrimson) }
            },
            dismissButton = { TextButton(onClick = { reportingMsg = null }) { Text(strings.cancel) } }
        )
    }

    forwardingMsg?.let { m ->
        AlertDialog(
            onDismissRequest = { forwardingMsg = null },
            title = { Text(strings.forward) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    conversations.filter { it.id != conv.id }.forEach { targetConv ->
                        LuxuryCard(onClick = {
                            communityViewModel.runAction("✔") {
                                communityViewModel.communityRepo.sendMessage(actor, targetConv, m.text, forwardedFrom = m.senderName)
                            }
                            forwardingMsg = null
                        }) { Text(targetConv.title, color = lux.headlineGold) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { forwardingMsg = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CreateGroupScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val actor = artViewModel.actorOrDefault()
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CUSTOM") }
    var isPublic by remember { mutableStateOf(false) }
    val selectedUids = remember { mutableStateListOf<String>() }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.createGroup, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.groupTitle) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(strings.description) },
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("OFFICIAL_CLUB", "DEPARTMENT", "SUPERVISOR_ONLY", "ADMINISTRATION", "CUSTOM").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.publicChannelLabel, color = lux.textPrimary)
                Switch(checked = isPublic, onCheckedChange = { isPublic = it })
            }
            SectionHeader(title = strings.navMembers)
            profiles.forEach { p ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (selectedUids.contains(p.uid)) selectedUids.remove(p.uid) else selectedUids.add(p.uid)
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = selectedUids.contains(p.uid),
                        onCheckedChange = {
                            if (it) selectedUids.add(p.uid) else selectedUids.remove(p.uid)
                        }
                    )
                    Text(p.fullName, color = lux.textPrimary)
                }
            }
            GoldPrimaryButton(
                text = strings.createGroup,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_group_button")
            ) {
                communityViewModel.createGroup(actor, title, description, category, "", selectedUids.toList(), isPublic, onCreated)
            }
        }
    }
}

@Composable
fun GroupManagementScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    conversationId: String,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val conversations by communityViewModel.conversations.collectAsStateWithLifecycle()
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val conv = remember(conversations, conversationId) { conversations.firstOrNull { it.id == conversationId } }
    if (conv == null) {
        Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.groupManagement, true, onBack) }) { p ->
            Column(Modifier.padding(p).padding(16.dp)) { EmptyStateCard(Icons.Default.Groups, strings.noData) }
        }
        return
    }

    var title by remember(conv.id) { mutableStateOf(conv.title) }
    var desc by remember(conv.id) { mutableStateOf(conv.description) }
    var restricted by remember(conv.id) { mutableStateOf(conv.restricted) }
    val parts = remember(conv.id) { mutableStateListOf<String>().apply { addAll(conv.participantUids) } }
    val admins = remember(conv.id) { mutableStateListOf<String>().apply { addAll(conv.adminUids) } }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.groupManagement, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.titleLabel) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.description) }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.restrictMessaging, color = StatusAmber)
                Switch(checked = restricted, onCheckedChange = { restricted = it })
            }
            SectionHeader(title = strings.navMembers)
            profiles.forEach { p ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = parts.contains(p.uid),
                            onCheckedChange = {
                                if (it) parts.add(p.uid) else parts.remove(p.uid)
                            }
                        )
                        Text(p.fullName, color = lux.textPrimary)
                    }
                    OutlinedButton(onClick = {
                        if (admins.contains(p.uid)) admins.remove(p.uid) else admins.add(p.uid)
                    }) { Text(if (admins.contains(p.uid)) strings.adminChecked else strings.makeAdmin) }
                }
            }
            GoldPrimaryButton(
                text = strings.save,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_group_mgmt_button")
            ) {
                communityViewModel.runAction("✔") {
                    val res = communityViewModel.communityRepo.updateGroupManagement(
                        artViewModel.actorOrDefault(),
                        conv.id,
                        title,
                        desc,
                        parts.toList(),
                        admins.toList(),
                        conv.moderatorUids,
                        restricted
                    )
                    if (res.isSuccess) onBack()
                    res
                }
            }
        }
    }
}
