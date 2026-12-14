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
import com.fitrank.app.data.SessionExercise
import com.fitrank.app.data.SessionSet
import com.fitrank.app.data.SetLog
import com.fitrank.app.data.WorkoutSession
import com.fitrank.app.data.NotificationSettings
import com.fitrank.app.notify.AppVisibility
import com.fitrank.app.notify.Notifier
import com.fitrank.app.notify.ReminderScheduler
import com.fitrank.app.notify.RestAlarm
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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class HealthState(
    val availability: com.fitrank.app.health.HealthAvailability? = null,
    val granted: Set<String> = emptySet(),
    val syncing: Boolean = false,
    val error: String? = null,
)

data class SocialUi(
    val busy: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    /** Jugador encontrado por código, pendiente de confirmar. */
    val preview: com.fitrank.app.data.PlayerCard? = null,
)

data class RestTimer(val totalSec: Int, val remainingSec: Int, val endAt: Long = 0)

data class WorkoutResult(
    val breakdown: XpBreakdown,
    val before: LevelInfo,
    val after: LevelInfo,
    val newAchievements: List<String>,
    val log: WorkoutLog? = null,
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

    private val ctx: Application get() = getApplication()
    private var persistJob: Job? = null

    init {
        // El widget se actualiza cuando cambian los datos (agrupando cambios seguidos).
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        viewModelScope.launch {
            data.drop(1).debounce(800).collect { com.fitrank.app.widget.WidgetUpdater.update(app) }
        }
        Notifier.ensureChannels(app)
        viewModelScope.launch { delay(1500); syncHealth() }
        ReminderScheduler.sync(app, data.value.notifications, data.value.profile.onboarded)
        // Recupera el entreno en curso si Android cerró la app (p. ej. durante un descanso).
        data.value.activeSession?.let { saved ->
            _session.value = saved
            if (saved.restEndAt > 0) runRestTicker(restored = true)
        }
    }

    /** Guarda el entreno en curso en disco (con un pequeño retraso para agrupar cambios seguidos). */
    private fun persistSession(immediate: Boolean = false) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            if (!immediate) delay(400)
            repo.update { it.copy(activeSession = _session.value) }
        }
    }

    private fun setSession(s: WorkoutSession?) {
        _session.value = s
        persistSession(immediate = s == null)
    }

    /** La interfaz avisa cuando la app pasa a primer o segundo plano. */
    fun onAppVisible(visible: Boolean) {
        AppVisibility.foreground = visible
        if (visible) {
            syncHealth()
            publishSocial()
            Notifier.cancelRest(ctx)
            // Si el descanso terminó mientras no mirabas, el contador se actualiza al volver.
            if (_session.value?.restEndAt ?: 0L > 0) runRestTicker()
        } else {
            persistSession(immediate = true)
            val s = _session.value
            if (s != null && s.restEndAt > System.currentTimeMillis() && data.value.notifications.restAlert) {
                Notifier.showRestCountdown(ctx, s.restEndAt, s.nextSetLabel())
            }
        }
    }

    // ---------------- Health Connect ----------------

    private val health: com.fitrank.app.health.HealthGateway by lazy { com.fitrank.app.health.HealthGateways.factory(ctx) }
    private val _health = MutableStateFlow(HealthState())
    val healthState: StateFlow<HealthState> = _health.asStateFlow()
    private val healthLock = kotlinx.coroutines.sync.Mutex()

    /** Vuelve a comprobar si Health Connect está instalado y qué permisos hay. */
    fun refreshHealth() = viewModelScope.launch {
        val availability = runCatching { health.availability() }.getOrDefault(com.fitrank.app.health.HealthAvailability.UNAVAILABLE)
        val granted = if (availability == com.fitrank.app.health.HealthAvailability.AVAILABLE) {
            runCatching { health.grantedPermissions() }.getOrDefault(emptySet())
        } else emptySet()
        _health.update { it.copy(availability = availability, granted = granted) }
    }

    /** Resultado del diálogo de permisos de Health Connect. */
    fun onHealthPermissionsResult(granted: Set<String>) = viewModelScope.launch {
        _health.update { it.copy(granted = granted, error = null) }
        if (granted.isEmpty()) {
            emit(SystemEvent.Toast("Health Connect", "No se concedió ningún permiso. Puedes intentarlo de nuevo cuando quieras.", 0, "❤️", SystemEvent.ToastKind.INFO))
            return@launch
        }
        val first = !data.value.health.enabled
        repo.update { it.copy(health = it.health.copy(enabled = true)) }
        syncHealth(force = true).join()
        if (first) emit(SystemEvent.Toast("Health Connect conectado", "Tus entrenos y tu peso se sincronizarán solos.", 0, "❤️", SystemEvent.ToastKind.MISION))
    }

    fun disconnectHealth() = viewModelScope.launch {
        repo.update { it.copy(health = it.health.copy(enabled = false)) }
    }

    /**
     * Envía a Health Connect los entrenos y pesos nuevos, importa pesos de otras apps
     * (báscula, Samsung Health, Google Fit…) y lee los pasos de hoy.
     */
    fun syncHealth(force: Boolean = false): Job = viewModelScope.launch {
        if (!com.fitrank.app.logic.HealthSync.shouldSync(data.value.health, System.currentTimeMillis(), force)) return@launch
        if (!healthLock.tryLock()) return@launch
        try {
            _health.update { it.copy(syncing = true) }
            if (runCatching { health.availability() }.getOrNull() != com.fitrank.app.health.HealthAvailability.AVAILABLE) {
                _health.update { it.copy(syncing = false, availability = runCatching { health.availability() }.getOrNull()) }
                return@launch
            }
            val granted = runCatching { health.grantedPermissions() }.getOrDefault(emptySet())
            _health.update { it.copy(availability = com.fitrank.app.health.HealthAvailability.AVAILABLE, granted = granted) }
            val P = com.fitrank.app.health.HealthPermissions
            val sync = com.fitrank.app.logic.HealthSync
            val now = System.currentTimeMillis()
            val today = LocalDate.now()
            var error: String? = null
            fun fail(e: Throwable) { if (error == null) error = e.message ?: e.javaClass.simpleName }

            // 1) Entrenos de FitRank -> Health Connect.
            val h0 = data.value.health
            var exportedLogs = h0.exportedLogsUntil
            if (P.WRITE_EXERCISE in granted) {
                val logs = data.value.logs.filter { it.dateMillis > h0.exportedLogsUntil }
                runCatching { health.writeWorkouts(sync.workoutsToExport(logs, h0.exportedLogsUntil)) }
                    .onSuccess { logs.maxOfOrNull { it.dateMillis }?.let { exportedLogs = maxOf(exportedLogs, it) } }
                    .onFailure(::fail)
            }
            // 2) Peso registrado en FitRank -> Health Connect.
            var exportedWeights = h0.exportedWeightsUntil
            if (P.WRITE_WEIGHT in granted) {
                val weights = sync.weightsToExport(data.value.weightLog, h0.exportedWeightsUntil)
                runCatching { health.writeWeights(weights) }
                    .onSuccess { weights.maxOfOrNull { it.dateMillis }?.let { exportedWeights = maxOf(exportedWeights, it) } }
                    .onFailure(::fail)
            }
            // 3) Peso de otras apps -> FitRank.
            var imported = emptyList<com.fitrank.app.data.WeightEntry>()
            if (P.READ_WEIGHT in granted) {
                runCatching { health.readWeights(sync.importSince(h0, now)) }
                    .onSuccess { imported = it }
                    .onFailure(::fail)
            }
            // 4) Pasos de hoy.
            var steps: Long? = null
            if (P.READ_STEPS in granted) {
                val start = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                runCatching { health.steps(start, now) }.onSuccess { steps = it }.onFailure(::fail)
            }

            val prevSteps = h0.steps.takeIf { h0.stepsDate == today.toString() } ?: 0L
            var added = emptyList<com.fitrank.app.data.WeightEntry>()
            repo.update { d ->
                val merged = sync.mergeWeights(d.weightLog, imported)
                added = merged - d.weightLog.toSet()
                val latest = merged.maxByOrNull { it.dateMillis }
                val profile = if (added.isNotEmpty() && latest != null && latest in added) d.profile.copy(bodyWeightKg = latest.kg) else d.profile
                d.copy(
                    profile = profile,
                    weightLog = merged,
                    health = d.health.copy(
                        lastSyncMillis = now,
                        exportedLogsUntil = maxOf(d.health.exportedLogsUntil, exportedLogs),
                        exportedWeightsUntil = maxOf(d.health.exportedWeightsUntil, exportedWeights),
                        importedWeightsUntil = if (P.READ_WEIGHT in granted && error == null) now else d.health.importedWeightsUntil,
                        stepsDate = if (steps != null) today.toString() else d.health.stepsDate,
                        steps = steps ?: d.health.steps,
                    ),
                )
            }
            _health.update { it.copy(syncing = false, error = error) }

            added.maxByOrNull { it.dateMillis }?.let { w ->
                emit(SystemEvent.Toast("Peso sincronizado", "${formatKg(w.kg)} · desde ${w.source ?: "Health Connect"}", 0, "⚖️", SystemEvent.ToastKind.INFO))
            }
            // Si hoy toca caminar y los pasos llegan a la meta, el hábito se completa solo.
            val s = steps
            if (s != null && s >= sync.STEP_GOAL && prevSteps < sync.STEP_GOAL) {
                val walk = PlayerSystem.dailyQuest(data.value, today).objectives.firstOrNull { it.id == "walk" }
                if (walk != null && !walk.done) toggleQuestHabit("walk")
            }
        } finally {
            _health.update { it.copy(syncing = false) }
            healthLock.unlock()
        }
    }

    // ---------------- Ranking con amigos ----------------

    private val social: com.fitrank.app.social.SocialBackend by lazy { com.fitrank.app.social.SocialBackends.factory(ctx) }
    val socialAvailable: Boolean get() = social.configured
    private val _social = MutableStateFlow(SocialUi())
    val socialUi: StateFlow<SocialUi> = _social.asStateFlow()
    private val socialLock = kotlinx.coroutines.sync.Mutex()

    private suspend fun <T> socialCall(refreshing: Boolean = false, block: suspend () -> T): T? {
        _social.update { if (refreshing) it.copy(refreshing = true, error = null) else it.copy(busy = true, error = null) }
        return try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            _social.update { it.copy(error = e.message ?: "Error inesperado") }
            null
        } finally {
            _social.update { if (refreshing) it.copy(refreshing = false) else it.copy(busy = false) }
        }
    }

    fun clearSocialError() = _social.update { it.copy(error = null) }

    /** Se une al ranking: cuenta anónima, código de amigo y ficha pública. */
    fun joinSocial(nickname: String) = viewModelScope.launch {
        val sync = com.fitrank.app.logic.Social
        sync.nicknameError(nickname)?.let { err -> _social.update { it.copy(error = err) }; return@launch }
        socialLock.lock()
        try {
            val ok = socialCall {
                val uid = social.signIn()
                val current = data.value.social
                val code = current.friendCode.takeIf { current.uid == uid } ?: social.claimCode(uid)
                repo.update { it.copy(social = it.social.copy(uid = uid, friendCode = code, nickname = sync.cleanNickname(nickname))) }
                social.publish(sync.myCard(data.value, LocalDate.now()).copy(uid = uid))
                repo.update { it.copy(social = it.social.copy(joined = true, lastPublishMillis = System.currentTimeMillis())) }
                true
            }
            if (ok == true) emit(SystemEvent.Toast("¡Ya estás en el ranking!", "Comparte tu código ${data.value.social.friendCode} con tus amigos", 0, "🏆", SystemEvent.ToastKind.MISION))
        } finally {
            socialLock.unlock()
        }
        if (data.value.social.joined) refreshFriends(force = true)
    }

    /** Sube tu nivel y tu XP de la semana (como mucho cada 10 minutos, salvo [force]). */
    fun publishSocial(force: Boolean = false): Job = viewModelScope.launch {
        val s = data.value.social
        if (!s.joined || s.uid == null || !social.configured) return@launch
        val now = System.currentTimeMillis()
        if (!force && s.lastPublishMillis != null && now - s.lastPublishMillis in 0 until com.fitrank.app.logic.Social.PUBLISH_THROTTLE_MS) return@launch
        if (!socialLock.tryLock()) return@launch
        try {
            runCatching {
                social.publish(com.fitrank.app.logic.Social.myCard(data.value, LocalDate.now()))
                repo.update { it.copy(social = it.social.copy(lastPublishMillis = now)) }
            }
        } finally {
            socialLock.unlock()
        }
    }

    /** Descarga la clasificación de tus amigos y avisa si alguien te ha adelantado. */
    fun refreshFriends(force: Boolean = false): Job = viewModelScope.launch {
        val s = data.value.social
        if (!s.joined || s.uid == null || !social.configured) return@launch
        val now = System.currentTimeMillis()
        if (!force && s.lastFetchMillis != null && now - s.lastFetchMillis in 0 until com.fitrank.app.logic.Social.FETCH_THROTTLE_MS) return@launch
        val friends = socialCall(refreshing = true) { social.friends(s.uid) } ?: return@launch
        val today = LocalDate.now()
        val me = com.fitrank.app.logic.Social.myCard(data.value, today)
        val passed = if (s.lastFetchMillis == null) emptyList() else com.fitrank.app.logic.Social.overtakenBy(me, s.friends, friends, today)
        repo.update { it.copy(social = it.social.copy(friends = friends, lastFetchMillis = now)) }
        passed.firstOrNull()?.let { f ->
            emit(SystemEvent.Toast("¡${f.nickname} te ha adelantado!", "Lleva ${f.weekXp} XP esta semana. ¡Entrena para recuperar el puesto!", 0, "⚔️", SystemEvent.ToastKind.INFO))
        }
    }

    /** Busca a un jugador por su código y lo deja en [SocialUi.preview] para confirmar. */
    fun lookupFriend(input: String) = viewModelScope.launch {
        val sync = com.fitrank.app.logic.Social
        val s = data.value.social
        val code = sync.normalizeCode(input)
        when {
            code == null -> _social.update { it.copy(error = "El código tiene 6 letras y números (sin O, I, 0 ni 1).") }
            code == s.friendCode -> _social.update { it.copy(error = "Ese es tu propio código 😄") }
            s.friends.any { it.code == code } -> _social.update { it.copy(error = "Ya sois amigos.") }
            s.friends.size >= sync.MAX_FRIENDS -> _social.update { it.copy(error = "Has llegado al máximo de ${sync.MAX_FRIENDS} amigos.") }
            else -> {
                val found = socialCall { social.findByCode(code) ?: throw com.fitrank.app.social.SocialException("No existe ningún jugador con el código $code.") }
                if (found != null) _social.update { it.copy(preview = found) }
            }
        }
    }

    fun cancelAddFriend() = _social.update { it.copy(preview = null) }

    fun confirmAddFriend() = viewModelScope.launch {
        val friend = _social.value.preview ?: return@launch
        val uid = data.value.social.uid ?: return@launch
        _social.update { it.copy(preview = null) }
        val ok = socialCall { social.addFriend(uid, friend.uid); true }
        if (ok == true) {
            repo.update { d -> d.copy(social = d.social.copy(friends = (d.social.friends.filterNot { it.uid == friend.uid } + friend))) }
            emit(SystemEvent.Toast("Amigo añadido", "${friend.nickname} ya está en tu clasificación", 0, "🤝", SystemEvent.ToastKind.INFO))
            refreshFriends(force = true)
        }
    }

    fun removeFriend(friendUid: String) = viewModelScope.launch {
        val uid = data.value.social.uid ?: return@launch
        val ok = socialCall { social.removeFriend(uid, friendUid); true }
        if (ok == true) repo.update { d -> d.copy(social = d.social.copy(friends = d.social.friends.filterNot { it.uid == friendUid })) }
    }

    fun renameSocial(nickname: String) = viewModelScope.launch {
        val sync = com.fitrank.app.logic.Social
        sync.nicknameError(nickname)?.let { err -> _social.update { it.copy(error = err) }; return@launch }
        val before = data.value.social.nickname
        repo.update { it.copy(social = it.social.copy(nickname = sync.cleanNickname(nickname))) }
        val ok = socialCall { social.publish(sync.myCard(data.value, LocalDate.now())); true }
        if (ok != true) repo.update { it.copy(social = it.social.copy(nickname = before)) }
    }

    /** Sale del ranking y borra del servidor todo lo tuyo (ficha, código, amistades y cuenta). */
    fun leaveSocial(): Job = viewModelScope.launch {
        val s = data.value.social
        if (s.uid != null && social.configured) {
            val ok = socialCall { social.deleteAccount(s.uid, s.friendCode); true }
            if (ok != true) return@launch
        }
        repo.update { it.copy(social = com.fitrank.app.data.SocialSettings(nickname = it.social.nickname)) }
        emit(SystemEvent.Toast("Has salido del ranking", "Tus datos se han borrado del servidor", 0, "🗑️", SystemEvent.ToastKind.INFO))
    }

    fun inviteIntent(): android.content.Intent? {
        val code = data.value.social.friendCode ?: return null
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
            .putExtra(android.content.Intent.EXTRA_TEXT, com.fitrank.app.logic.Social.inviteText(code))
        return android.content.Intent.createChooser(send, "Invitar a un amigo")
    }

    // ---------------- Notificaciones ----------------

    fun updateNotifications(transform: (NotificationSettings) -> NotificationSettings) = viewModelScope.launch {
        repo.update { it.copy(notifications = transform(it.notifications)) }
        ReminderScheduler.sync(ctx, data.value.notifications, data.value.profile.onboarded)
        if (!data.value.notifications.restAlert) {
            RestAlarm.cancel(ctx)
            Notifier.cancelRest(ctx)
        } else {
            scheduleRestAlarm()
        }
    }

    fun markNotificationPermissionAsked() = updateNotifications { it.copy(permissionAsked = true) }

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

    // ---------------- Copia de seguridad ----------------

    private val _importPreview = MutableStateFlow<com.fitrank.app.data.BackupFile?>(null)
    /** Copia leída que espera confirmación antes de reemplazar los datos. */
    val importPreview: StateFlow<com.fitrank.app.data.BackupFile?> = _importPreview.asStateFlow()

    private val _backupMessage = MutableStateFlow<String?>(null)
    /** Mensaje breve (éxito o error) para mostrar al usuario. */
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()
    fun clearBackupMessage() { _backupMessage.value = null }

    private val undoFile get() = java.io.File(ctx.filesDir, "fitrank.before_import.json")

    /** Escribe la copia en el archivo que eligió el usuario (Descargas, Drive, etc.). */
    fun exportBackup(uri: android.net.Uri) = viewModelScope.launch {
        try {
            val text = com.fitrank.app.data.Backup.encode(data.value)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } ?: error("sin acceso")
            }
            markBackedUp()
            _backupMessage.value = "✓ Copia guardada"
        } catch (e: Exception) {
            _backupMessage.value = "No se pudo guardar la copia"
        }
    }

    /** Prepara la copia como archivo para enviarla por Drive, correo, WhatsApp… */
    suspend fun backupShareIntent(): android.content.Intent? = try {
        val text = com.fitrank.app.data.Backup.encode(data.value)
        val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.fitrank.app.share.Sharing.cacheText(ctx, text, com.fitrank.app.data.Backup.fileName())
        }
        markBackedUp()
        com.fitrank.app.share.Sharing.fileShareIntent(uri, "application/json", "Copia de seguridad de FitRank")
    } catch (e: Exception) {
        _backupMessage.value = "No se pudo preparar la copia"; null
    }

    private suspend fun markBackedUp() = repo.update { it.copy(lastBackupMillis = System.currentTimeMillis()) }

    /** Lee una copia y la deja pendiente de confirmación. */
    fun readBackup(uri: android.net.Uri) = viewModelScope.launch {
        try {
            val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: error("sin acceso")
            }
            _importPreview.value = com.fitrank.app.data.Backup.decode(text)
        } catch (e: com.fitrank.app.data.BackupException) {
            _backupMessage.value = e.message
        } catch (e: Exception) {
            _backupMessage.value = "No se pudo abrir el archivo"
        }
    }

    fun cancelImport() { _importPreview.value = null }

    /** Reemplaza todos los datos por los de la copia (guardando antes los actuales para poder deshacer). */
    fun confirmImport() = viewModelScope.launch {
        val file = _importPreview.value ?: return@launch
        _importPreview.value = null
        cancelWorkout()
        persistJob?.cancel()
        val current = data.value
        if (current.profile.onboarded) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            undoFile.writeText(com.fitrank.app.data.Backup.encode(current))
        }
        repo.update { file.data.copy(lastBackupMillis = file.data.lastBackupMillis ?: file.exportedAt.takeIf { t -> t > 0 }) }
        ReminderScheduler.sync(ctx, data.value.notifications, data.value.profile.onboarded)
        emit(SystemEvent.Toast("Copia restaurada", "Nivel ${Gamification.levelInfo(data.value.xp).level} · ${data.value.logs.size} entrenos recuperados", 0, "💾", SystemEvent.ToastKind.INFO))
    }

    fun canUndoImport(): Boolean = undoFile.exists()

    /** Vuelve a los datos que había antes de la última restauración. */
    fun undoImport() = viewModelScope.launch {
        val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { undoFile.readText() }.getOrNull() } ?: return@launch
        val file = runCatching { com.fitrank.app.data.Backup.decode(text) }.getOrNull() ?: return@launch
        cancelWorkout()
        repo.update { file.data }
        undoFile.delete()
        ReminderScheduler.sync(ctx, data.value.notifications, data.value.profile.onboarded)
        _backupMessage.value = "Se han recuperado los datos anteriores"
    }

    // ---------------- Eventos y desafíos semanales ----------------

    /** Reclama la recompensa de un desafío semanal completado. */
    fun claimChallenge(id: String) = viewModelScope.launch {
        val today = LocalDate.now()
        val week = com.fitrank.app.logic.Events.weekId(today)
        val c = com.fitrank.app.logic.Events.challenges(data.value, today).firstOrNull { it.id == id } ?: return@launch
        if (!c.done || c.claimed) return@launch
        playSfx(Sfx.CLAIM)
        val before = Gamification.levelInfo(data.value.xp)
        var claimedNow = false
        repo.update {
            if ("$week:$id" in it.claimedChallenges) it
            else { claimedNow = true; it.copy(claimedChallenges = it.claimedChallenges + "$week:$id", xp = it.xp + c.xp) }
        }
        if (!claimedNow) return@launch
        emit(SystemEvent.Toast("Desafío completado", c.title, c.xp, c.emoji, SystemEvent.ToastKind.MISION))
        // Los 3 desafíos de la semana: bonus y título del evento.
        val all = com.fitrank.app.logic.Events.challenges(data.value, today)
        if (all.all { it.claimed }) {
            val event = com.fitrank.app.logic.Events.eventFor(today)
            val newTitle = event.title !in data.value.eventTitles
            // El bonus se marca como reclamado dentro de la misma escritura: aunque se pulse muy rápido, solo se da una vez.
            var granted = false
            repo.update {
                if ("$week:bonus" in it.claimedChallenges) it
                else {
                    granted = true
                    it.copy(
                        xp = it.xp + com.fitrank.app.logic.Events.WEEK_BONUS_XP, eventTitles = it.eventTitles + event.title,
                        claimedChallenges = it.claimedChallenges + "$week:bonus",
                    )
                }
            }
            if (granted) emit(SystemEvent.Toast(
                if (newTitle) "Título desbloqueado: ${event.title}" else "¡Semana dominada!",
                "${event.label}: todos los desafíos completados", com.fitrank.app.logic.Events.WEEK_BONUS_XP, "👑", SystemEvent.ToastKind.LOGRO,
            ))
        }
        emitLevelUpIfNeeded(before)
    }

    /** Elige el título que se muestra junto al nombre (null = el del rango actual). */
    fun setActiveTitle(title: String?) = viewModelScope.launch { repo.update { it.copy(activeTitle = title) } }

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
        syncHealth(force = true)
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
        ReminderScheduler.sync(ctx, data.value.notifications, onboarded = true)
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
        if (data.value.social.joined) leaveSocial().join()
        cancelWorkout()
        persistJob?.cancel()
        repo.update { AppData() }
        ReminderScheduler.sync(ctx, data.value.notifications, onboarded = false)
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
        setSession(WorkoutSession(
            routineName = routine.name,
            startMillis = System.currentTimeMillis(),
            exercises = routine.exercises.map { re -> sessionExercise(re.exerciseId, re.sets, re.reps, re.restSec) },
        ))
        _result.value = null
    }

    /** Crea el ejercicio del entreno con las series precargadas según la sobrecarga progresiva. */
    private fun sessionExercise(exerciseId: String, sets: Int, reps: Int, restSec: Int): SessionExercise {
        val info = com.fitrank.app.data.ExerciseCatalog.get(exerciseId)
            ?: return SessionExercise(exerciseId, restSec, List(sets) { SessionSet(reps, lastWeightFor(exerciseId, data.value.logs)) })
        val t = com.fitrank.app.logic.Progression.suggest(info, reps, sets, data.value.logs, data.value.profile)
        return SessionExercise(exerciseId, restSec, List(sets) { SessionSet(t.reps, t.weight) }, t)
    }

    fun startEmptyWorkout() {
        setSession(WorkoutSession("Entreno libre", System.currentTimeMillis(), emptyList()))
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

    private fun editSession(block: (WorkoutSession) -> WorkoutSession) {
        _session.update { it?.let(block) }
        persistSession()
    }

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
        editSession { s -> s.copy(exercises = s.exercises + sessionExercise(exerciseId, 3, reps, restSec)) }
    }

    fun removeExercise(exIndex: Int) = editSession { s -> s.copy(exercises = s.exercises.filterIndexed { i, _ -> i != exIndex }) }

    fun cancelWorkout() {
        skipRest()
        setSession(null)
    }

    fun finishWorkout() {
        val s = _session.value ?: return
        val sets = s.exercises.flatMap { e -> e.sets.filter { it.done }.map { SetLog(e.exerciseId, it.reps, it.weight) } }
        skipRest()
        persistJob?.cancel()
        _session.value = null
        if (sets.isEmpty()) { persistSession(immediate = true); return }
        viewModelScope.launch {
            val today = LocalDate.now()
            val before = data.value
            // Sobrecarga progresiva: XP extra por cada ejercicio en el que se cumplió la sugerencia.
            val overloads = s.exercises.filter { com.fitrank.app.logic.Progression.achieved(it) }
            val overloadXp = overloads.sumOf { com.fitrank.app.logic.Progression.bonusXp(it.target!!.kind) }
            val baseBreakdown = Gamification.xpForWorkout(sets, before.logs, before.profile.trainingDays.size, today)
            var breakdown = if (overloadXp == 0) baseBreakdown else baseBreakdown.copy(
                total = baseBreakdown.total + overloadXp,
                lines = baseBreakdown.lines + ("Sobrecarga progresiva ×${overloads.size}" to overloadXp),
            )
            // Evento de la semana: XP extra.
            val eventBonus = com.fitrank.app.logic.Events.workoutBonus(com.fitrank.app.logic.Events.eventFor(today), sets, breakdown)
            if (eventBonus != null) breakdown = breakdown.copy(total = breakdown.total + eventBonus.second, lines = breakdown.lines + eventBonus)
            val overloadNames = overloads.mapNotNull { com.fitrank.app.data.ExerciseCatalog.get(it.exerciseId)?.name }
            val log = WorkoutLog(
                id = UUID.randomUUID().toString(),
                dateMillis = System.currentTimeMillis(),
                routineName = s.routineName,
                durationSec = ((System.currentTimeMillis() - s.startMillis) / 1000).toInt(),
                sets = sets,
                xpEarned = breakdown.total,
                newRecords = breakdown.newRecords,
                overloads = overloadNames,
            )
            var newAch = emptyList<String>()
            repo.update { d ->
                val updated = d.copy(logs = d.logs + log, xp = d.xp + breakdown.total, activeSession = null)
                val unlocked = Gamification.computeUnlocked(updated, today)
                newAch = (unlocked - d.unlockedAchievements).toList()
                updated.copy(unlockedAchievements = d.unlockedAchievements + unlocked)
            }
            val beforeInfo = Gamification.levelInfo(before.xp)
            _result.value = WorkoutResult(breakdown, beforeInfo, Gamification.levelInfo(data.value.xp), newAch, log)
            // Pop-ups que se muestran al cerrar el resumen del entreno.
            overloads.forEach { e ->
                val t = e.target!!
                val name = com.fitrank.app.data.ExerciseCatalog.get(e.exerciseId)?.name ?: "Ejercicio"
                val (title, msg) = when (t.kind) {
                    com.fitrank.app.data.ProgressKind.UP_WEIGHT -> "¡Sobrecarga lograda!" to "$name · ${formatKg(t.weight)} × ${t.reps}"
                    com.fitrank.app.data.ProgressKind.UP_REPS -> "¡Más repeticiones!" to "$name · ${t.reps} por serie"
                    else -> "Peso dominado" to "$name · la próxima vez subes"
                }
                emit(SystemEvent.Toast(title, msg, com.fitrank.app.logic.Progression.bonusXp(t.kind), "⏫", SystemEvent.ToastKind.RECORD))
            }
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
            syncHealth(force = true)
            publishSocial(force = true)
        }
    }

    fun dismissResult() { _result.value = null }

    // ---------------- Temporizador de descanso ----------------

    fun startRest(seconds: Int) {
        if (seconds <= 0) { skipRest(); return }
        editSession { it.copy(restEndAt = System.currentTimeMillis() + seconds * 1000L, restTotalSec = seconds) }
        runRestTicker()
        scheduleRestAlarm()
    }

    /**
     * Cuenta atrás basada en la hora real (no en ticks), así no se desfasa si el teléfono
     * se duerme o la app pasa a segundo plano.
     */
    private fun runRestTicker(restored: Boolean = false) {
        restJob?.cancel()
        restJob = viewModelScope.launch {
            while (true) {
                val s = _session.value
                if (s == null || s.restEndAt <= 0) { _rest.value = null; break }
                val now = System.currentTimeMillis()
                val remainingMs = s.restEndAt - now
                if (remainingMs <= 0) {
                    _rest.value = null
                    editSession { it.copy(restEndAt = 0, restTotalSec = 0) }
                    // Un descanso que terminó hace rato (app cerrada) se descarta en silencio.
                    if (!(restored && remainingMs < -3000)) onRestFinished()
                    break
                }
                val remaining = ((remainingMs + 999) / 1000).toInt()
                if (_rest.value?.remainingSec != remaining || _rest.value?.endAt != s.restEndAt) {
                    _rest.value = RestTimer(s.restTotalSec.coerceAtLeast(remaining), remaining, s.restEndAt)
                }
                delay(200)
            }
        }
    }

    private fun onRestFinished() {
        // Con la app a la vista avisa la propia app; en segundo plano lo hace la notificación programada.
        if (AppVisibility.foreground || !data.value.notifications.restAlert) {
            RestAlarm.cancel(ctx)
            playSfx(Sfx.REST)
            vibrate()
        }
    }

    private fun scheduleRestAlarm() {
        val s = _session.value
        if (s == null || s.restEndAt <= System.currentTimeMillis() || !data.value.notifications.restAlert) {
            RestAlarm.cancel(ctx)
            return
        }
        val silent = !data.value.soundEnabled && !data.value.vibrationEnabled
        RestAlarm.schedule(ctx, s.restEndAt, s.nextSetLabel(), silent)
        if (!AppVisibility.foreground) Notifier.showRestCountdown(ctx, s.restEndAt, s.nextSetLabel())
    }

    fun addRestTime(seconds: Int) {
        val s = _session.value ?: return
        if (s.restEndAt <= 0) return
        val now = System.currentTimeMillis()
        val newEnd = (s.restEndAt + seconds * 1000L).coerceAtLeast(now + 1000)
        val newTotal = (s.restTotalSec + seconds).coerceAtLeast(1)
        editSession { it.copy(restEndAt = newEnd, restTotalSec = newTotal) }
        _rest.value = null
        runRestTicker()
        scheduleRestAlarm()
    }

    fun skipRest() {
        restJob?.cancel()
        _rest.value = null
        if ((_session.value?.restEndAt ?: 0L) > 0) editSession { it.copy(restEndAt = 0, restTotalSec = 0) }
        RestAlarm.cancel(ctx)
        Notifier.cancelRest(ctx)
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
