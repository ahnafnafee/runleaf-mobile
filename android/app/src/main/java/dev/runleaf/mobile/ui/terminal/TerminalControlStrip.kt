package dev.runleaf.mobile.ui.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.icons.RunleafIcons

@Composable
fun TerminalControlStrip(
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctrlCLabel = stringResource(R.string.terminal_key_ctrl_c)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RunleafButton(
            variant = RunleafButtonVariant.CompactText(CTRL_C_CAP),
            contrast = RunleafButtonContrast.Destructive,
            onClick = { onSend("\u0003") },
            modifier = Modifier.clearAndSetSemantics { contentDescription = ctrlCLabel },
        )
        RunleafButton(
            variant = RunleafButtonVariant.CompactText(stringResource(R.string.terminal_key_esc)),
            contrast = RunleafButtonContrast.Low,
            onClick = { onSend("\u001b") },
        )
        RunleafButton(
            variant = RunleafButtonVariant.CompactText(stringResource(R.string.terminal_key_tab)),
            contrast = RunleafButtonContrast.Low,
            onClick = { onSend("\t") },
        )
        Spacer(modifier = Modifier.weight(1f))
        // Cursor keys are physical: Left sends ESC [ D whatever the reading order, so the
        // cluster stays left-to-right and its arrows do not mirror.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RunleafButton(
                    variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowUpward, stringResource(R.string.terminal_key_up)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { onSend("\u001b[A") },
                )
                RunleafButton(
                    variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowDownward, stringResource(R.string.terminal_key_down)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { onSend("\u001b[B") },
                )
                RunleafButton(
                    variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowBack, stringResource(R.string.terminal_key_left)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { onSend("\u001b[D") },
                )
                RunleafButton(
                    variant = RunleafButtonVariant.IconSquare(RunleafIcons.ArrowForward, stringResource(R.string.terminal_key_right)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = { onSend("\u001b[C") },
                )
            }
        }
    }
}

/** The Ctrl-C key cap is a keyboard symbol and stays as is; its spoken label is translated. */
private const val CTRL_C_CAP = "^C"
