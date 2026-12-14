package com.fitrank.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate

/** Archivo de copia de seguridad: los datos con una cabecera para reconocerlo. */
@Serializable
data class BackupFile(
    val app: String = APP_ID,
    val format: Int = FORMAT,
    val exportedAt: Long,
    val data: AppData,
) {
    companion object {
        const val APP_ID = "FitRank"
        const val FORMAT = 1
    }
}

class BackupException(message: String) : Exception(message)

object Backup {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    fun fileName(date: LocalDate = LocalDate.now()) = "fitrank_copia_$date.json"

    /** El entreno en curso no se guarda en la copia: es temporal. */
    fun encode(data: AppData, now: Long = System.currentTimeMillis()): String =
        json.encodeToString(BackupFile.serializer(), BackupFile(exportedAt = now, data = data.copy(activeSession = null, social = SocialSettings(nickname = data.social.nickname))))

    /** Lee una copia. Acepta también el archivo interno de la app (sin cabecera). */
    fun decode(text: String): BackupFile {
        if (text.isBlank()) throw BackupException("El archivo está vacío.")
        val root = try {
            json.parseToJsonElement(text).jsonObject
        } catch (e: Exception) {
            throw BackupException("El archivo no es una copia de FitRank (no es JSON válido).")
        }
        return try {
            if ("data" in root) {
                val file = json.decodeFromJsonElement(BackupFile.serializer(), root)
                if (file.app != BackupFile.APP_ID) throw BackupException("Esta copia no es de FitRank.")
                if (file.format > BackupFile.FORMAT) throw BackupException("La copia es de una versión más nueva de FitRank. Actualiza la app.")
                file
            } else if ("profile" in root || "logs" in root || "xp" in root) {
                BackupFile(exportedAt = 0, data = json.decodeFromJsonElement(AppData.serializer(), root))
            } else throw BackupException("El archivo no es una copia de FitRank.")
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            throw BackupException("La copia está dañada y no se puede leer.")
        }.let { it.copy(data = it.data.copy(activeSession = null)) }
    }
}
