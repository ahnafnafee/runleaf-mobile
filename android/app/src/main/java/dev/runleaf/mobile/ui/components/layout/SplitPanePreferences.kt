package dev.runleaf.mobile.ui.components

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.unit.dp

/** Pure key naming and value resolution for [SplitPanePreferences]. */
internal object SplitPanePreferencesCodec {
    fun leadingWidthKey(screen: RunleafSplitPaneScreen): String = "${screen.storagePrefix}.leadingWidthDp"

    fun isCollapsedKey(screen: RunleafSplitPaneScreen): String = "${screen.storagePrefix}.isCollapsed"

    /** Resolves stored values; a missing or invalid width falls back to the default, then clamps. */
    fun decode(
        storedLeadingWidthDp: Float?,
        storedIsCollapsed: Boolean?,
    ): RunleafSplitPaneState {
        val stored = storedLeadingWidthDp?.takeIf { it.isFinite() && it > 0f }?.dp
        val width = stored?.let { RunleafSplitPaneLayout.clamp(it) } ?: RunleafSplitPaneLayout.DefaultLeadingWidth
        return RunleafSplitPaneState(leadingWidth = width, isCollapsed = storedIsCollapsed ?: false)
    }

    fun sanitize(state: RunleafSplitPaneState): RunleafSplitPaneState =
        state.copy(leadingWidth = RunleafSplitPaneLayout.clamp(state.leadingWidth))

    private val RunleafSplitPaneScreen.storagePrefix: String
        get() =
            when (this) {
                RunleafSplitPaneScreen.Home -> "home"
                RunleafSplitPaneScreen.Settings -> "settings"
                RunleafSplitPaneScreen.Changes -> "changes"
                RunleafSplitPaneScreen.Terminals -> "terminals"
                RunleafSplitPaneScreen.Files -> "files"
            }
}

/** Persists the tablet split-view leading pane width and collapsed state per screen. */
object SplitPanePreferences {
    private const val PREFS_NAME = "opencode_split_pane"

    private val states = mutableStateMapOf<RunleafSplitPaneScreen, RunleafSplitPaneState>()
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        val prefs = prefs() ?: return
        RunleafSplitPaneScreen.entries.forEach { screen ->
            val widthKey = SplitPanePreferencesCodec.leadingWidthKey(screen)
            val collapsedKey = SplitPanePreferencesCodec.isCollapsedKey(screen)
            states[screen] =
                SplitPanePreferencesCodec.decode(
                    storedLeadingWidthDp = if (prefs.contains(widthKey)) prefs.getFloat(widthKey, 0f) else null,
                    storedIsCollapsed = if (prefs.contains(collapsedKey)) prefs.getBoolean(collapsedKey, false) else null,
                )
        }
    }

    fun state(screen: RunleafSplitPaneScreen): RunleafSplitPaneState =
        states[screen] ?: SplitPanePreferencesCodec.decode(null, null)

    fun update(
        screen: RunleafSplitPaneScreen,
        state: RunleafSplitPaneState,
    ) {
        val sanitized = SplitPanePreferencesCodec.sanitize(state)
        states[screen] = sanitized
        prefs()
            ?.edit()
            ?.putFloat(SplitPanePreferencesCodec.leadingWidthKey(screen), sanitized.leadingWidth.value)
            ?.putBoolean(SplitPanePreferencesCodec.isCollapsedKey(screen), sanitized.isCollapsed)
            ?.apply()
    }

    fun clear() {
        val editor = prefs()?.edit()
        RunleafSplitPaneScreen.entries.forEach { screen ->
            editor?.remove(SplitPanePreferencesCodec.leadingWidthKey(screen))
            editor?.remove(SplitPanePreferencesCodec.isCollapsedKey(screen))
        }
        editor?.apply()
        states.clear()
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
