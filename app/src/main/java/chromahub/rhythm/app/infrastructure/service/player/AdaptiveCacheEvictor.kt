/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import java.util.TreeSet

/**
 * Computes safe disk-cache budgets dynamically against remaining storage headroom,
 * preventing low-storage devices from hitting `ENOSPC` during cloud caching or preloading.
 */
object CacheStoragePolicy {

    const val DEFAULT_MAX_CACHE_BYTES: Long = 100L * 1024L * 1024L // 100 MB
    const val MIN_FLOOR_CACHE_BYTES: Long = 32L * 1024L * 1024L    // 32 MB
    const val LOW_STORAGE_THRESHOLD_BYTES: Long = 2L * 1024L * 1024L * 1024L // 2 GB free

    fun computeMaxCacheBytes(
        usableSpaceBytes: Long,
        configuredMaxBytes: Long = DEFAULT_MAX_CACHE_BYTES
    ): Long {
        if (usableSpaceBytes <= 0L) return MIN_FLOOR_CACHE_BYTES
        if (usableSpaceBytes >= LOW_STORAGE_THRESHOLD_BYTES) {
            return configuredMaxBytes.coerceAtLeast(MIN_FLOOR_CACHE_BYTES)
        }
        val fivePercentBudget = usableSpaceBytes / 20L
        return minOf(configuredMaxBytes, fivePercentBudget).coerceAtLeast(
            minOf(MIN_FLOOR_CACHE_BYTES, usableSpaceBytes / 4L).coerceAtLeast(4L * 1024L * 1024L)
        )
    }

    /**
     * Budget for a cache that may grow large: [configuredMaxBytes], but less if the cache would
     * leave under [LOW_STORAGE_THRESHOLD_BYTES] free. Space the cache already uses counts as its own.
     */
    fun computeLargeCacheBytes(usableSpaceBytes: Long, cacheSizeBytes: Long, configuredMaxBytes: Long): Long =
        minOf(configuredMaxBytes, cacheSizeBytes + usableSpaceBytes - LOW_STORAGE_THRESHOLD_BYTES)
            .coerceAtLeast(computeMaxCacheBytes(usableSpaceBytes, minOf(configuredMaxBytes, DEFAULT_MAX_CACHE_BYTES)))
}

/**
 * Evicts the least recently used audio first. The limit is read again on every write, so it follows
 * the user's setting and the free space on the device.
 */
@UnstableApi
class AdaptiveCacheEvictor(
    private val usableSpaceBytes: () -> Long,
    private val configuredMaxBytes: () -> Long
) : CacheEvictor {

    private val oldestFirst = TreeSet(compareBy<CacheSpan> { it.lastTouchTimestamp }.thenBy { it })
    private var sizeBytes = 0L
    private var initialized = false

    override fun requiresCacheSpanTouches(): Boolean = true

    override fun onCacheInitialized() {
        initialized = true
    }

    override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
        if (length != C.LENGTH_UNSET.toLong()) makeRoom(cache, length)
    }

    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        oldestFirst.add(span)
        sizeBytes += span.length
        makeRoom(cache, 0)
    }

    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        oldestFirst.remove(span)
        sizeBytes -= span.length
    }

    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        onSpanRemoved(cache, oldSpan)
        onSpanAdded(cache, newSpan)
    }

    private fun makeRoom(cache: Cache, neededBytes: Long) {
        // While the cache is still listing its files, sizeBytes is too low to work out the limit.
        if (!initialized) return
        while (oldestFirst.isNotEmpty() && sizeBytes + neededBytes > limitBytes()) {
            cache.removeSpan(oldestFirst.first())
        }
    }

    private fun limitBytes(): Long =
        CacheStoragePolicy.computeLargeCacheBytes(usableSpaceBytes(), sizeBytes, configuredMaxBytes())
}
