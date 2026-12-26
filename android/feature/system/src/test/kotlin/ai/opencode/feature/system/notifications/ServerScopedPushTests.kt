package ai.opencode.feature.system.notifications

import ai.opencode.core.dependencies.DependencyValues
import ai.opencode.core.sharing.SharedStore
import ai.opencode.core.testing.TestIsolationRule
import ai.opencode.feature.system.NotificationDestination
import ai.opencode.feature.system.intents.SystemActionActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ServerScopedPushTests {
    @get:Rule val isolation = TestIsolationRule()

    @Test fun notificationTapsHaveDistinctIntentIdentities() {
        val context = RuntimeEnvironment.getApplication()
        val first = SystemActionActivity.pushIntent(context, "one", "rl-same")
        assertFalse(first.filterEquals(SystemActionActivity.pushIntent(context, "two", "rl-same")))
        assertTrue(first.filterEquals(SystemActionActivity.pushIntent(context, "one", "rl-same")))
    }

    @Test fun onlyTheVisibleServersPushIsSuppressedAfterSwitching() {
        val values = DependencyValues.testing().update { this[SharedStore] = SharedStore.inMemory() }
        DependencyValues.withValues(values) {
            val notifications = SessionNotifications { _, _ -> }
            val first = notifications.ref("one")
            val second = notifications.ref("two")
            val a = NotificationDestination("one", "rl-same")
            val b = NotificationDestination("two", "rl-same")
            notifications.setVisibleSession(true, a)
            assertTrue(notifications.isOnScreen(first, a.sessionID))
            assertFalse(notifications.isOnScreen(second, a.sessionID))
            notifications.setVisibleSession(true, b)
            notifications.setVisibleSession(false, a)
            assertTrue(notifications.isOnScreen(second, b.sessionID))
            assertFalse(notifications.isOnScreen(first, b.sessionID))
            notifications.setVisibleSession(false, b)
            assertFalse(notifications.isOnScreen(second, b.sessionID))
        }
    }

    @Test fun dismissalRequiresBothTheServerAndSession() {
        val ids = setOf("rl-same")
        assertTrue(SessionPushNotifications.matchesSession("one", "one:msg", "rl-same", ids))
        assertFalse(SessionPushNotifications.matchesSession("one", "one2:msg", "rl-same", ids))
        assertFalse(SessionPushNotifications.matchesSession("one", "one:msg", "rl-other", ids))
    }
}
