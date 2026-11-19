package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Support
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.Role
import com.example.ui.screens.CrisisMapScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OperationDetailScreen
import com.example.ui.screens.OperationsListScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportSosScreen
import com.example.ui.screens.RiskGridScreen
import com.example.ui.screens.SearchCaseDetailScreen
import com.example.ui.screens.SearchCasesScreen
import com.example.ui.screens.SheltersScreen
import com.example.ui.screens.TrackReportsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.VolunteersScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.theme.ResQColors
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data object CrisisMap : AppRoute
    @Serializable data object ReportSos : AppRoute
    @Serializable data class TrackReports(val id: String? = null) : AppRoute
    @Serializable data object Operations : AppRoute
    @Serializable data class OperationDetail(val id: String) : AppRoute
    @Serializable data object SearchCases : AppRoute
    @Serializable data class SearchCaseDetail(val caseId: String) : AppRoute
    @Serializable data object RiskGrid : AppRoute
    @Serializable data object Volunteers : AppRoute
    @Serializable data object Resources : AppRoute
    @Serializable data object Shelters : AppRoute
    @Serializable data object Updates : AppRoute
    @Serializable data object Profile : AppRoute
}

private data class NavMenuItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val roles: Set<Role>? = null,
)

private val ALL_NAV_ITEMS = listOf(
    NavMenuItem(AppRoute.Home, "Home", Icons.Filled.Home),
    NavMenuItem(AppRoute.CrisisMap, "Crisis Heat Map", Icons.Filled.Map),
    NavMenuItem(AppRoute.ReportSos, "Report an Emergency / Send SOS", Icons.Filled.NotificationsActive),
    NavMenuItem(AppRoute.TrackReports(), "My Reports", Icons.AutoMirrored.Filled.ListAlt),
    NavMenuItem(AppRoute.Operations, "Rescue Operations", Icons.Filled.Support, setOf(Role.VOLUNTEER)),
    NavMenuItem(AppRoute.SearchCases, "Flood Search Intelligence", Icons.Filled.Waves, setOf(Role.VOLUNTEER)),
    NavMenuItem(AppRoute.RiskGrid, "Population & Risk Grid", Icons.Filled.GridView),
    NavMenuItem(AppRoute.Volunteers, "NGOs & Volunteers", Icons.Filled.Group),
    NavMenuItem(AppRoute.Resources, "Resources & Dispatch", Icons.Filled.Inventory2, setOf(Role.MANAGER)),
    NavMenuItem(AppRoute.Shelters, "Shelters & Medical", Icons.Filled.Apartment),
    NavMenuItem(AppRoute.Updates, "Verified Updates", Icons.Filled.Campaign),
    NavMenuItem(AppRoute.Profile, "Profile & Role", Icons.Filled.Person),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResQApp(viewModel: ResQViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showAssistant by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val role = state.demo.user.role
    val visibleMenuItems = remember(role) {
        ALL_NAV_ITEMS.filter { it.roles == null || role in it.roles }
    }

    val isDetailRoute = currentDest?.hasRoute<AppRoute.OperationDetail>() == true ||
        currentDest?.hasRoute<AppRoute.SearchCaseDetail>() == true

    val title = when {
        currentDest?.hasRoute<AppRoute.Home>() == true -> "ResQ-Flow"
        currentDest?.hasRoute<AppRoute.CrisisMap>() == true -> "Crisis Heat Map"
        currentDest?.hasRoute<AppRoute.ReportSos>() == true -> "Report an Emergency / Send SOS"
        currentDest?.hasRoute<AppRoute.TrackReports>() == true -> "My Reports"
        currentDest?.hasRoute<AppRoute.Operations>() == true -> "Rescue Operations"
        currentDest?.hasRoute<AppRoute.OperationDetail>() == true -> "Incident Details"
        currentDest?.hasRoute<AppRoute.SearchCases>() == true -> "Flood Search Intelligence"
        currentDest?.hasRoute<AppRoute.SearchCaseDetail>() == true -> "Search Planning"
        currentDest?.hasRoute<AppRoute.RiskGrid>() == true -> "Population & Risk Grid"
        currentDest?.hasRoute<AppRoute.Volunteers>() == true -> "NGOs & Volunteers"
        currentDest?.hasRoute<AppRoute.Resources>() == true -> "Resources & Dispatch"
        currentDest?.hasRoute<AppRoute.Shelters>() == true -> "Shelters & Medical"
        currentDest?.hasRoute<AppRoute.Updates>() == true -> "Verified Updates"
        currentDest?.hasRoute<AppRoute.Profile>() == true -> "Profile & Role"
        else -> "ResQ-Flow"
    }

    val isConnectedRoute = currentDest?.hasRoute<AppRoute.ReportSos>() == true ||
        currentDest?.hasRoute<AppRoute.TrackReports>() == true ||
        currentDest?.hasRoute<AppRoute.Profile>() == true

    fun navigateTop(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(AppRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val drawerContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ResQColors.FeatureGradient)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Column {
                    Text("ResQ-Flow", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        "Flood response · prototype",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp),
            ) {
                visibleMenuItems.forEach { item ->
                    val selected = isRouteSelected(currentDest, item.route)
                    NavigationDrawerItem(
                        label = { Text(item.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) },
                        selected = selected,
                        onClick = {
                            navigateTop(item.route)
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                containerColor = ResQColors.Background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ResQColors.FeatureGradient)
                                .statusBarsPadding()
                                .height(56.dp)
                                .padding(horizontal = 8.dp),
                        ) {
                            if (isDetailRoute) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.align(Alignment.CenterStart),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White,
                                    )
                                }
                            } else if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .testTag("open_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Open menu",
                                        tint = Color.White,
                                    )
                                }
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 48.dp),
                            )
                        }
                        Surface(
                            color = ResQColors.Card,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isConnectedRoute) {
                                    "Connected prototype: reports use Supabase. No official emergency-service dispatch."
                                } else {
                                    "Demo preview: this page uses simulated local data. Use Send SOS and My Reports for connected reports."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ResQColors.MutedForeground,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                        HorizontalDivider(color = ResQColors.Border)
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { showAssistant = true },
                        containerColor = ResQColors.Primary,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.testTag("assistant_fab"),
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = "Open assistant")
                    }
                },
                bottomBar = {
                    if (!isExpanded) {
                        BottomNavBar(
                            role = role,
                            currentDest = currentDest,
                            onNavigate = ::navigateTop,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Home,
                    ) {
                        composable<AppRoute.Home> {
                            HomeScreen(
                                demo = state.demo,
                                onOpenReport = { navigateTop(AppRoute.ReportSos) },
                                onOpenMap = { navigateTop(AppRoute.CrisisMap) },
                                onOpenUpdates = { navigateTop(AppRoute.Updates) },
                                onOpenSearch = { navigateTop(AppRoute.SearchCases) },
                                onOpenOperations = { navigateTop(AppRoute.Operations) },
                                onOpenOperationDetail = { id -> navController.navigate(AppRoute.OperationDetail(id)) },
                                onOpenVolunteers = { navigateTop(AppRoute.Volunteers) },
                            )
                        }
                        composable<AppRoute.CrisisMap> {
                            CrisisMapScreen(
                                demo = state.demo,
                                onOpenIncident = { id -> navController.navigate(AppRoute.OperationDetail(id)) },
                                onOpenShelters = { navigateTop(AppRoute.Shelters) },
                                onOpenRisk = { navigateTop(AppRoute.RiskGrid) },
                            )
                        }
                        composable<AppRoute.ReportSos> {
                            ReportSosScreen(
                                state = state,
                                onSignIn = viewModel::signIn,
                                onSignUp = viewModel::signUp,
                                onClearAuthMessage = viewModel::clearAuthMessage,
                                onSubmitSos = viewModel::submitConnectedSos,
                                onRetryPhoto = viewModel::retryConnectedPhotoUpload,
                                onViewMyReport = { id -> navController.navigate(AppRoute.TrackReports(id)) },
                                onShowMessage = ::showMessage,
                            )
                        }
                        composable<AppRoute.TrackReports> { entry ->
                            val routeArgs = entry.toRoute<AppRoute.TrackReports>()
                            TrackReportsScreen(
                                state = state,
                                initialFilterId = routeArgs.id,
                                onSignIn = viewModel::signIn,
                                onSignUp = viewModel::signUp,
                                onClearAuthMessage = viewModel::clearAuthMessage,
                                onLoadReports = viewModel::loadMyReports,
                                onLoadUpdates = viewModel::loadReportUpdates,
                                onOpenReport = { navigateTop(AppRoute.ReportSos) },
                            )
                        }
                        composable<AppRoute.Operations> {
                            OperationsListScreen(
                                demo = state.demo,
                                onOpenIncident = { id -> navController.navigate(AppRoute.OperationDetail(id)) },
                            )
                        }
                        composable<AppRoute.OperationDetail> { entry ->
                            val args = entry.toRoute<AppRoute.OperationDetail>()
                            OperationDetailScreen(
                                reportId = args.id,
                                demo = state.demo,
                            )
                        }
                        composable<AppRoute.SearchCases> {
                            SearchCasesScreen(
                                demo = state.demo,
                                onOpenCase = { cid -> navController.navigate(AppRoute.SearchCaseDetail(cid)) },
                                onNewCaseReport = { navigateTop(AppRoute.ReportSos) },
                            )
                        }
                        composable<AppRoute.SearchCaseDetail> { entry ->
                            val args = entry.toRoute<AppRoute.SearchCaseDetail>()
                            SearchCaseDetailScreen(
                                caseId = args.caseId,
                                demo = state.demo,
                                onUpdateFlood = viewModel::updateFlood,
                                onUpdateDrift = viewModel::updateDrift,
                                onUpdateWeights = viewModel::updateWeights,
                                onResetWeights = viewModel::resetWeights,
                                onAddObservation = viewModel::addObservation,
                                onAddSearch = viewModel::addSearch,
                                onToggleTeam = viewModel::toggleTeam,
                                onShowMessage = ::showMessage,
                            )
                        }
                        composable<AppRoute.RiskGrid> {
                            RiskGridScreen(demo = state.demo)
                        }
                        composable<AppRoute.Volunteers> {
                            VolunteersScreen(
                                demo = state.demo,
                                onAcceptTask = viewModel::acceptTask,
                                onProgressTask = viewModel::progressTask,
                                onAddOrg = viewModel::addOrg,
                                onShowMessage = ::showMessage,
                            )
                        }
                        composable<AppRoute.Resources> {
                            ResourcesScreen(
                                demo = state.demo,
                                onRestock = viewModel::restock,
                                onDispatch = viewModel::dispatchItem,
                                onAdvanceDispatch = viewModel::advanceDispatch,
                                onShowMessage = ::showMessage,
                            )
                        }
                        composable<AppRoute.Shelters> {
                            SheltersScreen(
                                demo = state.demo,
                                onUpdateShelter = viewModel::updateShelter,
                                onRequestSupplies = viewModel::addTask,
                                onShowMessage = ::showMessage,
                            )
                        }
                        composable<AppRoute.Updates> {
                            UpdatesScreen(demo = state.demo)
                        }
                        composable<AppRoute.Profile> {
                            ProfileScreen(
                                state = state,
                                onSignIn = viewModel::signIn,
                                onSignUp = viewModel::signUp,
                                onSignOut = viewModel::signOut,
                                onClearAuthMessage = viewModel::clearAuthMessage,
                                onNameChange = viewModel::setName,
                                onRoleChange = viewModel::setRole,
                                onResetDemo = viewModel::resetDemo,
                                onShowMessage = ::showMessage,
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(modifier = Modifier.width(280.dp)) {
                        drawerContent()
                    }
                },
                content = mainScaffold,
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                        drawerContent()
                    }
                },
                content = mainScaffold,
            )
        }
    }

    if (showAssistant) {
        RuleBasedAssistantSheet(
            onDismiss = { showAssistant = false },
            onNavigate = { route ->
                showAssistant = false
                navigateTop(route)
            },
        )
    }
}

@Composable
private fun BottomNavBar(
    role: Role,
    currentDest: androidx.navigation.NavDestination?,
    onNavigate: (AppRoute) -> Unit,
) {
    val fourthItem = when (role) {
        Role.CITIZEN -> Triple(AppRoute.TrackReports(), "My Reports", Icons.AutoMirrored.Filled.ListAlt)
        Role.MANAGER -> Triple(AppRoute.Resources, "Resources", Icons.Filled.Inventory2)
        Role.VOLUNTEER -> Triple(AppRoute.Volunteers, "Tasks", Icons.Filled.Checklist)
    }
    val items = listOf(
        Triple(AppRoute.Home, "Home", Icons.Filled.Home),
        Triple(AppRoute.CrisisMap, "Crisis Map", Icons.Filled.Map),
        Triple(AppRoute.ReportSos, "Send SOS", Icons.Filled.NotificationsActive),
        fourthItem,
        Triple(AppRoute.Profile, "Profile", Icons.Filled.Person),
    )

    Surface(
        color = ResQColors.Card,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = ResQColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (route, label, icon) ->
                    val isSos = route is AppRoute.ReportSos
                    val active = isRouteSelected(currentDest, route)
                    val shortLabel = if (isSos) "Send SOS" else label.substringBefore(" ")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(route) }
                            .testTag("bottom_nav_${shortLabel.lowercase()}")
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (isSos) {
                            Box(
                                modifier = Modifier
                                    .offset(y = (-10).dp)
                                    .size(44.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(ResQColors.EmergencyGradient),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, contentDescription = "Send SOS", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = "Send SOS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) ResQColors.Emergency else ResQColors.MutedForeground,
                                modifier = Modifier.offset(y = (-8).dp),
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) ResQColors.Primary else ResQColors.MutedForeground,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = shortLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) ResQColors.Primary else ResQColors.MutedForeground,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class AssistantMessage(
    val fromUser: Boolean,
    val text: String,
    val route: AppRoute? = null,
)

private data class AssistantRule(
    val regex: Regex,
    val answer: String,
    val route: AppRoute,
)

private val ASSISTANT_RULES = listOf(
    AssistantRule(
        Regex("missing|drift|search|swept", RegexOption.IGNORE_CASE),
        "Open Flood Search Intelligence to see plausible search sectors for a missing person. These are simulated estimates, never an exact location.",
        AppRoute.SearchCases,
    ),
    AssistantRule(
        Regex("shelter|stay|camp", RegexOption.IGNORE_CASE),
        "Shelters & Medical lists capacity and free spaces. Entries older than 6 h are flagged as stale.",
        AppRoute.Shelters,
    ),
    AssistantRule(
        Regex("report|sos|help|emergency", RegexOption.IGNORE_CASE),
        "Use Report an Emergency / Send SOS. If life is at risk, also call 112 directly — reports reach the project command centre, not official emergency services.",
        AppRoute.ReportSos,
    ),
    AssistantRule(
        Regex("stock|supply|dispatch|food|water", RegexOption.IGNORE_CASE),
        "Resources & Dispatch tracks stock levels and deliveries. Items below minimum are flagged.",
        AppRoute.Resources,
    ),
    AssistantRule(
        Regex("risk|depth|population", RegexOption.IGNORE_CASE),
        "The Population & Risk Grid shows each area's risk score and the factors behind it.",
        AppRoute.RiskGrid,
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleBasedAssistantSheet(
    onDismiss: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
) {
    val messages = remember {
        mutableStateListOf(
            AssistantMessage(
                fromUser = false,
                text = "Hi! I'm a rule-based helper (no AI model connected yet). Ask about reporting, shelters, missing persons, supplies or risk.",
            ),
        )
    }
    var query by remember { mutableStateOf("") }

    fun send() {
        val q = query.trim()
        if (q.isEmpty()) return
        messages.add(AssistantMessage(fromUser = true, text = q))
        val hit = ASSISTANT_RULES.firstOrNull { it.regex.containsMatchIn(q) }
        messages.add(
            if (hit != null) {
                AssistantMessage(fromUser = false, text = hit.answer, route = hit.route)
            } else {
                AssistantMessage(fromUser = false, text = "I couldn't match that. Try: shelter, missing person, report, supplies, risk.")
            },
        )
        query = ""
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            Text("ResQ Assistant", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                messages.forEach { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.fromUser) ResQColors.Primary else ResQColors.Muted,
                            modifier = Modifier.fillMaxWidth(0.85f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (msg.fromUser) Color.White else ResQColors.Foreground,
                                )
                                if (msg.route != null) {
                                    TextButton(onClick = { onNavigate(msg.route) }) {
                                        Text("Open →", color = ResQColors.Primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Ask something…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                )
                Surface(
                    shape = CircleShape,
                    color = ResQColors.Primary,
                    modifier = Modifier.size(44.dp),
                ) {
                    IconButton(onClick = ::send) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private fun isRouteSelected(dest: androidx.navigation.NavDestination?, route: AppRoute): Boolean {
    if (dest == null) return false
    return when (route) {
        is AppRoute.Home -> dest.hasRoute<AppRoute.Home>()
        is AppRoute.CrisisMap -> dest.hasRoute<AppRoute.CrisisMap>()
        is AppRoute.ReportSos -> dest.hasRoute<AppRoute.ReportSos>()
        is AppRoute.TrackReports -> dest.hasRoute<AppRoute.TrackReports>()
        is AppRoute.Operations -> dest.hasRoute<AppRoute.Operations>() || dest.hasRoute<AppRoute.OperationDetail>()
        is AppRoute.OperationDetail -> dest.hasRoute<AppRoute.OperationDetail>()
        is AppRoute.SearchCases -> dest.hasRoute<AppRoute.SearchCases>() || dest.hasRoute<AppRoute.SearchCaseDetail>()
        is AppRoute.SearchCaseDetail -> dest.hasRoute<AppRoute.SearchCaseDetail>()
        is AppRoute.RiskGrid -> dest.hasRoute<AppRoute.RiskGrid>()
        is AppRoute.Volunteers -> dest.hasRoute<AppRoute.Volunteers>()
        is AppRoute.Resources -> dest.hasRoute<AppRoute.Resources>()
        is AppRoute.Shelters -> dest.hasRoute<AppRoute.Shelters>()
        is AppRoute.Updates -> dest.hasRoute<AppRoute.Updates>()
        is AppRoute.Profile -> dest.hasRoute<AppRoute.Profile>()
    }
}
