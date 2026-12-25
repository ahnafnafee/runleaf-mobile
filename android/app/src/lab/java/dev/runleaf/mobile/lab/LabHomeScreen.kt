package dev.runleaf.mobile.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.BuildConfig
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
internal fun LabHomeScreen(
    onNavigateBack: () -> Unit,
    onDataSets: () -> Unit,
    onBenchmark: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        RunleafTopBar(
            title = "Highlighting Lab",
            subtitle = "${BuildConfig.BUILD_TYPE} build",
            leading = RunleafTopBarLeading.Back(onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(Modifier.weight(1f)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (BuildConfig.DEBUG) {
                    RunleafInlineNotice(
                        message = "Debug build: timings are slow and uneven. Use the benchmark build for numbers.",
                        variant = RunleafInlineNoticeVariant.Banner,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                RunleafListItem(
                    title = "Data sets",
                    subtitle = "Browse by language, size, and kind; view highlighted; paste text",
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.List, "Data sets"),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onDataSets,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                RunleafListItem(
                    title = "Benchmark",
                    subtitle = "Quick or full tier, or picked data sets, on picked engines",
                    style = RunleafListItemStyle.Card,
                    startDecorator = StartDecorator.Icon(RunleafIcons.Architecture, "Benchmark"),
                    accessory = RunleafListItemAccessory.Disclosure,
                    onClick = onBenchmark,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
