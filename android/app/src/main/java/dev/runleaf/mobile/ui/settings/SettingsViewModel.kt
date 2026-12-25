package dev.runleaf.mobile.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.runleaf.mobile.RunleafReleaseObservability
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.connection.ConnectionSessionCoordinator
import dev.runleaf.mobile.domain.diagnostic.DiagnosticLogBuffer
import dev.runleaf.mobile.domain.featureflags.FeatureFlags
import dev.runleaf.mobile.domain.live.ProjectionCaches
import dev.runleaf.mobile.domain.message.BlockDecorationCache
import dev.runleaf.mobile.domain.message.FollowUpDelivery
import dev.runleaf.mobile.domain.message.MessageContentPreparer
import dev.runleaf.mobile.domain.preferences.AnalyticsConsentPreferences
import dev.runleaf.mobile.domain.preferences.AppLockPreferences
import dev.runleaf.mobile.domain.preferences.AppOnboardingPreferences
import dev.runleaf.mobile.domain.preferences.AppearancePreferences
import dev.runleaf.mobile.domain.preferences.DeveloperToolsPreferences
import dev.runleaf.mobile.domain.preferences.HomeDisplayPreferences
import dev.runleaf.mobile.domain.preferences.HomeSessionRowStyle
import dev.runleaf.mobile.domain.preferences.HomeStyle
import dev.runleaf.mobile.domain.preferences.PerformanceOverlayPreferences
import dev.runleaf.mobile.domain.preferences.SessionChatDisplayPreferences
import dev.runleaf.mobile.domain.preferences.SessionChatTimelineStyle
import dev.runleaf.mobile.domain.releasenotes.WhatsNew
import dev.runleaf.mobile.domain.sessioncache.SessionCache
import dev.runleaf.mobile.domain.speech.SpeechModelsState
import dev.runleaf.mobile.domain.speech.SpeechModelsStore
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.network.ActiveConnectionManager
import dev.runleaf.mobile.theme.ThemeManager
import dev.runleaf.mobile.ui.components.BadgeSubject
import dev.runleaf.mobile.ui.components.SplitPanePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val connectionSessionCoordinator: ConnectionSessionCoordinator,
        private val activeConnectionManager: ActiveConnectionManager,
        private val projectionCaches: ProjectionCaches,
        private val messageContentPreparer: MessageContentPreparer,
        private val diagnosticLogBuffer: DiagnosticLogBuffer,
        private val sessionCache: SessionCache,
        private val speechModelsStore: SpeechModelsStore,
        whatsNew: WhatsNew,
    ) : ViewModel() {
        /** Where dictation can run and on what, for the Speech models row. */
        val speechModels: StateFlow<SpeechModelsState> = speechModelsStore.state

        init {
            speechModelsStore.load()
        }

        /** Settings → What's new carries the New tag while true. */
        val whatsNewBadgePending: StateFlow<Boolean> = whatsNew.badgePending

        private val _sessionCacheSizeLabel = MutableStateFlow(SessionCacheSizeFormatter.format(0L))
        val sessionCacheSizeLabel: StateFlow<UiText> = _sessionCacheSizeLabel.asStateFlow()
        private val _serversSummary = MutableStateFlow(ServersSummary())
        val serversSummary: StateFlow<ServersSummary> = _serversSummary.asStateFlow()

        fun refreshServersSummary() {
            viewModelScope.launch {
                val profiles = connectionSessionCoordinator.listProfiles()
                val active = connectionSessionCoordinator.currentProfile()
                _serversSummary.value =
                    ServersSummary(
                        count = profiles.size,
                        activeName = active?.displayName,
                        badge = BadgeSubject.server(active?.id.orEmpty(), active?.displayName ?: "Servers"),
                    )
            }
        }

        fun refreshSessionCacheSize() {
            viewModelScope.launch {
                val bytes = runCatching { sessionCache.estimatedSizeBytes() }.getOrDefault(0L)
                _sessionCacheSizeLabel.value = SessionCacheSizeFormatter.format(bytes)
            }
        }

        fun clearSessionCache() {
            viewModelScope.launch {
                runCatching { sessionCache.clearAll() }
                refreshSessionCacheSize()
            }
        }

        fun clearAllData() {
            viewModelScope.launch {
                connectionSessionCoordinator.clearConnectionData()
                projectionCaches.clearAll()
                runCatching { sessionCache.clearAll() }
                ThemeManager.clearAll()
                HomeDisplayPreferences.clear()
                AppearancePreferences.clear()
                AnalyticsConsentPreferences.clear()
                // Apply the reset default to Crashlytics and Analytics collection now, not at next launch.
                RunleafReleaseObservability.setProductAnalyticsConsented(
                    AnalyticsConsentPreferences.productAnalyticsConsented,
                )
                AppLockPreferences.clear()
                AppOnboardingPreferences.clear()
                PerformanceOverlayPreferences.clear()
                DeveloperToolsPreferences.clear()
                SessionChatDisplayPreferences.clear()
                speechModelsStore.clearAll()
                // A wipe is a fresh install: settle the timeline and the Recents promo now, so the
                // update-only picker never shows and the promo waits for Home to load again.
                SessionChatDisplayPreferences.resolveTimelineForInstall(existingInstall = false)
                HomeDisplayPreferences.resolveRecentsPromo(existingInstall = false)
                SplitPanePreferences.clear()
                FeatureFlags.clearOverrides()
                messageContentPreparer.clearDocumentCache()
                BlockDecorationCache.clear()
                diagnosticLogBuffer.clear()
                refreshSessionCacheSize()
            }
        }

        fun applyPreset(id: String) {
            ThemeManager.applyPreset(id)
        }

        fun applySyntaxPreset(id: String) {
            ThemeManager.applySyntaxPreset(id)
        }

        fun setHideUserDirectoryPrefix(enabled: Boolean) {
            HomeDisplayPreferences.updateHideUserDirectoryPrefix(enabled)
        }

        fun setShowsWorktrees(enabled: Boolean) {
            HomeDisplayPreferences.updateShowsWorktrees(enabled)
        }

        fun setSessionRowStyle(style: HomeSessionRowStyle) {
            HomeDisplayPreferences.updateSessionRowStyle(style)
        }

        fun setHomeStyle(style: HomeStyle) {
            HomeDisplayPreferences.updateHomeStyle(style)
        }

        fun setRecentWindowHours(hours: Int) {
            HomeDisplayPreferences.updateRecentWindowHours(hours)
        }

        fun setCollapseConsecutiveToolCalls(enabled: Boolean) {
            SessionChatDisplayPreferences.updateCollapseConsecutiveToolCalls(enabled)
        }

        fun setLinkCards(enabled: Boolean) {
            SessionChatDisplayPreferences.updateLinkCards(enabled)
        }

        fun setTimelineStyle(style: SessionChatTimelineStyle) {
            SessionChatDisplayPreferences.updateTimelineStyle(style)
        }

        fun setFollowUpDelivery(value: FollowUpDelivery) {
            SessionChatDisplayPreferences.updateFollowUpDelivery(value)
        }

        fun supportsFollowUpDelivery(): Boolean = activeConnectionManager.currentCapabilities().supportsFollowUpDelivery

        /** Through the observability seam so Crashlytics and automatic Analytics follow at once. */
        fun setProductAnalyticsConsented(enabled: Boolean) {
            RunleafReleaseObservability.setProductAnalyticsConsented(enabled)
        }

        fun setAppLockEnabled(enabled: Boolean) {
            AppLockPreferences.updateEnabled(enabled)
        }
    }

data class ServersSummary(
    val count: Int = 0,
    val activeName: String? = null,
    /** The active server's badge; "Servers" stands in while none is saved. */
    val badge: BadgeSubject = BadgeSubject.server("", "Servers"),
) {
    /** The active profile name is user content and stays verbatim. */
    val subtitle: UiText
        get() =
            when {
                count == 0 -> UiText.resource(R.string.settings_servers_summary_none)
                activeName != null ->
                    UiText.plural(
                        R.plurals.settings_servers_summary_saved_active,
                        count,
                        count,
                        UiText.verbatim(activeName),
                    )
                else -> UiText.plural(R.plurals.settings_servers_summary_saved, count)
            }
}
