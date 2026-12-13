package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.model.Announcement
import com.example.model.ClubPermission
import com.example.model.ClubRole
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.viewmodel.ArtClubViewModel
import com.example.viewmodel.CommunityViewModel

@Composable
private fun EventPosterBanner(
    posterUrl: String,
    title: String,
    modifier: Modifier = Modifier
) {
    if (posterUrl.isNotBlank()) {
        AsyncImage(
            model = posterUrl,
            contentDescription = title,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            error = painterResource(id = R.drawable.img_event_poster),
            placeholder = painterResource(id = R.drawable.img_event_poster)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_event_poster),
            contentDescription = title,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun EventsFeedScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onNavigate: (AppRoute) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val events by communityViewModel.events.collectAsStateWithLifecycle()
    val uid = communityViewModel.currentUserId
    val isStaff = artViewModel.actorOrDefault().clubRole().isStaff()
    var catFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(events, catFilter) {
        if (catFilter == "ALL") events else events.filter { it.category == catFilter }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.eventsActivities,
                onLanguageToggle = onToggleLanguage,
                onNotificationsClick = { onNavigate(AppRoute.Notifications) }
            )
        },
        floatingActionButton = {
            if (isStaff) {
                FloatingActionButton(
                    onClick = { onNavigate(AppRoute.CreateEvent) },
                    containerColor = lux.goldAccent,
                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                    modifier = Modifier.testTag("fab_create_event")
                ) { Icon(Icons.Default.Add, contentDescription = strings.createEvent) }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "Artistic Events", "Workshops", "Meetings", "Competitions", "Exhibitions", "Special VIP Events").forEach { c ->
                        FilterChip(selected = catFilter == c, onClick = { catFilter = c }, label = { Text(if (c == "ALL") strings.filterAll else c) })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Event, message = strings.noData) }
            } else {
                items(filtered, key = { it.id }) { event ->
                    val interested = event.interestedUids.contains(uid)
                    val fav = event.favoriteUids.contains(uid)
                    LuxuryCard(onClick = { onNavigate(AppRoute.EventDetails(event.id)) }, modifier = Modifier.testTag("event_card_${event.id}")) {
                        EventPosterBanner(
                            posterUrl = event.posterUrl,
                            title = event.title,
                            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium, color = lux.headlineGold, modifier = Modifier.weight(1f))
                            StatusPill(event.status)
                        }
                        Text("${event.eventDate} • ${event.startTime} - ${event.endTime}", color = lux.goldAccent, style = MaterialTheme.typography.labelMedium)
                        Text("${event.location} • ${event.registeredCount}/${event.maxCapacity}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = {
                                communityViewModel.runAction { communityViewModel.communityRepo.toggleEventInterestOrFavorite(event, interested = !interested) }
                            }) {
                                Icon(if (interested) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = strings.interested, tint = lux.goldAccent)
                            }
                            IconButton(onClick = {
                                communityViewModel.runAction { communityViewModel.communityRepo.toggleEventInterestOrFavorite(event, favorite = !fav) }
                            }) {
                                Icon(if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorite", tint = StatusCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateEventScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    editingEventId: String? = null,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val events by communityViewModel.events.collectAsStateWithLifecycle()
    val existing = remember(events, editingEventId) {
        editingEventId?.let { id -> events.firstOrNull { it.id == id } }
    }

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var desc by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Artistic Events") }
    var eventDate by remember(existing?.id) { mutableStateOf(existing?.eventDate ?: "2026-06-15") }
    var startTime by remember(existing?.id) { mutableStateOf(existing?.startTime ?: "18:00") }
    var endTime by remember(existing?.id) { mutableStateOf(existing?.endTime ?: "21:00") }
    var location by remember(existing?.id) { mutableStateOf(existing?.location ?: "ART CLUB Main Gallery") }
    var onlineMeeting by remember(existing?.id) { mutableStateOf(existing?.onlineMeeting ?: false) }
    var meetingLink by remember(existing?.id) { mutableStateOf(existing?.meetingLink ?: "") }
    var targetAudience by remember(existing?.id) { mutableStateOf(existing?.targetAudience ?: "All Members") }
    var approvalRequired by remember(existing?.id) { mutableStateOf(existing?.approvalRequired ?: false) }
    var maxCap by remember(existing?.id) { mutableStateOf((existing?.maxCapacity ?: 100L).toString()) }
    var instructions by remember(existing?.id) { mutableStateOf(existing?.instructions ?: "") }
    var posterUrl by remember(existing?.id) { mutableStateOf(existing?.posterUrl ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) posterUrl = uri.toString()
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = if (existing == null) strings.createEvent else strings.editEvent,
                canNavigateBack = true,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (posterUrl.isNotBlank()) {
                EventPosterBanner(
                    posterUrl = posterUrl,
                    title = title,
                    modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                )
            }
            OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = lux.goldAccent); Spacer(Modifier.width(8.dp))
                Text(strings.pickPhoto, color = lux.headlineGold)
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.eventTitle) }, modifier = Modifier.fillMaxWidth().testTag("event_title_input"))
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.description) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Artistic Events", "Workshops", "Meetings", "Competitions", "Exhibitions", "Special VIP Events").forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text(strings.dateLabel) }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = maxCap, onValueChange = { maxCap = it }, label = { Text(strings.capacityLabel) }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text(strings.startTimeLabel) }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text(strings.endTimeLabel) }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(strings.locationLabel) }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.onlineMeeting, color = lux.textPrimary); Switch(checked = onlineMeeting, onCheckedChange = { onlineMeeting = it })
            }
            if (onlineMeeting) {
                OutlinedTextField(value = meetingLink, onValueChange = { meetingLink = it }, label = { Text(strings.meetingLink) }, modifier = Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.approvalRequired, color = lux.textPrimary); Switch(checked = approvalRequired, onCheckedChange = { approvalRequired = it })
            }
            OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text(strings.instructionsLabel) }, modifier = Modifier.fillMaxWidth())
            GoldPrimaryButton(text = strings.save, modifier = Modifier.fillMaxWidth().testTag("save_event_button")) {
                communityViewModel.runAction("✔") {
                    val res = if (existing == null) {
                        communityViewModel.communityRepo.createEvent(
                            actor = artViewModel.actorOrDefault(),
                            title = title, description = desc, category = category,
                            eventDate = eventDate, startTime = startTime, endTime = endTime,
                            location = location, onlineMeeting = onlineMeeting, meetingLink = meetingLink,
                            targetAudience = targetAudience, approvalRequired = approvalRequired,
                            maxCapacity = maxCap.toLongOrNull() ?: 100L, instructions = instructions, posterUrl = posterUrl
                        )
                    } else {
                        communityViewModel.communityRepo.updateEvent(
                            actor = artViewModel.actorOrDefault(),
                            event = existing,
                            title = title, description = desc, category = category,
                            eventDate = eventDate, startTime = startTime, endTime = endTime,
                            location = location, onlineMeeting = onlineMeeting, meetingLink = meetingLink,
                            targetAudience = targetAudience, approvalRequired = approvalRequired,
                            maxCapacity = maxCap.toLongOrNull() ?: 100L, instructions = instructions, posterUrl = posterUrl
                        )
                    }
                    if (res.isSuccess) onBack()
                    res
                }
            }
        }
    }
}

@Composable
fun EventDetailsScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    eventId: String,
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val events by communityViewModel.events.collectAsStateWithLifecycle()
    val event = remember(events, eventId) { events.firstOrNull { it.id == eventId } }
    if (event == null) {
        Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.eventDetails, true, onBack) }) { p ->
            Column(Modifier.padding(p).padding(16.dp)) { EmptyStateCard(Icons.Default.Event, strings.noData) }
        }
        return
    }
    val registrations by remember(event.id) { communityViewModel.eventRegistrationsFlow(event.id) }.collectAsStateWithLifecycle(emptyList())
    val comments by remember(event.id) { communityViewModel.eventCommentsFlow(event.id) }.collectAsStateWithLifecycle(emptyList())
    val uid = communityViewModel.currentUserId
    val myReg = registrations.firstOrNull { it.userId == uid && it.status != "CANCELLED" }
    val actor = artViewModel.actorOrDefault()
    val isStaff = actor.clubRole().isStaff()
    val canDelete = actor.clubRole() in listOf(ClubRole.SUPER_ADMIN, ClubRole.GENERAL_MANAGER, ClubRole.ADMINISTRATOR) ||
        (isStaff && event.publisherUid == uid)

    var commentText by remember { mutableStateOf("") }
    var rating by remember { mutableLongStateOf(5L) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.eventDetails,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (isStaff) {
                        IconButton(onClick = { onNavigate(AppRoute.EditEvent(event.id)) }, modifier = Modifier.testTag("edit_event_button")) {
                            Icon(Icons.Default.Edit, contentDescription = strings.editEvent, tint = lux.goldAccent)
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_event_button")) {
                            Icon(Icons.Default.Delete, contentDescription = strings.deleteEvent, tint = StatusCrimson)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                EventPosterBanner(
                    posterUrl = event.posterUrl,
                    title = event.title,
                    modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp))
                )
            }
            item {
                LuxuryCard(highlightGold = true) {
                    Text(event.title, style = MaterialTheme.typography.headlineSmall, color = lux.headlineGold)
                    Text("${event.category} • ${event.eventDate} (${event.startTime} - ${event.endTime})", color = lux.goldAccent, style = MaterialTheme.typography.labelLarge)
                    Text("${event.location} • ${event.registeredCount}/${event.maxCapacity}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text(event.description, color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    if (event.instructions.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(event.instructions, color = lux.headlineGold, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                if (myReg == null) {
                    GoldPrimaryButton(text = strings.attendEvent, modifier = Modifier.fillMaxWidth().testTag("attend_event_button")) {
                        communityViewModel.runAction("✔") { communityViewModel.communityRepo.registerForEvent(actor, event) }
                    }
                } else {
                    LuxuryCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(myReg.status)
                            OutlinedButton(onClick = {
                                communityViewModel.runAction("✔") { communityViewModel.communityRepo.cancelEventRegistration(event, myReg) }
                            }) { Text(strings.cancelRegistration, color = StatusCrimson) }
                        }
                    }
                }
            }
            if (isStaff) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onNavigate(AppRoute.EventRegistrations(event.id)) }, modifier = Modifier.weight(1f)) {
                            Text(strings.eventRegistrations, color = lux.headlineGold)
                        }
                        OutlinedButton(onClick = { onNavigate(AppRoute.EventAttendance(event.id)) }, modifier = Modifier.weight(1f)) {
                            Text(strings.eventAttendance, color = lux.goldAccent)
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Text(strings.feedbackComments, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                    Row {
                        (1L..5L).forEach { s ->
                            IconButton(onClick = { rating = s }) {
                                Icon(if (s <= rating) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "Star $s", tint = lux.goldAccent)
                            }
                        }
                    }
                    OutlinedTextField(value = commentText, onValueChange = { commentText = it }, label = { Text(strings.commentReviewHint) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    GoldPrimaryButton(text = strings.save, modifier = Modifier.fillMaxWidth()) {
                        communityViewModel.runAction("✔") {
                            communityViewModel.communityRepo.submitEventCommentAndFeedback(actor, event.id, commentText, rating)
                        }
                        commentText = ""
                    }
                }
            }
            items(comments, key = { it.id }) { c ->
                LuxuryCard {
                    Text(c.authorName, color = lux.goldAccent, style = MaterialTheme.typography.labelMedium)
                    Text(c.text, color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteEvent) },
            text = { Text("${event.title}\n${strings.deleteConfirmMsg}") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    communityViewModel.runAction("✔") {
                        val res = communityViewModel.communityRepo.deleteEvent(actor, event)
                        if (res.isSuccess) onBack()
                        res
                    }
                }) { Text(strings.delete, color = StatusCrimson) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun EventRegistrationsScreen(communityViewModel: CommunityViewModel, artViewModel: ArtClubViewModel, eventId: String, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val events by communityViewModel.events.collectAsStateWithLifecycle()
    val event = events.firstOrNull { it.id == eventId } ?: return
    val regs by remember(eventId) { communityViewModel.eventRegistrationsFlow(eventId) }.collectAsStateWithLifecycle(emptyList())
    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.eventRegistrations, true, onBack) }) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (regs.isEmpty()) item { EmptyStateCard(Icons.Default.HowToReg, strings.noData) }
            items(regs, key = { it.id }) { reg ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(reg.userName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                            StatusPill(reg.status)
                        }
                        Row {
                            TextButton(onClick = {
                                communityViewModel.runAction("✔") { communityViewModel.communityRepo.updateRegistrationAdmin(artViewModel.actorOrDefault(), event, reg, newStatus = "APPROVED") }
                            }) { Text(strings.approve, color = StatusEmerald) }
                            TextButton(onClick = {
                                communityViewModel.runAction("✔") { communityViewModel.communityRepo.updateRegistrationAdmin(artViewModel.actorOrDefault(), event, reg, newStatus = "REJECTED") }
                            }) { Text(strings.reject, color = StatusCrimson) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventAttendanceScreen(communityViewModel: CommunityViewModel, artViewModel: ArtClubViewModel, eventId: String, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val events by communityViewModel.events.collectAsStateWithLifecycle()
    val event = events.firstOrNull { it.id == eventId } ?: return
    val regs by remember(eventId) { communityViewModel.eventRegistrationsFlow(eventId) }.collectAsStateWithLifecycle(emptyList())
    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.eventAttendance, true, onBack) }) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (regs.isEmpty()) item { EmptyStateCard(Icons.Default.CheckCircle, strings.noData) }
            items(regs, key = { it.id }) { reg ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(reg.userName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                            Text(reg.status, color = lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = reg.attended, onCheckedChange = { checked ->
                            communityViewModel.runAction { communityViewModel.communityRepo.updateRegistrationAdmin(artViewModel.actorOrDefault(), event, reg, attended = checked) }
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun AnnouncementsScreen(artViewModel: ArtClubViewModel, communityViewModel: CommunityViewModel, onBack: () -> Unit, onCreate: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val announcements by communityViewModel.announcements.collectAsStateWithLifecycle()
    val uid = communityViewModel.currentUserId
    val actor = artViewModel.actorOrDefault()
    val isStaff = actor.clubRole().isStaff()
    val isManager = actor.clubRole() in listOf(ClubRole.SUPER_ADMIN, ClubRole.GENERAL_MANAGER, ClubRole.ADMINISTRATOR)
    var deletingAnn by remember { mutableStateOf<Announcement?>(null) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(strings.announcements, true, onBack) },
        floatingActionButton = {
            if (isStaff) {
                FloatingActionButton(
                    onClick = onCreate,
                    containerColor = lux.goldAccent,
                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                    modifier = Modifier.testTag("fab_create_announcement")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.createAnnouncement)
                }
            }
        }
    ) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), contentPadding = PaddingValues(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (announcements.isEmpty()) item { EmptyStateCard(Icons.Default.Campaign, strings.noData) }
            items(announcements, key = { it.id }) { ann ->
                val confirmed = ann.readByUids.contains(uid)
                val canDeleteThis = isManager || (isStaff && ann.publisherUid == uid)
                LuxuryCard(highlightGold = ann.pinned) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(ann.title, color = lux.headlineGold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (ann.pinned) Icon(Icons.Default.PushPin, contentDescription = strings.pin, tint = lux.goldAccent)
                            if (canDeleteThis) {
                                IconButton(onClick = { deletingAnn = ann }, modifier = Modifier.testTag("delete_ann_${ann.id}")) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusCrimson)
                                }
                            }
                        }
                    }
                    Text("${ann.category} • ${ann.targetDepartmentName}", color = lux.goldAccent, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(ann.content, color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.readsCount}: ${ann.readByUids.size}", color = lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                        if (!confirmed) {
                            TextButton(onClick = { communityViewModel.runAction { communityViewModel.communityRepo.markAnnouncementRead(ann.id) } }) {
                                Text(strings.confirmRead, color = lux.goldAccent)
                            }
                        } else {
                            StatusPill("READ")
                        }
                    }
                }
            }
        }
    }

    deletingAnn?.let { ann ->
        AlertDialog(
            onDismissRequest = { deletingAnn = null },
            title = { Text(strings.delete) },
            text = { Text("${ann.title}\n${strings.deleteConfirmMsg}") },
            confirmButton = {
                TextButton(onClick = {
                    communityViewModel.runAction("✔") { communityViewModel.communityRepo.deleteAnnouncement(actor, ann) }
                    deletingAnn = null
                }) { Text(strings.delete, color = StatusCrimson) }
            },
            dismissButton = { TextButton(onClick = { deletingAnn = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CreateAnnouncementScreen(artViewModel: ArtClubViewModel, communityViewModel: CommunityViewModel, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Administrative Decisions") }
    var deptName by remember { mutableStateOf("All Departments") }
    var pinned by remember { mutableStateOf(true) }
    var expiry by remember { mutableStateOf("") }

    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.createAnnouncement, true, onBack) }) { p ->
        Column(Modifier.fillMaxSize().padding(p).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.titleLabel) }, modifier = Modifier.fillMaxWidth().testTag("announcement_title_input"))
            OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text(strings.contentLabel) }, minLines = 4, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = deptName, onValueChange = { deptName = it }, label = { Text(strings.department) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text(strings.expirationDateLabel) }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.pin, color = lux.headlineGold); Switch(checked = pinned, onCheckedChange = { pinned = it })
            }
            GoldPrimaryButton(text = strings.save, modifier = Modifier.fillMaxWidth().testTag("save_announcement_button")) {
                communityViewModel.runAction("✔") {
                    val res = communityViewModel.communityRepo.createAnnouncement(artViewModel.actorOrDefault(), title, content, category, deptName, pinned, expiry, "")
                    if (res.isSuccess) onBack()
                    res
                }
            }
        }
    }
}

@Composable
fun CommunityProfileScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    uid: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val prof = profiles.firstOrNull { it.uid == uid }
    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.memberProfile, true, onBack) }) { p ->
        if (prof == null) {
            Column(Modifier.padding(p).padding(16.dp)) { EmptyStateCard(Icons.Default.Forum, strings.noData) }
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LuxuryCard(highlightGold = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MemberAvatar(photoUrl = prof.photoUrl, size = 70.dp, goldRing = prof.online)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(prof.fullName, style = MaterialTheme.typography.headlineSmall, color = lux.headlineGold)
                        Text("${prof.membershipNumber.ifBlank { strings.verifiedBadge }} • ${prof.departmentName}", color = lux.goldAccent, style = MaterialTheme.typography.labelMedium)
                        Text(if (prof.online) strings.onlineLabel else strings.offlineLabel, color = if (prof.online) StatusEmerald else lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (prof.bio.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(prof.bio, color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (prof.uid != communityViewModel.currentUserId) {
                GoldPrimaryButton(text = strings.privateMessages, icon = Icons.Default.Chat, modifier = Modifier.fillMaxWidth()) {
                    communityViewModel.openOrStartPrivateChat(artViewModel.actorOrDefault(), prof.uid, prof.fullName, onReady = onOpenChat)
                }
            }
        }
    }
}

@Composable
fun CommunicationAssignmentsScreen(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val assignments by communityViewModel.assignments.collectAsStateWithLifecycle()
    val users by artViewModel.users.collectAsStateWithLifecycle()
    val actor = artViewModel.actorOrDefault()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(strings.commAssignments, true, onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = lux.goldAccent,
                contentColor = if (lux.isDark) ObsidianBlack else PearlCard
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.assignSupervisor)
            }
        }
    ) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), contentPadding = PaddingValues(bottom = 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (assignments.isEmpty()) item { EmptyStateCard(Icons.Default.SupportAgent, strings.noData) }
            items(assignments, key = { it.id }) { item ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("${item.supervisorName} ↔ ${item.memberName}", color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                            Text("${item.assignmentType} • ${item.notes}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill(item.status)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item.conversationId.isNotBlank()) {
                            OutlinedButton(onClick = { onOpenConversation(item.conversationId) }) { Text(strings.privateMessages, color = lux.goldAccent) }
                        }
                        OutlinedButton(onClick = {
                            val next = if (item.status == "ACTIVE") "REVOKED" else "ACTIVE"
                            communityViewModel.runAction("✔") { communityViewModel.communityRepo.updateCommunicationAssignmentStatus(actor, item, next) }
                        }) { Text(if (item.status == "ACTIVE") strings.revokeAction else strings.activate, color = StatusAmber) }
                    }
                }
            }
        }
    }

    if (showCreate) {
        val supervisorsList = users.filter { it.clubRole() != ClubRole.MEMBER }
        val membersList = users
        var selSup by remember { mutableStateOf(supervisorsList.firstOrNull()) }
        var selMem by remember { mutableStateOf(membersList.firstOrNull()) }
        var type by remember { mutableStateOf("ONE_TO_ONE") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(strings.assignSupervisor) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.supervisorLabel}: ${selSup?.displayName ?: "-"}", color = lux.goldAccent)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        supervisorsList.forEach { s ->
                            FilterChip(selected = selSup?.uid == s.uid, onClick = { selSup = s }, label = { Text(s.displayName) })
                        }
                    }
                    Text("${strings.memberLabel}: ${selMem?.displayName ?: "-"}", color = lux.headlineGold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        membersList.forEach { m ->
                            FilterChip(selected = selMem?.uid == m.uid, onClick = { selMem = m }, label = { Text(m.displayName) })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ONE_TO_ONE", "SUPPORT_THREAD", "RESTRICTED").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notes) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = selSup; val m = selMem
                    if (s != null && m != null) {
                        communityViewModel.runAction("✔") {
                            communityViewModel.communityRepo.createCommunicationAssignment(actor, s.uid, s.displayName, m.uid, m.displayName, type, notes)
                        }
                    }
                    showCreate = false
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun ModerationCenterScreen(artViewModel: ArtClubViewModel, communityViewModel: CommunityViewModel, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val reports by communityViewModel.reports.collectAsStateWithLifecycle()
    val actions by communityViewModel.moderationActions.collectAsStateWithLifecycle()
    val actor = artViewModel.actorOrDefault()

    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.moderationCenter, true, onBack) }) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeader(title = strings.reportedQueue) }
            if (reports.isEmpty()) item { EmptyStateCard(Icons.Default.Shield, strings.noData) }
            items(reports, key = { it.id }) { rep ->
                LuxuryCard(highlightGold = rep.status == "OPEN") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${rep.reportedName} • ${rep.targetType}", color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                        StatusPill(rep.status)
                    }
                    Text(rep.snippet, color = lux.textPrimary, style = MaterialTheme.typography.bodySmall)
                    Text("${strings.reasonLabel}: ${rep.reason}", color = lux.textSecondary, style = MaterialTheme.typography.labelSmall)
                    if (rep.status == "OPEN") {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("WARNING", "MUTE", "RESTRICT_MESSAGING", "SUSPEND_COMMUNITY", "REMOVE_CONTENT").forEach { act ->
                                OutlinedButton(onClick = {
                                    communityViewModel.runAction("✔") {
                                        communityViewModel.communityRepo.executeModerationAction(actor, rep, act, rep.reason)
                                    }
                                }) { Text(act, color = if (act == "WARNING") StatusAmber else StatusCrimson) }
                            }
                        }
                    }
                }
            }
            item { SectionHeader(title = strings.moderationHistory) }
            items(actions, key = { it.id }) { act ->
                LuxuryCard {
                    Text("${act.actionType} → ${act.targetName}", color = lux.goldAccent, style = MaterialTheme.typography.titleSmall)
                    Text("${act.moderatorName}: ${act.reason}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CommunicationSettingsScreen(artViewModel: ArtClubViewModel, onBack: () -> Unit) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val settings by artViewModel.clubSettings.collectAsStateWithLifecycle()
    val canEdit = artViewModel.hasPerm(ClubPermission.MANAGE_SETTINGS)
    var allowDm by remember(settings.allowMemberToMemberChat) { mutableStateOf(settings.allowMemberToMemberChat) }
    var whoGroups by remember(settings.whoCanCreateGroups) { mutableStateOf(settings.whoCanCreateGroups) }

    Scaffold(containerColor = lux.background, topBar = { ArtClubTopBar(strings.commSettings, true, onBack) }) { p ->
        Column(Modifier.fillMaxSize().padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LuxuryCard(highlightGold = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.allowMemberDm, color = lux.textPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = allowDm, enabled = canEdit, onCheckedChange = { allowDm = it })
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.whoCanCreateGroups, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("STAFF", "SUPERVISORS", "ALL_MEMBERS").forEach { opt ->
                        FilterChip(selected = whoGroups == opt, onClick = { if (canEdit) whoGroups = opt }, label = { Text(opt) })
                    }
                }
            }
            if (canEdit) {
                GoldPrimaryButton(text = strings.save, modifier = Modifier.fillMaxWidth().testTag("save_comm_settings_button")) {
                    artViewModel.runAction("✔") {
                        artViewModel.managementRepo.updateClubSettings(
                            artViewModel.actorOrDefault(),
                            settings.copy(allowMemberToMemberChat = allowDm, whoCanCreateGroups = whoGroups)
                        )
                    }
                }
            }
        }
    }
}
