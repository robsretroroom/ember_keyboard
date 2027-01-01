package app.hearth.ember

import org.junit.rules.ExternalResource

/**
 * Keeps a long test class quick. Robolectric 4.13 leaves a background thread of Android's behind after every test that saves a setting
 * ("queued-work-looper"), and each move of the test clock wakes all of them, so every test is slower than the one before.
 * After a test this takes away the clock's listeners that came with it. Nothing else changes, and nothing of it is in the app.
 *
 * In every test class that opens screens: `@get:Rule(order = -1) val quick = QuickClock()`. Copy the file into the app's tests, with the app's package.
 */
class QuickClock : ExternalResource() {
    private fun listeners() = runCatching {
        Class.forName("org.robolectric.shadows.ShadowPausedSystemClock").getDeclaredField("staticListeners").apply { isAccessible = true }.get(null) as MutableCollection<*>
    }.getOrNull()
    private var before: Set<Any?> = emptySet()

    override fun before() { before = listeners()?.toSet().orEmpty() }
    override fun after() { listeners()?.let { l -> l.removeAll(l.filter { it !in before }.toSet()) } }
}
