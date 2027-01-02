/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import chromahub.rhythm.app.shared.data.model.AppSettings
import java.io.File

/**
 * Standard singleton cache manager for Media3 ExoPlayer caching.
 * Caches streamed music tracks locally to reduce latency, save bandwidth, and prevent buffering.
 */
@OptIn(UnstableApi::class)
object AudioCacheManager {
    /** The player never reads the tags at the very end of some MP3s, so those bytes are never cached. */
    private const val UNREAD_TAIL_BYTES = 4096L

    private var simpleCache: SimpleCache? = null

    @Synchronized
    fun getCache(context: Context): SimpleCache {
        if (simpleCache == null) {
            val settings = AppSettings.getInstance(context)
            val databaseProvider = StandaloneDatabaseProvider(context)
            // Not in cacheDir, where Android and CacheManager delete files behind the cache's back.
            val cacheDir = File(context.noBackupFilesDir, "audio_cache")
            val oldCacheDir = File(context.cacheDir, "audio_cache")
            if (oldCacheDir.exists()) SimpleCache.delete(oldCacheDir, databaseProvider)
            val evictor = AdaptiveCacheEvictor(
                usableSpaceBytes = { context.noBackupFilesDir.usableSpace },
                configuredMaxBytes = { settings.streamCacheMb.value * 1024L * 1024L }
            )
            simpleCache = SimpleCache(cacheDir, evictor, databaseProvider)
        }
        return simpleCache!!
    }

    /**
     * The streams that are cached from start to end, as cache keys by [StreamCacheKey.forAnyQuality].
     * A key is also a URL that plays from the cache with no connection.
     */
    fun getCompleteStreams(context: Context): Map<String, String> {
        val cache = getCache(context)
        return cache.keys.filter { key ->
            val length = ContentMetadata.getContentLength(cache.getContentMetadata(key))
            length != C.LENGTH_UNSET.toLong() && cache.getCachedLength(key, 0, length) >= length - UNREAD_TAIL_BYTES
        }.mapNotNull { key -> StreamCacheKey.forAnyQuality(key)?.let { it to key } }.toMap()
    }

    @Synchronized
    fun evict(key: String) {
        try {
            simpleCache?.removeResource(key)
        } catch (e: Exception) {
        }
    }

    @Synchronized
    fun evict(uri: android.net.Uri) {
        evict(uri.toString())
    }
}
