/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamCacheKeyTest {

    private fun subsonic(id: String, token: String, salt: String, extra: String = "") =
        "https://music.example.com/rest/stream.view?u=me&t=$token&s=$salt&v=1.16.1&c=Rhythm&f=json&id=$id$extra"

    private fun jellyfin(id: String, token: String) =
        "https://jf.example.com/Audio/$id/universal?UserId=u1&DeviceId=d1&ApiKey=$token&api_key=$token"

    @Test
    fun sameSong_keepsItsKeyWhenTheSignInChanges() {
        val key = StreamCacheKey.forUrl(subsonic("song1", "aaa", "111"))

        assertEquals(key, StreamCacheKey.forUrl(subsonic("song1", "bbb", "222")))
        assertFalse(key!!.contains("aaa") || key.contains("111"))
        assertEquals(StreamCacheKey.forUrl(jellyfin("i1", "aaa")), StreamCacheKey.forUrl(jellyfin("i1", "bbb")))
    }

    @Test
    fun otherSongQualityOrServer_getsItsOwnKey() {
        val key = StreamCacheKey.forUrl(subsonic("song1", "aaa", "111"))

        assertNotEquals(key, StreamCacheKey.forUrl(subsonic("song2", "aaa", "111")))
        assertNotEquals(key, StreamCacheKey.forUrl(subsonic("song1", "aaa", "111", "&maxBitRate=128")))
        assertNotEquals(key, StreamCacheKey.forUrl(subsonic("song1", "aaa", "111").replace("music.", "other.")))
    }

    @Test
    fun anyQuality_isTheSameForOneSongOnly() {
        val key = StreamCacheKey.forAnyQuality(subsonic("song1", "aaa", "111"))

        assertEquals(key, StreamCacheKey.forAnyQuality(subsonic("song1", "bbb", "222", "&maxBitRate=128")))
        assertNotEquals(key, StreamCacheKey.forAnyQuality(subsonic("song2", "aaa", "111")))
        assertEquals(
            StreamCacheKey.forAnyQuality(jellyfin("i1", "aaa")),
            StreamCacheKey.forAnyQuality(jellyfin("i1", "aaa") + "&MaxStreamingBitrate=128000")
        )
    }

    @Test
    fun aKey_isItsOwnKey() {
        val key = StreamCacheKey.forUrl(subsonic("song1", "aaa", "111"))!!

        assertEquals(key, StreamCacheKey.forUrl(key))
    }

    @Test
    fun otherUrls_areLeftAlone() {
        assertNull(StreamCacheKey.forUrl("https://radio.example.com/live?s=1&t=2"))
        assertNull(StreamCacheKey.forUrl("content://media/external/audio/media/1"))
    }
}
