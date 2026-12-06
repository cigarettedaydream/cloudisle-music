package com.cloudisle.music.playback

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import com.cloudisle.music.AppGraph
import com.cloudisle.music.data.PlaybackQualityInfo
import com.cloudisle.music.data.Quality
import kotlinx.coroutines.runBlocking
import java.io.IOException

/**
 * 播放队列里保存的是 cloudisle://track/{songId}，真正打开音频时才向 API 换取临时地址。
 * 这样切换音质、临时地址过期、后台切歌都不会拿到旧 URL。
 */
class NcmDataSourceFactory : DataSource.Factory {
    private val httpFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("Mozilla/5.0 (Linux; Android 14) CloudIsle/1.0")
        .setDefaultRequestProperties(
            mapOf(
                "Referer" to "https://music.163.com/",
                "Accept" to "*/*",
            )
        )
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(30_000)

    override fun createDataSource(): DataSource {
        return ResolvingDataSource(httpFactory.createDataSource()) { dataSpec ->
            resolve(dataSpec)
        }
    }

    fun resolvingFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(httpFactory) { dataSpec -> resolve(dataSpec) }
    }

    private fun resolve(dataSpec: DataSpec): DataSpec {
        val songId = dataSpec.uri.lastPathSegment?.toLongOrNull()
            ?: throw IOException("无效的歌曲地址")
        val container = AppGraph.container
        val requested = container.playbackQuality()
        val levels = when (requested) {
            Quality.HIGHEST -> Quality.levelsHighToLow
            Quality.LOWEST -> Quality.levelsLowToHigh
            else -> (listOf(requested) + Quality.levelsHighToLow).distinct()
        }
        var info: com.cloudisle.music.data.SongUrl? = null
        var lastTrial = false
        for (level in levels) {
            val result = runBlocking {
                container.api.songUrl(container.baseUrl, container.cookie, songId, level)
            }
            lastTrial = result.trial
            if (result.playable) {
                info = result
                break
            }
        }
        val playable = info
        val url = playable?.url
        if (playable == null || url.isNullOrBlank()) {
            throw IOException(
                if (lastTrial) "当前账号只能试听这首歌，请登录有权限的账号"
                else "当前账号无法获取播放地址，请检查会员权限或切换音质"
            )
        }
        container.reportActualQuality(PlaybackQualityInfo(
            songId = songId,
            requestedLevel = requested,
            actualLevel = playable.level,
            br = playable.br,
            type = playable.type,
            size = playable.size,
            trial = playable.trial,
        ))
        return dataSpec.withUri(Uri.parse(url))
    }
}
