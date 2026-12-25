package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.domain.preferences.DeveloperToolsPreferences
import dev.runleaf.mobile.domain.preferences.PerformanceOverlayPreferences
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** Settings > Developer Tools: the gallery, playground, flags, and diagnostics overlays. */
@Composable
fun DeveloperToolsScreen(
    onNavigateBack: () -> Unit,
    onComponentGalleryClick: () -> Unit,
    onSessionChatPlaygroundClick: () -> Unit,
    onFeatureFlagsClick: () -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
    /** Lab builds only; null hides the Highlighting Lab row. */
    onHighlightingLabClick: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = DeveloperToolsCopy.TITLE,
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RunleafListItem(
                    title = DeveloperToolsCopy.PIN_IN_SETTINGS,
                    subtitle = DeveloperToolsCopy.PIN_IN_SETTINGS_SUBTITLE,
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Terminal, DeveloperToolsCopy.PIN_IN_SETTINGS),
                    accessory =
                        RunleafListItemAccessory.Toggle(
                            checked = DeveloperToolsPreferences.pinInSettings,
                            onCheckedChange = DeveloperToolsPreferences::updatePinInSettings,
                        ),
                    modifier = Modifier.padding(horizontal = 16.dp).testTag(DeveloperToolsCopy.PIN_IN_SETTINGS_TEST_TAG),
                )

                RunleafListItem(
                    title = DeveloperToolsCopy.COMPONENT_GALLERY,
                    subtitle = DeveloperToolsCopy.COMPONENT_GALLERY_SUBTITLE,
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Architecture, DeveloperToolsCopy.COMPONENT_GALLERY),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onComponentGalleryClick,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                RunleafListItem(
                    title = DeveloperToolsCopy.PLAYGROUND,
                    subtitle = DeveloperToolsCopy.PLAYGROUND_SUBTITLE,
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Widgets, DeveloperToolsCopy.PLAYGROUND),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onSessionChatPlaygroundClick,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                if (onHighlightingLabClick != null) {
                    RunleafListItem(
                        title = DeveloperToolsCopy.HIGHLIGHTING_LAB,
                        subtitle = DeveloperToolsCopy.HIGHLIGHTING_LAB_SUBTITLE,
                        style = RunleafListItemStyle.Card,
                        startDecorator = StartDecorator.Icon(RunleafIcons.Code, DeveloperToolsCopy.HIGHLIGHTING_LAB),
                        accessory = RunleafListItemAccessory.Disclosure,
                        onClick = onHighlightingLabClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                RunleafListItem(
                    title = DeveloperToolsCopy.FEATURE_FLAGS,
                    subtitle = DeveloperToolsCopy.FEATURE_FLAGS_SUBTITLE,
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Settings, DeveloperToolsCopy.FEATURE_FLAGS),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onFeatureFlagsClick,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                RunleafListItem(
                    title = DeveloperToolsCopy.PERFORMANCE_OVERLAY,
                    subtitle = DeveloperToolsCopy.PERFORMANCE_OVERLAY_SUBTITLE,
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Settings, DeveloperToolsCopy.PERFORMANCE_OVERLAY),
                    accessory =
                        RunleafListItemAccessory.Toggle(
                            checked = PerformanceOverlayPreferences.enabled,
                            onCheckedChange = PerformanceOverlayPreferences::updateEnabled,
                        ),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

/** Developer Tools rows are developer-only and stay English. */
internal object DeveloperToolsCopy {
    const val TITLE = "Developer Tools"
    const val SETTINGS_SUBTITLE = "Gallery, playground, and flags"
    const val COMPONENT_GALLERY = "Component Gallery"
    const val COMPONENT_GALLERY_SUBTITLE = "Design-system foundations and reusable components"
    const val PLAYGROUND = "Session Chat Playground"
    const val PLAYGROUND_SUBTITLE = "The real chat over fake scenarios, no server"
    const val HIGHLIGHTING_LAB = "Highlighting Lab"
    const val HIGHLIGHTING_LAB_SUBTITLE = "Data sets and on-device benchmarks"
    const val FEATURE_FLAGS = "Feature Flags"
    const val FEATURE_FLAGS_SUBTITLE = "Remote flags with device overrides"
    const val PERFORMANCE_OVERLAY = "Performance Overlay"
    const val PERFORMANCE_OVERLAY_SUBTITLE = "Live FPS and frame-time spikes"
    const val PIN_IN_SETTINGS = "Show at top of Settings"
    const val PIN_IN_SETTINGS_SUBTITLE = "Pin Developer Tools as the first row in Settings"
    const val PIN_IN_SETTINGS_TEST_TAG = "developerToolsPinInSettings"
}

@Preview(showBackground = true)
@Composable
private fun DeveloperToolsScreenPreview() {
    RunleafTheme(darkTheme = false) {
        DeveloperToolsScreen(
            onNavigateBack = {},
            onComponentGalleryClick = {},
            onSessionChatPlaygroundClick = {},
            onFeatureFlagsClick = {},
        )
    }
}
