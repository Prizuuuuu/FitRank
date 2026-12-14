package com.fitrank.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** Efectos de sonido del juego (generados con tools/generate_sounds.py). */
enum class Sfx(val res: Int) {
    MISSION(R.raw.sfx_mission),
    TASK(R.raw.sfx_task),
    ACHIEVEMENT(R.raw.sfx_achievement),
    QUEST_COMPLETE(R.raw.sfx_quest_complete),
    LEVEL_UP(R.raw.sfx_level_up),
    RANK_UP(R.raw.sfx_rank_up),
    CLAIM(R.raw.sfx_claim),
    REST(R.raw.sfx_rest),
}

/**
 * Reproduce efectos cortos con SoundPool. Usa el canal de "juego/notificación de la app",
 * así que respeta el volumen multimedia del teléfono.
 */
class SoundPlayer(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = mutableMapOf<Sfx, Int>()
    private val loaded = mutableSetOf<Int>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        Sfx.entries.forEach { ids[it] = pool.load(context, it.res, 1) }
    }

    fun play(sfx: Sfx, volume: Float = 0.9f) {
        val id = ids[sfx] ?: return
        if (id in loaded) pool.play(id, volume, volume, 1, 0, 1f)
    }

    fun release() = pool.release()
}
