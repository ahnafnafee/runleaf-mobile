package dev.runleaf.mobile.ui.sessioncontext

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.sessioncontext.SessionContextBreakdownItem
import dev.runleaf.mobile.domain.sessioncontext.SessionContextBreakdownKind
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafEmptyStateAction
import dev.runleaf.mobile.ui.components.RunleafInlineNotice
import dev.runleaf.mobile.ui.components.RunleafKeyValueRow
import dev.runleaf.mobile.ui.components.RunleafKeyValueStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafStatusStack
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.text.resolve
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionContextScreen(
    sessionId: String,
    worktree: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SessionContextViewModel = hiltViewModel(key = "context-$sessionId-$worktree"),
) {
    LaunchedEffect(sessionId, worktree) {
        viewModel.bind(sessionId, worktree)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.session_context_title),
            leading =
                RunleafTopBarLeading.Back(
                    onClick = {
                        logSessionContextAction(ProductAnalytics.Action.SESSION_CONTEXT_BACK)
                        onNavigateBack()
                    },
                ),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                when (uiState.timeline) {
                    SessionContextTimelineState.Loading ->
                        RunleafStatusStack(
                            title = stringResource(R.string.session_context_loading_title),
                            subtitle = stringResource(R.string.session_context_loading_subtitle),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    SessionContextTimelineState.Error ->
                        RunleafEmptyState(
                            title = stringResource(R.string.session_context_load_failed),
                            message =
                                uiState.errorMessage?.resolve()?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.session_context_load_failed_message),
                            primaryAction =
                                RunleafEmptyStateAction(title = stringResource(R.string.session_context_retry)) {
                                    // load() also runs on bind, so the retry tap is logged here.
                                    logSessionContextAction(ProductAnalytics.Action.SESSION_CONTEXT_RETRY)
                                    viewModel.load()
                                },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    SessionContextTimelineState.Ready ->
                        PullToRefreshBox(
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = {
                                logSessionContextAction(ProductAnalytics.Action.SESSION_CONTEXT_REFRESH)
                                viewModel.refresh()
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            val display = uiState.display
                            if (display != null) {
                                SessionContextContent(display = display, errorMessage = uiState.errorMessage)
                            }
                        }
                }
            }
        }
    }
}

private fun logSessionContextAction(actionId: String) {
    ProductAnalytics.logUserAction(
        screenId = ProductAnalytics.Screen.SESSION_CONTEXT,
        actionId = actionId,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionContextContent(
    display: SessionContextDisplayState,
    errorMessage: UiText?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        if (errorMessage != null) {
            RunleafInlineNotice(message = errorMessage.resolve())
        }
        StatGrid(display.stats)
        if (display.breakdown.isNotEmpty()) {
            ContextBreakdown(display.breakdown)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatGrid(stats: List<SessionContextStatItem>) {
    // The configuration locale, so a language change re-formats numbers, costs and dates.
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) { SessionContextStatFormat(locale, ZoneId.systemDefault()) }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        maxItemsInEachRow = 2,
    ) {
        stats.forEach { stat ->
            RunleafKeyValueRow(
                label = stat.label.resolve(),
                value = format.format(stat.value),
                style = RunleafKeyValueStyle.Stacked,
                modifier = Modifier.weight(1f).fillMaxWidth(0.5f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContextBreakdown(items: List<SessionContextBreakdownItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.session_context_breakdown_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            items.forEach { item ->
                Box(
                    modifier =
                        Modifier
                            .weight(item.widthPercent.toFloat().coerceAtLeast(0.1f))
                            .height(8.dp)
                            .background(colorFor(item.kind)),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier =
                            Modifier
                                .size(8.dp)
                                .background(colorFor(item.kind), RoundedCornerShape(2.dp)),
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.session_context_breakdown_legend,
                                stringResource(labelFor(item.kind)),
                                breakdownPercent(item.displayPercent).resolve(),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.session_context_breakdown_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun colorFor(kind: SessionContextBreakdownKind): Color =
    when (kind) {
        SessionContextBreakdownKind.System -> openCodeColor("syntax-info")
        SessionContextBreakdownKind.User -> openCodeColor("syntax-success")
        SessionContextBreakdownKind.Assistant -> openCodeColor("syntax-property")
        SessionContextBreakdownKind.Tool -> openCodeColor("syntax-warning")
        SessionContextBreakdownKind.Other -> openCodeColor("syntax-comment")
    }

@StringRes
private fun labelFor(kind: SessionContextBreakdownKind): Int =
    when (kind) {
        SessionContextBreakdownKind.System -> R.string.session_context_breakdown_system
        SessionContextBreakdownKind.User -> R.string.session_context_breakdown_user
        SessionContextBreakdownKind.Assistant -> R.string.session_context_breakdown_assistant
        SessionContextBreakdownKind.Tool -> R.string.session_context_breakdown_tool_calls
        SessionContextBreakdownKind.Other -> R.string.session_context_breakdown_other
    }

/** One decimal and a percent sign, as before: `12.5%`. */
/** A breakdown part's share with one decimal, in the reader's locale: "12.5%", "12,5 %". */
internal fun breakdownPercent(value: Double): UiText = UiText.percent(value, fractionDigits = 1)
