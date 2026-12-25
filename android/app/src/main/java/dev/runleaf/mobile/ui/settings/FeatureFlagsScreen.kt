package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.featureflags.FeatureFlag
import dev.runleaf.mobile.domain.featureflags.FeatureFlagResolution
import dev.runleaf.mobile.domain.featureflags.FeatureFlagSource
import dev.runleaf.mobile.domain.featureflags.FeatureFlags
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafOverflowMenuEntry
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarOverflowHost
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** Flag names, keys and the state line are developer-only and stay English. */
data class FeatureFlagRow(
    val flag: FeatureFlag,
    val resolution: FeatureFlagResolution,
) {
    val subtitle: String
        get() {
            val state = if (resolution.value) "On" else "Off"
            val source =
                when (resolution.source) {
                    FeatureFlagSource.Default -> "bundled default"
                    FeatureFlagSource.Remote -> "remote"
                    FeatureFlagSource.Override -> "device override"
                }
            return "$state · $source · ${flag.key}"
        }
}

/** Developer-tools screen listing every [FeatureFlag] with an override switch (OPE-269). */
@Composable
fun FeatureFlagsRoute(
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    val rows = FeatureFlag.entries.map { FeatureFlagRow(it, FeatureFlags.resolution(it)) }
    FeatureFlagsScreen(
        rows = rows,
        onNavigateBack = onNavigateBack,
        detailControl = detailControl,
        onOverrideChange = { flag, value -> FeatureFlags.setOverride(flag, value) },
        onClearOverrides = { FeatureFlags.clearOverrides() },
    )
}

@Composable
fun FeatureFlagsScreen(
    rows: List<FeatureFlagRow>,
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
    onOverrideChange: (FeatureFlag, Boolean) -> Unit,
    onClearOverrides: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        RunleafTopBarOverflowHost(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            entries =
                listOf(
                    RunleafOverflowMenuEntry(
                        title = stringResource(R.string.feature_flags_clear_overrides),
                        icon = null,
                        onClick = onClearOverrides,
                    ),
                ),
        ) {
            RunleafTopBar(
                title = stringResource(R.string.feature_flags_title),
                leading = openCodeDetailLeading(detailControl, onNavigateBack),
                actions =
                    listOf(
                        RunleafTopBarAction.Icon(
                            imageVector = RunleafIcons.MoreVert,
                            contentDescription = stringResource(R.string.feature_flags_more_options),
                            onClick = { menuExpanded = true },
                        ),
                    ),
                showDivider = true,
            )
        }
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.feature_flags_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = openCodeColor("text-base"),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                RunleafSectionHeader(title = stringResource(R.string.feature_flags_section_flags))
                rows.forEach { row ->
                    RunleafListItem(
                        title = row.flag.title,
                        subtitle = row.subtitle,
                        style = RunleafListItemStyle.Card,
                        startDecorator = StartDecorator.Icon(RunleafIcons.Settings, row.flag.title),
                        accessory =
                            RunleafListItemAccessory.Toggle(
                                checked = row.resolution.value,
                                onCheckedChange = { onOverrideChange(row.flag, it) },
                            ),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FeatureFlagsScreenPreview() {
    RunleafTheme(darkTheme = false) {
        FeatureFlagsScreen(
            rows =
                listOf(
                    FeatureFlagRow(
                        FeatureFlag.SessionComposerDocked,
                        FeatureFlagResolution(value = false, source = FeatureFlagSource.Override),
                    ),
                ),
            onNavigateBack = {},
            onOverrideChange = { _, _ -> },
        )
    }
}
