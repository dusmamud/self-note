package com.example.utils

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentPath = MutableStateFlow<String?>(null)
    val currentPath: StateFlow<String?> = _currentPath

    private val _currentProgress = MutableStateFlow(0f)
    val currentProgress: StateFlow<Float> = _currentProgress

    private var onCompleteCallback: (() -> Unit)? = null

    fun play(filePath: String, onComplete: () -> Unit = {}) {
        onCompleteCallback = onComplete
        
        if (_currentPath.value == filePath && mediaPlayer != null) {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    pause()
                } else {
                    start()
                }
            }
            return
        }

        stop()

        try {
            _currentPath.value = filePath
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    _isPlaying.value = false
                    _currentProgress.value = 0f
                    stopProgressTracker()
                    onCompleteCallback?.invoke()
                }
                start()
            }
            _isPlaying.value = true
            startProgressTracker()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Failed to play audio path: $filePath", e)
            stop()
        }
    }

    private fun start() {
        mediaPlayer?.start()
        _isPlaying.value = true
        startProgressTracker()
    }

    fun pause() {
        mediaPlayer?.pause()
        _isPlaying.value = false
        stopProgressTracker()
    }

    fun stop() {
        mediaPlayer?.apply {
            try {
                if (isPlaying) {
                    stop()
                }
            } catch (e: Exception) {
                // Ignore state errors on stop
            }
            release()
        }
        mediaPlayer = null
        _isPlaying.value = false
        _currentProgress.value = 0f
        _currentPath.value = null
        stopProgressTracker()
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressJob = scope.launch {
            while (isActive) {
                mediaPlayer?.let { player ->
                    try {
                        if (player.isPlaying && player.duration > 0) {
                            _currentProgress.value = player.currentPosition.toFloat() / player.duration
                        }
                    } catch (e: Exception) {
                        // ignore state exceptions
                    }
                }
                delay(100)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }
}
