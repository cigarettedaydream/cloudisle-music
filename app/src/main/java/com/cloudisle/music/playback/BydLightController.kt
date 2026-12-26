package com.cloudisle.music.playback

import android.content.Context
import android.util.Base64
import android.util.Log
import com.cloudisle.music.adb.AdbKeys
import com.cloudisle.music.adb.LocalAdb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * 通过车机本机 adbd 驱动氛围灯。车机原厂音乐律动开启时会覆盖灯光，因此这里走 shell 的
 * BYDAutoDeviceManager（与 ADB 调试 helper 相同的身份），配合 AudioPulse 做 App 自己的亮度律动。
 */
object BydLightController {
    private const val TAG = "CloudIsleLight"
    private const val PREFS = "cloudisle_byd_light"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOST = "host"
    private const val KEY_PORT = "port"
    private const val KEY_COLOR = "color"
    private const val KEY_MODE = "mode"
    private const val KEY_FOLLOW = "follow_lyric_color"
    private const val HELPER_PATH = "/data/local/tmp/cloudisle-light.dex"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _status = MutableStateFlow("未启用")
    val status: StateFlow<String> = _status.asStateFlow()
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()
    private val _mode = MutableStateFlow(1)
    val mode: StateFlow<Int> = _mode.asStateFlow()

    @Volatile private var host = "127.0.0.1"
    @Volatile private var port = 5555
    @Volatile private var color = 1
    private var job: Job? = null
    @Volatile private var followLyrics = true
    @Volatile private var accentArgb: Int? = null
    @Volatile private var smoothedBrightness = 1f
    private var debugWrites = 0

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        host = p.getString(KEY_HOST, "127.0.0.1")?.ifBlank { "127.0.0.1" } ?: "127.0.0.1"
        port = p.getInt(KEY_PORT, 5555).coerceIn(1, 65535)
        color = p.getInt(KEY_COLOR, 1).coerceIn(1, 127)
        _mode.value = p.getInt(KEY_MODE, 1).coerceIn(0, 1)
        followLyrics = p.getBoolean(KEY_FOLLOW, true)
        _enabled.value = p.getBoolean(KEY_ENABLED, false)
        if (_mode.value == 0) _status.value = "车机原生律动（不依赖 ADB）"
        if (_enabled.value && _mode.value == 1) start(context.applicationContext)
    }

    fun host(): String = host
    fun port(): Int = port
    fun color(): Int = color
    fun followLyrics(): Boolean = followLyrics

    fun setFollowLyrics(context: Context, follow: Boolean) {
        followLyrics = follow
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_FOLLOW, follow).apply()
    }

    /** Called by NowPlayingScreen with the same accent color used to animate the lyrics. */
    fun setAccentColor(argb: Int) { accentArgb = argb }

    fun setConfig(context: Context, host: String, port: Int, color: Int) {
        this.host = host.trim().ifBlank { "127.0.0.1" }
        this.port = port.coerceIn(1, 65535)
        this.color = color.coerceIn(1, 127)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_HOST, this.host).putInt(KEY_PORT, this.port).putInt(KEY_COLOR, this.color).apply()
    }

    fun setMode(context: Context, mode: Int) {
        _mode.value = mode.coerceIn(0, 1)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_MODE, _mode.value).apply()
        if (_mode.value == 0) {
            setEnabled(context, false)
            _status.value = "车机原生律动（不依赖 ADB）"
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        _enabled.value = enabled
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) start(context.applicationContext) else stop()
    }

    fun reconnect(context: Context) {
        if (!_enabled.value) return
        stop()
        _status.value = "正在重连…"
        start(context.applicationContext)
    }

    private fun start(context: Context) {
        if (job?.isActive == true) return
        job = scope.launch { runLoop(context) }
    }

    private fun stop() {
        job?.cancel()
        job = null
        _status.value = if (_enabled.value) "正在重连…" else "已关闭"
    }

    private suspend fun runLoop(context: Context) {
        smoothedBrightness = 0.5f
        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            if (!_enabled.value) { delay(500); continue }
            var adb: LocalAdb? = null
            var shell: LocalAdb.InteractiveShell? = null
            try {
                _status.value = "连接中…"
                adb = LocalAdb(AdbKeys.load(context), host, port)
                when (adb.connect(mayAsk = true)) {
                    LocalAdb.Access.READY -> Unit
                    LocalAdb.Access.NOT_APPROVED -> { _status.value = "等待车机授权"; delay(3000); continue }
                    LocalAdb.Access.UNSUPPORTED -> { _status.value = "不支持此 ADB 模式"; delay(5000); continue }
                    LocalAdb.Access.UNREACHABLE -> { _status.value = "ADB 不可达，重试中…"; delay(2500); continue }
                }
                val asset = context.assets.open("byd_light_worker.dex").use { it.readBytes() }
                val b64 = Base64.encodeToString(asset, Base64.NO_WRAP)
                // shell() 和 openShell() 要用各自独立的 LocalAdb，不能混在同一条连接上。
                val pushClient = LocalAdb(AdbKeys.load(context), host, port)
                val push = try {
                    if (pushClient.connect(mayAsk = false) != LocalAdb.Access.READY) null else pushClient.shell(
                        "base64 -d > $HELPER_PATH <<'CLOUDISLE'\n$b64\nCLOUDISLE\necho PUSHED",
                        5_000,
                    )
                } finally { pushClient.close() }
                if (push?.contains("PUSHED") != true) throw IOException("helper push failed: $push")
                adb.close()
                adb = LocalAdb(AdbKeys.load(context), host, port)
                if (adb.connect(mayAsk = false) != LocalAdb.Access.READY) throw IOException("interactive reconnect failed")
                shell = adb.openShell("CLASSPATH=$HELPER_PATH app_process /system/bin CloudIsleLightWorker")
                    ?: throw IOException("open shell failed")
                val pong = shell.exchangeBounded("ping", 5_000)
                if (pong == null || !pong.contains("PONG")) throw IOException("worker not ready: $pong")
                _status.value = "已连接"
                Log.i(TAG, "ADB light worker connected")
                while (kotlinx.coroutines.currentCoroutineContext().isActive && _enabled.value) {
                    val bands = AudioPulse.bands.value
                    val drive = if (bands.isEmpty()) 0f else bands.average().toFloat().coerceIn(0f, 1f)
                    // 跟沉浸式 5 个光点共用同一份 AudioPulse.bands；S 曲线推向同色相色表两端。
                    val t = ((drive - 0.60f) / 0.30f).coerceIn(0f, 1f)
                    val contrast = t * t * (3f - 2f * t)
                    val position = ((contrast - 0.25f) / 0.5f).coerceIn(0f, 1f)
                    val smoothing = if (position > smoothedBrightness) 0.80f else 0.45f
                    smoothedBrightness += (position - smoothedBrightness) * smoothing
                    val baseColor = if (followLyrics) {
                        accentArgb ?: BydColorPalette.rgbAt(color)
                    } else BydColorPalette.rgbAt(color)
                    val lightColor = BydColorPalette.nearestAtLuminancePosition(baseColor, smoothedBrightness)
                    val response = shell.exchangeBounded("set $lightColor 6 3", 1_500)
                    if (response == null || !response.contains("OK")) throw IOException("light write failed: $response")
                    debugWrites++
                    if (debugWrites % 10 == 0) Log.i(TAG, "light dots=${"%.2f".format(drive)} pos=${"%.2f".format(smoothedBrightness)} color=$lightColor")
                    delay(200)
                }
                shell.close()
                adb.close()
            } catch (t: Throwable) {
                runCatching { shell?.close() }
                runCatching { adb?.close() }
                Log.w(TAG, "light loop error: $t")
                _status.value = "连接断开，正在重连…"
                delay(1500)
            }
        }
    }
}
