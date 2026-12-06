package com.cloudisle.music.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.database.StandaloneDatabaseProvider
import java.io.File

/**
 * 播放缓存：已经播放过的歌曲写入本地缓存，播放时优先命中缓存。
 * 同时提供 prefetch()，由 PlayerController 在当前歌曲开始播放后预热下一首。
 */
class MediaCache(context: Context) {
    companion object {
        private const val QUERY_LENGTH = 1L shl 40
    }

    private val cacheDir = File(context.cacheDir, "cloudisle_media")
    private val databaseProvider = StandaloneDatabaseProvider(context)
    private val cachePrefs = context.getSharedPreferences("cloudisle_cache", Context.MODE_PRIVATE)

    @Volatile
    var autoClearLimitBytes: Long = cachePrefs.getLong(
        "max_bytes",
        2L * 1024 * 1024 * 1024,
    )
        private set

    @Volatile
    private var cache: SimpleCache = createCache()

    @Volatile
    private var cacheFactory: CacheDataSource.Factory = createFactory(cache)

    private fun createCache(): SimpleCache = SimpleCache(
        cacheDir,
        LeastRecentlyUsedCacheEvictor(autoClearLimitBytes),
        databaseProvider,
    )

    private fun createFactory(cache: SimpleCache): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(NcmDataSourceFactory().resolvingFactory())
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    val dataSourceFactory: DataSource.Factory
        get() = cacheFactory

    fun cacheSizeBytes(): Long = runCatching { cache.cacheSpace }.getOrDefault(0L)

    fun cachedBytes(songId: Long): Long {
        val uri = Uri.parse("cloudisle://track/$songId")
        return runCatching {
            cache.getCachedBytes(uri.toString(), 0L, QUERY_LENGTH)
        }.getOrDefault(0L)
    }

    fun isCached(songId: Long): Boolean {
        val key = Uri.parse("cloudisle://track/$songId").toString()
        return runCatching {
            val length = ContentMetadata.getContentLength(cache.getContentMetadata(key))
            length > 0L && cache.isCached(key, 0L, length)
        }.getOrDefault(false)
    }

    fun updateCacheLimit(bytes: Long) {
        val safe = bytes.coerceIn(256L * 1024 * 1024, 8L * 1024 * 1024 * 1024)
        autoClearLimitBytes = safe
        cachePrefs.edit().putLong("max_bytes", safe).apply()
        // 新的上限在下次启动创建 SimpleCache 时生效，避免播放中释放缓存。
    }

    @Synchronized
    fun clear(): Boolean {
        val oldCache = cache
        return runCatching {
            // release 失败说明缓存正被播放占用，此时绝不能另建一个同目录实例
            oldCache.release()
            SimpleCache.delete(cacheDir, databaseProvider)
            cache = createCache()
            cacheFactory = createFactory(cache)
            true
        }.getOrElse { false }
    }

    fun prefetch(
        songId: Long,
        onProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
    ): Boolean {
        val uri = Uri.parse("cloudisle://track/$songId")
        if (cache.isCached(uri.toString(), 0L, QUERY_LENGTH)) {
            Log.d("CloudIsleCache", "already cached $songId")
            return true
        }
        Log.d("CloudIsleCache", "prefetch start $songId")
        val dataSource = cacheFactory.createDataSource()
        val spec = DataSpec(uri)
        val listener = object : CacheWriter.ProgressListener {
            override fun onProgress(
                requestLength: Long,
                bytesDownloaded: Long,
                totalLength: Long,
            ) {
                onProgress?.invoke(bytesDownloaded, totalLength)
            }
        }
        CacheWriter(dataSource, spec, ByteArray(256 * 1024), listener).cache()
        // CacheWriter 正常返回表示已经读到文件末尾；部分服务端不返回 Content-Length，
        // 不能用 isCached 判断完整，否则会误报失败并反复重下。
        val complete = true
        Log.d("CloudIsleCache", "prefetch done $songId complete=$complete bytes=${cache.getCachedBytes(uri.toString(), 0L, QUERY_LENGTH)}")
        return complete
    }

    fun removeCached(songId: Long): Boolean {
        val uri = Uri.parse("cloudisle://track/$songId")
        return runCatching {
            cache.removeResource(uri.toString())
            true
        }.getOrDefault(false)
    }
}
