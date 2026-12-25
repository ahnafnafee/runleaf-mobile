package dev.runleaf.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.icons.RunleafIcons

data class RunleafEmptyStateAction(
    val title: String,
    val onClick: () -> Unit,
)

@Composable
fun RunleafEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primaryAction: RunleafEmptyStateAction? = null,
    secondaryAction: RunleafEmptyStateAction? = null,
) {
    require(title.isNotBlank()) { "RunleafEmptyState requires a non-blank title" }
    require(message.isNotBlank()) { "RunleafEmptyState requires a non-blank message" }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (primaryAction != null || secondaryAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            if (primaryAction != null) {
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(primaryAction.title),
                    onClick = primaryAction.onClick,
                )
            }
            if (secondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(secondaryAction.title),
                    onClick = secondaryAction.onClick,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RunleafEmptyStatePreview() {
    RunleafTheme {
        RunleafEmptyState(
            title = "No projects yet",
            message = "Tap the Add project icon below to choose a folder on your server.",
            icon = RunleafIcons.CreateNewFolder,
            modifier = Modifier.height(320.dp),
        )
    }
}
