package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuthRepository
import com.example.localization.AppLanguage
import com.example.localization.AppThemeMode
import com.example.localization.LocalAppPreferences
import com.example.localization.LocalAppStrings
import com.example.localization.PreferencesStore
import com.example.model.BackupRecord
import com.example.model.ClubPermission
import com.example.model.UserAccount
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusPill
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DarkViolet
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MutedLilac
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.luxury
import com.example.util.ExportHelper
import com.example.util.QrCodeHelper
import com.example.viewmodel.ArtClubViewModel
import com.example.viewmodel.CommunityViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembershipCardScreen(
    viewModel: ArtClubViewModel,
    initialMemberId: String,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val cards by viewModel.cards.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()

    var selectedCard by remember(cards, initialMemberId) {
        mutableStateOf(
            cards.firstOrNull { it.memberId == initialMemberId } ?: cards.firstOrNull()
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.membershipCard, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (cards.isEmpty() && members.isEmpty()) {
                EmptyStateCard(icon = Icons.Default.Badge, message = strings.noData)
                return@Scaffold
            }

            if (cards.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = dropdownExpanded, onExpandedChange = { dropdownExpanded = !dropdownExpanded }) {
                    OutlinedTextField(
                        value = selectedCard?.let { "${it.membershipNumber} — ${it.fullName}" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.membershipId) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                        cards.forEach { card ->
                            DropdownMenuItem(text = { Text("${card.membershipNumber} • ${card.fullName}") }, onClick = {
                                selectedCard = card; dropdownExpanded = false
                            })
                        }
                    }
                }
            }

            selectedCard?.let { card ->
                val qrBitmap = remember(card.qrPayload) {
                    QrCodeHelper.generateQrBitmap(card.qrPayload.ifBlank { "ARTCLUB|${card.membershipNumber}|${card.fullName}" })
                }
                // Keep signature dark obsidian/purple luxury gradient for the physical digital ID card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, Brush.linearGradient(listOf(MetallicGold, ChampagneGold, AntiqueGold))),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("luxury_membership_card")
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(ObsidianBlack, DarkViolet, PlumSurface)))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_club_logo),
                                    contentDescription = "ART CLUB Crest",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, MetallicGold, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("ART CLUB", style = MaterialTheme.typography.titleLarge, color = MetallicGold)
                                    Text(strings.verifiedBadge, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                }
                            }
                            StatusPill(card.status)
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MemberAvatar(photoUrl = card.photoUrl, size = 68.dp, goldRing = true)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(card.fullName, style = MaterialTheme.typography.headlineSmall, color = WarmIvory)
                                Text(card.membershipNumber, style = MaterialTheme.typography.titleLarge, color = MetallicGold, fontWeight = FontWeight.Bold)
                                Text("${card.membershipCategory} • ${card.registrationDate}", style = MaterialTheme.typography.bodySmall, color = MutedLilac)
                            }
                        }

                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = WarmIvory,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(2.dp, MetallicGold)
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Membership QR Code ${card.membershipNumber}",
                                        modifier = Modifier
                                            .size(168.dp)
                                            .padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldPrimaryButton(
                        text = strings.exportPdf,
                        icon = Icons.Default.PictureAsPdf,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_card_pdf_button")
                    ) {
                        ExportHelper.exportMembershipCardPdf(context, card)
                            .onSuccess { ExportHelper.shareFile(context, it, "application/pdf", strings.exportPdf) }
                    }
                    OutlinedButton(
                        onClick = {
                            ExportHelper.exportMembershipCardPdf(context, card)
                                .onSuccess { ExportHelper.printPdfFile(context, it, "ART_CLUB_${card.membershipNumber}") }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("print_card_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, lux.goldAccent)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = lux.goldAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.printCard, color = lux.headlineGold)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val uid = viewModel.currentUserId

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.notificationsCenter,
                canNavigateBack = true,
                onBack = onBack,
                actions = {
                    if (notifications.any { !it.readByUids.contains(uid) }) {
                        IconButton(
                            onClick = { viewModel.runAction { viewModel.managementRepo.markAllNotificationsRead(notifications) } },
                            modifier = Modifier.testTag("mark_all_notifications_read")
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = strings.markAllRead, tint = lux.goldAccent)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Notifications, message = strings.noData) }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    val unread = !notif.readByUids.contains(uid)
                    LuxuryCard(
                        highlightGold = unread,
                        onClick = { if (unread) viewModel.runAction { viewModel.managementRepo.markNotificationRead(notif.id) } }
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(notif.title, color = if (unread) lux.goldAccent else lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                            StatusPill(if (unread) "NEW" else "READ")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(notif.body, color = lux.textPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    viewModel: ArtClubViewModel,
    preferencesStore: PreferencesStore,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val scope = rememberCoroutineScope()
    val settings by viewModel.clubSettings.collectAsStateWithLifecycle()
    val prefs by preferencesStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())
    val canEdit = viewModel.hasPerm(ClubPermission.MANAGE_SETTINGS)

    var clubName by remember(settings.clubName) { mutableStateOf(settings.clubName) }
    var slogan by remember(settings.slogan) { mutableStateOf(settings.slogan) }
    val primaryHex by remember(settings.primaryAccentHex) { mutableStateOf(settings.primaryAccentHex) }
    val secondaryHex by remember(settings.secondaryAccentHex) { mutableStateOf(settings.secondaryAccentHex) }
    var timeoutMin by remember(settings.sessionTimeoutMinutes) { mutableLongStateOf(settings.sessionTimeoutMinutes) }
    var autoApprove by remember(settings.autoApproveRegistrations) { mutableStateOf(settings.autoApproveRegistrations) }
    var notifsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.generalSettings, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LuxuryCard(highlightGold = true) {
                Text(strings.themeModeLabel, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = prefs.themeMode == AppThemeMode.DARK,
                        onClick = { scope.launch { preferencesStore.setThemeMode(AppThemeMode.DARK) } },
                        label = { Text(strings.themeDark) },
                        modifier = Modifier.testTag("theme_chip_dark")
                    )
                    FilterChip(
                        selected = prefs.themeMode == AppThemeMode.LIGHT,
                        onClick = { scope.launch { preferencesStore.setThemeMode(AppThemeMode.LIGHT) } },
                        label = { Text(strings.themeLight) },
                        modifier = Modifier.testTag("theme_chip_light")
                    )
                    FilterChip(
                        selected = prefs.themeMode == AppThemeMode.SYSTEM,
                        onClick = { scope.launch { preferencesStore.setThemeMode(AppThemeMode.SYSTEM) } },
                        label = { Text(strings.themeSystem) },
                        modifier = Modifier.testTag("theme_chip_system")
                    )
                }
            }

            LuxuryCard(highlightGold = true) {
                Text(strings.defaultLanguageSetting, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.language == AppLanguage.AR,
                        onClick = { scope.launch { preferencesStore.setLanguage(AppLanguage.AR) } },
                        label = { Text("العربية (RTL)") }
                    )
                    FilterChip(
                        selected = prefs.language == AppLanguage.EN,
                        onClick = { scope.launch { preferencesStore.setLanguage(AppLanguage.EN) } },
                        label = { Text("English (LTR)") }
                    )
                }
            }

            OutlinedTextField(value = clubName, onValueChange = { clubName = it }, enabled = canEdit, label = { Text(strings.clubNameSetting) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = slogan, onValueChange = { slogan = it }, enabled = canEdit, label = { Text(strings.sloganSetting) }, modifier = Modifier.fillMaxWidth())

            LuxuryCard {
                Text(strings.sessionTimeoutMinutes, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5L, 15L, 30L, 60L, 120L).forEach { mins ->
                        FilterChip(
                            selected = timeoutMin == mins,
                            onClick = { if (canEdit) timeoutMin = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.autoApproveApps, color = lux.textPrimary)
                    Switch(checked = autoApprove, enabled = canEdit, onCheckedChange = { autoApprove = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.notificationsCenter, color = lux.textPrimary)
                    Switch(checked = notifsEnabled, enabled = canEdit, onCheckedChange = { notifsEnabled = it })
                }
            }

            if (canEdit) {
                GoldPrimaryButton(
                    text = strings.save,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_general_settings_button")
                ) {
                    val updated = settings.copy(
                        clubName = clubName,
                        slogan = slogan,
                        primaryAccentHex = primaryHex,
                        secondaryAccentHex = secondaryHex,
                        sessionTimeoutMinutes = timeoutMin,
                        autoApproveRegistrations = autoApprove,
                        notificationsEnabled = notifsEnabled,
                        defaultLanguage = prefs.language.code
                    )
                    scope.launch {
                        preferencesStore.setSessionTimeout(timeoutMin.toInt())
                        preferencesStore.setThemeAccents(primaryHex, secondaryHex)
                    }
                    viewModel.runAction("✔") { viewModel.managementRepo.updateClubSettings(viewModel.actorOrDefault(), updated) }
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    viewModel: ArtClubViewModel,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val canBackup = viewModel.hasPerm(ClubPermission.MANAGE_BACKUPS)
    var backupLabel by remember { mutableStateOf("") }
    var restoreTarget by remember { mutableStateOf<BackupRecord?>(null) }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.backupRestore, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (canBackup) {
                item {
                    LuxuryCard(highlightGold = true) {
                        OutlinedTextField(
                            value = backupLabel,
                            onValueChange = { backupLabel = it },
                            label = { Text(strings.backupRestore) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        GoldPrimaryButton(
                            text = strings.createBackup,
                            icon = Icons.Default.Backup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_backup_button")
                        ) {
                            viewModel.runAction("✔") {
                                viewModel.managementRepo.createBackupSnapshot(viewModel.actorOrDefault(), backupLabel)
                            }
                            backupLabel = ""
                        }
                    }
                }
            }
            if (backups.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Default.Backup, message = strings.noData) }
            } else {
                items(backups, key = { it.id }) { b ->
                    LuxuryCard {
                        Text(b.backupName, color = lux.headlineGold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${b.membersCount} • ${b.supervisorsCount} • ${b.eventsCount}",
                            color = lux.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    ExportHelper.exportBackupJsonFile(context, b.backupName, b.snapshotJson)
                                        .onSuccess { ExportHelper.shareFile(context, it, "application/json", strings.exportBackupJson) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.exportBackupJson, color = lux.headlineGold)
                            }
                            if (canBackup) {
                                OutlinedButton(onClick = { restoreTarget = b }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = lux.goldAccent)
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.restoreBackup, color = lux.goldAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    restoreTarget?.let { b ->
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text(strings.restoreBackup) },
            text = { Text(b.backupName) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.runAction("✔") { viewModel.managementRepo.restoreFromBackup(viewModel.actorOrDefault(), b) }
                    restoreTarget = null
                }) { Text(strings.restoreBackup, color = lux.goldAccent) }
            },
            dismissButton = { TextButton(onClick = { restoreTarget = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun UserAccountSettingsScreen(
    viewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    authRepository: AuthRepository,
    preferencesStore: PreferencesStore,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val accountState by viewModel.currentAccount.collectAsStateWithLifecycle()
    val profiles by communityViewModel.profiles.collectAsStateWithLifecycle()
    val account = (accountState as? com.example.viewmodel.UiState.Success)?.data ?: UserAccount(uid = viewModel.currentUserId)
    val myProfile = remember(profiles, account.uid) { profiles.firstOrNull { it.uid == account.uid } }

    var displayName by remember(account.displayName) { mutableStateOf(account.displayName) }
    var username by remember(account.username) { mutableStateOf(account.username) }
    var phone by remember(account.phone) { mutableStateOf(account.phone) }
    var photoUrl by remember(account.photoUrl) { mutableStateOf(account.photoUrl) }
    var bio by remember(myProfile?.bio) { mutableStateOf(myProfile?.bio ?: "") }
    var showLastSeen by remember(myProfile?.showLastSeen) { mutableStateOf(myProfile?.showLastSeen ?: true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }

    Scaffold(
        containerColor = lux.background,
        topBar = { ArtClubTopBar(title = strings.userAccountSettings, canNavigateBack = true, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LuxuryCard(highlightGold = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MemberAvatar(photoUrl = photoUrl, size = 64.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(account.email, color = lux.headlineGold, style = MaterialTheme.typography.titleSmall)
                        Text(account.clubRole().title(strings.isArabic), color = lux.goldAccent, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(strings.pickPhoto, color = lux.headlineGold)
                    }
                }
            }
            OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(strings.fullName) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phone) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(strings.bioLabel) }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.showOnlineStatus, color = lux.textPrimary)
                Switch(checked = showLastSeen, onCheckedChange = { showLastSeen = it })
            }
            GoldPrimaryButton(
                text = strings.save,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_account_settings_button")
            ) {
                viewModel.updateOwnProfile(displayName, username, phone, photoUrl)
                communityViewModel.runAction { communityViewModel.communityRepo.updatePrivacyBio(bio, showLastSeen) }
            }
            OutlinedButton(
                onClick = { authRepository.signOut(credentialManager, scope) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                border = BorderStroke(1.dp, StatusCrimson)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = StatusCrimson)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = StatusCrimson)
            }
        }
    }
}

@Composable
fun AdminHubScreen(
    viewModel: ArtClubViewModel,
    onNavigate: (AppRoute) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val itemsList = listOf(
        Triple(strings.attendanceManagement, Icons.Default.FactCheck, AppRoute.AttendanceManagement),
        Triple(strings.membershipApplications, Icons.Default.HowToReg, AppRoute.Applications),
        Triple(strings.supervisorsManagement, Icons.Default.SupervisorAccount, AppRoute.SupervisorsList),
        Triple(strings.permissionsManagement, Icons.Default.Security, AppRoute.PermissionsManagement),
        Triple(strings.departmentsAndGroups, Icons.Default.Category, AppRoute.Departments),
        Triple(strings.membershipCard, Icons.Default.Badge, AppRoute.MembershipCard()),
        Triple(strings.activityLogs, Icons.Default.History, AppRoute.ActivityLogs),
        Triple(strings.reportsAnalytics, Icons.Default.Assessment, AppRoute.Reports),
        Triple(strings.commDashboard, Icons.Default.Dashboard, AppRoute.CommunityHome),
        Triple(strings.commAssignments, Icons.Default.Forum, AppRoute.CommunicationAssignments),
        Triple(strings.moderationCenter, Icons.Default.Shield, AppRoute.ModerationCenter),
        Triple(strings.generalSettings, Icons.Default.Settings, AppRoute.GeneralSettings),
        Triple(strings.backupRestore, Icons.Default.Backup, AppRoute.BackupRestore),
        Triple(strings.userAccountSettings, Icons.Default.Person, AppRoute.UserAccountSettings)
    )

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = strings.navAdminHub,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(itemsList.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (title, icon, route) ->
                        LuxuryCard(
                            onClick = { onNavigate(route) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_hub_${title.take(14)}")
                        ) {
                            Icon(icon, contentDescription = title, tint = lux.goldAccent, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(title, style = MaterialTheme.typography.titleSmall, color = lux.headlineGold, maxLines = 2)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
