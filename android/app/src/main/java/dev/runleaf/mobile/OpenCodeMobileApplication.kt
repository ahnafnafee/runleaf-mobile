package dev.runleaf.mobile

import android.app.Application
import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.app.NewFeatures
import dev.runleaf.mobile.domain.diagnostic.DiagnosticLogBuffer
import dev.runleaf.mobile.domain.diagnostic.MainThreadHangWatchdog
import dev.runleaf.mobile.domain.featureflags.FeatureFlags
import dev.runleaf.mobile.domain.message.TranscriptMemoryPressureObserver
import dev.runleaf.mobile.domain.preferences.AnalyticsConsentPreferences
import dev.runleaf.mobile.domain.preferences.AppLockPreferences
import dev.runleaf.mobile.domain.preferences.AppOnboardingPreferences
import dev.runleaf.mobile.domain.preferences.AppearancePreferences
import dev.runleaf.mobile.domain.preferences.DeveloperToolsPreferences
import dev.runleaf.mobile.domain.preferences.HomeDisplayPreferences
import dev.runleaf.mobile.domain.preferences.PerformanceOverlayPreferences
import dev.runleaf.mobile.domain.preferences.SessionChatDisplayPreferences
import dev.runleaf.mobile.domain.push.PushCoordinator
import dev.runleaf.mobile.domain.textmate.TextMateProcessPressureObserver
import dev.runleaf.mobile.platform.ComposeFoundationWorkarounds
import dev.runleaf.mobile.platform.FrameworkSdkLevel
import dev.runleaf.mobile.platform.LegacyAppLanguage
import dev.runleaf.mobile.theme.ThemeManager
import dev.runleaf.mobile.ui.components.SplitPanePreferences

@HiltAndroidApp
class RunleafMobileApplication : Application() {
    override fun attachBaseContext(base: Context) {
        FrameworkSdkLevel.alignToFramework()
        // API 24–32: the in-app language (#1162) for app-context text; from API 33 the framework applies it.
        super.attachBaseContext(LegacyAppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        ComposeFoundationWorkarounds.apply()
        ThemeManager.initialize(this)
        HomeDisplayPreferences.initialize(this)
        AppearancePreferences.initialize(this)
        AnalyticsConsentPreferences.initialize(this)
        AppLockPreferences.initialize(this)
        AppOnboardingPreferences.initialize(this)
        PerformanceOverlayPreferences.initialize(this)
        DeveloperToolsPreferences.initialize(this)
        SessionChatDisplayPreferences.initialize(this)
        SplitPanePreferences.initialize(this)
        FeatureFlags.initialize(this)
        NewFeatures.initialize(this)
        RunleafReleaseObservability.initialize(this)
        EntryPointAccessors
            .fromApplication(this, TextMatePressureEntryPoint::class.java)
            .textMateProcessPressureObserver()
            .start()
        EntryPointAccessors
            .fromApplication(this, TranscriptPressureEntryPoint::class.java)
            .transcriptMemoryPressureObserver()
            .start()
        val hangWatchdogEntry =
            EntryPointAccessors.fromApplication(this, HangWatchdogEntryPoint::class.java)
        hangWatchdogEntry.diagnosticLogBuffer()
        hangWatchdogEntry.mainThreadHangWatchdog().start()
        EntryPointAccessors.fromApplication(this, PushEntryPoint::class.java).pushCoordinator().start()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PushEntryPoint {
    fun pushCoordinator(): PushCoordinator
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TextMatePressureEntryPoint {
    fun textMateProcessPressureObserver(): TextMateProcessPressureObserver
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TranscriptPressureEntryPoint {
    fun transcriptMemoryPressureObserver(): TranscriptMemoryPressureObserver
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HangWatchdogEntryPoint {
    fun diagnosticLogBuffer(): DiagnosticLogBuffer

    fun mainThreadHangWatchdog(): MainThreadHangWatchdog
}
