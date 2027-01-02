package app.hearth.ember

import kotlin.math.abs

/**
 * Tells a direction that was already held when Ember opened from a new one. The press belongs to the app underneath, so
 * Ember leaves it alone until everything has been let go once. Android doesn't say what is held when a keyboard opens:
 * its own repeats of an old press are a sure sign, and so nearly is a direction in the first moment.
 */
class HeldBefore {
    private var openedAt = -JUST_OPENED
    /** Something was pressed or let go since Ember opened: from then on every press is a new one. */
    private var settled = true
    private var old = false

    fun opened(now: Long) { openedAt = now; settled = false; old = false }

    /** Android repeats a direction whose first press Ember never saw. */
    fun oldRepeat() { if (!settled) { settled = true; old = true } }

    /** Whether this event still belongs to a press from before. */
    fun ignores(pressed: Boolean, released: Boolean, now: Long): Boolean {
        if (released) { settled = true; old = false }
        else if (pressed && !settled) { settled = true; old = now - openedAt < JUST_OPENED }
        return old
    }

    companion object {
        const val JUST_OPENED = 300L
        /** Sticks and triggers this close to 0 are at rest: no app takes that for a press. */
        private const val REST = 0.2f
        fun atRest(vararg axes: Float) = axes.all { abs(it) < REST }
    }
}
