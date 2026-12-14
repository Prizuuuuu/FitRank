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
import com.fitrank.app.logic.Rank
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

/** Eventos del sistema que se muestran como pop-ups o celebraciones a pantalla completa. */
sealed interface SystemEvent {
    val id: Long

    enum class ToastKind { MISION, LOGRO, RECORD, EJERCICIO, INFO }

    data class Toast(
        val title: String,
        val message: String,
        val xp: Int = 0,
        val icon: String = "◈",
        val kind: ToastKind = ToastKind.INFO,
        override val id: Long = nextEventId(),
    ) : SystemEvent

    data class LevelUp(val from: Int, val to: Int, val rank: Rank, val rankChanged: Boolean, override val id: Long = nextEventId()) : SystemEvent

    data class DailyQuestComplete(
        val questNumber: Int,
        val objectives: List<String>,
        val earnedXp: Int,
        val bonusXp: Int,
        val questStreak: Int,
        override val id: Long = nextEventId(),
    ) : SystemEvent
}

private var eventCounter = 0L
private fun nextEventId() = ++eventCounter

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

    private val _events = MutableStateFlow<List<SystemEvent>>(emptyList())
    /** Cola de pop-ups/celebraciones; la interfaz muestra el primero y llama a [consumeEvent]. */
    val events: StateFlow<List<SystemEvent>> = _events.asStateFlow()

    init {
        // Si la misión de hoy quedó completa sin reclamar (p. ej. se cerró la app), se vuelve a ofrecer.
        viewModelScope.launch { delay(600); checkDailyQuest() }
    }

    private val sounds = SoundPlayer(app)

    override fun onCleared() {
        sounds.release()
    }

    private fun emit(event: SystemEvent) {
        _events.update { it + event }
    }

    private fun playSfx(sfx: Sfx) {
        if (data.value.soundEnabled) sounds.play(sfx)
    }

    /** Se llama cuando la interfaz MUESTRA el evento: así el sonido coincide con la animación. */
    fun onEventShown(event: SystemEvent) {
        when (event) {
            is SystemEvent.Toast -> {
                playSfx(
                    when (event.kind) {
                        SystemEvent.ToastKind.MISION -> Sfx.MISSION
                        SystemEvent.ToastKind.LOGRO, SystemEvent.ToastKind.RECORD -> Sfx.ACHIEVEMENT
                        SystemEvent.ToastKind.EJERCICIO, SystemEvent.ToastKind.INFO -> Sfx.TASK
                    }
                )
                vibrate(longArrayOf(0, 40, 60, 40))
            }
            is SystemEvent.LevelUp -> {
                playSfx(if (event.rankChanged) Sfx.RANK_UP else Sfx.LEVEL_UP)
                vibrate(longArrayOf(0, 80, 80, 80, 80, 250))
            }
            is SystemEvent.DailyQuestComplete -> {
                playSfx(Sfx.QUEST_COMPLETE)
                vibrate(longArrayOf(0, 60, 60, 60, 60, 60, 60, 300))
            }
        }
    }

    fun setSoundEnabled(on: Boolean) = viewModelScope.launch {
        repo.update { it.copy(soundEnabled = on) }
        if (on) sounds.play(Sfx.MISSION)
    }

    fun setVibrationEnabled(on: Boolean) = viewModelScope.launch {
        repo.update { it.copy(vibrationEnabled = on) }
        if (on) vibrate(longArrayOf(0, 60))
    }

    fun consumeEvent(id: Long) = _events.update { list -> list.filterNot { it.id == id } }

    /** Suma XP y lanza la celebración de subida de nivel si corresponde. */
    private suspend fun addXp(amount: Int) {
        val before = Gamification.levelInfo(data.value.xp)
        repo.update { it.copy(xp = (it.xp + amount).coerceAtLeast(0)) }
        emitLevelUpIfNeeded(before)
    }

    private fun emitLevelUpIfNeeded(before: LevelInfo) {
        val after = Gamification.levelInfo(data.value.xp)
        if (after.level > before.level) emit(SystemEvent.LevelUp(before.level, after.level, after.rank, after.rank != before.rank))
    }

    /** Racha de días seguidos con la misión diaria completada (hasta ayer u hoy). */
    fun questStreak(claimed: Set<String> = data.value.questClaimed): Int {
        var day = LocalDate.now()
        if (day.toString() !in claimed) day = day.minusDays(1)
        var n = 0
        while (day.toString() in claimed) { n++; day = day.minusDays(1) }
        return n
    }

    private fun checkDailyQuest() {
        val d = data.value
        if (!d.profile.onboarded) return
        val today = LocalDate.now()
        val quest = PlayerSystem.dailyQuest(d, today)
        val pending = _events.value.any { it is SystemEvent.DailyQuestComplete }
        if (quest.objectives.isNotEmpty() && quest.allDone && today.toString() !in d.questClaimed && !pending) {
            emit(
                SystemEvent.DailyQuestComplete(
                    quest.number, quest.objectives.map { it.title }, quest.totalXp, PlayerSystem.QUEST_BONUS_XP,
                    questStreak(d.questClaimed + today.toString()),
                )
            )
        }
    }

    /** Reclama la recompensa extra de la misión diaria completa. */
    fun claimDailyQuest(event: SystemEvent.DailyQuestComplete) = viewModelScope.launch {
        consumeEvent(event.id)
        playSfx(Sfx.CLAIM)
        val key = LocalDate.now().toString()
        if (key in data.value.questClaimed) return@launch
        val before = Gamification.levelInfo(data.value.xp)
        repo.update { it.copy(questClaimed = (it.questClaimed + key).filter { d -> d >= LocalDate.now().minusDays(400).toString() }.toSet(), xp = it.xp + event.bonusXp) }
        emitLevelUpIfNeeded(before)
    }

    /** Registra el peso corporal de hoy y celebra si se alcanza la meta. */
    fun logWeight(kg: Double) = viewModelScope.launch {
        val p = data.value.profile
        val start = data.value.weightLog.firstOrNull()?.kg ?: p.bodyWeightKg
        repo.update { d ->
            d.copy(
                profile = d.profile.copy(bodyWeightKg = kg),
                weightLog = d.weightLog + com.fitrank.app.data.WeightEntry(System.currentTimeMillis(), kg),
            )
        }
        val target = p.targetWeightKg ?: return@launch
        val wasReached = p.bodyWeightKg?.let { reached(start, it, target) } ?: false
        if (!wasReached && reached(start, kg, target)) {
            emit(SystemEvent.Toast("¡Meta de peso alcanzada!", "Has llegado a ${formatKg(kg)}. ¡Define una nueva meta!", 100, "🎯", SystemEvent.ToastKind.LOGRO))
            addXp(100)
        } else {
            emit(SystemEvent.Toast("Peso registrado", "${formatKg(kg)} · meta ${formatKg(target)}", 0, "⚖️", SystemEvent.ToastKind.INFO))
        }
    }

    private fun reached(start: Double?, current: Double, target: Double): Boolean =
        if (start == null || start >= target) current <= target else current >= target

    // ---------------- Perfil y rutinas ----------------

    fun completeOnboarding(profile: UserProfile) = viewModelScope.launch {
        val p = profile.copy(onboarded = true)
        repo.update {
            it.copy(
                profile = p, routines = RoutineGenerator.generate(p),
                weightLog = p.bodyWeightKg?.let { kg -> listOf(com.fitrank.app.data.WeightEntry(System.currentTimeMillis(), kg)) } ?: emptyList(),
            )
        }
        emit(SystemEvent.Toast("Jugador registrado", "Tu plan está listo. ¡Completa tu primera misión!", 0, "⚡", SystemEvent.ToastKind.MISION))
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
        val wasDone = id in data.value.questChecks[key].orEmpty()
        val before = Gamification.levelInfo(data.value.xp)
        repo.update { d ->
            val current = d.questChecks[key].orEmpty()
            val updated = if (wasDone) current - id else current + id
            // Solo se guarda el historial de los últimos 60 días.
            val pruned = (d.questChecks + (key to updated)).filterKeys { it >= LocalDate.now().minusDays(60).toString() }
            d.copy(questChecks = pruned, xp = (d.xp + if (wasDone) -PlayerSystem.HABIT_XP else PlayerSystem.HABIT_XP).coerceAtLeast(0))
        }
        if (!wasDone) {
            val title = PlayerSystem.dailyQuest(data.value, LocalDate.now()).objectives.firstOrNull { it.id == id }?.title ?: "Objetivo"
            emit(SystemEvent.Toast("Objetivo completado", title, PlayerSystem.HABIT_XP, "✓", SystemEvent.ToastKind.MISION))
            emitLevelUpIfNeeded(before)
            checkDailyQuest()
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
        if (nowDone) {
            startRest(ex.restSec)
            val updated = _session.value?.exercises?.getOrNull(exIndex)
            if (updated != null && updated.sets.isNotEmpty() && updated.sets.all { it.done }) {
                val name = com.fitrank.app.data.ExerciseCatalog.get(updated.exerciseId)?.name ?: "Ejercicio"
                emit(SystemEvent.Toast("Ejercicio completado", "$name · ${updated.sets.size} series", updated.sets.size * 10, "⚔️", SystemEvent.ToastKind.EJERCICIO))
            }
        }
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
            val beforeInfo = Gamification.levelInfo(before.xp)
            _result.value = WorkoutResult(breakdown, beforeInfo, Gamification.levelInfo(data.value.xp), newAch)
            // Pop-ups que se muestran al cerrar el resumen del entreno.
            breakdown.newRecords.forEach { emit(SystemEvent.Toast("¡Nuevo récord personal!", it, 100, "📈", SystemEvent.ToastKind.RECORD)) }
            newAch.forEach { id ->
                Gamification.achievements.firstOrNull { it.id == id }?.let {
                    emit(SystemEvent.Toast("Logro desbloqueado: ${it.title}", it.description, 0, it.emoji, SystemEvent.ToastKind.LOGRO))
                }
            }
            if (PlayerSystem.dailyQuest(data.value, today).objectives.any { it.id == "workout" && it.done }) {
                emit(SystemEvent.Toast("Objetivo completado", "Entreno del día", breakdown.total, "✓", SystemEvent.ToastKind.MISION))
            }
            emitLevelUpIfNeeded(beforeInfo)
            checkDailyQuest()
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

    private fun vibrate(pattern: LongArray = longArrayOf(0, 300, 150, 300, 150, 500)) {
        if (!data.value.vibrationEnabled) return
        val ctx = getApplication<Application>()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        try {
            if (vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (_: Exception) { }
    }
}

fun formatKg(w: Double): String = if (w % 1.0 == 0.0) "${w.toInt()} kg" else "%.1f kg".format(w)

fun newRoutineExercise(id: String, profile: UserProfile) =
    RoutineExercise(id, profile.goal.sets, profile.goal.reps, profile.goal.restSec)
