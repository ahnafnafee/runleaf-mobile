package dev.runleaf.mobile.ui.serverhealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.serverhealth.ServerHealthActivityEntry
import dev.runleaf.mobile.domain.serverhealth.ServerHealthActivityFilter
import dev.runleaf.mobile.domain.serverhealth.ServerHealthReport
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafChartSurface
import dev.runleaf.mobile.ui.components.RunleafChipRows
import dev.runleaf.mobile.ui.components.RunleafCodeSnippet
import dev.runleaf.mobile.ui.components.RunleafCodeSnippetSurface
import dev.runleaf.mobile.ui.components.RunleafKeyValueRow
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemTextFlow
import dev.runleaf.mobile.ui.components.RunleafMenuChip
import dev.runleaf.mobile.ui.components.RunleafMenuChipVariant
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderTrailing
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.text.currentLocale
import dev.runleaf.mobile.ui.text.resolve

/** The chip rows component's default: one row while it fits, else two that scroll together. */
private const val ACTIVITY_CHIP_ROWS = 2

/** "Activity" with Copy all, the filter chips, and the feed of what happened in the range. */
@Composable
internal fun ServerHealthActivitySection(
    uiState: ServerHealthUiState,
    report: ServerHealthReport,
    onSelectFilter: (ServerHealthActivityFilter) -> Unit,
    onOpenEntry: (ServerHealthActivityEntry) -> Unit,
    onCopyAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = uiState.visibleActivity
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RunleafSectionHeader(
            title = stringResource(R.string.server_health_activity),
            trailing = RunleafSectionHeaderTrailing.Action(stringResource(R.string.server_health_copy_all), onCopyAll),
        )
        RunleafChipRows(selectedIndex = ServerHealthActivityFilter.entries.indexOf(uiState.filter), rows = ACTIVITY_CHIP_ROWS) {
            ServerHealthActivityFilter.entries.forEach { filter ->
                RunleafMenuChip(
                    title = ServerHealthActivityText.filterTitle(filter, uiState.activityCount(filter)),
                    onClick = { onSelectFilter(filter) },
                    selected = filter == uiState.filter,
                    variant = RunleafMenuChipVariant.Choice,
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (visible.isEmpty()) {
                RunleafChartSurface(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.server_health_activity_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = openCodeColor("text-base"),
                    )
                }
            } else {
                RunleafListGroup(itemCount = visible.size) { index ->
                    val entry = visible[index]
                    RunleafListItem(
                        title = stringResource(ServerHealthActivityText.titleRes(entry)),
                        subtitle = ServerHealthActivityText.subtitle(entry),
                        caption = ServerHealthActivityText.time(context, entry.firstAtMs),
                        titleTag = ServerHealthActivityText.countTag(entry),
                        startDecorator =
                            StartDecorator.IconCircle(
                                imageVector = ServerHealthActivityText.icon(entry),
                                contentDescription = null,
                                tone = ServerHealthActivityText.tone(entry),
                            ),
                        onClick = { onOpenEntry(entry) },
                        textFlow = RunleafListItemTextFlow.Wrapped,
                    )
                }
            }
            if (report.activityTotal > report.activity.size) {
                Text(
                    text = stringResource(R.string.server_health_error_log_capped, report.activity.size, report.activityTotal),
                    style = MaterialTheme.typography.labelSmall,
                    color = openCodeColor("text-weaker"),
                )
            }
        }
    }
}

/** Every fact recorded for one activity line, with Copy. [entry] stays while the sheet slides away. */
@Composable
internal fun ServerHealthEventSheet(
    entry: ServerHealthActivityEntry?,
    visible: Boolean,
    address: String?,
    onDismiss: () -> Unit,
    onCopy: (ServerHealthActivityEntry) -> Unit,
) {
    RunleafBottomSheet(
        visible = visible && entry != null,
        title = entry?.let { stringResource(ServerHealthActivityText.titleRes(it)) }.orEmpty(),
        onDismissRequest = onDismiss,
        height = RunleafBottomSheetHeight.FitContent,
        pinnedBottom = {
            if (entry != null) {
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.session_chat_sheet_copy)),
                    onClick = { onCopy(entry) },
                )
            }
        },
    ) {
        if (entry != null) ServerHealthEventDetails(entry, address)
    }
}

@Composable
private fun ServerHealthEventDetails(
    entry: ServerHealthActivityEntry,
    address: String?,
) {
    val locale = currentLocale()
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RunleafKeyValueRow(
            label = stringResource(R.string.server_health_detail_time),
            value = ServerHealthActivityText.timeWithSeconds(entry.firstAtMs, locale),
        )
        RunleafKeyValueRow(label = stringResource(R.string.server_health_detail_source), value = ServerHealthActivityText.source(entry))
        entry.category?.let {
            RunleafKeyValueRow(
                label = stringResource(R.string.server_health_detail_category),
                value = stringResource(ServerHealthFormat.categoryLabel(it)),
            )
        }
        entry.detail?.request?.let {
            RunleafKeyValueRow(label = stringResource(R.string.server_health_detail_request), value = it)
        }
        entry.result?.let {
            RunleafKeyValueRow(label = stringResource(R.string.server_health_detail_result), value = ServerHealthActivityText.result(it))
        }
        ServerHealthActivityText.stateChange(entry)?.let {
            RunleafKeyValueRow(label = stringResource(R.string.server_health_detail_state), value = it)
        }
        if (entry.count > 1) {
            RunleafKeyValueRow(
                label = stringResource(R.string.server_health_detail_repeated),
                value =
                    stringResource(
                        R.string.server_health_detail_repeated_value,
                        entry.count,
                        ServerHealthActivityText.timeWithSeconds(entry.firstAtMs, locale),
                        ServerHealthActivityText.timeWithSeconds(entry.lastAtMs, locale),
                    ),
            )
        }
        ServerHealthActivityText.versionChange(entry)?.resolve()?.let {
            RunleafKeyValueRow(label = stringResource(R.string.server_health_version), value = it)
        }
        address?.let {
            RunleafKeyValueRow(label = stringResource(R.string.server_health_detail_address), value = it)
        }
        entry.detail?.error?.let {
            RunleafCodeSnippet(code = it, modifier = Modifier.padding(top = 2.dp), surface = RunleafCodeSnippetSurface.Raised)
        }
    }
}
