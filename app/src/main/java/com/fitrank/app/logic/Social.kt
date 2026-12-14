package com.fitrank.app.logic

import com.fitrank.app.data.AppData
import com.fitrank.app.data.PlayerCard
import java.time.LocalDate
import kotlin.random.Random

/** Fila de la clasificación con amigos. */
data class FriendRow(val card: PlayerCard, val score: Int, val isMe: Boolean, val position: Int)

/** Reglas del ranking con amigos (sin Android ni red, para poder probarlas). */
object Social {
    /** Sin I, O, 0 ni 1 para que el código no se confunda al dictarlo. */
    const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 6
    const val MAX_FRIENDS = 50
    const val PUBLISH_THROTTLE_MS = 10 * 60_000L
    const val FETCH_THROTTLE_MS = 2 * 60_000L
    const val PLAY_URL = "https://play.google.com/store/apps/details?id=io.github.prizuuuuu.fitrank"

    enum class Mode(val label: String) { WEEK("Esta semana"), TOTAL("Total") }

    fun generateCode(rnd: Random = Random.Default): String =
        (1..CODE_LENGTH).map { CODE_ALPHABET[rnd.nextInt(CODE_ALPHABET.length)] }.joinToString("")

    /** Acepta "abc-123", " ABC 123 "…; devuelve null si no puede ser un código válido. */
    fun normalizeCode(input: String): String? {
        val c = input.uppercase().filter { it.isLetterOrDigit() }
        return c.takeIf { it.length == CODE_LENGTH && it.all { ch -> ch in CODE_ALPHABET } }
    }

    fun cleanNickname(input: String): String = input.trim().replace(Regex("\\s+"), " ").take(20)

    fun nicknameError(input: String): String? {
        val n = cleanNickname(input)
        return when {
            n.length < 2 -> "Mínimo 2 caracteres"
            n.any { it.isISOControl() } -> "Caracteres no válidos"
            else -> null
        }
    }

    fun weekXp(data: AppData, today: LocalDate): Int {
        val key = Gamification.weekKey(today)
        return data.logs.filter { Gamification.weekKey(it.localDate()) == key }.sumOf { it.xpEarned }
    }

    /** Ficha pública con los datos actuales del jugador. */
    fun myCard(data: AppData, today: LocalDate): PlayerCard {
        val info = Gamification.levelInfo(data.xp)
        return PlayerCard(
            uid = data.social.uid.orEmpty(),
            nickname = data.social.nickname,
            level = info.level,
            rank = info.rank.name,
            totalXp = data.xp,
            weekId = Gamification.weekKey(today),
            weekXp = weekXp(data, today),
            streak = Gamification.weeklyStreak(data.logs, data.profile.trainingDays.size, today),
            title = Titles.active(data).take(40),
            code = data.social.friendCode.orEmpty(),
        )
    }

    /** XP semanal que cuenta: la de un amigo que no ha abierto la app esta semana es 0. */
    fun score(card: PlayerCard, mode: Mode, today: LocalDate): Int = when (mode) {
        Mode.WEEK -> if (card.weekId == Gamification.weekKey(today)) card.weekXp else 0
        Mode.TOTAL -> card.totalXp
    }

    fun leaderboard(me: PlayerCard, friends: List<PlayerCard>, mode: Mode, today: LocalDate): List<FriendRow> {
        val all = (friends.filter { it.uid != me.uid } + me).map { it to score(it, mode, today) }
        // A igual puntuación, gana quien tenga más XP total; el jugador queda delante en empate total.
        val sorted = all.sortedWith(
            compareByDescending<Pair<PlayerCard, Int>> { it.second }
                .thenByDescending { it.first.totalXp }
                .thenByDescending { it.first.uid == me.uid }
                .thenBy { it.first.nickname.lowercase() }
        )
        return sorted.mapIndexed { i, (c, s) -> FriendRow(c, s, c.uid == me.uid, i + 1) }
    }

    /** Amigos que te han adelantado esta semana desde la última vez (para avisarte). */
    fun overtakenBy(me: PlayerCard, before: List<PlayerCard>, after: List<PlayerCard>, today: LocalDate): List<PlayerCard> {
        val mine = score(me, Mode.WEEK, today)
        if (mine == 0) return emptyList()
        val wasBehind = before.filter { score(it, Mode.WEEK, today) <= mine }.map { it.uid }.toSet()
        return after.filter { it.uid in wasBehind && score(it, Mode.WEEK, today) > mine }
    }

    fun inviteText(code: String): String =
        "¡Compite conmigo en FitRank! 💪 Añádeme como amigo con mi código $code y veamos quién gana más XP esta semana.\n$PLAY_URL"

    fun rankOf(card: PlayerCard): Rank = Rank.entries.firstOrNull { it.name == card.rank } ?: Rank.HIERRO
}
