package dev.runleaf.mobile.ui.componentgallery.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.icons.RunleafIcons
import kotlin.math.max

private val IconCellMinWidth = 80.dp
private val IconGridSpacing = 12.dp

@Composable
fun IconsGalleryScreen(modifier: Modifier = Modifier) {
    val icons =
        listOf(
            "add" to RunleafIcons.Add,
            "arrow_back" to RunleafIcons.ArrowBack,
            "arrow_forward" to RunleafIcons.ArrowForward,
            "arrow_upward" to RunleafIcons.ArrowUpward,
            "arrow_warm_up" to RunleafIcons.ArrowWarmUp,
            "arrow_downward" to RunleafIcons.ArrowDownward,
            "check" to RunleafIcons.Check,
            "chevron_right" to RunleafIcons.ChevronRight,
            "keyboard_arrow_down" to RunleafIcons.KeyboardArrowDown,
            "close" to RunleafIcons.Close,
            "content_copy" to RunleafIcons.ContentCopy,
            "collapse_content" to RunleafIcons.CollapseContent,
            "delete" to RunleafIcons.Delete,
            "description" to RunleafIcons.Description,
            "edit" to RunleafIcons.Edit,
            "expand_content" to RunleafIcons.ExpandContent,
            "agent" to RunleafIcons.Agent,
            "folder" to RunleafIcons.Folder,
            "create_new_folder" to RunleafIcons.CreateNewFolder,
            "folder_check" to RunleafIcons.FolderCheck,
            "list" to RunleafIcons.List,
            "mic" to RunleafIcons.Mic,
            "more_vert" to RunleafIcons.MoreVert,
            "search" to RunleafIcons.Search,
            "settings" to RunleafIcons.Settings,
            "terminal" to RunleafIcons.Terminal,
            "architecture" to RunleafIcons.Architecture,
            "archive" to RunleafIcons.Archive,
            "cloud" to RunleafIcons.Cloud,
            "stop" to RunleafIcons.Stop,
            "stop_circle" to RunleafIcons.StopCircle,
            "subdirectory_arrow_right" to RunleafIcons.SubdirectoryArrowRight,
            "undo" to RunleafIcons.Undo,
            "redo" to RunleafIcons.Redo,
            "call_split" to RunleafIcons.CallSplit,
            "vertical_align_center" to RunleafIcons.VerticalAlignCenter,
            "radio_button_checked" to RunleafIcons.RadioButtonChecked,
            "radio_button_unchecked" to RunleafIcons.RadioButtonUnchecked,
            "widgets" to RunleafIcons.Widgets,
            "slash" to RunleafIcons.Slash,
        )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Lucide catalog from icons/manifest.yaml",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns =
                max(
                    1,
                    ((maxWidth + IconGridSpacing) / (IconCellMinWidth + IconGridSpacing)).toInt(),
                )
            val cellWidth = (maxWidth - IconGridSpacing * (columns - 1)) / columns

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                icons.chunked(columns).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(IconGridSpacing),
                    ) {
                        rowIcons.forEach { (name, vector) ->
                            Column(
                                modifier =
                                    Modifier
                                        .width(cellWidth)
                                        .heightIn(min = 72.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = vector,
                                    contentDescription = name,
                                    modifier = Modifier.size(24.dp),
                                    tint = openCodeColor("icon-strong-base"),
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
