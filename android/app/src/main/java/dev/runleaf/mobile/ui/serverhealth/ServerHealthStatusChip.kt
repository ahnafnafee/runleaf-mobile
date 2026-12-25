package dev.runleaf.mobile.ui.serverhealth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.domain.serverhealth.ServerHealthConnectionState
import dev.runleaf.mobile.theme.RunleafPillShape
import dev.runleaf.mobile.ui.components.RunleafChartTone
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone
import dev.runleaf.mobile.ui.components.RunleafPulsingDot
import dev.runleaf.mobile.ui.components.background
import dev.runleaf.mobile.ui.components.foreground

internal fun ServerHealthConnectionState.statusTone(): RunleafListItemStatusTone =
    when (this) {
        ServerHealthConnectionState.Live -> RunleafListItemStatusTone.Success
        ServerHealthConnectionState.Connecting -> RunleafListItemStatusTone.Interactive
        ServerHealthConnectionState.Reconnecting -> RunleafListItemStatusTone.Warning
        ServerHealthConnectionState.Offline -> RunleafListItemStatusTone.Error
        ServerHealthConnectionState.AuthFailed -> RunleafListItemStatusTone.Error
        ServerHealthConnectionState.Stopped -> RunleafListItemStatusTone.Stale
    }

internal fun ServerHealthConnectionState.sparklineTone(): RunleafChartTone =
    if (this == ServerHealthConnectionState.Live) RunleafChartTone.Success else RunleafChartTone.Warning

/** Dot and label for the connection state; the dot pulses while live. */
@Composable
fun ServerHealthStatusChip(
    state: ServerHealthConnectionState,
    modifier: Modifier = Modifier,
) {
    val tone = state.statusTone()
    val foreground = tone.foreground()
    Row(
        modifier =
            modifier
                .clip(RunleafPillShape)
                .background(tone.background())
                .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        RunleafPulsingDot(color = foreground, animated = state == ServerHealthConnectionState.Live)
        Text(
            text = stringResource(ServerHealthFormat.statusLabel(state)),
            color = foreground,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}
