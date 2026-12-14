package com.fitrank.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.fitrank.app.notify.Notifier
import com.fitrank.app.logic.localDate
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fitrank.app.ui.screens.*
import com.fitrank.app.ui.theme.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /** Pantalla a abrir al tocar una notificación (p. ej. el entreno en curso). */
    private var openRequest by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openRequest = intent?.getStringExtra(Notifier.EXTRA_OPEN)
        setContent { FitRankTheme { FitRankApp(vm, openRequest, onOpenHandled = { openRequest = null }) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Notifier.EXTRA_OPEN)?.let { openRequest = it }
    }

    override fun onStart() {
        super.onStart()
        vm.onAppVisible(true)
    }

    override fun onStop() {
        vm.onAppVisible(false)
        super.onStop()
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Suppress("DEPRECATION")
private val tabs = listOf(
    Tab("home", "Inicio", Icons.Default.Home),
    Tab("routines", "Rutinas", Icons.Default.FitnessCenter),
    Tab("learn", "Archivo", Icons.Default.MenuBook),
    Tab("progress", "Progreso", Icons.Default.ShowChart),
    Tab("ranking", "Ranking", Icons.Default.EmojiEvents),
)

@Composable
fun FitRankApp(vm: AppViewModel = viewModel(), openRequest: String? = null, onOpenHandled: () -> Unit = {}) {
    val data by vm.data.collectAsStateWithLifecycle()

    if (!data.profile.onboarded) {
        val restore = rememberRestoreLauncher(vm)
        OnboardingScreen(onRestore = restore, onDone = vm::completeOnboarding)
        BackupDialogs(vm)
        return
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    fun go(route: String) = nav.navigate(route)

    // Al tocar la notificación del descanso se vuelve directamente al entreno.
    val session by vm.session.collectAsStateWithLifecycle()
    LaunchedEffect(openRequest) {
        if (openRequest == Notifier.OPEN_WORKOUT && session != null && currentRoute != "workout") go("workout")
        if (openRequest == Notifier.OPEN_START_MISSION && currentRoute != "workout") {
            val today = java.time.LocalDate.now()
            val routine = com.fitrank.app.logic.PlayerSystem.dailyQuest(data, today).routine
            when {
                session != null -> go("workout")
                routine != null && data.logs.none { it.localDate() == today } -> { vm.startWorkout(routine); go("workout") }
                // Si no hay entreno que empezar (descanso, ya entrenó o toca reclamar), se queda en Inicio.
            }
        }
        if (openRequest != null) onOpenHandled()
    }

    // Android 13+: pide permiso para notificaciones una vez, tras crear el perfil.
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !data.notifications.permissionAsked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            kotlinx.coroutines.delay(1200)
            vm.markNotificationPermissionAsked()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val events by vm.events.collectAsStateWithLifecycle()
    var shareCard by androidx.compose.runtime.remember { mutableStateOf<com.fitrank.app.share.ShareCard?>(null) }
    val result by vm.result.collectAsStateWithLifecycle()

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBar) NavigationBar(containerColor = Color(0xF2050C1C), tonalElevation = 0.dp) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, tab.label) },
                        label = { Text(tab.label.uppercase(), fontSize = 9.sp, letterSpacing = 1.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Cyan, selectedTextColor = Cyan, indicatorColor = SystemBlue.copy(alpha = 0.25f),
                            unselectedIconColor = Muted, unselectedTextColor = Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(vm, onOpenWorkout = { go("workout") }, onOpenProfile = { go("profile") }, onOpenRanking = { go("ranking") }) }
            composable("routines") { RoutinesScreen(vm, onEdit = { go("editor/$it") }, onStart = { go("workout") }) }
            composable("editor/{id}") { entry ->
                RoutineEditorScreen(vm, routineId = entry.arguments?.getString("id") ?: "new", onBack = { nav.popBackStack() })
            }
            composable("workout") { WorkoutScreen(vm, onClose = { nav.popBackStack() }) }
            composable("learn") { LearnScreen(data.profile.place, onOpenExercise = { go("exercise/$it") }) }
            composable("exercise/{id}") { entry ->
                ExerciseDetailScreen(vm, entry.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
            }
            composable("progress") { ProgressScreen(vm, onOpenExercise = { go("exercise/$it") }) }
            composable("ranking") { RankingScreen(vm) }
            composable("profile") { ProfileScreen(vm, onBack = { nav.popBackStack() }) }
        }
    }
        // Pop-ups y celebraciones por encima de todo (cuando no hay un diálogo de resumen abierto).
        if (result == null) com.fitrank.app.ui.components.SystemOverlay(
            events, vm::consumeEvent, { vm.claimDailyQuest(it) }, vm::onEventShown,
            onShareLevelUp = { e -> shareCard = com.fitrank.app.share.ShareCard.LevelUp(e.to, e.rank, e.rankChanged) },
        )
        shareCard?.let { card -> com.fitrank.app.share.ShareCardDialog(card, data) { shareCard = null } }
        BackupDialogs(vm)
    }
}
