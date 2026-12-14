package com.fitrank.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/** Guarda todos los datos en un archivo JSON privado de la app (sin internet, sin cuentas). */
class Repository(context: Context) {

    private val file = File(context.filesDir, "fitrank.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val writeLock = Mutex()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData = try {
        if (file.exists()) json.decodeFromString(AppData.serializer(), file.readText()) else AppData()
    } catch (e: Exception) {
        // Si el archivo está corrupto, guarda una copia y empieza de cero.
        file.copyTo(File(file.parentFile, "fitrank.corrupt.json"), overwrite = true)
        AppData()
    }

    suspend fun update(transform: (AppData) -> AppData) {
        writeLock.withLock {
            val newData = transform(_data.value)
            _data.value = newData
            withContext(Dispatchers.IO) {
                val tmp = File(file.parentFile, "fitrank.json.tmp")
                tmp.writeText(json.encodeToString(AppData.serializer(), newData))
                tmp.renameTo(file)
            }
        }
    }
}
