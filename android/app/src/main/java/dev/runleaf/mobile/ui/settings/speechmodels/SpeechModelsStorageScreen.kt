package dev.runleaf.mobile.ui.settings.speechmodels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** Settings › Speech models › Storage, wired to its Screen Model. */
@Composable
fun SpeechModelsStorageRoute(
    viewModel: SpeechModelsViewModel,
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        SpeechModelsStorageScreen(
            state = state,
            onNavigateBack = onNavigateBack,
            onRemove = viewModel::askRemove,
            detailControl = detailControl,
        )
        SpeechModelsRemovalDialog(state.removal, viewModel::confirmRemoval, viewModel::dismissRemoval)
        SpeechModelsSnackbar(
            snackbar = state.snackbar?.takeIf { it is SpeechModelsSnackbar.Removed },
            onDismissed = viewModel::consumeSnackbar,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
fun SpeechModelsStorageScreen(
    state: SpeechModelsUiState,
    onNavigateBack: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = stringResource(R.string.speech_models_storage),
            subtitle = if (state.storage.isEmpty()) null else speechModelTotals(state.storage.size, state.storageBytes),
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            if (state.loaded && state.storage.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RunleafEmptyState(
                        title = stringResource(R.string.speech_models_empty_title),
                        message = stringResource(R.string.speech_models_empty_text),
                        icon = RunleafIcons.Archive,
                        modifier = Modifier.testTag("speechModelsStorageEmpty"),
                    )
                }
                return@RunleafReadableColumn
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.storage.forEach { row ->
                    val inUse = stringResource(R.string.speech_models_in_use).takeIf { row.inUse }
                    val removeLabel = stringResource(R.string.speech_models_remove_named, row.model.name)
                    RunleafListItem(
                        title = row.model.name,
                        subtitle = joinedSpeechText(listOfNotNull(speechModelSize(row.model.bytes), inUse)),
                        style = RunleafListItemStyle.Card,
                        trailing = {
                            RunleafButton(
                                variant = RunleafButtonVariant.IconCircle(RunleafIcons.Delete, removeLabel),
                                onClick = { onRemove(row.model.id) },
                                contrast = RunleafButtonContrast.Low,
                                modifier = Modifier.testTag("speechModelRemove_${row.model.id}"),
                            )
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).testTag("speechModelStored_${row.model.id}"),
                    )
                }
            }
        }
    }
}

/** Remove <model>?: what it frees, and what dictation does after when it was in use. */
@Composable
fun SpeechModelsRemovalDialog(
    removal: SpeechModelsRemoval?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val frees = removal?.let { stringResource(R.string.speech_models_frees, speechModelSize(it.model.bytes)) }.orEmpty()
    val after =
        when {
            removal == null || !removal.inUse -> null
            removal.next != null -> stringResource(R.string.speech_models_switches_to, speechModelName(removal.next))
            else -> stringResource(R.string.speech_models_stops)
        }
    RunleafDialog(
        visible = removal != null,
        title = removal?.let { stringResource(R.string.speech_models_remove_title, it.model.name) }.orEmpty(),
        subtitle = listOfNotNull(frees, after).joinToString(" "),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_remove),
                destructive = true,
                onClick = onConfirm,
            ),
        secondaryOption = RunleafDialogOption(title = stringResource(R.string.common_cancel), onClick = onDismiss),
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("speechModelsRemoveDialog"),
    )
}
