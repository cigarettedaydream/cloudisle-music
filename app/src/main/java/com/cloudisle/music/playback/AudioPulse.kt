package com.cloudisle.music.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 读取当前播放音频会话的低频能量。没有录音权限/设备不支持时 level 保持 0，
 * UI 会退回到非常轻的呼吸效果。
 */
object AudioPulse {
    private const val CAPTURE_SIZE = 1024
    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private var visualizer: Visualizer? = null
    private var requestedSessionId: Int = -1
    private var attachedSessionId: Int = -1
    private var appContext: Context? = null
    private var smoothed = 0f

    fun attach(context: Context, sessionId: Int) {
        appContext = context.applicationContext
        if (sessionId > 0) requestedSessionId = sessionId
        if (sessionId <= 0) return
        if (!hasPermission(context)) return
        if (sessionId == attachedSessionId && visualizer != null) return
        release()
        runCatching {
            val v = Visualizer(sessionId)
            v.captureSize = CAPTURE_SIZE
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft == null || fft.isEmpty() || samplingRate <= 0) return
                        val binWidth = samplingRate.toFloat() / CAPTURE_SIZE
                        val maxBin = (180f / binWidth).toInt().coerceIn(2, fft.size - 1)
                        var sum = 0f
                        for (i in 0..maxBin) {
                            sum += (fft[i].toInt() and 0xff).toFloat()
                        }
                        val raw = (sum / ((maxBin + 1) * 255f)).coerceIn(0f, 1f)
                        // 低频有冲击时快速抬起，之后缓慢回落，做出节奏闪烁
                        smoothed = if (raw > smoothed) {
                            smoothed + (raw - smoothed) * 0.72f
                        } else {
                            smoothed + (raw - smoothed) * 0.14f
                        }
                        _level.value = smoothed.coerceIn(0f, 1f)
                    }
                },
                Visualizer.getMaxCaptureRate() / 2,
                false,
                true,
            )
            v.enabled = true
            visualizer = v
            attachedSessionId = sessionId
        }.onFailure {
            _level.value = 0f
        }
    }

    fun onPermissionGranted(context: Context) {
        val session = requestedSessionId
        if (session > 0) attach(context, session)
    }

    fun release() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        requestedSessionId = -1
        attachedSessionId = -1
        smoothed = 0f
        _level.value = 0f
    }

    private fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
}
