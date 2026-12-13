package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.AuthRepository
import com.example.data.ClubManagementRepository
import com.example.data.CommunityRepository
import com.example.data.authStateFlow
import com.example.localization.AppLanguage
import com.example.localization.AppThemeMode
import com.example.localization.LocalAppPreferences
import com.example.localization.LocalAppStrings
import com.example.localization.PreferencesStore
import com.example.localization.stringsFor
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.ActivityLogsScreen
import com.example.ui.screens.AddSupervisorScreen
import com.example.ui.screens.AdminHubScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ApplicationsScreen
import com.example.ui.screens.AttendanceManagementScreen
import com.example.ui.screens.AuthLoginScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CommunicationAssignmentsScreen
import com.example.ui.screens.CommunicationSettingsScreen
import com.example.ui.screens.CommunityHomeScreen
import com.example.ui.screens.CommunityProfileScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.CreateAnnouncementScreen
import com.example.ui.screens.CreateEventScreen
import com.example.ui.screens.CreateGroupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DepartmentsScreen
import com.example.ui.screens.EventAttendanceScreen
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.screens.EventRegistrationsScreen
import com.example.ui.screens.EventsFeedScreen
import com.example.ui.screens.GeneralSettingsScreen
import com.example.ui.screens.GroupChatsScreen
import com.example.ui.screens.GroupManagementScreen
import com.example.ui.screens.LuxurySplashScreen
import com.example.ui.screens.MemberFormScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.MembersListScreen
import com.example.ui.screens.MembershipCardScreen
import com.example.ui.screens.ModerationCenterScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PermissionsManagementScreen
import com.example.ui.screens.PrivateMessagesScreen
import com.example.ui.screens.ReportsAnalyticsScreen
import com.example.ui.screens.SupervisorProfileScreen
import com.example.ui.screens.SupervisorsListScreen
import com.example.ui.screens.UserAccountSettingsScreen
import com.example.ui.theme.ArtClubTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PearlCard
import com.example.ui.theme.luxury
import com.example.viewmodel.ArtClubViewModel
import com.example.viewmodel.CommunityViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val darkScrim = ObsidianBlack.toArgb()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim)
        )

        setContent {
            ArtClubRoot()
        }
    }
}

@Composable
fun ArtClubRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val preferencesStore = remember(context) {
        PreferencesStore(context)
    }

    val prefs by preferencesStore.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )

    val strings = remember(prefs.language) {
        stringsFor(prefs.language)
    }

    val layoutDirection =
        if (prefs.language == AppLanguage.AR) {
            LayoutDirection.Rtl
        } else {
            LayoutDirection.Ltr
        }

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (prefs.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val firebaseServices = remember(context) {
        runCatching {
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            } ?: error("FirebaseApp is not initialized. Build APK with app/google-services.json.")

            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(app, dbId)
            val authRepo = AuthRepository(db)
            val mgmtRepo = ClubManagementRepository(db)
            val commRepo = CommunityRepository(db, mgmtRepo)

            ArtClubServices(authRepo, mgmtRepo, commRepo)
        }
    }

    var showSplash by remember {
        mutableStateOf(true)
    }

    var sessionExpiredNotice by remember {
        mutableStateOf(false)
    }

    val toggleLanguage: () -> Unit = {
        scope.launch {
            val next =
                if (prefs.language == AppLanguage.AR) {
                    AppLanguage.EN
                } else {
                    AppLanguage.AR
                }

            preferencesStore.setLanguage(next)
        }
    }

    val toggleTheme: () -> Unit = {
        scope.launch {
            val next = if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK
            preferencesStore.setThemeMode(next)
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        ArtClubTheme(
            darkTheme = isDarkTheme,
            primaryAccentHex = prefs.primaryAccentHex,
            secondaryAccentHex = prefs.secondaryAccentHex
        ) {
            val services = firebaseServices.getOrNull()

            if (services == null) {
                FirebaseConfigMissingScreen(
                    errorDetail = firebaseServices.exceptionOrNull()?.localizedMessage.orEmpty(),
                    onToggleLanguage = toggleLanguage
                )
            } else {
                val (authRepository, managementRepository, communityRepository) = services

                val currentUser by remember {
                    Firebase.auth.authStateFlow()
                }.collectAsStateWithLifecycle(
                    initialValue = Firebase.auth.currentUser
                )

                if (showSplash) {
                    LuxurySplashScreen(
                        onFinished = {
                            showSplash = false
                        }
                    )
                } else if (currentUser == null) {
                    AuthLoginScreen(
                        authRepository = authRepository,
                        sessionExpiredNotice = sessionExpiredNotice,
                        onToggleLanguage = toggleLanguage,
                        onToggleTheme = toggleTheme,
                        onAuthSuccess = {
                            sessionExpiredNotice = false
                        }
                    )
                } else {
                    val uid = currentUser!!.uid

                    key(uid) {
                        val artViewModel: ArtClubViewModel = viewModel(
                            key = "art_$uid",
                            factory = viewModelFactory {
                                initializer {
                                    ArtClubViewModel(
                                        authRepository,
                                        managementRepository,
                                        uid
                                    )
                                }
                            }
                        )

                        val communityViewModel: CommunityViewModel = viewModel(
                            key = "comm_$uid",
                            factory = viewModelFactory {
                                initializer {
                                    CommunityViewModel(
                                        communityRepository,
                                        uid
                                    )
                                }
                            }
                        )

                        ArtClubAuthenticatedShell(
                            artViewModel = artViewModel,
                            communityViewModel = communityViewModel,
                            authRepository = authRepository,
                            preferencesStore = preferencesStore,
                            timeoutMinutes = prefs.sessionTimeoutMinutes,
                            onSessionExpired = {
                                sessionExpiredNotice = true
                            },
                            onToggleLanguage = toggleLanguage,
                            onToggleTheme = toggleTheme
                        )
                    }
                }
            }
        }
    }
}

private data class ArtClubServices(
    val authRepository: AuthRepository,
    val managementRepository: ClubManagementRepository,
    val communityRepository: CommunityRepository
)

@Composable
private fun FirebaseConfigMissingScreen(
    errorDetail: String,
    onToggleLanguage: () -> Unit
) {
    val isArabic = LocalLayoutDirection.current == LayoutDirection.Rtl
    val lux = MaterialTheme.luxury

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = lux.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isArabic) "ملف إعدادات Firebase مفقود" else "Firebase Configuration Missing",
                style = MaterialTheme.typography.headlineSmall,
                color = lux.goldAccent
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = if (isArabic) {
                    "تم بناء ملف التثبيت بدون google-services.json. أضف GOOGLE_SERVICES_JSON في أسرار GitHub ثم أعد بناء ملف APK."
                } else {
                    "This APK was built without app/google-services.json. Add GOOGLE_SERVICES_JSON in GitHub Actions Secrets and rebuild the APK."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = lux.textSecondary
            )

            if (errorDetail.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = errorDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = lux.textSecondary
                )
            }

            Spacer(Modifier.height(20.dp))

            OutlinedButton(onClick = onToggleLanguage) {
                Text(
                    if (isArabic) "English" else "العربية",
                    color = lux.goldAccent
                )
            }
        }
    }
}

@Composable
private fun ArtClubAuthenticatedShell(
    artViewModel: ArtClubViewModel,
    communityViewModel: CommunityViewModel,
    authRepository: AuthRepository,
    preferencesStore: PreferencesStore,
    timeoutMinutes: Int,
    onSessionExpired: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lux = MaterialTheme.luxury

    val credentialManager = remember(context) {
        CredentialManager.create(context)
    }

    val strings = LocalAppStrings.current
    val navController = rememberNavController()

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    var lastInteractionMs by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    val clubSettings by artViewModel.clubSettings.collectAsStateWithLifecycle()

    val effectiveTimeoutMinutes =
        clubSettings.sessionTimeoutMinutes.toInt().coerceAtLeast(1)

    LaunchedEffect(artViewModel) {
        artViewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(communityViewModel) {
        communityViewModel.feedback.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(
        artViewModel.currentUserId,
        effectiveTimeoutMinutes,
        timeoutMinutes
    ) {
        lastInteractionMs = System.currentTimeMillis()
        val limitMs = effectiveTimeoutMinutes * 60_000L

        while (true) {
            delay(15_000L)

            if (System.currentTimeMillis() - lastInteractionMs >= limitMs) {
                onSessionExpired()
                authRepository.signOut(credentialManager, scope)
                break
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isPrimaryTab =
        currentDest?.hasRoute(AppRoute.Dashboard::class) == true ||
        currentDest?.hasRoute(AppRoute.MembersList::class) == true ||
        currentDest?.hasRoute(AppRoute.CommunityHome::class) == true ||
        currentDest?.hasRoute(AppRoute.EventsFeed::class) == true ||
        currentDest?.hasRoute(AppRoute.AdminHub::class) == true

    val navigateTo: (AppRoute) -> Unit = { route ->
        val isBottomDest =
            route is AppRoute.Dashboard ||
            route is AppRoute.MembersList ||
            route is AppRoute.CommunityHome ||
            route is AppRoute.EventsFeed ||
            route is AppRoute.AdminHub

        if (isBottomDest) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }

                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    val tabs = listOf(
        Triple(AppRoute.Dashboard, strings.navDashboard, Icons.Default.Dashboard),
        Triple(AppRoute.MembersList, strings.navMembers, Icons.Default.Group),
        Triple(AppRoute.CommunityHome, strings.navCommunity, Icons.Default.Forum),
        Triple(AppRoute.EventsFeed, strings.navEvents, Icons.Default.Event),
        Triple(AppRoute.AdminHub, strings.navAdminHub, Icons.Default.AdminPanelSettings)
    )

    val selectedIconColor = if (lux.isDark) ObsidianBlack else PearlCard

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
            }
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && isPrimaryTab) {
                NavigationRail(
                    containerColor = lux.surface,
                    contentColor = lux.goldAccent,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(16.dp))
                    tabs.forEach { (route, label, icon) ->
                        val selected = currentDest?.hasRoute(route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(route) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = selectedIconColor,
                                selectedTextColor = lux.goldAccent,
                                indicatorColor = lux.goldAccent,
                                unselectedIconColor = lux.textSecondary,
                                unselectedTextColor = lux.textSecondary
                            ),
                            modifier = Modifier.testTag("rail_tab_${label.take(10)}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = lux.background,
                snackbarHost = {
                    SnackbarHost(snackbarHostState)
                },
                bottomBar = {
                    if (!useNavigationRail && isPrimaryTab) {
                        NavigationBar(
                            containerColor = lux.surface,
                            contentColor = lux.goldAccent,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { (route, label, icon) ->
                                val selected = currentDest?.hasRoute(route::class) == true

                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(route) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = selectedIconColor,
                                        selectedTextColor = lux.goldAccent,
                                        indicatorColor = lux.goldAccent,
                                        unselectedIconColor = lux.textSecondary,
                                        unselectedTextColor = lux.textSecondary
                                    ),
                                    modifier = Modifier.testTag("bottom_tab_${label.take(10)}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Dashboard,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    composable<AppRoute.Dashboard> {
                        DashboardScreen(
                            viewModel = artViewModel,
                            communityViewModel = communityViewModel,
                            onNavigate = navigateTo,
                            onToggleLanguage = onToggleLanguage,
                            onToggleTheme = onToggleTheme
                        )
                    }

                    composable<AppRoute.MembersList> {
                        MembersListScreen(
                            artViewModel,
                            navigateTo
                        )
                    }

                    composable<AppRoute.AddMember> {
                        MemberFormScreen(
                            viewModel = artViewModel,
                            onBack = { navController.popBackStack() },
                            onSaved = { newId ->
                                navController.popBackStack()
                                navController.navigate(AppRoute.MemberProfile(newId))
                            }
                        )
                    }

                    composable<AppRoute.MemberProfile> { entry ->
                        val args = entry.toRoute<AppRoute.MemberProfile>()

                        MemberProfileScreen(
                            viewModel = artViewModel,
                            memberId = args.memberId,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(AppRoute.EditMember(args.memberId)) },
                            onViewCard = { navController.navigate(AppRoute.MembershipCard(args.memberId)) }
                        )
                    }

                    composable<AppRoute.EditMember> { entry ->
                        val args = entry.toRoute<AppRoute.EditMember>()

                        MemberFormScreen(
                            viewModel = artViewModel,
                            editingMemberId = args.memberId,
                            onBack = { navController.popBackStack() },
                            onSaved = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.SupervisorsList> {
                        SupervisorsListScreen(
                            artViewModel,
                            { navController.popBackStack() },
                            navigateTo
                        )
                    }

                    composable<AppRoute.AddSupervisor> {
                        AddSupervisorScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.SupervisorProfile> { entry ->
                        val args = entry.toRoute<AppRoute.SupervisorProfile>()

                        SupervisorProfileScreen(
                            artViewModel,
                            args.supervisorId,
                            { navController.popBackStack() },
                            navigateTo
                        )
                    }

                    composable<AppRoute.PermissionsManagement> {
                        PermissionsManagementScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.Applications> {
                        ApplicationsScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.AttendanceManagement> {
                        AttendanceManagementScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.Departments> {
                        DepartmentsScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.ActivityLogs> {
                        ActivityLogsScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.Reports> {
                        ReportsAnalyticsScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.MembershipCard> { entry ->
                        val args = entry.toRoute<AppRoute.MembershipCard>()

                        MembershipCardScreen(
                            artViewModel,
                            args.memberId
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.Notifications> {
                        NotificationsScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.GeneralSettings> {
                        GeneralSettingsScreen(
                            artViewModel,
                            preferencesStore
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.BackupRestore> {
                        BackupRestoreScreen(artViewModel) { navController.popBackStack() }
                    }

                    composable<AppRoute.UserAccountSettings> {
                        UserAccountSettingsScreen(
                            artViewModel,
                            communityViewModel,
                            authRepository,
                            preferencesStore
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.AdminHub> {
                        AdminHubScreen(
                            artViewModel,
                            navigateTo,
                            onToggleLanguage
                        )
                    }

                    composable<AppRoute.CommunityHome> {
                        CommunityHomeScreen(
                            artViewModel,
                            communityViewModel,
                            navigateTo,
                            onToggleLanguage
                        )
                    }

                    composable<AppRoute.GroupChats> {
                        GroupChatsScreen(
                            artViewModel,
                            communityViewModel,
                            { navController.popBackStack() },
                            navigateTo
                        )
                    }

                    composable<AppRoute.PrivateMessages> {
                        PrivateMessagesScreen(
                            artViewModel,
                            communityViewModel,
                            { navController.popBackStack() }
                        ) { cid ->
                            navController.navigate(AppRoute.IndividualConversation(cid))
                        }
                    }

                    composable<AppRoute.IndividualConversation> { entry ->
                        val args = entry.toRoute<AppRoute.IndividualConversation>()

                        ConversationScreen(
                            artViewModel = artViewModel,
                            communityViewModel = communityViewModel,
                            conversationId = args.conversationId,
                            isGroup = false,
                            onBack = { navController.popBackStack() },
                            onOpenGroupManagement = {}
                        )
                    }

                    composable<AppRoute.GroupConversation> { entry ->
                        val args = entry.toRoute<AppRoute.GroupConversation>()

                        ConversationScreen(
                            artViewModel = artViewModel,
                            communityViewModel = communityViewModel,
                            conversationId = args.conversationId,
                            isGroup = true,
                            onBack = { navController.popBackStack() },
                            onOpenGroupManagement = { cid ->
                                navController.navigate(AppRoute.GroupManagement(cid))
                            }
                        )
                    }

                    composable<AppRoute.GroupManagement> { entry ->
                        val args = entry.toRoute<AppRoute.GroupManagement>()

                        GroupManagementScreen(
                            artViewModel,
                            communityViewModel,
                            args.conversationId
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.CreateGroup> {
                        CreateGroupScreen(
                            artViewModel,
                            communityViewModel,
                            { navController.popBackStack() }
                        ) { newCid ->
                            navController.popBackStack()
                            navController.navigate(AppRoute.GroupConversation(newCid))
                        }
                    }

                    composable<AppRoute.CommunicationAssignments> {
                        CommunicationAssignmentsScreen(
                            artViewModel,
                            communityViewModel,
                            { navController.popBackStack() }
                        ) { cid ->
                            navController.navigate(AppRoute.IndividualConversation(cid))
                        }
                    }

                    composable<AppRoute.EventsFeed> {
                        EventsFeedScreen(
                            artViewModel,
                            communityViewModel,
                            navigateTo,
                            onToggleLanguage
                        )
                    }

                    composable<AppRoute.CreateEvent> {
                        CreateEventScreen(
                            artViewModel,
                            communityViewModel
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.EditEvent> { entry ->
                        val args = entry.toRoute<AppRoute.EditEvent>()

                        CreateEventScreen(
                            artViewModel = artViewModel,
                            communityViewModel = communityViewModel,
                            editingEventId = args.eventId
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.EventDetails> { entry ->
                        val args = entry.toRoute<AppRoute.EventDetails>()

                        EventDetailsScreen(
                            artViewModel,
                            communityViewModel,
                            args.eventId,
                            { navController.popBackStack() },
                            navigateTo
                        )
                    }

                    composable<AppRoute.EventRegistrations> { entry ->
                        val args = entry.toRoute<AppRoute.EventRegistrations>()

                        EventRegistrationsScreen(
                            communityViewModel,
                            artViewModel,
                            args.eventId
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.EventAttendance> { entry ->
                        val args = entry.toRoute<AppRoute.EventAttendance>()

                        EventAttendanceScreen(
                            communityViewModel,
                            artViewModel,
                            args.eventId
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.Announcements> {
                        AnnouncementsScreen(
                            artViewModel,
                            communityViewModel,
                            { navController.popBackStack() }
                        ) {
                            navController.navigate(AppRoute.CreateAnnouncement)
                        }
                    }

                    composable<AppRoute.CreateAnnouncement> {
                        CreateAnnouncementScreen(
                            artViewModel,
                            communityViewModel
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.CommunityProfileDetail> { entry ->
                        val args = entry.toRoute<AppRoute.CommunityProfileDetail>()

                        CommunityProfileScreen(
                            artViewModel,
                            communityViewModel,
                            args.uid,
                            { navController.popBackStack() }
                        ) { cid ->
                            navController.navigate(AppRoute.IndividualConversation(cid))
                        }
                    }

                    composable<AppRoute.ModerationCenter> {
                        ModerationCenterScreen(
                            artViewModel,
                            communityViewModel
                        ) { navController.popBackStack() }
                    }

                    composable<AppRoute.CommunicationSettings> {
                        CommunicationSettingsScreen(artViewModel) { navController.popBackStack() }
                    }
                }
            }
        }
    }
}
