package dev.runleaf.mobile.lab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeTone
import dev.runleaf.mobile.ui.components.RunleafInlineNoticeVariant
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafRenderedMarkdown
import dev.runleaf.mobile.ui.components.RunleafRenderedMarkdownVariant
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderInset
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderVariant
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading

@Composable
internal fun LabBenchmarkScreen(
    state: LabBenchmarkUiState,
    onNavigateBack: () -> Unit,
    onSelectScope: (LabBenchmarkScope) -> Unit,
    onToggleDataSet: (String) -> Unit,
    onToggleEngine: (String) -> Unit,
    onRun: () -> Unit,
    onStop: () -> Unit,
) {
    val externalOpener = LocalExternalOpener.current
    Column(Modifier.fillMaxSize()) {
        RunleafTopBar(
            title = "Benchmark",
            subtitle = state.progress?.takeIf { state.running }?.label,
            leading = RunleafTopBarLeading.Back(onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "scope") {
                    LabChoiceRow(
                        label = "Run",
                        options = LabBenchmarkScope.entries,
                        selected = { it == state.scope },
                        title = LabBenchmarkScope::label,
                        onSelect = onSelectScope,
                        enabled = !state.running,
                    )
                }
                item(key = "engines") {
                    LabChoiceRow(
                        label = "Engines, in order (the first is the baseline)",
                        options = state.engines,
                        selected = { it.id in state.engineOrder },
                        title = state::engineLabel,
                        onSelect = { onToggleEngine(it.id) },
                        enabled = !state.running,
                    )
                }
                item(key = "actions") {
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.running) {
                            RunleafButton(
                                variant = RunleafButtonVariant.CompactText(if (state.stopping) "Stopping…" else "Stop"),
                                contrast = RunleafButtonContrast.Destructive,
                                enabled = !state.stopping,
                                onClick = onStop,
                            )
                        } else {
                            RunleafButton(
                                variant = RunleafButtonVariant.CompactText("Run"),
                                enabled = state.canRun,
                                onClick = onRun,
                            )
                        }
                    }
                }
                state.progress?.takeIf { state.running }?.let { progress ->
                    item(key = "progress") {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(progress.label, style = MaterialTheme.typography.titleSmall, color = openCodeColor("text-strong"))
                            Text(progress.detail, style = MaterialTheme.typography.bodySmall, color = openCodeColor("text-weak"))
                            LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                state.error?.let { error ->
                    item(key = "error") {
                        RunleafInlineNotice(
                            message = error,
                            tone = RunleafInlineNoticeTone.Error,
                            variant = RunleafInlineNoticeVariant.Banner,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                state.tables.forEach { table ->
                    item(key = "table-${table.title}") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RunleafSectionHeader(title = table.title, variant = RunleafSectionHeaderVariant.Plain)
                            LabTable(headers = table.headers, rows = table.rows)
                        }
                    }
                }
                if (state.comparisons.isNotEmpty()) {
                    item(key = "comparison") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RunleafSectionHeader(
                                title = "Compared with ${state.baselineName.orEmpty()} (candidate ÷ baseline)",
                                variant = RunleafSectionHeaderVariant.Plain,
                            )
                            LabTable(
                                headers = listOf("Case", "Section", "Candidate", "Baseline", "Candidate", "Ratio"),
                                rows =
                                    state.comparisons.map {
                                        listOf(
                                            it.caseTitle,
                                            it.section,
                                            it.candidate,
                                            it.baselineMs,
                                            it.candidateMs,
                                            it.ratio,
                                        )
                                    },
                            )
                        }
                    }
                }
                state.report?.takeIf { !state.running }?.let { report ->
                    item(key = "report") {
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RunleafSectionHeader(
                                title =
                                    if (state.reportFromStorage) {
                                        "Last report, ${report.savedAtLabel}"
                                    } else {
                                        "Report saved ${report.savedAtLabel}"
                                    },
                                variant = RunleafSectionHeaderVariant.Plain,
                                inset = RunleafSectionHeaderInset.Flush,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RunleafButton(
                                    variant = RunleafButtonVariant.CompactText("Share Markdown"),
                                    contrast = RunleafButtonContrast.Low,
                                    onClick = { shareLabReport(externalOpener, "Highlighting Lab report", report.markdown) },
                                )
                                RunleafButton(
                                    variant = RunleafButtonVariant.CompactText("Share JSON"),
                                    contrast = RunleafButtonContrast.Low,
                                    onClick = { shareLabReport(externalOpener, "Highlighting Lab report (JSON)", report.json) },
                                )
                            }
                        }
                    }
                    state.storedReportDocument?.takeIf { state.reportFromStorage }?.let { document ->
                        item(key = "stored-report") {
                            RunleafRenderedMarkdown(
                                document = document,
                                variant = RunleafRenderedMarkdownVariant.Standalone,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
                if (state.scope == LabBenchmarkScope.Selected && !state.running) {
                    item(key = "datasets-header") {
                        RunleafSectionHeader(title = "Data sets (${state.selectedDataSetIds.size} picked)")
                    }
                    items(state.dataSets, key = { "dataset-${it.id}" }) { row ->
                        RunleafListItem(
                            title = row.name,
                            subtitle = row.subtitle,
                            caption = row.kind,
                            selected = row.id in state.selectedDataSetIds,
                            style = RunleafListItemStyle.Card,
                            onClick = { onToggleDataSet(row.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
