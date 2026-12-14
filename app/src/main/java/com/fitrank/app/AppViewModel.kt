package com.fitrank.app

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitrank.app.data.AppData
import com.fitrank.app.data.Repository
import com.fitrank.app.data.Routine
import com.fitrank.app.data.RoutineExercise
import com.fitrank.app.data.SetLog
import com.fitrank.app.data.UserProfile
import com.fitrank.app.data.WorkoutLog
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.LevelInfo
import com.fitrank.app.logic.PlayerSystem
import com.fitrank.app.logic.RoutineGenerator
import com.fitrank.app.logic.XpBreakdown
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class SessionSet(val reps: Int, val weight: Double, val done: Boolean = false)
data class SessionExercise(val exerciseId: String, val restSec: Int, val sets: List<SessionSet>)
data class WorkoutSession(val routineName: String, val startMillis: Long, val exercises: List<SessionExercise>)
data class RestTimer(val totalSec: Int, val remainingSec: Int)

data class WorkoutResult(
    val breakdown: XpBreakdown,
    val before: LevelInfo,
    val after: LevelInfo,
    val newAchievements: List<String>,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repository(app)
    val data: StateFlow<AppData> = repo.data

    private val _session = MutableStateFlow<WorkoutSession?>(null)
    val session: StateFlow<WorkoutSession?> = _session.asStateFlow()

    private val _rest = MutableStateFlow<RestTimer?>(null)
    val rest: StateFlow<RestTimer?> = _rest.asStateFlow()

    private val _result = MutableStateFlow<WorkoutResult?>(null)
    val result: StateFlow<WorkoutResult?> = _result.asStateFlow()

    private var restJob: Job? = null

    // ---------------- Perfil y rutinas ----------------

    fun completeOnboarding(profile: UserProfile) = viewModelScope.launch {
        val p = profile.copy(onboarded = true)
        repo.update { it.copy(profile = p, routines = RoutineGenerator.generate(p)) }
    }

    fun updateProfile(profile: UserProfile, regenerate: Boolean) = viewModelScope.launch {
        repo.update { d ->
            d.copy(profile = profile, routines = if (regenerate) RoutineGenerator.generate(profile) else d.routines)
        }
    }

    fun saveRoutine(routine: Routine) = viewModelScope.launch {
        repo.update { d ->
            val exists = d.routines.any { it.id == routine.id }
            d.copy(routines = if (exists) d.routines.map { if (it.id == routine.id) routine else it } else d.routines + routine)
        }
    }

    fun deleteRoutine(id: String) = viewModelScope.launch {
        repo.update { d -> d.copy(routines = d.routines.filterNot { it.id == id }) }
    }

    fun resetAll() = viewModelScope.launch {
        cancelWorkout()
        repo.update { AppData() }
    }

    /** Marca o desmarca un hábito de la misión diaria de hoy (+/- XP). */
    fun toggleQuestHabit(id: String) = viewModelScope.launch {
        val key = LocalDate.now().toString()
        repo.update { d ->
            val current = d.questChecks[key].orEmpty()
            val done = id in current
            val updated = if (done) current - id else current + id
            // Solo se guarda el historial de los últimos 60 días.
            val pruned = (d.questChecks + (key to updated)).filterKeys { it >= LocalDate.now().minusDays(60).toString() }
            d.copy(questChecks = pruned, xp = (d.xp + if (done) -PlayerSystem.HABIT_XP else PlayerSystem.HABIT_XP).coerceAtLeast(0))
        }
    }

    // ---------------- Entreno en curso ----------------

    fun startWorkout(routine: Routine) {
        val logs = data.value.logs
        _session.value = WorkoutSession(
            routineName = routine.name,
            startMillis = System.currentTimeMillis(),
            exercises = routine.exercises.map { re ->
                val lastWeight = lastWeightFor(re.exerciseId, logs)
                SessionExercise(re.exerciseId, re.restSec, List(re.sets) { SessionSet(re.reps, lastWeight) })
            },
        )
        _result.value = null
    }

    fun startEmptyWorkout() {
        _session.value = WorkoutSession("Entreno libre", System.currentTimeMillis(), emptyList())
        _result.value = null
    }

    private fun lastWeightFor(exerciseId: String, logs: List<WorkoutLog>): Double =
        logs.sortedByDescending { it.dateMillis }
            .firstNotNullOfOrNull { log -> log.sets.filter { it.exerciseId == exerciseId }.maxOfOrNull { it.weight } }
            ?: 0.0

    /** Última vez que se hizo el ejercicio: texto tipo "60 kg × 10, 60 kg × 9". */
    fun previousPerformance(exerciseId: String): String? =
        data.value.logs.sortedByDescending { it.dateMillis }
            .firstOrNull { l -> l.sets.any { it.exerciseId == exerciseId } }
            ?.sets?.filter { it.exerciseId == exerciseId }
            ?.joinToString(", ") { "${formatKg(it.weight)} × ${it.reps}" }

    private fun editSession(block: (WorkoutSession) -> WorkoutSession) = _session.update { it?.let(block) }

    private fun editExercise(index: Int, block: (SessionExercise) -> SessionExercise) = editSession { s ->
        s.copy(exercises = s.exercises.mapIndexed { i, e -> if (i == index) block(e) else e })
    }

    fun updateSet(exIndex: Int, setIndex: Int, reps: Int, weight: Double) = editExercise(exIndex) { e ->
        e.copy(sets = e.sets.mapIndexed { i, s -> if (i == setIndex) s.copy(reps = reps, weight = weight) else s })
    }

    fun toggleSetDone(exIndex: Int, setIndex: Int) {
        val ex = _session.value?.exercises?.getOrNull(exIndex) ?: return
        val nowDone = !ex.sets[setIndex].done
        editExercise(exIndex) { e ->
            e.copy(sets = e.sets.mapIndexed { i, s ->
                when {
                    i == setIndex -> s.copy(done = nowDone)
                    // Al completar una serie, copia su peso a las siguientes pendientes si están vacías.
                    nowDone && i > setIndex && !s.done && s.weight == 0.0 -> s.copy(weight = e.sets[setIndex].weight)
                    else -> s
                }
            })
        }
        if (nowDone) startRest(ex.restSec)
    }

    fun addSet(exIndex: Int) = editExercise(exIndex) { e ->
        val last = e.sets.lastOrNull() ?: SessionSet(10, 0.0)
        e.copy(sets = e.sets + last.copy(done = false))
    }

    fun removeSet(exIndex: Int) = editExercise(exIndex) { e -> e.copy(sets = e.sets.dropLast(1)) }

    fun addExercise(exerciseId: String) {
        val restSec = data.value.profile.goal.restSec
        val reps = data.value.profile.goal.reps
        val w = lastWeightFor(exerciseId, data.value.logs)
        editSession { s -> s.copy(exercises = s.exercises + SessionExercise(exerciseId, restSec, List(3) { SessionSet(reps, w) })) }
    }

    fun removeExercise(exIndex: Int) = editSession { s -> s.copy(exercises = s.exercises.filterIndexed { i, _ -> i != exIndex }) }

    fun cancelWorkout() {
        _session.value = null
        skipRest()
    }

    fun finishWorkout() {
        val s = _session.value ?: return
        val sets = s.exercises.flatMap { e -> e.sets.filter { it.done }.map { SetLog(e.exerciseId, it.reps, it.weight) } }
        skipRest()
        _session.value = null
        if (sets.isEmpty()) return
        viewModelScope.launch {
            val today = LocalDate.now()
            val before = data.value
            val breakdown = Gamification.xpForWorkout(sets, before.logs, before.profile.trainingDays.size, today)
            val log = WorkoutLog(
                id = UUID.randomUUID().toString(),
                dateMillis = System.currentTimeMillis(),
                routineName = s.routineName,
                durationSec = ((System.currentTimeMillis() - s.startMillis) / 1000).toInt(),
                sets = sets,
                xpEarned = breakdown.total,
                newRecords = breakdown.newRecords,
            )
            var newAch = emptyList<String>()
            repo.update { d ->
                val updated = d.copy(logs = d.logs + log, xp = d.xp + breakdown.total)
                val unlocked = Gamification.computeUnlocked(updated, today)
                newAch = (unlocked - d.unlockedAchievements).toList()
                updated.copy(unlockedAchievements = d.unlockedAchievements + unlocked)
            }
            _result.value = WorkoutResult(
                breakdown,
                Gamification.levelInfo(before.xp),
                Gamification.levelInfo(data.value.xp),
                newAch,
            )
        }
    }

    fun dismissResult() { _result.value = null }

    // ---------------- Temporizador de descanso ----------------

    fun startRest(seconds: Int) {
        restJob?.cancel()
        if (seconds <= 0) return
        _rest.value = RestTimer(seconds, seconds)
        restJob = viewModelScope.launch {
            while ((_rest.value?.remainingSec ?: 0) > 0) {
                delay(1000)
                _rest.update { it?.copy(remainingSec = it.remainingSec - 1) }
            }
            _rest.value = null
            vibrate()
        }
    }

    fun addRestTime(seconds: Int) = _rest.update { it?.copy(remainingSec = (it.remainingSec + seconds).coerceAtLeast(1), totalSec = (it.totalSec + seconds).coerceAtLeast(1)) }

    fun skipRest() {
        restJob?.cancel()
        _rest.value = null
    }

    private fun vibrate() {
        val ctx = getApplication<Application>()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300, 150, 500), -1))
    }
}

fun formatKg(w: Double): String = if (w % 1.0 == 0.0) "${w.toInt()} kg" else "%.1f kg".format(w)

fun newRoutineExercise(id: String, profile: UserProfile) =
    RoutineExercise(id, profile.goal.sets, profile.goal.reps, profile.goal.restSec)
