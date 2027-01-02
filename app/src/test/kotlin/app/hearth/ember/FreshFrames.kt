package app.hearth.ember

import androidx.compose.ui.platform.AndroidUiDispatcher
import org.junit.rules.ExternalResource
import org.robolectric.util.ReflectionHelpers
import kotlin.coroutines.ContinuationInterceptor

/**
 * Compose keeps the frame timer (Android's Choreographer) of the very first test for all later ones, and with it the time of its last
 * frame. Robolectric 4.13 sets the clock back for every test, but not that time. So each test first had to wait, a millisecond a frame,
 * until its clock had passed the sum of all tests before it: in the end about 5 seconds a test. Before a test this takes the old time
 * away. Nothing else changes, and nothing of it is in the app.
 */
class FreshFrames : ExternalResource() {
    override fun before() { ReflectionHelpers.setField((AndroidUiDispatcher.Main[ContinuationInterceptor] as AndroidUiDispatcher).choreographer, "mLastFrameTimeNanos", 0L) }
}
