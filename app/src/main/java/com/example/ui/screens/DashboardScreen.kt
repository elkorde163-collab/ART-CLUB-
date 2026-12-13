package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.model.ClubPermission
import com.example.model.UserAccount
import com.example.ui.components.ArtClubTopBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryGrowthChart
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
import com.example.viewmodel.UiState

@Composable
fun DashboardScreen(
    viewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    onNavigate: (AppRoute) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val lux = MaterialTheme.luxury
    val accountState by viewModel.currentAccount.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val clubSettings by viewModel.clubSettings.collectAsStateWithLifecycle()
    val announcements by communityViewModel.announcements.collectAsStateWithLifecycle()
    val events by communityViewModel.events.collectAsStateWithLifecycle()

    val account = (accountState as? UiState.Success)?.data ?: UserAccount(uid = viewModel.currentUserId)
    val unreadCount = notifications.count { !it.readByUids.contains(viewModel.currentUserId) }
    var chartTab by remember { mutableIntStateOf(0) }
    val isStaff = account.clubRole().isStaff()

    Scaffold(
        containerColor = lux.background,
        topBar = {
            ArtClubTopBar(
                title = clubSettings.clubName.ifBlank { strings.brandName },
                unreadNotifications = unreadCount,
                onNotificationsClick = { onNavigate(AppRoute.Notifications) },
                onLanguageToggle = onToggleLanguage,
                actions = {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("dashboard_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (lux.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = strings.themeModeLabel,
                            tint = lux.goldAccent
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Welcome & User Profile Summary Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(lux.surface)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_community_cover),
                        contentDescription = null,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (lux.isDark) 0.32f else 0.18f),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    if (lux.isDark) {
                                        listOf(ObsidianBlack.copy(alpha = 0.85f), RoyalPurple.copy(alpha = 0.45f))
                                    } else {
                                        listOf(lux.cardHighlightStart.copy(alpha = 0.92f), lux.cardHighlightEnd.copy(alpha = 0.72f))
                                    }
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(AppRoute.UserAccountSettings) }
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MemberAvatar(photoUrl = account.photoUrl, size = 56.dp, goldRing = true)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.welcomeBack,
                                style = MaterialTheme.typography.labelMedium,
                                color = lux.goldAccent
                            )
                            Text(
                                text = account.displayName.ifBlank { account.email },
                                style = MaterialTheme.typography.titleLarge,
                                color = lux.headlineGold
                            )
                            Text(
                                text = "${account.clubRole().title(strings.isArabic)} • ${clubSettings.slogan}",
                                style = MaterialTheme.typography.labelSmall,
                                color = lux.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                SectionHeader(title = strings.quickActions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (account.hasPermission(ClubPermission.ADD_MEMBERS)) {
                        QuickActionPill(strings.addMember, Icons.Default.PersonAdd) {
                            onNavigate(AppRoute.AddMember)
                        }
                    }
                    if (isStaff || account.hasPermission(ClubPermission.VIEW_MEMBERS)) {
                        QuickActionPill(strings.dailyCheckIn, Icons.Default.FactCheck) {
                            onNavigate(AppRoute.AttendanceManagement)
                        }
                    }
                    QuickActionPill(strings.membershipApplications, Icons.Default.HowToReg) {
                        onNavigate(AppRoute.Applications)
                    }
                    QuickActionPill(strings.membershipCard, Icons.Default.Badge) {
                        onNavigate(AppRoute.MembershipCard())
                    }
                    if (account.hasPermission(ClubPermission.VIEW_REPORTS)) {
                        QuickActionPill(strings.reportsAnalytics, Icons.Default.Assessment) {
                            onNavigate(AppRoute.Reports)
                        }
                    }
                    if (account.hasPermission(ClubPermission.ASSIGN_PERMISSIONS)) {
                        QuickActionPill(strings.permissionsManagement, Icons.Default.Security) {
                            onNavigate(AppRoute.PermissionsManagement)
                        }
                    }
                }
            }

            // All 7 Live KPIs from Firestore
            item {
                SectionHeader(title = strings.dashboardTitle)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiStatTile(
                            title = strings.totalMembers,
                            value = metrics.totalMembers.toString(),
                            icon = Icons.Default.Group,
                            accent = lux.goldAccent,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(AppRoute.MembersList) }
                        KpiStatTile(
                            title = strings.registeredToday,
                            value = metrics.registeredToday.toString(),
                            icon = Icons.Default.Today,
                            accent = lux.headlineGold,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(AppRoute.MembersList) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiStatTile(
                            title = strings.activeMembers,
                            value = metrics.activeMembers.toString(),
                            icon = Icons.Default.CheckCircle,
                            accent = StatusEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiStatTile(
                            title = strings.suspendedMembers,
                            value = metrics.suspendedMembers.toString(),
                            icon = Icons.Default.PauseCircle,
                            accent = StatusCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiStatTile(
                            title = strings.pendingApplications,
                            value = metrics.pendingApplications.toString(),
                            icon = Icons.Default.HowToReg,
                            accent = StatusAmber,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(AppRoute.Applications) }
                        KpiStatTile(
                            title = strings.totalSupervisors,
                            value = metrics.totalSupervisors.toString(),
                            icon = Icons.Default.SupervisorAccount,
                            accent = RoyalPurple,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(AppRoute.SupervisorsList) }
                    }
                    KpiStatTile(
                        title = strings.totalAdmins,
                        value = metrics.totalAdmins.toString(),
                        icon = Icons.Default.AdminPanelSettings,
                        accent = lux.goldAccent
                    ) { onNavigate(AppRoute.PermissionsManagement) }
                }
            }

            // Latest Announcements Preview
            item {
                SectionHeader(
                    title = strings.latestAnnouncements,
                    actionLabel = strings.filterAll,
                    onActionClick = { onNavigate(AppRoute.Announcements) }
                )
                if (announcements.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.Campaign, message = strings.noData)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        announcements.take(3).forEach { ann ->
                            LuxuryCard(
                                highlightGold = ann.pinned,
                                onClick = { onNavigate(AppRoute.Announcements) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        ann.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = lux.headlineGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (ann.pinned) {
                                        Icon(Icons.Default.PushPin, contentDescription = strings.pin, tint = lux.goldAccent, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    ann.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = lux.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Events Preview
            item {
                SectionHeader(
                    title = strings.upcomingEvents,
                    actionLabel = strings.filterAll,
                    onActionClick = { onNavigate(AppRoute.EventsFeed) }
                )
                if (events.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.Event, message = strings.noData)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        events.take(3).forEach { event ->
                            LuxuryCard(onClick = { onNavigate(AppRoute.EventDetails(event.id)) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(event.title, style = MaterialTheme.typography.titleSmall, color = lux.headlineGold)
                                        Text(
                                            "${event.eventDate} (${event.startTime}) • ${event.location}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = lux.textSecondary
                                        )
                                    }
                                    StatusPill(event.status)
                                }
                            }
                        }
                    }
                }
            }

            // Daily / Monthly / Yearly Registration Statistics & Growth Chart
            item {
                LuxuryCard(highlightGold = true) {
                    Text(
                        text = "${strings.membershipGrowth} • ${strings.registrationStats}",
                        style = MaterialTheme.typography.titleMedium,
                        color = lux.headlineGold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val onGoldFg = if (lux.isDark) ObsidianBlack else PearlCard
                        listOf(strings.daily, strings.monthly, strings.yearly).forEachIndexed { idx, label ->
                            FilterChip(
                                selected = chartTab == idx,
                                onClick = { chartTab = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = lux.goldAccent,
                                    selectedLabelColor = onGoldFg,
                                    labelColor = lux.textPrimary
                                )
                            )
                        }
                    }
                    val series = when (chartTab) {
                        0 -> metrics.dailyRegistrations
                        1 -> metrics.monthlyRegistrations
                        else -> metrics.yearlyRegistrations
                    }
                    LuxuryGrowthChart(data = series)
                }
            }

            // Recently Registered Members
            item {
                SectionHeader(
                    title = strings.recentMembers,
                    actionLabel = strings.filterAll,
                    onActionClick = { onNavigate(AppRoute.MembersList) }
                )
                if (members.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.Group, message = strings.noData)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.take(5).forEach { member ->
                            LuxuryCard(onClick = { onNavigate(AppRoute.MemberProfile(member.id)) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MemberAvatar(photoUrl = member.photoUrl, size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, color = lux.textPrimary)
                                        Text(
                                            "${member.membershipNumber} • ${member.departmentName.ifBlank { member.membershipType }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = lux.goldAccent
                                        )
                                    }
                                    StatusPill(member.status)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Administrative Activities
            item {
                SectionHeader(
                    title = strings.recentActivities,
                    actionLabel = strings.filterAll,
                    onActionClick = { onNavigate(AppRoute.ActivityLogs) }
                )
                if (logs.isEmpty()) {
                    EmptyStateCard(icon = Icons.Default.Security, message = strings.noData)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        logs.take(5).forEach { log ->
                            LuxuryCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${log.actionType} • ${log.targetName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = lux.textPrimary
                                        )
                                        Text(
                                            "${log.actorName} (${log.dateText} ${log.timeText})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = lux.textSecondary
                                        )
                                    }
                                    StatusPill(log.operationResult)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val lux = MaterialTheme.luxury
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = lux.surface,
        border = BorderStroke(1.dp, lux.goldAccent.copy(alpha = 0.6f)),
        modifier = Modifier.testTag("quick_action_${label.take(16)}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = lux.goldAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = lux.headlineGold)
        }
    }
}
