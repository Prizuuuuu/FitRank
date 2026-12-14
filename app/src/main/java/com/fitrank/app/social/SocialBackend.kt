package com.fitrank.app.social

import android.content.Context
import com.fitrank.app.BuildConfig
import com.fitrank.app.data.PlayerCard
import com.fitrank.app.logic.Social
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** Error con un mensaje para mostrar al usuario. */
class SocialException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Servidor del ranking con amigos. Es una interfaz para poder probarlo sin red. */
interface SocialBackend {
    /** false si la app se compiló sin la configuración de Firebase. */
    val configured: Boolean
    /** Inicia sesión anónima (sin correo ni contraseña) y devuelve el id del jugador. */
    suspend fun signIn(): String
    /** Reserva un código de amigo libre para [uid] y lo devuelve. */
    suspend fun claimCode(uid: String): String
    suspend fun publish(card: PlayerCard)
    suspend fun findByCode(code: String): PlayerCard?
    suspend fun addFriend(myUid: String, friendUid: String)
    suspend fun removeFriend(myUid: String, friendUid: String)
    suspend fun friends(myUid: String): List<PlayerCard>
    /** Borra la ficha, el código, las amistades y la cuenta anónima. */
    suspend fun deleteAccount(myUid: String, code: String?)
}

object SocialBackends {
    /** Se puede sustituir en las pruebas. */
    var factory: (Context) -> SocialBackend = { ctx -> FirebaseConfig.fromBuildConfig()?.let { FirebaseSocialBackend(ctx, it) } ?: NotConfigured }
}

object NotConfigured : SocialBackend {
    override val configured = false
    private fun no(): Nothing = throw SocialException("El ranking con amigos no está disponible en esta versión.")
    override suspend fun signIn() = no()
    override suspend fun claimCode(uid: String) = no()
    override suspend fun publish(card: PlayerCard) = no()
    override suspend fun findByCode(code: String) = no()
    override suspend fun addFriend(myUid: String, friendUid: String) = no()
    override suspend fun removeFriend(myUid: String, friendUid: String) = no()
    override suspend fun friends(myUid: String) = no()
    override suspend fun deleteAccount(myUid: String, code: String?) = no()
}

data class FirebaseConfig(
    val apiKey: String,
    val appId: String,
    val projectId: String,
    /** Solo para pruebas: host de los emuladores locales de Firebase. */
    val emulatorHost: String? = null,
    val firestorePort: Int = 8080,
    val authPort: Int = 9099,
) {
    companion object {
        fun fromBuildConfig(): FirebaseConfig? =
            if (BuildConfig.FIREBASE_API_KEY.isBlank() || BuildConfig.FIREBASE_APP_ID.isBlank() || BuildConfig.FIREBASE_PROJECT_ID.isBlank()) null
            else FirebaseConfig(BuildConfig.FIREBASE_API_KEY, BuildConfig.FIREBASE_APP_ID, BuildConfig.FIREBASE_PROJECT_ID)
    }
}

/**
 * Estructura en Firestore (ver firebase/firestore.rules):
 *  players/{uid}           ficha pública (PlayerCard)
 *  codes/{código}          { uid } para encontrar a alguien por su código
 *  friendships/{uidA_uidB} { members: [uidA, uidB] } (ordenados), amistad mutua
 */
class FirebaseSocialBackend(
    ctx: Context,
    private val config: FirebaseConfig,
    private val appName: String = APP_NAME,
) : SocialBackend {
    override val configured = true

    private val app: FirebaseApp by lazy {
        FirebaseApp.getApps(ctx).firstOrNull { it.name == appName } ?: FirebaseApp.initializeApp(
            ctx,
            FirebaseOptions.Builder().setApiKey(config.apiKey).setApplicationId(config.appId).setProjectId(config.projectId).build(),
            appName,
        )
    }
    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance(app).also { a -> config.emulatorHost?.let { a.useEmulator(it, config.authPort) } }
    }
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(app).also { d -> config.emulatorHost?.let { d.useEmulator(it, config.firestorePort) } }
    }

    private suspend fun <T> call(block: suspend () -> T): T = try {
        withTimeout(15_000) { block() }
    } catch (e: SocialException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        throw SocialException(
            when (e.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE, FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Sin conexión. Inténtalo de nuevo."
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> "El servidor rechazó la operación."
                else -> "Error del servidor (${e.code.name.lowercase()})."
            }, e,
        )
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        throw SocialException("Sin conexión. Inténtalo de nuevo.", e)
    } catch (e: Exception) {
        throw SocialException("No se pudo conectar: ${e.message ?: e.javaClass.simpleName}", e)
    }

    override suspend fun signIn(): String = call {
        auth.currentUser?.uid ?: auth.signInAnonymously().await().user?.uid ?: throw SocialException("No se pudo iniciar sesión.")
    }

    override suspend fun claimCode(uid: String): String = call {
        repeat(8) {
            val code = Social.generateCode()
            val ref = db.collection("codes").document(code)
            val ok = db.runTransaction { tx ->
                if (tx.get(ref).exists()) false else { tx.set(ref, mapOf("uid" to uid)); true }
            }.await()
            if (ok) return@call code
        }
        throw SocialException("No se pudo crear tu código. Inténtalo de nuevo.")
    }

    override suspend fun publish(card: PlayerCard) = call {
        db.collection("players").document(card.uid).set(
            mapOf(
                "nickname" to card.nickname, "level" to card.level, "rank" to card.rank, "totalXp" to card.totalXp,
                "weekId" to card.weekId, "weekXp" to card.weekXp, "streak" to card.streak, "title" to card.title,
                "code" to card.code, "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Unit
    }

    private fun DocumentSnapshot.toCard(): PlayerCard? = if (!exists()) null else PlayerCard(
        uid = id,
        nickname = getString("nickname").orEmpty(),
        level = (getLong("level") ?: 1).toInt(),
        rank = getString("rank") ?: "HIERRO",
        totalXp = (getLong("totalXp") ?: 0).toInt(),
        weekId = (getLong("weekId") ?: 0).toInt(),
        weekXp = (getLong("weekXp") ?: 0).toInt(),
        streak = (getLong("streak") ?: 0).toInt(),
        title = getString("title").orEmpty(),
        code = getString("code").orEmpty(),
        updatedAt = getTimestamp("updatedAt")?.toDate()?.time ?: 0,
    )

    override suspend fun findByCode(code: String): PlayerCard? = call {
        val uid = db.collection("codes").document(code).get().await().getString("uid") ?: return@call null
        db.collection("players").document(uid).get().await().toCard()
    }

    private fun pairId(a: String, b: String) = if (a < b) "${a}_$b" else "${b}_$a"

    override suspend fun addFriend(myUid: String, friendUid: String) = call {
        if (myUid == friendUid) throw SocialException("Ese es tu propio código 😄")
        val members = listOf(myUid, friendUid).sorted()
        db.collection("friendships").document(pairId(myUid, friendUid))
            .set(mapOf("members" to members, "createdAt" to FieldValue.serverTimestamp())).await()
        Unit
    }

    override suspend fun removeFriend(myUid: String, friendUid: String) = call {
        db.collection("friendships").document(pairId(myUid, friendUid)).delete().await()
        Unit
    }

    override suspend fun friends(myUid: String): List<PlayerCard> = call {
        val ids = db.collection("friendships").whereArrayContains("members", myUid).limit(Social.MAX_FRIENDS.toLong())
            .get().await().documents.mapNotNull { d -> (d.get("members") as? List<*>)?.map { it.toString() }?.firstOrNull { it != myUid } }
        coroutineScope {
            ids.distinct().map { id -> async { db.collection("players").document(id).get().await().toCard() } }.awaitAll().filterNotNull()
        }
    }

    override suspend fun deleteAccount(myUid: String, code: String?) = call {
        val friendships = db.collection("friendships").whereArrayContains("members", myUid).get().await().documents
        val batch = db.batch()
        friendships.forEach { batch.delete(it.reference) }
        batch.delete(db.collection("players").document(myUid))
        if (!code.isNullOrBlank()) batch.delete(db.collection("codes").document(code))
        batch.commit().await()
        runCatching { auth.currentUser?.delete()?.await() }
        auth.signOut()
    }

    companion object {
        const val APP_NAME = "fitrank-social"
    }
}
