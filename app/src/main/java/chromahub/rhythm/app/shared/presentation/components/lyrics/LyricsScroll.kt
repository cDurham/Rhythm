/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.util.Log
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp

internal const val LYRIC_ANCHOR_FRACTION = 1f / 3f

private fun LazyListState.anchorPx(): Int =
    (layoutInfo.viewportSize.height * LYRIC_ANCHOR_FRACTION).toInt()

private fun LazyListState.scrollOffsetForAnchor(anchor: Int): Int = -anchor

private data class FollowState(val target: Int, val targetVisible: Boolean, val delta: Float)

private fun LazyListState.followState(target: Int, shouldFollow: Boolean): FollowState? {
    val total = layoutInfo.totalItemsCount
    if (target < 0 || total == 0 || !shouldFollow) return null
    val boundedTarget = target.coerceIn(0, total - 1)

    val anchor = anchorPx()
    val visible = layoutInfo.visibleItemsInfo
    val targetInfo = visible.firstOrNull { it.index == boundedTarget }
    val delta = if (targetInfo != null) {
        (targetInfo.offset - anchor).toFloat()
    } else {
        val averageHeight = if (visible.isEmpty()) 140f
        else visible.sumOf { it.size }.toFloat() / visible.size
        val first = visible.firstOrNull()
        val estimate = if (first == null) {
            (boundedTarget - firstVisibleItemIndex) * averageHeight
        } else {
            first.offset + (boundedTarget - first.index) * averageHeight
        }
        estimate - anchor
    }
    return FollowState(boundedTarget, targetInfo != null, delta)
}

internal suspend fun LazyListState.followLyricsAnchor(
    targetIndex: () -> Int,
    timeToNextLineMs: () -> Long,
    shouldFollow: () -> Boolean,
    noAnimation: () -> Boolean
) {
    var lastFrameNs = 0L
    var lastLoggedTarget = -1

    // A pending frame redraws the whole window, so none is requested until something moves again.
    suspend fun awaitChange() {
        val settled = followState(targetIndex(), shouldFollow())
        snapshotFlow { followState(targetIndex(), shouldFollow()) }.first { it != settled }
        lastFrameNs = 0L
    }

    while (true) {
        val frameNs = withFrameNanos { it }
        val dtMs = if (lastFrameNs == 0L) 16.0
        else ((frameNs - lastFrameNs) / 1_000_000.0).coerceIn(1.0, 64.0)
        lastFrameNs = frameNs

        val state = followState(targetIndex(), shouldFollow())
        if (state == null) {
            awaitChange()
            continue
        }

        if (state.target != lastLoggedTarget) {
            Log.d(
                "LyricsScroll",
                "follow target=${state.target} first=$firstVisibleItemIndex " +
                    "pace=${timeToNextLineMs()} items=${layoutInfo.totalItemsCount}"
            )
            lastLoggedTarget = state.target
        }

        val delta = state.delta
        if (noAnimation()) {
            if (!state.targetVisible || abs(delta) > 1f) {
                scrollToItem(state.target, scrollOffsetForAnchor(anchorPx()))
            }
            awaitChange()
            continue
        }

        if (abs(delta) <= 0.5f) {
            awaitChange()
            continue
        }

        val paceMs = timeToNextLineMs().coerceIn(60L, 4_000L)
        val tauMs = (paceMs * 0.30).coerceIn(45.0, 220.0)
        val fraction = 1.0 - exp(-dtMs / tauMs)
        var step = (delta * fraction).toFloat()

        val maxStep = (dtMs * maxOf(2.5, abs(delta) / 350.0)).toFloat()
        step = step.coerceIn(-maxStep, maxStep)
        if (abs(step) > abs(delta)) step = delta

        // The first lines sit above the anchor and can never reach it.
        if (scrollBy(step) == 0f) awaitChange()
    }
}
