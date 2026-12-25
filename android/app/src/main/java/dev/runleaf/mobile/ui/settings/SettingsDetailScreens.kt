package dev.runleaf.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.PrivacyPolicy
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.ProductPresentedScreenViewEffect
import dev.runleaf.mobile.R
import dev.runleaf.mobile.SourceCode
import dev.runleaf.mobile.SupportLinks
import dev.runleaf.mobile.domain.text.UiText
import dev.runleaf.mobile.platform.AppClipboard
import dev.runleaf.mobile.platform.ExternalTarget
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.components.RunleafDialog
import dev.runleaf.mobile.ui.components.RunleafDialogOption
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemAccessory
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSplitPaneDetailControl
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.components.openCodeDetailLeading
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.resolve

/** A Settings detail: its top bar over a scrolling column of card rows. */
@Composable
private fun SettingsDetailScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    detailControl: RunleafSplitPaneDetailControl?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        RunleafTopBar(
            title = title,
            leading = openCodeDetailLeading(detailControl, onNavigateBack),
            showDivider = true,
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

/** Settings › Privacy & security (#1250): App Lock, Analytics & crash reports, Privacy Policy. */
@Composable
fun PrivacySecurityScreen(
    onNavigateBack: () -> Unit,
    appLockEnabled: Boolean,
    appLockAvailable: Boolean,
    onAppLockEnabledChange: (Boolean) -> Unit,
    productAnalyticsConsented: Boolean,
    onProductAnalyticsConsentedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    val externalOpener = LocalExternalOpener.current
    SettingsDetailScaffold(
        title = stringResource(R.string.settings_privacy_security_title),
        onNavigateBack = onNavigateBack,
        detailControl = detailControl,
        modifier = modifier,
    ) {
        val appLockTitle = stringResource(R.string.settings_app_lock_title)
        RunleafListItem(
            title = appLockTitle,
            subtitle =
                stringResource(
                    if (appLockAvailable) {
                        R.string.settings_app_lock_subtitle_available
                    } else {
                        R.string.settings_app_lock_subtitle_unavailable
                    },
                ),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Lock, appLockTitle),
            accessory =
                RunleafListItemAccessory.Toggle(
                    checked = appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !appLockAvailable) return@Toggle
                        onAppLockEnabledChange(enabled)
                        logToggle(
                            ProductAnalytics.Screen.SETTINGS_PRIVACY_SECURITY,
                            ProductAnalytics.Action.SETTINGS_TOGGLE_APP_LOCK,
                            enabled,
                        )
                    },
                ),
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        RunleafListItem(
            title = stringResource(R.string.settings_analytics_title),
            subtitle = stringResource(R.string.settings_analytics_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator =
                StartDecorator.Icon(RunleafIcons.Description, stringResource(R.string.settings_analytics_label)),
            accessory =
                RunleafListItemAccessory.Toggle(
                    checked = productAnalyticsConsented,
                    onCheckedChange = { enabled ->
                        // Log after the consent change so a revoke is dropped by the
                        // consent gate instead of being recorded on the way out.
                        onProductAnalyticsConsentedChange(enabled)
                        logToggle(
                            ProductAnalytics.Screen.SETTINGS_PRIVACY_SECURITY,
                            ProductAnalytics.Action.SETTINGS_TOGGLE_PRODUCT_ANALYTICS,
                            enabled,
                        )
                    },
                ),
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        val privacyPolicyTitle = stringResource(R.string.settings_privacy_policy_title)
        RunleafListItem(
            title = privacyPolicyTitle,
            subtitle = stringResource(R.string.settings_privacy_policy_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Description, privacyPolicyTitle),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_PRIVACY_SECURITY, ProductAnalytics.Action.SETTINGS_OPEN_PRIVACY_POLICY)
                externalOpener.open(ExternalTarget.Web(PrivacyPolicy.URL))
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Settings › Storage (#1250): the Session Cache size, Clear Session Cache, Clear All Data. */
@Composable
fun StorageScreen(
    onNavigateBack: () -> Unit,
    sessionCacheSizeLabel: UiText,
    onRefreshSessionCacheSize: () -> Unit,
    onClearSessionCache: () -> Unit,
    onClearData: () -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
) {
    var showClearSessionCacheConfirmation by remember { mutableStateOf(false) }
    var showClearConfirmation by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { onRefreshSessionCacheSize() }
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SETTINGS_CLEAR_CACHE_CONFIRM,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = showClearSessionCacheConfirmation,
    )
    ProductPresentedScreenViewEffect(
        screenId = ProductAnalytics.Screen.SETTINGS_CLEAR_ALL_DATA_CONFIRM,
        presentation = ProductAnalytics.Presentation.DIALOG,
        visible = showClearConfirmation,
    )

    SettingsDetailScaffold(
        title = stringResource(R.string.settings_storage_title),
        onNavigateBack = onNavigateBack,
        detailControl = detailControl,
        modifier = modifier,
    ) {
        RunleafListItem(
            title = stringResource(R.string.settings_session_cache_size),
            subtitle = sessionCacheSizeLabel.resolve(),
            style = RunleafListItemStyle.Card,
            startDecorator =
                StartDecorator.Icon(RunleafIcons.Archive, stringResource(R.string.settings_session_cache_size_label)),
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        val clearSessionCacheTitle = stringResource(R.string.settings_clear_session_cache_title)
        RunleafListItem(
            title = clearSessionCacheTitle,
            subtitle = stringResource(R.string.settings_clear_session_cache_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Close, clearSessionCacheTitle),
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_STORAGE, ProductAnalytics.Action.SETTINGS_CLEAR_SESSION_CACHE)
                showClearSessionCacheConfirmation = true
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        val clearAllDataTitle = stringResource(R.string.settings_clear_all_data_title)
        RunleafListItem(
            title = clearAllDataTitle,
            subtitle = stringResource(R.string.settings_clear_all_data_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Close, clearAllDataTitle),
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_STORAGE, ProductAnalytics.Action.SETTINGS_CLEAR_ALL_DATA)
                showClearConfirmation = true
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    RunleafDialog(
        visible = showClearSessionCacheConfirmation,
        title = stringResource(R.string.settings_clear_session_cache_dialog_title),
        subtitle = stringResource(R.string.settings_clear_session_cache_dialog_message),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.settings_clear),
                onClick = {
                    log(ProductAnalytics.Screen.SETTINGS_CLEAR_CACHE_CONFIRM, ProductAnalytics.Action.CLEAR_CACHE_CONFIRM)
                    showClearSessionCacheConfirmation = false
                    onClearSessionCache()
                },
            ),
        secondaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_cancel),
                onClick = {
                    log(ProductAnalytics.Screen.SETTINGS_CLEAR_CACHE_CONFIRM, ProductAnalytics.Action.CLEAR_CACHE_CANCEL)
                    showClearSessionCacheConfirmation = false
                },
            ),
        onDismissRequest = { showClearSessionCacheConfirmation = false },
    )

    RunleafDialog(
        visible = showClearConfirmation,
        title = stringResource(R.string.settings_clear_all_data_dialog_title),
        subtitle = stringResource(R.string.settings_clear_all_data_dialog_message),
        primaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.settings_clear),
                onClick = {
                    // Clearing all data also clears consent, so this must be logged first.
                    log(ProductAnalytics.Screen.SETTINGS_CLEAR_ALL_DATA_CONFIRM, ProductAnalytics.Action.CLEAR_ALL_DATA_CONFIRM)
                    showClearConfirmation = false
                    onClearData()
                },
            ),
        secondaryOption =
            RunleafDialogOption(
                title = stringResource(R.string.common_cancel),
                onClick = {
                    log(ProductAnalytics.Screen.SETTINGS_CLEAR_ALL_DATA_CONFIRM, ProductAnalytics.Action.CLEAR_ALL_DATA_CANCEL)
                    showClearConfirmation = false
                },
            ),
        onDismissRequest = { showClearConfirmation = false },
    )
}

/** Test tags of Settings › About. */
object AboutTags {
    const val VERSION = "settingsVersion"
    const val SOURCE_CODE = "settingsSourceCode"
    const val RATE_APP = "settingsRateApp"
    const val STAR_ON_GITHUB = "settingsStarOnGitHub"
    const val FOLLOW_ON_X = "settingsFollowOnX"
    const val DEVELOPER_TOOLS = "settingsDeveloperTools"
}

/**
 * Settings › About (#1250): the version ("1.2.3 (45)", tap to copy), the source, store and
 * social links, and Developer Tools.
 */
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    versionLabel: String,
    onDeveloperToolsClick: () -> Unit,
    modifier: Modifier = Modifier,
    detailControl: RunleafSplitPaneDetailControl? = null,
    developerToolsSelected: Boolean = false,
) {
    val context = LocalContext.current
    val externalOpener = LocalExternalOpener.current
    SettingsDetailScaffold(
        title = stringResource(R.string.settings_about_title),
        onNavigateBack = onNavigateBack,
        detailControl = detailControl,
        modifier = modifier,
    ) {
        val versionTitle = stringResource(R.string.settings_version)
        RunleafListItem(
            title = versionTitle,
            subtitle = versionLabel,
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Description, versionTitle),
            onClick = { AppClipboard.copyText(context, label = versionTitle, text = versionLabel) },
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.VERSION),
        )

        val sourceCodeTitle = stringResource(R.string.settings_source_code_title)
        RunleafListItem(
            title = sourceCodeTitle,
            subtitle = stringResource(R.string.settings_source_code_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Code, sourceCodeTitle),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = { externalOpener.open(ExternalTarget.Web(SourceCode.URL)) },
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.SOURCE_CODE),
        )

        val rateAppTitle = stringResource(R.string.settings_rate_app_title)
        RunleafListItem(
            title = rateAppTitle,
            subtitle = stringResource(R.string.settings_rate_app_subtitle),
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.RateReview, rateAppTitle),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_ABOUT, ProductAnalytics.Action.SETTINGS_RATE_APP)
                externalOpener.open(ExternalTarget.StoreListing(context.packageName))
            },
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.RATE_APP),
        )

        val starOnGitHubTitle = stringResource(R.string.settings_star_on_github_title)
        RunleafListItem(
            title = starOnGitHubTitle,
            subtitle = SourceCode.REPOSITORY,
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.Star, starOnGitHubTitle),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_ABOUT, ProductAnalytics.Action.SETTINGS_STAR_ON_GITHUB)
                externalOpener.open(ExternalTarget.Web(SupportLinks.GITHUB))
            },
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.STAR_ON_GITHUB),
        )

        val followOnXTitle = stringResource(R.string.settings_follow_on_x_title)
        RunleafListItem(
            title = followOnXTitle,
            subtitle = SupportLinks.X_HANDLE,
            style = RunleafListItemStyle.Card,
            startDecorator = StartDecorator.Icon(RunleafIcons.AtSign, followOnXTitle),
            accessory = RunleafListItemAccessory.Disclosure,
            onClick = {
                log(ProductAnalytics.Screen.SETTINGS_ABOUT, ProductAnalytics.Action.SETTINGS_FOLLOW_ON_X)
                externalOpener.open(ExternalTarget.Web(SupportLinks.X_PROFILE))
            },
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.FOLLOW_ON_X),
        )

        DeveloperToolsRow(
            selected = developerToolsSelected,
            onClick = onDeveloperToolsClick,
            modifier = Modifier.padding(horizontal = 16.dp).testTag(AboutTags.DEVELOPER_TOOLS),
        )
    }
}

private fun log(
    screenId: String,
    actionId: String,
) {
    ProductAnalytics.logUserAction(screenId = screenId, actionId = actionId)
}

private fun logToggle(
    screenId: String,
    actionId: String,
    enabled: Boolean,
) {
    ProductAnalytics.logUserAction(
        screenId = screenId,
        actionId = actionId,
        parameters = mapOf(ProductAnalytics.Param.OUTCOME to if (enabled) "enabled" else "disabled"),
    )
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    RunleafTheme(darkTheme = false) {
        AboutScreen(onNavigateBack = {}, versionLabel = aboutVersionLabel("1.0", "1"), onDeveloperToolsClick = {})
    }
}
