package com.fitrank.app

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.fitrank.app.data.PlayerCard
import com.fitrank.app.social.FirebaseConfig
import com.fitrank.app.social.FirebaseSocialBackend
import com.fitrank.app.social.SocialException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.net.Socket

/**
 * Prueba el código real de Firebase contra los emuladores locales (Auth + Firestore con las
 * reglas de firebase/firestore.rules). Se salta si no están en marcha:
 *   cd firebase && npx firebase emulators:start --only firestore,auth --project demo-fitrank
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@LooperMode(LooperMode.Mode.PAUSED)
class FirebaseEmulatorTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun emulatorsRunning() {
        val up = runCatching { Socket("127.0.0.1", 8080).close(); Socket("127.0.0.1", 9099).close() }.isSuccess
        assumeTrue("Emuladores de Firebase no disponibles", up)
    }

    /** Cada jugador es un "teléfono" distinto: su propia FirebaseApp con su sesión anónima. */
    private fun player(name: String) = FirebaseSocialBackend(app, FirebaseConfig("fake-api-key", "1:123:android:abc", "demo-fitrank", emulatorHost = "127.0.0.1"), appName = "t-$name-${System.nanoTime()}")

    private fun card(uid: String, code: String, nick: String, weekXp: Int) =
        PlayerCard(uid, nick, 12, "ORO", 20000, 202651, weekXp, 2, "El Imparable", code)

    @Test fun fullFlow() = runBlocking {
        val ana = player("ana"); val beto = player("beto")
        val anaUid = ana.signIn(); val betoUid = beto.signIn()
        assertNotEquals(anaUid, betoUid)
        assertEquals(anaUid, ana.signIn())   // la sesión se mantiene

        val anaCode = ana.claimCode(anaUid); val betoCode = beto.claimCode(betoUid)
        assertTrue(anaCode.matches(Regex("[A-HJ-NP-Z2-9]{6}")))
        ana.publish(card(anaUid, anaCode, "Ana", 300))
        beto.publish(card(betoUid, betoCode, "Beto", 450))

        val found = ana.findByCode(betoCode)!!
        assertEquals("Beto", found.nickname)
        assertEquals(450, found.weekXp)
        assertTrue(found.updatedAt > 0)
        assertNull(ana.findByCode("ZZZZZZ"))

        ana.addFriend(anaUid, betoUid)
        assertEquals(listOf("Beto"), ana.friends(anaUid).map { it.nickname })
        assertEquals(listOf("Ana"), beto.friends(betoUid).map { it.nickname })   // amistad mutua

        // Las reglas impiden publicar valores imposibles; el error llega con un mensaje legible.
        val e = runCatching { ana.publish(card(anaUid, anaCode, "Ana", 999_999)) }.exceptionOrNull()
        assertTrue(e is SocialException)

        beto.removeFriend(betoUid, anaUid)
        assertTrue(ana.friends(anaUid).isEmpty())

        ana.addFriend(anaUid, betoUid)
        ana.deleteAccount(anaUid, anaCode)
        assertNull(beto.findByCode(anaCode))
        assertTrue(beto.friends(betoUid).isEmpty())
    }
}
