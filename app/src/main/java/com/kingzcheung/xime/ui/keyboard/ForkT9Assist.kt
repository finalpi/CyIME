package com.kingzcheung.xime.ui.keyboard

/**
 * Fork T9 input ergonomics helpers (isolated from upstream gesture files to minimize merge conflicts).
 */
internal object ForkT9Assist {
    /**
     * Reject stroke-filter gesture origins that conflict with navigation/action rails.
     *
     * - Non-T9 layouts keep upstream exclusion bounds verbatim (bottom row + lower-right delete area).
     * - T9 layout additionally excludes the left syllable/symbol rail (x < 22%) and the entire right
     *   action column (x >= 80%: delete / reset / 0-next / enter), addressing accidental stroke triggers
     *   when tapping or flicking near T9 side rails (upstream #1373).
     */
    fun shouldRejectStrokeOrigin(
        x: Float,
        y: Float,
        boxWidth: Float,
        boxHeight: Float,
        isT9: Boolean,
    ): Boolean {
        if (boxHeight > 0f && y >= boxHeight * 0.78f) return true
        if (isT9) {
            if (boxWidth > 0f && (x < boxWidth * 0.22f || x >= boxWidth * 0.80f)) return true
            return false
        }
        return boxWidth > 0f && x >= boxWidth * 0.84f && y >= boxHeight * 0.48f
    }
}
