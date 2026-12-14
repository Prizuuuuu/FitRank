package com.fitrank.app

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.*
import com.fitrank.app.logic.Gamification
import com.fitrank.app.logic.Social
import com.fitrank.app.social.SocialBackend
import com.fitrank.app.social.SocialBackends
import com.fitrank.app.social.SocialException
import com.fitrank.app.social.NotConfigured
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/** Servidor simulado en memoria, con las mismas reglas básicas que Firestore. */
class FakeSocial(var offline: Boolean = false) : SocialBackend {
    override val configured = true
    val players = mutableMapOf<String, PlayerCard>()
    val codes = mutableMapOf<String, String>()
    val friendships = mutableSetOf<Set<String>>()
    var uid = "me"
    var publishes = 0
    private fun net() { if (offline) throw SocialException("Sin conexión. Inténtalo de nuevo.") }
    override suspend fun signIn(): String { net(); return uid }
    override suspend fun claimCode(uid: String): String { net(); val c = Social.generateCode(); codes[c] = uid; return c }
    override suspend fun publish(card: PlayerCard) { net(); publishes++; players[card.uid] = card.copy(updatedAt = System.currentTimeMillis()) }
    override suspend fun findByCode(code: String): PlayerCard? { net(); return codes[code]?.let { players[it] } }
    override suspend fun addFriend(myUid: String, friendUid: String) { net(); friendships += setOf(myUid, friendUid) }
    override suspend fun removeFriend(myUid: String, friendUid: String) { net(); friendships -= setOf(myUid, friendUid) }
    override suspend fun friends(myUid: String): List<PlayerCard> { net(); return friendships.filter { myUid in it }.mapNotNull { f -> players[(f - myUid).first()] } }
    override suspend fun deleteAccount(myUid: String, code: String?) { net(); players -= myUid; codes -= code.orEmpty(); friendships.removeAll { myUid in it } }

    fun addPlayer(uid: String, nick: String, weekXp: Int, today: LocalDate = LocalDate.now()): String {
        val code = Social.generateCode(Random(uid.hashCode()))
        codes[code] = uid
        players[uid] = PlayerCard(uid, nick, 10, "PLATA", 9000, Gamification.weekKey(today), weekXp, 1, "", code)
        return code
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SocialTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val today = LocalDate.now()
    private val now = System.currentTimeMillis()

    @After fun reset() { SocialBackends.factory = { NotConfigured } }

    private fun idle(cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 5000
        while (!cond() && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        assertTrue("condición no cumplida a tiempo", cond())
    }

    private fun data() = AppData(
        UserProfile(name = "Nico", trainingDays = setOf(1, 3, 5), onboarded = true), emptyList(),
        listOf(WorkoutLog("a", now - 60_000, "Push", 3000, listOf(SetLog("press_banca", 8, 60.0)), 300)), xp = 5000,
    )

    private fun vm(d: AppData, fake: SocialBackend): AppViewModel {
        SocialBackends.factory = { fake }
        File(app.filesDir, "fitrank.json").writeText(Json.encodeToString(AppData.serializer(), d))
        return AppViewModel(app)
    }

    @Test fun codes() {
        repeat(200) { assertNotNull(Social.normalizeCode(Social.generateCode())) }
        assertEquals("ABC234", Social.normalizeCode(" abc-234 "))
        assertNull(Social.normalizeCode("ABCO12"))   // O y 1 no existen
        assertNull(Social.normalizeCode("ABC23"))
        assertEquals("Ana Gym", Social.cleanNickname("  Ana    Gym  "))
        assertNotNull(Social.nicknameError(" a "))
        assertNull(Social.nicknameError("Ana"))
    }

    @Test fun leaderboardCountsOnlyThisWeek() {
        val me = PlayerCard("me", "Yo", totalXp = 500, weekId = Gamification.weekKey(today), weekXp = 300)
        val old = PlayerCard("old", "Antiguo", totalXp = 9000, weekId = Gamification.weekKey(today.minusWeeks(1)), weekXp = 900)
        val top = PlayerCard("top", "Top", totalXp = 100, weekId = Gamification.weekKey(today), weekXp = 400)
        val week = Social.leaderboard(me, listOf(old, top, me), Social.Mode.WEEK, today)
        assertEquals(listOf("top", "me", "old"), week.map { it.card.uid })
        assertEquals(listOf(400, 300, 0), week.map { it.score })
        assertEquals(listOf(1, 2, 3), week.map { it.position })
        assertTrue(week[1].isMe)
        assertEquals(listOf("old", "me", "top"), Social.leaderboard(me, listOf(old, top), Social.Mode.TOTAL, today).map { it.card.uid })
        // Te adelanta quien estaba por debajo y ahora está por encima.
        val passed = Social.overtakenBy(me, listOf(top.copy(weekXp = 200)), listOf(top), today)
        assertEquals(listOf("top"), passed.map { it.uid })
        assertTrue(Social.overtakenBy(me, listOf(top), listOf(top), today).isEmpty())
    }

    @Test fun joinAddFriendAndCompete() {
        val fake = FakeSocial()
        val anaCode = fake.addPlayer("ana", "Ana", 250)
        val v = vm(data(), fake)
        v.joinSocial("  Nico   Gym ")
        idle { v.data.value.social.joined && v.data.value.social.lastFetchMillis != null }
        val s = v.data.value.social
        assertEquals("me", s.uid)
        assertEquals("Nico Gym", s.nickname)
        assertEquals("me", fake.codes[s.friendCode])
        val published = fake.players["me"]!!
        assertEquals(300, published.weekXp)
        assertEquals(Gamification.levelInfo(5000).level, published.level)

        v.lookupFriend(anaCode.lowercase())
        idle { v.socialUi.value.preview != null }
        assertEquals("Ana", v.socialUi.value.preview!!.nickname)
        v.confirmAddFriend()
        idle { v.data.value.social.friends.any { it.uid == "ana" } }
        assertTrue(setOf("me", "ana") in fake.friendships)

        // Ana entrena y te adelanta: aviso al actualizar.
        fake.players["ana"] = fake.players["ana"]!!.copy(weekXp = 800)
        v.refreshFriends(force = true)
        idle { v.events.value.any { it is SystemEvent.Toast && it.title == "¡Ana te ha adelantado!" } }

        v.removeFriend("ana")
        idle { v.data.value.social.friends.isEmpty() }
        assertTrue(fake.friendships.isEmpty())
    }

    @Test fun lookupErrors() {
        val fake = FakeSocial()
        val v = vm(data(), fake)
        v.joinSocial("Nico"); idle { v.data.value.social.joined }
        v.lookupFriend("abc"); idle { v.socialUi.value.error?.contains("6 letras") == true }
        v.lookupFriend(v.data.value.social.friendCode!!); idle { v.socialUi.value.error?.contains("propio") == true }
        v.lookupFriend("ZZZZZZ"); idle { v.socialUi.value.error?.contains("No existe") == true }
        assertNull(v.socialUi.value.preview)
    }

    @Test fun offlineJoinShowsErrorAndRetries() {
        val fake = FakeSocial(offline = true)
        val v = vm(data(), fake)
        v.joinSocial("Nico"); idle { v.socialUi.value.error?.contains("Sin conexión") == true && !v.socialUi.value.busy }
        assertFalse(v.data.value.social.joined)
        fake.offline = false
        v.joinSocial("Nico"); idle { v.data.value.social.joined }
        assertNull(v.socialUi.value.error)
    }

    @Test fun workoutPublishesRightAway() {
        val fake = FakeSocial()
        val v = vm(data(), fake)
        v.joinSocial("Nico"); idle { v.data.value.social.joined }
        val before = fake.publishes
        v.startWorkout(Routine("r", "Push", emptySet(), listOf(RoutineExercise("press_banca", 3, 8, 90))))
        v.toggleSetDone(0, 0)
        v.finishWorkout()
        idle { fake.publishes > before && fake.players["me"]!!.weekXp > 300 }
    }

    @Test fun leaveDeletesEverythingAndResetAlsoLeaves() {
        val fake = FakeSocial()
        fake.addPlayer("ana", "Ana", 100)
        val v = vm(data(), fake)
        v.joinSocial("Nico"); idle { v.data.value.social.joined }
        fake.friendships += setOf("me", "ana")
        v.leaveSocial(); idle { !v.data.value.social.joined }
        assertNull(fake.players["me"]); assertTrue(fake.codes.values.none { it == "me" }); assertTrue(fake.friendships.isEmpty())
        assertEquals("Nico", v.data.value.social.nickname)   // el apodo se recuerda para volver

        v.joinSocial("Nico"); idle { v.data.value.social.joined }
        v.resetAll(); idle { v.data.value == AppData() }
        assertNull(fake.players["me"])
    }

    @Test fun backupDoesNotCarryTheAccount() {
        val d = data().copy(social = SocialSettings(joined = true, uid = "me", nickname = "Nico", friendCode = "ABC234", friends = listOf(PlayerCard("x"))))
        val restored = Backup.decode(Backup.encode(d)).data
        assertEquals(SocialSettings(nickname = "Nico"), restored.social)
    }

    @Test fun notConfiguredHidesTheFeature() {
        val v = vm(data(), NotConfigured)
        assertFalse(v.socialAvailable)
        v.publishSocial(force = true); v.refreshFriends(force = true)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(v.data.value.social.joined)
    }
}
