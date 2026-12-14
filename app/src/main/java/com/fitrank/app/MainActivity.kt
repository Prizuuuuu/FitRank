package com.fitrank.app

import android.os.Bundle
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FitRankTheme { FitRankApp() } }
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
fun FitRankApp(vm: AppViewModel = viewModel()) {
    val data by vm.data.collectAsStateWithLifecycle()

    if (!data.profile.onboarded) {
        OnboardingScreen(onDone = vm::completeOnboarding)
        return
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    fun go(route: String) = nav.navigate(route)

    val events by vm.events.collectAsStateWithLifecycle()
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
            composable("progress") { ProgressScreen(vm) }
            composable("ranking") { RankingScreen(vm) }
            composable("profile") { ProfileScreen(vm, onBack = { nav.popBackStack() }) }
        }
    }
        // Pop-ups y celebraciones por encima de todo (cuando no hay un diálogo de resumen abierto).
        if (result == null) com.fitrank.app.ui.components.SystemOverlay(events, vm::consumeEvent, { vm.claimDailyQuest(it) }, vm::onEventShown)
    }
}
