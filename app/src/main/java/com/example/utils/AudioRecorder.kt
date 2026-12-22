package com.example.utils

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

class AudioRecorder(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null

    /** True sirf tab jab recording asal me shuru ho gayi ho. */
    @Suppress("DEPRECATION")
    fun startRecording(outputFile: File): Boolean {
        if (mediaRecorder != null) return false
        var recorder: MediaRecorder? = null
        return try {
            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            currentOutputFile = outputFile
            true
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Failed to start recording", e)
            try { recorder?.release() } catch (_: Exception) { }
            mediaRecorder = null
            currentOutputFile = null
            if (outputFile.exists()) outputFile.delete()
            false
        }
    }

    /** Stop fail ho (bahut chhoti recording) to corrupt file delete karke null. */
    fun stopRecording(): File? {
        val recorder = mediaRecorder ?: return null
        val file = currentOutputFile
        mediaRecorder = null
        currentOutputFile = null
        return try {
            recorder.stop()
            recorder.release()
            file
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Failed to stop recording (perhaps too short snippet)", e)
            try { recorder.release() } catch (_: Exception) { }
            if (file != null && file.exists()) file.delete()
            null
        }
    }

    fun cancelRecording() {
        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            try { recorder.stop() } catch (_: Exception) { }
            try { recorder.release() } catch (_: Exception) { }
        }
        currentOutputFile?.let { if (it.exists()) it.delete() }
        currentOutputFile = null
    }

    fun getMaxAmplitude(): Int {
        return try {
            mediaRecorder?.maxAmplitude ?: 0
        } catch (e: Exception) {
            0
        }
    }
}
