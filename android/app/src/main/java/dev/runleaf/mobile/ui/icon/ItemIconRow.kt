package dev.runleaf.mobile.ui.icon

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.icon.ItemIcon
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.ui.components.BadgeSubject
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSectionHeaderInset
import dev.runleaf.mobile.ui.components.badgeDecorator
import dev.runleaf.mobile.ui.components.displayName

/**
 * What an icon is, in words: "Automatic · Blue" with nothing customised, else the glyph ("Emoji
 * 🚀" or "Letter") and the color (a picked name, or "Auto · Blue").
 */
@Composable
fun itemIconSummary(
    icon: ItemIcon?,
    color: LetterAccent,
): String {
    val name = color.displayName()
    if (icon == null || icon.isAutomatic) return stringResource(R.string.item_icon_summary_automatic, name)
    val colorPart = if (icon.color != null) name else stringResource(R.string.item_icon_auto_color, name)
    val emoji = icon.emoji
    return if (emoji != null) {
        stringResource(R.string.item_icon_summary_emoji, emoji, colorPart)
    } else {
        stringResource(R.string.item_icon_summary_letter, colorPart)
    }
}

/** Edit server's Icon section: the badge, "Icon", and its summary; a tap opens the editor. */
@Composable
fun ServerIconSection(
    subject: BadgeSubject,
    icon: ItemIcon?,
    color: LetterAccent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier) {
        RunleafSectionHeader(title = stringResource(R.string.item_icon_row_title), inset = RunleafSectionHeaderInset.Flush)
        RunleafListItem(
            title = stringResource(R.string.item_icon_row_title),
            subtitle = itemIconSummary(icon, color),
            style = RunleafListItemStyle.Card,
            startDecorator = badgeDecorator(subject),
            accessory = RunleafListItemAccessory.Disclosure,
            enabled = enabled,
            onClick = onClick,
            modifier = Modifier.testTag(ItemIconRowTags.SERVER_ICON_ROW),
        )
    }
}

object ItemIconRowTags {
    const val SERVER_ICON_ROW = "edit_server_icon_row"
}
