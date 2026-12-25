package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBandChart
import dev.runleaf.mobile.ui.components.RunleafBandChartBackground
import dev.runleaf.mobile.ui.components.RunleafBandChartPoint
import dev.runleaf.mobile.ui.components.RunleafBarChart
import dev.runleaf.mobile.ui.components.RunleafChartAxisLabels
import dev.runleaf.mobile.ui.components.RunleafChartCard
import dev.runleaf.mobile.ui.components.RunleafChartLegendItem
import dev.runleaf.mobile.ui.components.RunleafChartLegendSwatch
import dev.runleaf.mobile.ui.components.RunleafChartTone
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafProportionRow
import dev.runleaf.mobile.ui.components.RunleafProportionTone
import dev.runleaf.mobile.ui.components.RunleafSparkline
import dev.runleaf.mobile.ui.components.RunleafStatTile
import dev.runleaf.mobile.ui.components.RunleafStatusStrip
import dev.runleaf.mobile.ui.components.RunleafStatusStripSegment
import dev.runleaf.mobile.ui.components.StartDecorator
import kotlin.math.sin

internal val sparkValues: List<Double?> =
    (0 until 60).map { index -> if (index in 38..40) null else 24.0 + 6 * sin(index / 4.0) + (index % 7) }

internal val bandPoints: List<RunleafBandChartPoint> =
    (0 until 48).map { index ->
        when (index) {
            in 0..5 -> RunleafBandChartPoint(null, null, RunleafBandChartBackground.Unobserved)
            in 20..21 -> RunleafBandChartPoint(null, null, RunleafBandChartBackground.Error)
            22 -> RunleafBandChartPoint(60.0, 140.0, RunleafBandChartBackground.Warning)
            else -> RunleafBandChartPoint(22.0 + (index % 5) * 3, 48.0 + (index % 9) * 6)
        }
    }

internal val stripSegments: List<RunleafStatusStripSegment> =
    (0 until 96).map { index ->
        when {
            index < 10 -> RunleafStatusStripSegment.Unobserved
            index in 40..42 -> RunleafStatusStripSegment.Error
            index in 43..45 || index == 70 -> RunleafStatusStripSegment.Warning
            else -> RunleafStatusStripSegment.Success
        }
    }

@Composable
private fun GalleryLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelSmall, color = openCodeColor("text-weaker"))
}

@Composable
fun ChartsGalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GalleryLabel("Sparkline · success, with a gap")
        ChartsGallerySparkline(tone = RunleafChartTone.Success, height = 56.dp)
        GalleryLabel("Sparkline · warning, gaps hidden")
        ChartsGallerySparkline(tone = RunleafChartTone.Warning, height = 40.dp, showsGaps = false)
        ChartsGalleryBandCard()
        ChartsGalleryStripCard()
        ChartsGalleryBarCard()
        ChartsGalleryStatTiles()
        ChartsGalleryProportionCard()
        GalleryLabel("List Item · footer")
        ChartsGalleryListItemFooter()
    }
}

// The samples below are shared with the debug Component Capture registry.

@Composable
internal fun ChartsGallerySparkline(
    tone: RunleafChartTone,
    height: Dp,
    showsGaps: Boolean = true,
) {
    RunleafSparkline(values = sparkValues, tone = tone, showsGaps = showsGaps, modifier = Modifier.fillMaxWidth().height(height))
}

@Composable
internal fun ChartsGalleryBandCard() {
    RunleafChartCard(
        title = "Latency",
        summary = "median 24 ms · p95 61 ms",
        axisLabels = RunleafChartAxisLabels(start = "24 h ago", end = "now"),
        legend =
            listOf(
                RunleafChartLegendItem("Median", RunleafChartLegendSwatch.Interactive),
                RunleafChartLegendItem("p95", RunleafChartLegendSwatch.InteractiveWeak),
                RunleafChartLegendItem("Offline", RunleafChartLegendSwatch.Error),
                RunleafChartLegendItem("Not measured", RunleafChartLegendSwatch.Unobserved),
            ),
    ) {
        RunleafBandChart(
            points = bandPoints,
            valueLabel = { "${it.toInt()} ms" },
            modifier = Modifier.fillMaxWidth().height(120.dp),
        )
    }
}

@Composable
internal fun ChartsGalleryStripCard() {
    RunleafChartCard(
        title = "Connection",
        summary = "97.4% live",
        axisLabels = RunleafChartAxisLabels(start = "24 h ago", middle = "12 h", end = "now"),
        legend =
            listOf(
                RunleafChartLegendItem("Live", RunleafChartLegendSwatch.Success),
                RunleafChartLegendItem("Unsteady", RunleafChartLegendSwatch.Warning),
                RunleafChartLegendItem("Down", RunleafChartLegendSwatch.Error),
                RunleafChartLegendItem("Not measured", RunleafChartLegendSwatch.Unobserved),
            ),
    ) {
        RunleafStatusStrip(segments = stripSegments)
    }
}

@Composable
internal fun ChartsGalleryBarCard() {
    RunleafChartCard(title = "Reconnects", summary = "4 reconnects") {
        RunleafBarChart(
            values = (0 until 48).map { if (it % 11 == 3) (it % 3 + 1).toDouble() else 0.0 },
            unobservedSlots = (18..21).toSet(),
            tone = RunleafChartTone.Warning,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        )
    }
}

@Composable
internal fun ChartsGalleryStatTiles() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RunleafStatTile(label = "Uptime", value = "99.97%", detail = "of 6 h 12 m measured", modifier = Modifier.weight(1f))
        RunleafStatTile(label = "Reconnects", value = "0", detail = "no drops", modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun ChartsGalleryProportionCard() {
    RunleafChartCard(title = "Errors") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafProportionRow(label = "Heartbeat stall", count = "6", fraction = 0.6, tone = RunleafProportionTone.Warning)
            RunleafProportionRow(label = "Server error", count = "3", fraction = 0.3, tone = RunleafProportionTone.Error)
            RunleafProportionRow(label = "Other", count = "1", fraction = 0.1, tone = RunleafProportionTone.Info)
        }
    }
}

@Composable
internal fun ChartsGalleryListItemFooter() {
    RunleafListItem(
        title = "Workstation",
        subtitle = "192.168.1.2:4096",
        subtitleReadsLeftToRight = true,
        status = RunleafListItemStatus("Active", RunleafListItemStatusTone.Success),
        style = RunleafListItemStyle.Card,
        startDecorator = StartDecorator.Letter('W', LetterAccent.Cyan),
        onClick = {},
        footer = { ChartsGalleryFooterSparkline() },
    )
}

/** The sparkline a List Item footer carries. */
@Composable
internal fun ChartsGalleryFooterSparkline() {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        RunleafSparkline(values = sparkValues, modifier = Modifier.fillMaxWidth().height(40.dp))
    }
}
