package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Single-instance audio preview helper used inside the Add/Edit medicine wizard
 * so sounds never overlap when previewing.
 */
object SoundPreviewPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var stopJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    fun play(
        context: Context,
        uri: Uri?,
        volumePercent: Int,
        gradualVolume: Boolean,
        onCompleted: () -> Unit = {},
    ) {
        stop()
        val resolved = uri ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                if (resolved.scheme == "file" && resolved.path != null) {
                    setDataSource(File(resolved.path!!).absolutePath)
                } else {
                    setDataSource(context, resolved)
                }
                isLooping = false
                prepare()
                val target = (volumePercent.coerceIn(10, 100) / 100f)
                val startVol = if (gradualVolume) target * 0.2f else target
                setVolume(startVol, startVol)
                setOnCompletionListener {
                    stop()
                    onCompleted()
                }
                start()
            }
            mediaPlayer = mp
            stopJob = scope.launch {
                val target = (volumePercent.coerceIn(10, 100) / 100f)
                if (gradualVolume) {
                    for (step in 1..10) {
                        delay(450L)
                        val v = (target * 0.2f) + (target * 0.8f * (step / 10f))
                        runCatching { mediaPlayer?.setVolume(v, v) }
                    }
                } else {
                    delay(6_000L)
                }
                stop()
                onCompleted()
            }
        }.onFailure {
            stop()
            onCompleted()
        }
    }

    fun stop() {
        stopJob?.cancel()
        stopJob = null
        mediaPlayer?.let {
            runCatching { if (it.isPlaying) it.stop() }
            runCatching { it.release() }
        }
        mediaPlayer = null
    }
}

fun Context.triggerVibrationLoop(vibrate: Boolean): Vibrator? {
    if (!vibrate) return null
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return null
    if (!vibrator.hasVibrator()) return null
    val pattern = longArrayOf(0, 600, 450, 600, 900)
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
    }
    return vibrator
}
