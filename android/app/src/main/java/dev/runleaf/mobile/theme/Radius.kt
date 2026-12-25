package dev.runleaf.mobile.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Shared corner radii for design-system components. */
object RunleafRadius {
    val small = 8.dp
    val medium = 12.dp

    /** A floating pill's corner (half its 36 dp height), for cards anchored to a pill. */
    val large = 18.dp
    val pill = 999.dp
}

val RunleafSmallShape = RoundedCornerShape(RunleafRadius.small)
val RunleafMediumShape = RoundedCornerShape(RunleafRadius.medium)
val RunleafLargeShape = RoundedCornerShape(RunleafRadius.large)
val RunleafPillShape = RoundedCornerShape(RunleafRadius.pill)
