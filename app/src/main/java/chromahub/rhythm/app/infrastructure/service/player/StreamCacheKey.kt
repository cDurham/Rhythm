/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.service.player

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Cache key for Subsonic and Jellyfin stream URLs. Their sign-in parameters change between plays
 * (Subsonic uses a new random salt each time), so the whole URL never matches a cached song.
 */
internal object StreamCacheKey {
    private val subsonicAuth = setOf("t", "s", "p")
    private val jellyfinAuth = setOf("ApiKey", "api_key", "PlaySessionId")
    private val quality = setOf("maxBitRate", "MaxStreamingBitrate")

    /** Returns null when [url] is not a Subsonic or Jellyfin stream. */
    fun forUrl(url: String): String? = keyWithout(emptySet(), url)

    /** Like [forUrl], but the same for every streaming quality of a song. */
    fun forAnyQuality(url: String): String? = keyWithout(quality, url)

    private fun keyWithout(alsoIgnored: Set<String>, url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        val path = parsed.encodedPath
        val changing = when {
            path.endsWith("/rest/stream.view") -> subsonicAuth
            path.contains("/Audio/") && path.endsWith("/universal") -> jellyfinAuth
            else -> return null
        }
        return parsed.newBuilder()
            .apply { (changing + alsoIgnored).forEach(::removeAllQueryParameters) }
            .build()
            .toString()
    }
}
