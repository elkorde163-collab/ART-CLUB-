package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.model.ClubPermission
import com.example.model.Department
import com.example.model.Member
import com.example.model.Supervisor
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MutedLilac
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.util.ExportHelper
import com.example.viewmodel.ArtClubViewModel

@Composable
fun MembersListScreen(
    viewModel: ArtClubViewModel,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val members by viewModel.members.collectAsStateWithLifecycle()
    val canAdd = viewModel.hasPerm(ClubPermission.ADD_MEMBERS)
    val canExport = viewModel.hasPerm(ClubPermission.EXPORT_REPORTS)

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var dateFilter by remember { mutableStateOf("") }

    val filtered = remember(members, searchQuery, statusFilter, typeFilter, dateFilter) {
        members.filter { m ->
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                m.fullName.contains(q, true) ||
                m.username.contains(q, true) ||
                m.phone.contains(q, true) ||
                m.membershipNumber.contains(q, true)
            val matchesStatus = when (statusFilter) {
                "ALL" -> !m.archived
                "ARCHIVED" -> m.archived
                else -> m.status == statusFilter && !m.archived
            }
            val matchesType = typeFilter == "ALL" || m.membershipType.equals(typeFilter, true)
            val matchesDate = dateFilter.isBlank() || m.registrationDate.contains(dateFilter.trim())
            matchesQuery && matchesStatus && matchesType && matchesDate
        }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.membersManagement,
                actions = {
                    if (canExport && filtered.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                ExportHelper.exportMembersCsvExcel(context, filtered)
                                    .onSuccess { ExportHelper.shareFile(context, it, "text/csv", strings.exportExcel) }
                            },
                            modifier = Modifier.testTag("export_members_excel")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = strings.exportExcel, tint = lux.goldAccent)
                        }
                        IconButton(
                            onClick = {
                                val rows = filtered.map {
                                    listOf(it.membershipNumber, it.fullName, it.membershipType, it.status, it.registrationDate)
                                }
                                ExportHelper.exportReportPdf(context, strings.membersManagement, "${filtered.size} Members", rows)
                                    .onSuccess { ExportHelper.shareFile(context, it, "application/pdf", strings.exportPdf) }
                            },
                            modifier = Modifier.testTag("export_members_pdf")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = strings.exportPdf, tint = lux.headlineGold)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (canAdd) {
                FloatingActionButton(
                    onClick = { onNavigate(AppRoute.AddMember) },
                    containerColor = lux.goldAccent,
                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                    modifier = Modifier.testTag("fab_add_member")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addMember)
                }
            }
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
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.searchMembersHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = lux.goldAccent) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("members_search_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateFilter,
                    onValueChange = { dateFilter = it },
                    label = { Text("${strings.registrationDate} (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val onChipFg = if (lux.isDark) ObsidianBlack else PearlCard
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to strings.filterAll,
                        "ACTIVE" to strings.active,
                        "SUSPENDED" to strings.suspended,
                        "EXPIRED" to strings.expired,
                        "ARCHIVED" to strings.archived
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = lux.goldAccent,
                                selectedLabelColor = onChipFg
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "VIP", "Gold", "Artist", "Musician", "Performer", "General").forEach { cat ->
                        FilterChip(
                            selected = typeFilter == cat,
                            onClick = { typeFilter = cat },
                            label = { Text(if (cat == "ALL") strings.filterAll else cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = lux.headlineGold,
                                selectedLabelColor = onChipFg
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Group, message = strings.noData) }
            } else {
                items(filtered, key = { it.id }) { member ->
                    LuxuryCard(
                        onClick = { onNavigate(AppRoute.MemberProfile(member.id)) },
                        modifier = Modifier.testTag("member_card_${member.membershipNumber}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MemberAvatar(photoUrl = member.photoUrl, size = 50.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.fullName, style = MaterialTheme.typography.titleMedium, color = lux.textPrimary)
                                Text(
                                    "${member.membershipNumber} • @${member.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = lux.goldAccent
                                )
                                Text(
                                    "${member.membershipType} • ${member.departmentName.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = lux.textSecondary
                                )
                            }
                            StatusPill(if (member.archived) "ARCHIVED" else member.status)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberFormScreen(
    viewModel: ArtClubViewModel,
    editingMemberId: String? = null,
    onBack: () -> Unit,
    onSaved: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val members by viewModel.members.collectAsStateWithLifecycle()
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val supervisors by viewModel.supervisors.collectAsStateWithLifecycle()
    val settings by viewModel.clubSettings.collectAsStateWithLifecycle()

    val existing = remember(members, editingMemberId) {
        editingMemberId?.let { id -> members.firstOrNull { it.id == id } }
    }

    var fullName by remember(existing?.id) { mutableStateOf(existing?.fullName ?: "") }
    var username by remember(existing?.id) { mutableStateOf(existing?.username ?: "") }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone ?: "") }
    var email by remember(existing?.id) { mutableStateOf(existing?.email ?: "") }
    var dob by remember(existing?.id) { mutableStateOf(existing?.dateOfBirth ?: "") }
    var membershipType by remember(existing?.id) {
        mutableStateOf(existing?.membershipType ?: settings.membershipCategories.firstOrNull() ?: "General")
    }
    var selectedDept by remember(existing?.id, departments) {
        mutableStateOf<Department?>(departments.firstOrNull { it.id == existing?.departmentId } ?: departments.firstOrNull())
    }
    var selectedSup by remember(existing?.id, supervisors) {
        mutableStateOf<Supervisor?>(supervisors.firstOrNull { it.id == existing?.supervisorId })
    }
    var photoUrl by remember(existing?.id) { mutableStateOf(existing?.photoUrl ?: "") }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var deptExpanded by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = if (existing == null) strings.addMember else strings.editMember,
                canNavigateBack = true,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (existing != null) {
                LuxuryCard(highlightGold = true) {
                    Text("${strings.membershipId}: ${existing.membershipNumber}", color = lux.goldAccent, style = MaterialTheme.typography.titleMedium)
                    Text("${strings.registrationDate}: ${existing.registrationDate} ${existing.registrationTime}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MemberAvatar(photoUrl = photoUrl, size = 64.dp)
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("pick_member_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = lux.goldAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pickPhoto, color = lux.headlineGold)
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text(strings.fullName) },
                modifier = Modifier.fillMaxWidth().testTag("member_fullname_input")
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text(strings.username) },
                modifier = Modifier.fillMaxWidth().testTag("member_username_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.phone) },
                modifier = Modifier.fillMaxWidth().testTag("member_phone_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(strings.email) },
                modifier = Modifier.fillMaxWidth().testTag("member_email_input")
            )
            OutlinedTextField(
                value = dob,
                onValueChange = { dob = it },
                label = { Text(strings.dateOfBirth) },
                modifier = Modifier.fillMaxWidth()
            )

            // Membership Category Dropdown
            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                OutlinedTextField(
                    value = membershipType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.membershipType) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    settings.membershipCategories.forEach { cat ->
                        DropdownMenuItem(text = { Text(cat) }, onClick = {
                            membershipType = cat
                            catExpanded = false
                        })
                    }
                }
            }

            // Department Dropdown
            ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = !deptExpanded }) {
                OutlinedTextField(
                    value = selectedDept?.localizedName(strings.isArabic) ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.department) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
                    departments.forEach { dept ->
                        DropdownMenuItem(text = { Text(dept.localizedName(strings.isArabic)) }, onClick = {
                            selectedDept = dept
                            deptExpanded = false
                        })
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notes) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            GoldPrimaryButton(
                text = strings.save,
                modifier = Modifier.fillMaxWidth().testTag("save_member_button")
            ) {
                if (existing == null) {
                    viewModel.addMember(
                        fullName, username, phone, email, dob,
                        membershipType, selectedDept, selectedSup, photoUrl, notes
                    ) { created -> onSaved(created.id) }
                } else {
                    viewModel.updateMember(
                        existing, fullName, username, phone, email, dob,
                        membershipType, selectedDept, photoUrl, notes
                    ) { onSaved(existing.id) }
                }
            }
        }
    }
}

@Composable
fun MemberProfileScreen(
    viewModel: ArtClubViewModel,
    memberId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onViewCard: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val members by viewModel.members.collectAsStateWithLifecycle()
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val member = remember(members, memberId) { members.firstOrNull { it.id == memberId } }
    val memberHistory = remember(logs, memberId) { logs.filter { it.targetId == memberId } }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val canEdit = viewModel.hasPerm(ClubPermission.EDIT_MEMBERS)
    val canArchive = viewModel.hasPerm(ClubPermission.ARCHIVE_MEMBERS)
    val canDelete = viewModel.hasPerm(ClubPermission.DELETE_MEMBERS)

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.memberProfile,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (canEdit && member != null) {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_member_button")) {
                            Icon(Icons.Default.Edit, contentDescription = strings.editMember, tint = lux.goldAccent)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (member == null) {
            Column(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                EmptyStateCard(icon = Icons.Default.Group, message = strings.noData)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LuxuryCard(highlightGold = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemberAvatar(photoUrl = member.photoUrl, size = 72.dp, goldRing = true)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.headlineSmall, color = lux.headlineGold)
                            Text(member.membershipNumber, style = MaterialTheme.typography.titleMedium, color = lux.goldAccent)
                            Spacer(Modifier.height(4.dp))
                            StatusPill(if (member.archived) "ARCHIVED" else member.status)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    ProfileInfoLine(strings.username, "@${member.username}")
                    ProfileInfoLine(strings.phone, member.phone)
                    ProfileInfoLine(strings.email, member.email)
                    ProfileInfoLine(strings.membershipType, member.membershipType)
                    ProfileInfoLine(strings.department, member.departmentName.ifBlank { "-" })
                    ProfileInfoLine(strings.registeringSupervisor, member.supervisorName.ifBlank { "-" })
                    ProfileInfoLine(strings.registrationDate, "${member.registrationDate} • ${member.registrationTime}")
                    if (member.dateOfBirth.isNotBlank()) ProfileInfoLine(strings.dateOfBirth, member.dateOfBirth)
                    if (member.notes.isNotBlank()) ProfileInfoLine(strings.notes, member.notes)
                }
            }

            item {
                GoldPrimaryButton(
                    text = strings.membershipCard,
                    icon = Icons.Default.Badge,
                    modifier = Modifier.fillMaxWidth().testTag("open_member_card_button"),
                    onClick = onViewCard
                )
            }

            if (canEdit || canArchive || canDelete) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canEdit) {
                            OutlinedButton(onClick = {
                                val next = if (member.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
                                viewModel.runAction("✔") {
                                    viewModel.managementRepo.changeMemberStatus(viewModel.actorOrDefault(), member, next)
                                }
                            }) {
                                Icon(
                                    if (member.status == "ACTIVE") Icons.Default.PauseCircle else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (member.status == "ACTIVE") StatusAmber else StatusEmerald
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (member.status == "ACTIVE") strings.suspend else strings.activate, color = lux.textPrimary)
                            }
                            OutlinedButton(onClick = {
                                viewModel.runAction("✔") {
                                    viewModel.managementRepo.changeMemberStatus(viewModel.actorOrDefault(), member, "ACTIVE", archived = false, isRenewal = true)
                                }
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = lux.goldAccent)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.renew, color = lux.headlineGold)
                            }
                        }
                        if (canArchive) {
                            OutlinedButton(onClick = {
                                viewModel.runAction("✔") {
                                    viewModel.managementRepo.changeMemberStatus(viewModel.actorOrDefault(), member, "ARCHIVED", archived = true)
                                }
                            }) {
                                Icon(Icons.Default.Archive, contentDescription = null, tint = lux.textSecondary)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.archive, color = lux.textSecondary)
                            }
                        }
                        if (canDelete) {
                            OutlinedButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = StatusCrimson)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.delete, color = StatusCrimson)
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = strings.viewHistory) }
            if (memberHistory.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Group, message = strings.noData) }
            } else {
                items(memberHistory, key = { it.id }) { log ->
                    LuxuryCard {
                        Text("${log.actionType} (${log.dateText} ${log.timeText})", color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                        Text("${log.actorName}: ${log.previousValue} → ${log.newValue}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && member != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.delete) },
            text = { Text("${member.fullName} (${member.membershipNumber})") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.runAction("✔") {
                        val res = viewModel.managementRepo.deleteMember(viewModel.actorOrDefault(), member)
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
private fun ProfileInfoLine(label: String, value: String) {
    val lux = MaterialTheme.luxury
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = lux.textSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = lux.textPrimary)
    }
}
