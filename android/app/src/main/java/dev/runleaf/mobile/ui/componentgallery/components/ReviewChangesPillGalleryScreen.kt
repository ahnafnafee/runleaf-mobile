package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ui.components.RunleafChoiceBadge
import dev.runleaf.mobile.ui.components.RunleafReviewChangesPill
import dev.runleaf.mobile.ui.components.RunleafReviewChangesPillVariant

@Composable
fun ReviewChangesPillGalleryScreen(modifier: Modifier = Modifier) {
    var enabled by rememberSaveable { mutableStateOf(true) }
    var summary by rememberSaveable { mutableStateOf(ReviewChangesPillGallerySummary.Mixed) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Interactive", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Review mixed, additions-only, deletions-only, zero-line, singular, plural, and disabled states.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge("Mixed", summary == ReviewChangesPillGallerySummary.Mixed, onClick = {
                summary =
                    ReviewChangesPillGallerySummary.Mixed
            })
            RunleafChoiceBadge("+ only", summary == ReviewChangesPillGallerySummary.AdditionsOnly, onClick = {
                summary =
                    ReviewChangesPillGallerySummary.AdditionsOnly
            })
            RunleafChoiceBadge("− only", summary == ReviewChangesPillGallerySummary.DeletionsOnly, onClick = {
                summary =
                    ReviewChangesPillGallerySummary.DeletionsOnly
            })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RunleafChoiceBadge("Zero lines", summary == ReviewChangesPillGallerySummary.ZeroLine, onClick = {
                summary =
                    ReviewChangesPillGallerySummary.ZeroLine
            })
            RunleafChoiceBadge("1 file", summary == ReviewChangesPillGallerySummary.Singular, onClick = {
                summary =
                    ReviewChangesPillGallerySummary.Singular
            })
            RunleafChoiceBadge("Enabled", enabled, onClick = { enabled = !enabled })
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RunleafReviewChangesPill(
                variant = RunleafReviewChangesPillVariant.LatestTurn,
                changedFileCount = summary.changedFileCount,
                additions = summary.additions,
                deletions = summary.deletions,
                enabled = enabled,
                onClick = {},
            )
        }
    }
}

internal enum class ReviewChangesPillGallerySummary(
    val changedFileCount: Int,
    val additions: Int,
    val deletions: Int,
) {
    Mixed(5, 12, 3),
    AdditionsOnly(5, 12, 0),
    DeletionsOnly(5, 0, 3),
    ZeroLine(5, 0, 0),
    Singular(1, 1, 1),
}
