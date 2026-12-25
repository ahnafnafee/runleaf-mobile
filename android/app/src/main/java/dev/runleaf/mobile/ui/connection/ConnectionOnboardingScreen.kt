package dev.runleaf.mobile.ui.connection

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafReadableColumn

@Composable
fun ConnectionOnboardingScreen(
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRunleafServeClick: (() -> Unit)? = null,
) {
    RunleafReadableColumn(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.connection_onboarding_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(if (onRunleafServeClick == null) R.string.connection_onboarding_body else R.string.runleaf_tunnel_onboarding),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(
                    stringResource(if (onRunleafServeClick == null) R.string.connection_onboarding_connect else R.string.runleaf_tunnel_title),
                ),
                onClick = onRunleafServeClick ?: onConnectClick,
            )
            if (onRunleafServeClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.runleaf_tunnel_connect_opencode)),
                    contrast = RunleafButtonContrast.Low,
                    onClick = onConnectClick,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
