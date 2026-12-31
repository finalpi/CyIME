package com.kingzcheung.xime.ui.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

/**
 * Fork T9 performance helpers: isolate recomposition-heavy measurements from [T9KeyboardLayout].
 */
internal object ForkT9Perf {
    /**
     * Memoize the reference "shuang" text measurement for the T9 left rail so fast digit taps
     * never re-run Compose text layout when geometry and font settings are unchanged.
     */
    @Composable
    fun rememberRailSymbolFontSize(
        baseFontSizeSp: Float,
        availableTextWidthPx: Float,
        fontScale: Float,
        density: Float,
    ): Float {
        val textMeasurer = rememberTextMeasurer()
        val fontFamily = AppFonts.candidateFontFamily
        return remember(baseFontSizeSp, availableTextWidthPx, fontScale, density, fontFamily) {
            val sample = textMeasurer.measure(
                "shuang",
                TextStyle(fontSize = baseFontSizeSp.sp, fontFamily = fontFamily),
                maxLines = 1,
                softWrap = false,
            )
            baseFontSizeSp * minOf(1f, availableTextWidthPx / sample.size.width.coerceAtLeast(1))
        }
    }

    /** Stable LazyColumn item key for T9 left rail entries to prevent full item recreation per tap. */
    fun railItemKey(showCandidates: Boolean, index: Int, item: String): String =
        if (showCandidates) "py:$index:$item" else "sym:$index:$item"
}
