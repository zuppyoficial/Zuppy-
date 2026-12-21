package com.example.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import java.io.File

data class RecordedVoiceClip(
    val dataUrl: String,
    val durationSec: Long
)

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(): Result<Unit> = runCatching {
        stopAndDiscard()
        val file = File(context.cacheDir, "zuppy_voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(16_000)
            setAudioEncodingBitRate(24_000)
            setMaxDuration(30_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        outputFile = file
        startedAtMs = System.currentTimeMillis()
    }

    fun stopAndEncode(): Result<RecordedVoiceClip> = runCatching {
        val mr = recorder ?: error("Gravação não iniciada.")
        val file = outputFile ?: error("Arquivo de áudio ausente.")
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceIn(1L, 30L)
        runCatching { mr.stop() }
        runCatching { mr.release() }
        recorder = null
        outputFile = null

        val bytes = file.readBytes()
        runCatching { file.delete() }
        if (bytes.isEmpty()) error("Não foi possível capturar áudio.")
        if (bytes.size > 140_000) error("Áudio muito grande. Grave até 30 segundos.")

        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val dataUrl = "data:audio/mp4;base64,$b64"
        if (dataUrl.length > 200_000) error("Áudio excedeu o limite suportado.")
        RecordedVoiceClip(dataUrl = dataUrl, durationSec = durationSec)
    }

    fun stopAndDiscard() {
        recorder?.let { mr ->
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        recorder = null
        outputFile?.let { runCatching { it.delete() } }
        outputFile = null
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var tempFile: File? = null

    fun playDataUrl(
        dataUrl: String,
        onError: (String) -> Unit,
        onComplete: () -> Unit
    ) {
        stop()
        runCatching {
            val commaIdx = dataUrl.indexOf(',')
            val header = if (commaIdx >= 0) dataUrl.substring(0, commaIdx) else ""
            val rawBase64 = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
            val ext = when {
                header.contains("webm") -> "webm"
                header.contains("ogg") -> "ogg"
                else -> "m4a"
            }
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            val file = File(context.cacheDir, "zuppy_play_${System.currentTimeMillis()}.$ext")
            file.writeBytes(bytes)
            tempFile = file

            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError("Não foi possível reproduzir este áudio.")
                    true
                }
                prepare()
                start()
            }
        }.onFailure {
            stop()
            onError("Formato de áudio indisponível neste aparelho.")
        }
    }

    fun stop() {
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        tempFile?.let { runCatching { it.delete() } }
        tempFile = null
    }
}
