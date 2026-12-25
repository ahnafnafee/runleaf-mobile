package dev.runleaf.mobile.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafBottomSheet
import dev.runleaf.mobile.ui.components.RunleafBottomSheetHeight
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonSize
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustration
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustrationTopic
import dev.runleaf.mobile.ui.components.openCodeBottomSheetContentInset

object RecentsPromoSheetTags {
    const val SHEET = "recentsPromoSheet"
    const val TRY = "recentsPromoTry"
    const val NOT_NOW = "recentsPromoNotNow"
}

/**
 * The one-time sheet inviting the day-by-day Home to try Recents (#1238). Swipe down and a tap
 * outside count as Not now.
 */
@Composable
fun RecentsPromoSheet(
    visible: Boolean,
    onTry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RunleafBottomSheet(
        visible = visible,
        title = stringResource(R.string.recents_promo_title),
        onDismissRequest = onDismiss,
        modifier = modifier.testTag(RecentsPromoSheetTags.SHEET),
        // Every line in view: the illustration, the body and the footer.
        height = RunleafBottomSheetHeight.FitAllContent,
        pinnedBottom = {
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.recents_promo_try)),
                onClick = onTry,
                size = RunleafButtonSize.Large,
                modifier = Modifier.testTag(RecentsPromoSheetTags.TRY),
            )
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.recents_promo_not_now)),
                onClick = onDismiss,
                contrast = RunleafButtonContrast.Text,
                size = RunleafButtonSize.Large,
                modifier =
                    Modifier
                        .padding(top = 8.dp)
                        .testTag(RecentsPromoSheetTags.NOT_NOW),
            )
            Text(
                text = stringResource(R.string.recents_promo_switch_back),
                style = MaterialTheme.typography.labelMedium,
                color = openCodeColor("text-weak"),
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
            )
        },
    ) {
        Column(
            modifier = Modifier.openCodeBottomSheetContentInset(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RunleafSkeletonIllustration(
                topic = RunleafSkeletonIllustrationTopic.RecentsHome,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(openCodeColor("surface-raised-base"))
                        .padding(top = 20.dp),
            )
            Text(
                text = stringResource(R.string.recents_promo_body),
                style = MaterialTheme.typography.bodyMedium,
                color = openCodeColor("text-base"),
            )
        }
    }
}
