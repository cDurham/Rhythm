/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.features.local.data.repository

import chromahub.rhythm.app.features.streaming.data.repository.DeezerArtistImageCache
import chromahub.rhythm.app.network.DeezerSearchResponse
import com.google.gson.Gson
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArtistImageMissTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a miss needs an answer from every enabled service`() {
        assertTrue(isConfirmedArtistImageMiss(deezerAnswered = true, ytMusicEnabled = false, ytMusicAnswered = false))
        assertTrue(isConfirmedArtistImageMiss(deezerAnswered = true, ytMusicEnabled = true, ytMusicAnswered = true))
        assertFalse(isConfirmedArtistImageMiss(deezerAnswered = true, ytMusicEnabled = true, ytMusicAnswered = false))
        assertFalse(isConfirmedArtistImageMiss(deezerAnswered = false, ytMusicEnabled = true, ytMusicAnswered = true))
        assertFalse(isConfirmedArtistImageMiss(deezerAnswered = false, ytMusicEnabled = false, ytMusicAnswered = false))
    }

    @Test
    fun `a Deezer rate limit is not read as an empty result`() {
        val rateLimited = """{"error":{"type":"Exception","message":"Quota limit exceeded","code":4}}"""
        val empty = """{"data":[],"total":0}"""

        assertNotNull(Gson().fromJson(rateLimited, DeezerSearchResponse::class.java).error)
        assertNull(Gson().fromJson(empty, DeezerSearchResponse::class.java).error)
    }

    @Test
    fun `a miss survives a restart, expires after a week and can be cleared`() {
        val day = 24L * 60 * 60 * 1000
        var now = 1_000L
        val file = File(folder.root, "misses.json")
        DeezerArtistImageCache(file, { now }).apply {
            put("nobody", null)
            flush()
        }

        now += 7 * day - 1
        assertNotNull(DeezerArtistImageCache(file, { now }).get("nobody"))
        now += 1
        assertNull(DeezerArtistImageCache(file, { now }).get("nobody"))

        now = 1_000L
        DeezerArtistImageCache(file, { now }).apply {
            assertNotNull(get("nobody"))
            clear()
            assertNull(get("nobody"))
        }
        assertNull(DeezerArtistImageCache(file, { now }).get("nobody"))
    }
}
