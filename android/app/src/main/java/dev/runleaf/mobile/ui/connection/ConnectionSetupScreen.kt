package dev.runleaf.mobile.ui.connection

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.platform.rememberGuardedLauncher
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSnackbarHost
import dev.runleaf.mobile.ui.components.RunleafSnackbarMessage
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarAction
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

@Composable
fun ConnectionSetupScreen(
    uiState: ConnectionSetupUiState,
    onNavigateBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onBaseUrlChanged: (String) -> Unit,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onCredentialSegmentChanged: (ConnectionCredentialSegment) -> Unit,
    onPairingCodeChanged: (String) -> Unit,
    onPasswordFocusConsumed: () -> Unit,
    onSubmit: () -> Unit,
    onSnackbarDismissed: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onPairingQRScanned: (String) -> Unit = {},
    onPairingQRCameraDenied: () -> Unit = {},
    onPairingQRCameraUnavailable: () -> Unit = {},
    onShowPairingCodeForm: () -> Unit = {},
    onShowHostPasswordForm: () -> Unit = {},
    onShowScanInstructions: () -> Unit = {},
    onConfirmCleartext: () -> Unit = {},
    onDismissCleartext: () -> Unit = {},
    onConfirmSaveConflict: () -> Unit = {},
    onDismissSaveConflict: () -> Unit = {},
    onEditTabChanged: (ConnectionEditTab) -> Unit = {},
    /** The saved profile's Notifications section (#1171), shown when editing; null hides it. */
    notificationsSection: (@Composable () -> Unit)? = null,
    /** The saved profile's Icon section (#1218), shown under Name when editing; null hides it. */
    iconSection: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showPairingScanner by remember { mutableStateOf(false) }
    val showingPairAgain = uiState.pairAgainMessage != null && uiState.usesQrLayout
    val showingAddresses = uiState.usesQrLayout && !showingPairAgain
    val showingEditDetails = uiState.isEdit && uiState.editTab == ConnectionEditTab.Details
    val hasSavedProfile = uiState.profileId.isNotBlank()

    // Add server's sign-in and address steps go back one step; [onNavigateBack] decides. The name
    // step closes through it too, so the lists behind pick up the server it already saved.
    BackHandler(
        enabled = uiState.handlesSystemBack,
        onBack = onNavigateBack,
    )
    val cameraPermissionLauncher =
        rememberGuardedLauncher(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showPairingScanner = true
            } else {
                onPairingQRCameraDenied()
            }
        }

    fun openPairingScanner() {
        ProductAnalytics.logUserAction(
            screenId = ProductAnalytics.Screen.CONNECTION_SETUP,
            actionId = ProductAnalytics.Action.CONNECTION_OPEN_PAIRING_QR,
        )
        val packageManager = context.packageManager
        val hasCamera =
            packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)
        if (!hasCamera) {
            onPairingQRCameraUnavailable()
            return
        }
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            showPairingScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RunleafTopBar(
                title = uiState.screenTitle.resolve(),
                subtitle = uiState.stepSubtitle?.resolve(),
                leading =
                    RunleafTopBarLeading.Back(
                        onClick = {
                            ProductAnalytics.logUserAction(
                                screenId = ProductAnalytics.Screen.CONNECTION_SETUP,
                                actionId = ProductAnalytics.Action.CONNECTION_BACK_CANCEL,
                            )
                            onNavigateBack()
                        },
                    ),
                actions =
                    if (uiState.canRemove) {
                        listOf(
                            RunleafTopBarAction.Icon(
                                imageVector = RunleafIcons.Delete,
                                contentDescription = stringResource(R.string.connection_setup_remove_server),
                                enabled = !uiState.isBusy,
                                onClick = { showRemoveConfirm = true },
                            ),
                        )
                    } else {
                        emptyList()
                    },
                showDivider = true,
            )
            RunleafReadableColumn(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(top = 16.dp, bottom = 16.dp),
                    ) {
                        ConnectionSetupFields(
                            uiState = uiState,
                            onNameChanged = onNameChanged,
                            onBaseUrlChanged = onBaseUrlChanged,
                            onUsernameChanged = onUsernameChanged,
                            onPasswordChanged = onPasswordChanged,
                            onCredentialSegmentChanged = onCredentialSegmentChanged,
                            onPairingCodeChanged = onPairingCodeChanged,
                            onPasswordFocusConsumed = onPasswordFocusConsumed,
                            showManualForm = uiState.showsManualForm,
                            onScanInstead = onShowScanInstructions,
                            onEditTabChanged = onEditTabChanged,
                            iconSection = iconSection.takeIf { hasSavedProfile && (showingEditDetails || uiState.showsAddDetails) },
                        )
                        if (notificationsSection != null && showingEditDetails && hasSavedProfile) {
                            // Last in the scrolling content, so it sits above the pinned Save button. It
                            // opens the Notifications screen (#1273) and brings its own spacing.
                            notificationsSection()
                        }
                    }
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        ConnectionSetupActions(
                            uiState = uiState,
                            // Details and the name step always end in the one primary action.
                            showingPairAgain = showingPairAgain && !showingEditDetails,
                            showingAddresses = showingAddresses,
                            manualFormVisible = uiState.showsManualForm || showingEditDetails || uiState.showsAddDetails,
                            onScan = { openPairingScanner() },
                            onEnterPairingCode = onShowPairingCodeForm,
                            onUseHostAndPassword = onShowHostPasswordForm,
                            onSubmit = onSubmit,
                        )
                    }
                }
            }
        }
        RunleafSnackbarHost(
            message =
                uiState.snackbar?.let { snackbar ->
                    RunleafSnackbarMessage(text = snackbar.text.resolve(), variant = snackbar.variant, id = snackbar.id)
                },
            onDismissed = onSnackbarDismissed,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 128.dp),
        )
        if (showPairingScanner) {
            PairingQRScannerScreen(
                onScanned = { raw ->
                    showPairingScanner = false
                    onPairingQRScanned(raw)
                },
                onDismiss = { showPairingScanner = false },
                onCameraUnavailable = {
                    showPairingScanner = false
                    onPairingQRCameraUnavailable()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    RunleafDialog(
        visible = showRemoveConfirm,
        title =
            if (uiState.name.isBlank()) {
                stringResource(R.string.connection_setup_remove_dialog_title_unnamed)
            } else {
                stringResource(R.string.servers_remove_dialog_title_named, uiState.name)
            },
        subtitle = stringResource(R.string.servers_remove_dialog_message),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_remove),
                destructive = true,
                onClick = {
                    showRemoveConfirm = false
                    onRemove?.invoke()
                },
            ),
        secondaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_cancel),
                onClick = { showRemoveConfirm = false },
            ),
        onDismissRequest = { showRemoveConfirm = false },
    )

    RunleafDialog(
        visible = uiState.cleartextWarningHosts != null,
        title = stringResource(R.string.connection_cleartext_title),
        subtitle = uiState.cleartextWarningMessage.resolve(),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.connection_cleartext_connect_anyway),
                onClick = onConfirmCleartext,
            ),
        secondaryOption = RunleafDialogOption(title = stringResource(R.string.common_cancel), onClick = onDismissCleartext),
        onDismissRequest = onDismissCleartext,
    )

    RunleafDialog(
        visible = uiState.saveConflict != null,
        title = stringResource(R.string.connection_save_conflict_title),
        subtitle = uiState.saveConflictMessage.resolve(),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.connection_save_conflict_update),
                onClick = onConfirmSaveConflict,
            ),
        secondaryOption = RunleafDialogOption(title = stringResource(R.string.common_cancel), onClick = onDismissSaveConflict),
        onDismissRequest = onDismissSaveConflict,
    )
}

@Composable
private fun ConnectionSetupActions(
    uiState: ConnectionSetupUiState,
    showingPairAgain: Boolean,
    showingAddresses: Boolean,
    manualFormVisible: Boolean,
    onScan: () -> Unit,
    onEnterPairingCode: () -> Unit,
    onUseHostAndPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    when {
        showingPairAgain -> {
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.connection_setup_action_scan_new_qr)),
                enabled = !uiState.isBusy,
                onClick = onScan,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        showingAddresses -> {
            if (uiState.showsPrimaryAction) {
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(uiState.primaryActionLabel.resolve()),
                    enabled = uiState.primaryEnabled,
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        manualFormVisible -> {
            if (uiState.showsPrimaryAction) {
                RunleafButton(
                    variant = RunleafButtonVariant.FullWidthText(uiState.primaryActionLabel.resolve()),
                    enabled = uiState.primaryEnabled,
                    onClick = onSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        else -> {
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.connection_setup_action_scan_qr)),
                enabled = !uiState.isBusy,
                onClick = onScan,
                modifier = Modifier.fillMaxWidth(),
            )
            RunleafButton(
                variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.connection_setup_action_enter_pairing_code)),
                contrast = RunleafButtonContrast.Low,
                enabled = !uiState.isBusy,
                onClick = onEnterPairingCode,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                RunleafButton(
                    variant = RunleafButtonVariant.Link(stringResource(R.string.connection_setup_action_use_host_password)),
                    enabled = !uiState.isBusy,
                    onClick = onUseHostAndPassword,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionSetupScreenPreview() {
    RunleafTheme {
        ConnectionSetupScreen(
            uiState = ConnectionSetupUiState(),
            onNavigateBack = {},
            onNameChanged = {},
            onBaseUrlChanged = {},
            onUsernameChanged = {},
            onPasswordChanged = {},
            onCredentialSegmentChanged = {},
            onPairingCodeChanged = {},
            onPasswordFocusConsumed = {},
            onSubmit = {},
            onSnackbarDismissed = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionSetupScreenEditPreview() {
    RunleafTheme {
        ConnectionSetupScreen(
            uiState =
                ConnectionSetupUiState(
                    name = "Mac Mini V1",
                    baseUrl = "http://192.168.1.2:4096/",
                    mode = ConnectionSetupMode.Edit,
                    profileId = "profile-1",
                    connectionUnchanged = true,
                    entry = ConnectionSetupEntry.Manual,
                ),
            onNavigateBack = {},
            onNameChanged = {},
            onBaseUrlChanged = {},
            onUsernameChanged = {},
            onPasswordChanged = {},
            onCredentialSegmentChanged = {},
            onPairingCodeChanged = {},
            onPasswordFocusConsumed = {},
            onSubmit = {},
            onSnackbarDismissed = {},
        )
    }
}
