package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.connection.ConnectionProfile
import dev.runleaf.mobile.domain.connection.ConnectionProfileIdentity
import dev.runleaf.mobile.ui.components.BadgeSubject
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.badgeDecorator
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.connection.listCaption
import dev.runleaf.mobile.ui.connection.listStatus
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.serverhealth.ServerHealthQuickViewFooter
import dev.runleaf.mobile.ui.text.resolve

@Composable
fun ServersScreen(
    uiState: ServersUiState,
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl? = null,
    onAddServer: () -> Unit,
    onSelectProfile: (ConnectionProfile) -> Unit,
    onEditProfile: (ConnectionProfile) -> Unit,
    modifier: Modifier = Modifier,
    onOpenHealth: (String) -> Unit = {},
) {
    val activeLabel = stringResource(R.string.servers_status_active)
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            RunleafTopBar(
                title = stringResource(R.string.servers_title),
                subtitle = uiState.profileCountLabel.resolve(),
                leading = openCodeDetailLeading(detailControl, onNavigateBack),
                showDivider = true,
            )
            RunleafReadableColumn(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RunleafSectionHeader(title = stringResource(R.string.servers_saved))
                        uiState.profiles.forEach { profile ->
                            val isActive = profile.id == uiState.activeId
                            RunleafListItem(
                                title = profile.displayName,
                                subtitle = ConnectionProfileIdentity.hostLabel(profile.baseUrl),
                                subtitleReadsLeftToRight = true,
                                caption = profile.listCaption(isActive = isActive),
                                status = profile.listStatus(isActive = isActive, activeLabel = activeLabel),
                                style = RunleafListItemStyle.Card,
                                startDecorator = badgeDecorator(BadgeSubject.server(profile.id, profile.displayName)),
                                // A tap makes the server active; Edit (and Remove inside it) is the trailing button.
                                onClick = if (isActive) null else ({ onSelectProfile(profile) }),
                                trailing = {
                                    RunleafButton(
                                        variant =
                                            RunleafButtonVariant.IconCircle(
                                                RunleafIcons.Edit,
                                                stringResource(R.string.servers_edit_profile, profile.displayName),
                                            ),
                                        contrast = RunleafButtonContrast.Low,
                                        onClick = { onEditProfile(profile) },
                                    )
                                },
                                modifier = Modifier.padding(horizontal = 16.dp),
                                footer =
                                    uiState.healthQuickView?.takeIf { isActive }?.let { quickView ->
                                        { ServerHealthQuickViewFooter(quickView, onClick = { onOpenHealth(profile.id) }) }
                                    },
                            )
                        }
                    }
                    RunleafButton(
                        variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.servers_add)),
                        onClick = onAddServer,
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                    )
                }
            }
        }
    }
}
