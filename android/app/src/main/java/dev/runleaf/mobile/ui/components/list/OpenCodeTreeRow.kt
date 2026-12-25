package dev.runleaf.mobile.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.RunleafRadius
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafFileIcon
import dev.runleaf.mobile.ui.icons.RunleafFileIconKind
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** Indent added per tree depth level. */
val RunleafTreeRowIndent: Dp = 16.dp

private val TreeRowBaseInset = 8.dp
private val TreeRowMinHeight = 36.dp
private val TreeRowMinHeightWithSubtitle = 48.dp
private val TreeRowDisclosureSlot = 20.dp
private val TreeRowIconSize = 18.dp
private val TreeRowSpacing = 6.dp
private const val TREE_ROW_DIMMED_ALPHA = 0.5f

enum class RunleafTreeRowDisclosure {
    /** Leaf row: the disclosure slot stays empty so titles align. */
    None,
    Collapsed,
    Expanded,
}

/** Leading icon of a [RunleafTreeRow]. */
sealed interface RunleafTreeRowIcon {
    /** A catalog glyph tinted with the row's icon colour. */
    data class Glyph(
        val icon: ImageVector,
    ) : RunleafTreeRowIcon

    /**
     * The colour [RunleafFileIcon] for [path]. Rows with a disclosure use the folder art,
     * open when [RunleafTreeRowDisclosure.Expanded].
     */
    data class FileType(
        val path: String,
    ) : RunleafTreeRowIcon
}

enum class RunleafTreeRowState {
    Normal,
    Selected,

    /** De-emphasised, for example a `.gitignore`d entry; pair with a tag. */
    Dimmed,

    /** Children are loading: shows a trailing spinner. */
    Loading,
}

/** [RunleafTreeRow] with a catalog glyph as its leading icon. */
@Composable
fun RunleafTreeRow(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    depth: Int = 0,
    subtitle: String? = null,
    disclosure: RunleafTreeRowDisclosure = RunleafTreeRowDisclosure.None,
    state: RunleafTreeRowState = RunleafTreeRowState.Normal,
    tag: String? = null,
    onClick: (() -> Unit)? = null,
) {
    RunleafTreeRow(
        title = title,
        icon = RunleafTreeRowIcon.Glyph(icon),
        modifier = modifier,
        depth = depth,
        subtitle = subtitle,
        disclosure = disclosure,
        state = state,
        tag = tag,
        onClick = onClick,
    )
}

/**
 * One row of a hierarchical list (File Browser tree, find results). Depth indents by
 * [RunleafTreeRowIndent]; folders show a rotating disclosure chevron.
 */
@Composable
fun RunleafTreeRow(
    title: String,
    icon: RunleafTreeRowIcon,
    modifier: Modifier = Modifier,
    depth: Int = 0,
    subtitle: String? = null,
    disclosure: RunleafTreeRowDisclosure = RunleafTreeRowDisclosure.None,
    state: RunleafTreeRowState = RunleafTreeRowState.Normal,
    tag: String? = null,
    onClick: (() -> Unit)? = null,
) {
    require(title.isNotBlank()) { "Tree Row requires a non-blank title" }
    val selected = state == RunleafTreeRowState.Selected
    val contentAlpha = if (state == RunleafTreeRowState.Dimmed) TREE_ROW_DIMMED_ALPHA else 1f
    val shape = RoundedCornerShape(RunleafRadius.small)
    // ChevronRight auto-mirrors in RTL, so it turns the other way to point down when expanded.
    val expandedRotation = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -90f else 90f
    val chevronRotation by animateFloatAsState(
        targetValue = if (disclosure == RunleafTreeRowDisclosure.Expanded) expandedRotation else 0f,
        label = "treeRowDisclosure",
    )
    val resolvedSubtitle = subtitle?.takeIf { it.isNotBlank() }
    val expandedLabel = stringResource(R.string.common_expanded)
    val collapsedLabel = stringResource(R.string.common_collapsed)
    val description =
        listOfNotNull(
            title,
            if (disclosure == RunleafTreeRowDisclosure.None) null else "folder",
            resolvedSubtitle,
            tag,
        ).joinToString(", ")
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = TreeRowBaseInset)
                .clip(shape)
                .background(if (selected) openCodeColor("surface-raised-base") else Color.Transparent, shape)
                .then(
                    if (onClick != null) {
                        Modifier.openCodeFocusRing(shape).clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ).heightIn(min = if (resolvedSubtitle != null) TreeRowMinHeightWithSubtitle else TreeRowMinHeight)
                .padding(start = RunleafTreeRowIndent * depth.coerceAtLeast(0), end = TreeRowBaseInset)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                    this.selected = selected
                    when (disclosure) {
                        RunleafTreeRowDisclosure.Expanded -> stateDescription = expandedLabel
                        RunleafTreeRowDisclosure.Collapsed -> stateDescription = collapsedLabel
                        RunleafTreeRowDisclosure.None -> Unit
                    }
                },
        horizontalArrangement = Arrangement.spacedBy(TreeRowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(TreeRowDisclosureSlot), contentAlignment = Alignment.Center) {
            if (disclosure != RunleafTreeRowDisclosure.None) {
                Icon(
                    imageVector = RunleafIcons.ChevronRight,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .size(16.dp)
                            .rotate(chevronRotation),
                    tint = openCodeColor("icon-base"),
                )
            }
        }
        when (icon) {
            is RunleafTreeRowIcon.Glyph ->
                Icon(
                    imageVector = icon.icon,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .size(TreeRowIconSize)
                            .alpha(contentAlpha),
                    tint = if (selected) openCodeColor("icon-strong-base") else openCodeColor("icon-base"),
                )
            is RunleafTreeRowIcon.FileType ->
                RunleafFileIcon(
                    path = icon.path,
                    modifier = Modifier.alpha(contentAlpha),
                    kind =
                        if (disclosure == RunleafTreeRowDisclosure.None) {
                            RunleafFileIconKind.File
                        } else {
                            RunleafFileIconKind.Directory
                        },
                    expanded = disclosure == RunleafTreeRowDisclosure.Expanded,
                    size = TreeRowIconSize,
                )
        }
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .alpha(contentAlpha)
                    .padding(vertical = 6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = openCodeColor("text-strong"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (resolvedSubtitle != null) {
                Text(
                    text = resolvedSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = openCodeColor("text-weaker"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (tag != null) {
            RunleafTag(title = tag)
        }
        if (state == RunleafTreeRowState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = openCodeColor("text-base"),
                trackColor = openCodeColor("border-weaker-base"),
            )
        }
    }
}

@Preview(showBackground = true, name = "Tree Row")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Tree Row Dark")
@Composable
private fun RunleafTreeRowPreview() {
    RunleafTheme {
        Column {
            RunleafTreeRow("src", RunleafIcons.Folder, disclosure = RunleafTreeRowDisclosure.Expanded)
            RunleafTreeRow("main.kt", RunleafIcons.Description, depth = 1, state = RunleafTreeRowState.Selected)
            RunleafTreeRow(
                "build",
                RunleafIcons.Folder,
                disclosure = RunleafTreeRowDisclosure.Collapsed,
                state = RunleafTreeRowState.Dimmed,
                tag = "ignored",
            )
            RunleafTreeRow(
                "docs",
                RunleafIcons.Folder,
                disclosure = RunleafTreeRowDisclosure.Expanded,
                state = RunleafTreeRowState.Loading,
            )
            RunleafTreeRow("Button.kt", RunleafIcons.Description, subtitle = "ui/components")
        }
    }
}
