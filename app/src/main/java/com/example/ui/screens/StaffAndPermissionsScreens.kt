package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.model.ClubPermission
import com.example.model.ClubRole
import com.example.model.Department
import com.example.model.RoleDefinition
import com.example.model.UserAccount
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DarkViolet
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MutedLilac
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.luxury
import com.example.viewmodel.ArtClubViewModel

@Composable
fun SupervisorsListScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val supervisors by viewModel.supervisors.collectAsStateWithLifecycle()
    val canAdd = viewModel.hasPerm(ClubPermission.ADD_SUPERVISORS)
    var query by remember { mutableStateOf("") }

    val filtered = remember(supervisors, query) {
        val q = query.trim()
        if (q.isBlank()) supervisors
        else supervisors.filter {
            it.fullName.contains(q, true) || it.supervisorCode.contains(q, true) || it.departmentName.contains(q, true)
        }
    }

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(title = strings.supervisorsManagement, canNavigateBack = true, onBack = onBack)
        },
        floatingActionButton = {
            if (canAdd) {
                FloatingActionButton(
                    onClick = { onNavigate(AppRoute.AddSupervisor) },
                    containerColor = lux.goldAccent,
                    contentColor = if (lux.isDark) ObsidianBlack else PearlCard,
                    modifier = Modifier.testTag("fab_add_supervisor")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addSupervisor)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(strings.search) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = lux.goldAccent) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("supervisors_search_input")
                )
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.SupervisorAccount, message = strings.noData) }
            } else {
                items(filtered, key = { it.id }) { sup ->
                    LuxuryCard(
                        onClick = { onNavigate(AppRoute.SupervisorProfile(sup.id)) },
                        modifier = Modifier.testTag("supervisor_card_${sup.supervisorCode}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MemberAvatar(photoUrl = sup.photoUrl, size = 50.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sup.fullName, style = MaterialTheme.typography.titleMedium, color = lux.textPrimary)
                                Text(
                                    "${sup.supervisorCode} • ${ClubRole.fromKey(sup.permissionLevel).title(strings.isArabic)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = lux.goldAccent
                                )
                                Text(
                                    "${sup.departmentName.ifBlank { "-" }} • ${strings.registeredMembersCount}: ${sup.registeredMembersCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = lux.textSecondary
                                )
                            }
                            StatusPill(sup.accountStatus)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSupervisorScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val departments by viewModel.departments.collectAsStateWithLifecycle()
    val actor = viewModel.actorOrDefault()
    val assignableRoles = remember(actor.role) {
        ClubRole.staffRoles.filter { actor.clubRole() == ClubRole.SUPER_ADMIN || it.rank < actor.clubRole().rank }
    }

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var photoUrl by remember { mutableStateOf("") }
    var selectedDept by remember(departments) { mutableStateOf<Department?>(departments.firstOrNull()) }
    var selectedRole by remember(assignableRoles) {
        mutableStateOf(assignableRoles.firstOrNull { it == ClubRole.SUPERVISOR } ?: assignableRoles.firstOrNull() ?: ClubRole.SUPERVISOR)
    }
    val selectedPerms = remember {
        mutableStateListOf<String>().apply { addAll(selectedRole.defaultPermissions.map { it.key }) }
    }
    var deptExpanded by remember { mutableStateOf(false) }
    var roleExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.addSupervisor, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MemberAvatar(photoUrl = photoUrl, size = 60.dp)
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.testTag("pick_supervisor_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = lux.goldAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.pickPhoto, color = lux.headlineGold)
                }
            }
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(strings.fullName) }, modifier = Modifier.fillMaxWidth().testTag("sup_fullname_input"))
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) }, modifier = Modifier.fillMaxWidth().testTag("sup_username_input"))
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.email) }, modifier = Modifier.fillMaxWidth())

            ExposedDropdownMenuBox(expanded = deptExpanded, onExpandedChange = { deptExpanded = !deptExpanded }) {
                OutlinedTextField(
                    value = selectedDept?.localizedName(strings.isArabic) ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.department) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(deptExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = deptExpanded, onDismissRequest = { deptExpanded = false }) {
                    departments.forEach { d ->
                        DropdownMenuItem(text = { Text(d.localizedName(strings.isArabic)) }, onClick = {
                            selectedDept = d; deptExpanded = false
                        })
                    }
                }
            }

            ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = !roleExpanded }) {
                OutlinedTextField(
                    value = selectedRole.title(strings.isArabic),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.permissionLevel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                    assignableRoles.forEach { r ->
                        DropdownMenuItem(text = { Text(r.title(strings.isArabic)) }, onClick = {
                            selectedRole = r
                            selectedPerms.clear()
                            selectedPerms.addAll(r.defaultPermissions.map { it.key })
                            roleExpanded = false
                        })
                    }
                }
            }

            LuxuryCard {
                Text(strings.permissionsManagement, style = MaterialTheme.typography.titleSmall, color = lux.headlineGold)
                Spacer(Modifier.height(6.dp))
                ClubPermission.entries.forEach { perm ->
                    val allowedToGrant = actor.clubRole() == ClubRole.SUPER_ADMIN || actor.permissions.contains(perm.key)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(perm.label(strings.isArabic), style = MaterialTheme.typography.bodySmall, color = if (allowedToGrant) lux.textPrimary else lux.textSecondary)
                        Switch(
                            checked = selectedPerms.contains(perm.key),
                            enabled = allowedToGrant,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (!selectedPerms.contains(perm.key)) selectedPerms.add(perm.key)
                                } else {
                                    selectedPerms.remove(perm.key)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = if (lux.isDark) ObsidianBlack else PearlCard, checkedTrackColor = lux.goldAccent)
                        )
                    }
                }
            }

            GoldPrimaryButton(
                text = strings.save,
                modifier = Modifier.fillMaxWidth().testTag("save_supervisor_button")
            ) {
                viewModel.runAction("✔") {
                    val res = viewModel.managementRepo.addSupervisor(
                        actor = actor,
                        fullName = fullName,
                        username = username,
                        phone = phone,
                        email = email,
                        departmentId = selectedDept?.id.orEmpty(),
                        departmentName = selectedDept?.nameEn.orEmpty(),
                        roleKey = selectedRole.key,
                        permissions = selectedPerms.toList(),
                        photoUrl = photoUrl
                    )
                    if (res.isSuccess) onBack()
                    res
                }
            }
        }
    }
}

@Composable
fun SupervisorProfileScreen(
    viewModel: ArtClubViewModel,
    supervisorId: String,
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val supervisors by viewModel.supervisors.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val supervisor = remember(supervisors, supervisorId) { supervisors.firstOrNull { it.id == supervisorId } }
    val registeredBySup = remember(members, supervisor) {
        if (supervisor == null) emptyList()
        else members.filter { it.supervisorId == supervisor.id || it.supervisorName == supervisor.fullName }
    }
    val supLogs = remember(logs, supervisor) {
        if (supervisor == null) emptyList()
        else logs.filter { it.targetId == supervisor.id || it.actorName == supervisor.fullName }
    }
    val canEdit = viewModel.hasPerm(ClubPermission.EDIT_SUPERVISORS)

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.supervisorProfile, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        if (supervisor == null) {
            Column(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                EmptyStateCard(icon = Icons.Default.SupervisorAccount, message = strings.noData)
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LuxuryCard(highlightGold = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemberAvatar(photoUrl = supervisor.photoUrl, size = 68.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(supervisor.fullName, style = MaterialTheme.typography.headlineSmall, color = lux.headlineGold)
                            Text("${supervisor.supervisorCode} • @${supervisor.username}", color = lux.goldAccent, style = MaterialTheme.typography.labelLarge)
                            StatusPill(supervisor.accountStatus)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${strings.department}: ${supervisor.departmentName.ifBlank { "-" }}", color = lux.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("${strings.permissionLevel}: ${ClubRole.fromKey(supervisor.permissionLevel).title(strings.isArabic)}", color = lux.headlineGold, style = MaterialTheme.typography.bodySmall)
                    Text("${strings.appointmentDate}: ${supervisor.appointmentDate}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("${strings.phone}: ${supervisor.phone} | ${supervisor.email}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("${strings.registeredMembersCount}: ${registeredBySup.size.coerceAtLeast(supervisor.registeredMembersCount.toInt())}", color = lux.goldAccent, style = MaterialTheme.typography.titleSmall)
                }
            }
            if (canEdit) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = if (supervisor.accountStatus == "ACTIVE") "INACTIVE" else "ACTIVE"
                                viewModel.runAction("✔") {
                                    viewModel.managementRepo.updateSupervisorStatusOrPermissions(viewModel.actorOrDefault(), supervisor, accountStatus = next)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("toggle_supervisor_status_button")
                        ) {
                            Text(if (supervisor.accountStatus == "ACTIVE") strings.suspend else strings.activate, color = lux.headlineGold)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.runAction("✔") {
                                    viewModel.managementRepo.triggerSupervisorPasswordResetLog(viewModel.actorOrDefault(), supervisor)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("reset_supervisor_access_button")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = lux.goldAccent)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.resetPasswordAccess, color = lux.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
            item { SectionHeader(title = strings.registeredMembersCount) }
            if (registeredBySup.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.SupervisorAccount, message = strings.noData) }
            } else {
                items(registeredBySup, key = { it.id }) { m ->
                    LuxuryCard(onClick = { onNavigate(AppRoute.MemberProfile(m.id)) }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(m.fullName, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                                Text(m.membershipNumber, color = lux.goldAccent, style = MaterialTheme.typography.labelSmall)
                            }
                            StatusPill(m.status)
                        }
                    }
                }
            }
            item { SectionHeader(title = strings.recentActivities) }
            items(supLogs.take(10), key = { it.id }) { log ->
                LuxuryCard {
                    Text("${log.actionType} • ${log.targetName}", color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                    Text("${log.dateText} ${log.timeText} • ${log.newValue}", color = lux.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun PermissionsManagementScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val roles by viewModel.roles.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val actor = viewModel.actorOrDefault()
    val canAssign = viewModel.hasPerm(ClubPermission.ASSIGN_PERMISSIONS)
    var tabIdx by remember { mutableIntStateOf(0) }
    var editingRole by remember { mutableStateOf<RoleDefinition?>(null) }
    var editingUser by remember { mutableStateOf<UserAccount?>(null) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.permissionsManagement, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Surface(
                color = lux.surface,
                border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = lux.goldAccent)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.permissionMatrixNote, style = MaterialTheme.typography.bodySmall, color = lux.headlineGold)
                }
            }

            TabRow(selectedTabIndex = tabIdx, containerColor = lux.surface, contentColor = lux.goldAccent) {
                Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text(strings.rolesMatrix) })
                Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text(strings.userAssignments) })
            }

            if (tabIdx == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (roles.isEmpty()) {
                        item { EmptyStateCard(icon = Icons.Default.Security, message = strings.noData) }
                    } else {
                        items(roles, key = { it.id }) { roleDef ->
                            val isHigherOrEqual = actor.clubRole() != ClubRole.SUPER_ADMIN && roleDef.rank >= actor.clubRole().rank
                            LuxuryCard(
                                highlightGold = roleDef.roleKey == ClubRole.SUPER_ADMIN.key,
                                onClick = if (canAssign && !isHigherOrEqual) { { editingRole = roleDef } } else null,
                                modifier = Modifier.testTag("role_matrix_card_${roleDef.roleKey}")
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(if (strings.isArabic) roleDef.nameAr else roleDef.nameEn, style = MaterialTheme.typography.titleMedium, color = lux.headlineGold)
                                        Text("${roleDef.permissions.size} / ${ClubPermission.entries.size} • Rank ${roleDef.rank}", style = MaterialTheme.typography.labelSmall, color = lux.textSecondary)
                                    }
                                    if (isHigherOrEqual || !canAssign) {
                                        Icon(Icons.Default.Lock, contentDescription = strings.accessDenied, tint = StatusAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(users, key = { it.uid }) { target ->
                        val isSelf = target.uid == actor.uid
                        LuxuryCard(
                            onClick = if (canAssign && !isSelf) { { editingUser = target } } else null,
                            modifier = Modifier.testTag("user_perm_card_${target.uid}")
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                MemberAvatar(photoUrl = target.photoUrl, size = 44.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(target.displayName.ifBlank { target.email }, color = lux.textPrimary, style = MaterialTheme.typography.titleSmall)
                                    Text(target.clubRole().title(strings.isArabic), color = lux.goldAccent, style = MaterialTheme.typography.labelSmall)
                                }
                                StatusPill(if (isSelf) "SELF" else target.accountStatus)
                            }
                        }
                    }
                }
            }
        }
    }

    editingRole?.let { role ->
        val perms = remember(role.id) { mutableStateListOf<String>().apply { addAll(role.permissions) } }
        AlertDialog(
            onDismissRequest = { editingRole = null },
            title = { Text(if (strings.isArabic) role.nameAr else role.nameEn) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ClubPermission.entries.forEach { perm ->
                        val canGrant = actor.clubRole() == ClubRole.SUPER_ADMIN || actor.permissions.contains(perm.key)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(perm.label(strings.isArabic), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(
                                checked = perms.contains(perm.key),
                                enabled = canGrant,
                                onCheckedChange = { c -> if (c) perms.add(perm.key) else perms.remove(perm.key) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateRolePermissions(role, perms.toList())
                    editingRole = null
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { editingRole = null }) { Text(strings.cancel) } }
        )
    }

    editingUser?.let { target ->
        var chosenRole by remember(target.uid) { mutableStateOf(target.clubRole()) }
        var chosenStatus by remember(target.uid) { mutableStateOf(target.accountStatus) }
        val perms = remember(target.uid) { mutableStateListOf<String>().apply { addAll(target.permissions) } }
        val assignable = ClubRole.entries.filter { actor.clubRole() == ClubRole.SUPER_ADMIN || it.rank < actor.clubRole().rank }

        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text(target.displayName.ifBlank { target.email }) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        assignable.forEach { r ->
                            OutlinedButton(onClick = {
                                chosenRole = r
                                perms.clear()
                                perms.addAll(r.defaultPermissions.map { it.key })
                            }) {
                                Text(r.title(strings.isArabic), color = if (chosenRole == r) lux.goldAccent else lux.textSecondary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ACTIVE", "SUSPENDED").forEach { st ->
                            OutlinedButton(onClick = { chosenStatus = st }) {
                                Text(st, color = if (chosenStatus == st) StatusEmerald else StatusCrimson)
                            }
                        }
                    }
                    ClubPermission.entries.forEach { perm ->
                        val canGrant = actor.clubRole() == ClubRole.SUPER_ADMIN || actor.permissions.contains(perm.key)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(perm.label(strings.isArabic), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(
                                checked = perms.contains(perm.key),
                                enabled = canGrant,
                                onCheckedChange = { c -> if (c) perms.add(perm.key) else perms.remove(perm.key) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.assignUserRole(target, chosenRole, perms.toList(), chosenStatus)
                    editingUser = null
                }) { Text(strings.save, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text(strings.cancel) } }
        )
    }
}
