package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafMediumShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.layout.endTextAlign
import dev.runleaf.mobile.ui.components.layout.startTextAlign

enum class RunleafChartLegendSwatch {
    Success,
    Warning,
    Error,
    Interactive,
    InteractiveWeak,
    Unobserved,
}

data class RunleafChartLegendItem(
    val label: String,
    val swatch: RunleafChartLegendSwatch,
)

data class RunleafChartAxisLabels(
    val start: String,
    val middle: String? = null,
    val end: String,
)

@Composable
private fun RunleafChartLegendSwatch.color(): Color =
    when (this) {
        RunleafChartLegendSwatch.Success -> openCodeColor("success")
        RunleafChartLegendSwatch.Warning -> openCodeColor("warning")
        RunleafChartLegendSwatch.Error -> openCodeColor("error")
        RunleafChartLegendSwatch.Interactive -> openCodeColor("interactive")
        RunleafChartLegendSwatch.InteractiveWeak -> openCodeColor("interactive").copy(alpha = 0.3f)
        RunleafChartLegendSwatch.Unobserved -> openCodeColor("border-weaker-base")
    }

/** The card surface shared by charts and stat tiles. */
@Composable
internal fun RunleafChartSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RunleafMediumShape,
        color = openCodeColor("surface-base"),
        border = BorderStroke(1.dp, openCodeColor("border-weak-base")),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

/**
 * A titled card around one chart, with an optional summary, time axis, and legend. The axis runs
 * from start to end, so in a right-to-left layout "now" sits at the left, matching the plots.
 */
@Composable
fun RunleafChartCard(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    axisLabels: RunleafChartAxisLabels? = null,
    legend: List<RunleafChartLegendItem> = emptyList(),
    content: @Composable () -> Unit,
) {
    val weak = openCodeColor("text-weaker")
    RunleafChartSurface(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = openCodeColor("text-strong"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!summary.isNullOrEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = openCodeColor("text-base"),
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth()) { content() }
        if (axisLabels != null) {
            // Each label takes its own direction so "24 h ago" doesn't turn into "h ago 24" in a
            // right-to-left layout; alignment still follows the layout, as the plot does.
            val layoutDirection = LocalLayoutDirection.current
            val axisStyle = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Content)
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = axisLabels.start,
                    style = axisStyle,
                    color = weak,
                    textAlign = layoutDirection.startTextAlign(),
                    modifier = Modifier.weight(1f),
                )
                if (axisLabels.middle != null) {
                    Text(
                        text = axisLabels.middle,
                        style = axisStyle,
                        color = weak,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = axisLabels.end,
                    style = axisStyle,
                    color = weak,
                    textAlign = layoutDirection.endTextAlign(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (legend.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                legend.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics(mergeDescendants = true) {},
                    ) {
                        val swatchShape = RoundedCornerShape(2.dp)
                        if (item.swatch == RunleafChartLegendSwatch.Unobserved) {
                            val stripe = openCodeColor("text-strong")
                            Canvas(
                                modifier =
                                    Modifier
                                        .size(8.dp)
                                        .clip(swatchShape)
                                        .border(0.5.dp, openCodeColor("border-weak-base"), swatchShape),
                            ) {
                                drawRunleafUnobserved(stripe, Offset.Zero, size)
                            }
                        } else {
                            Box(
                                modifier =
                                    Modifier
                                        .size(8.dp)
                                        .clip(swatchShape)
                                        .background(item.swatch.color()),
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = item.label, style = MaterialTheme.typography.labelSmall, color = openCodeColor("text-base"))
                    }
                }
            }
        }
    }
}

/** One headline number on the chart card surface. */
@Composable
fun RunleafStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    RunleafChartSurface(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = openCodeColor("text-weak"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = openCodeColor("text-strong"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!detail.isNullOrEmpty()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = openCodeColor("text-base"),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

enum class RunleafProportionTone {
    Warning,
    Error,
    Info,
}

/** Label, a track filled to [fraction], and a count: one share of a whole. */
@Composable
fun RunleafProportionRow(
    label: String,
    count: String,
    fraction: Double,
    modifier: Modifier = Modifier,
    tone: RunleafProportionTone = RunleafProportionTone.Warning,
) {
    val fill =
        when (tone) {
            RunleafProportionTone.Warning -> openCodeColor("warning")
            RunleafProportionTone.Error -> openCodeColor("error")
            RunleafProportionTone.Info -> openCodeColor("info")
        }
    val track = openCodeColor("border-weaker-base")
    Row(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-strong"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.42f),
        )
        Box(
            modifier =
                Modifier
                    .weight(0.46f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(track),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction.toFloat().coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(fill),
            )
        }
        Text(
            text = count,
            style = MaterialTheme.typography.bodySmall,
            color = openCodeColor("text-base"),
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.12f),
        )
    }
}
