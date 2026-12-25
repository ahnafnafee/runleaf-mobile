package dev.runleaf.mobile.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.theme.openCodeColor

private val ConnectionStatusDotSize = 6.dp
private val ConnectionStatusDotSpacing = 4.dp

enum class RunleafSessionConnectionStatus(
    @param:StringRes val label: Int,
) {
    Live(R.string.live_updates_status_live),
    Connecting(R.string.live_updates_status_connecting),
    Offline(R.string.live_updates_status_offline),
    AuthFailed(R.string.live_updates_status_auth_failed),
}

/** "Live updates <status>", read by accessibility services. */
@Composable
internal fun RunleafSessionConnectionStatus.accessibilityLabel(): String =
    stringResource(R.string.live_updates_accessibility_label, stringResource(label))

@Composable
fun RunleafConnectionStatusLabel(
    status: RunleafSessionConnectionStatus,
    modifier: Modifier = Modifier,
) {
    val description = status.accessibilityLabel()
    Row(
        modifier =
            modifier.semantics {
                contentDescription = description
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConnectionStatusDotSpacing),
    ) {
        Box(
            modifier =
                Modifier
                    .size(ConnectionStatusDotSize)
                    .background(status.dotColor(), CircleShape),
        )
        Text(
            text = stringResource(status.label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun RunleafSessionConnectionStatus.dotColor(): Color =
    when (this) {
        RunleafSessionConnectionStatus.Live -> openCodeColor("success")
        RunleafSessionConnectionStatus.Connecting -> openCodeColor("warning")
        RunleafSessionConnectionStatus.Offline,
        RunleafSessionConnectionStatus.AuthFailed,
        -> openCodeColor("error")
    }
