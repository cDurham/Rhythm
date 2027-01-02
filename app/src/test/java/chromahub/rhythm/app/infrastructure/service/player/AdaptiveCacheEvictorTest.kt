/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheSpan
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

@OptIn(UnstableApi::class)
class AdaptiveCacheEvictorTest {
    private val mb = 1024L * 1024L
    private var limitMb = 100L
    private val evicted = mutableListOf<String>()
    private val evictor = AdaptiveCacheEvictor({ 50_000 * mb }, { limitMb * mb })
    private val cache: Cache = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Cache::class.java)) { self, method, args ->
        if (method.name == "removeSpan") {
            val span = args[0] as CacheSpan
            evicted += span.key
            evictor.onSpanRemoved(self as Cache, span)
        }
        null
    } as Cache

    private fun span(key: String, playedAt: Long) = CacheSpan(key, 0, 40 * mb, playedAt, File(key))

    @Test
    fun theSongPlayedLongestAgo_goesFirst() {
        evictor.onCacheInitialized()
        evictor.onSpanAdded(cache, span("a", 1))
        evictor.onSpanAdded(cache, span("b", 2))
        evictor.onSpanTouched(cache, span("a", 1), span("a", 3))
        evictor.onSpanAdded(cache, span("c", 4))

        assertEquals(listOf("b"), evicted)
    }

    @Test
    fun aLowerLimit_appliesOnTheNextWrite() {
        evictor.onCacheInitialized()
        evictor.onSpanAdded(cache, span("a", 1))
        evictor.onSpanAdded(cache, span("b", 2))
        limitMb = 50
        evictor.onStartFile(cache, "c", 0, 5 * mb)

        assertEquals(listOf("a"), evicted)
    }

    @Test
    fun nothingIsEvicted_whileTheCacheListsItsFiles() {
        listOf("a", "b", "c").forEachIndexed { i, key -> evictor.onSpanAdded(cache, span(key, i.toLong())) }

        assertEquals(emptyList<String>(), evicted)
    }
}
