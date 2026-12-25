package dev.runleaf.mobile.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.ProductAnalytics
import dev.runleaf.mobile.R
import dev.runleaf.mobile.ProductRouteScreenViewEffect
import dev.runleaf.mobile.platform.ExternalTarget
import dev.runleaf.mobile.platform.LocalExternalOpener
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafTag
import dev.runleaf.mobile.ui.components.RunleafCodeSnippet
import dev.runleaf.mobile.ui.components.RunleafPageIndicator
import dev.runleaf.mobile.ui.components.RunleafListGroup
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemTextFlow
import dev.runleaf.mobile.ui.components.RunleafReadableColumn
import dev.runleaf.mobile.ui.components.RunleafSkeletonIllustration
import dev.runleaf.mobile.ui.components.RunleafTopBar
import dev.runleaf.mobile.ui.components.RunleafTopBarLeading
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons
import dev.runleaf.mobile.ui.text.currentLocale
import kotlinx.coroutines.launch

@Composable
fun AppOnboardingScreen(
    onSkip: () -> Unit,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSetupGuide by rememberSaveable { mutableStateOf(false) }
    val pages = AppOnboardingCopy.pages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    if (showSetupGuide) {
        BackHandler { showSetupGuide = false }
        ProductRouteScreenViewEffect(
            screenId = ProductAnalytics.Screen.APP_ONBOARDING_SETUP_GUIDE,
        )
        AppOnboardingSetupGuideScreen(
            onBack = {
                ProductAnalytics.logUserAction(
                    screenId = ProductAnalytics.Screen.APP_ONBOARDING_SETUP_GUIDE,
                    actionId = ProductAnalytics.Action.SETUP_GUIDE_BACK,
                )
                showSetupGuide = false
            },
            modifier = modifier,
        )
    } else {
        ProductRouteScreenViewEffect(screenId = ProductAnalytics.Screen.APP_ONBOARDING)
        AppOnboardingPagerScreen(
            pagerState = pagerState,
            pages = pages,
            onSkip = onSkip,
            onConnect = onConnect,
            onNeedServerFirst = {
                ProductAnalytics.logUserAction(
                    screenId = ProductAnalytics.Screen.APP_ONBOARDING,
                    actionId = ProductAnalytics.Action.ONBOARDING_OPEN_SETUP_GUIDE,
                )
                scope.launch {
                    pagerState.scrollToPage(1)
                    showSetupGuide = true
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun AppOnboardingPagerScreen(
    pagerState: PagerState,
    pages: List<AppOnboardingPage>,
    onSkip: () -> Unit,
    onConnect: () -> Unit,
    onNeedServerFirst: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val lastPage = pagerState.currentPage == pages.lastIndex
    var lastReportedPage by remember { mutableIntStateOf(pagerState.currentPage) }
    var advancedByNextButton by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        val page = pagerState.currentPage
        if (page == lastReportedPage) return@LaunchedEffect
        lastReportedPage = page
        if (advancedByNextButton) {
            advancedByNextButton = false
            return@LaunchedEffect
        }
        ProductAnalytics.logUserAction(
            screenId = ProductAnalytics.Screen.APP_ONBOARDING,
            actionId = ProductAnalytics.Action.ONBOARDING_SWIPE_PAGE,
        )
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        RunleafReadableColumn(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            ProductAnalytics.logUserAction(
                                screenId = ProductAnalytics.Screen.APP_ONBOARDING,
                                actionId = ProductAnalytics.Action.ONBOARDING_SKIP,
                            )
                            onSkip()
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                ) { pageIndex ->
                    AppOnboardingPageContent(
                        page = pages[pageIndex],
                        onNeedServerFirst = onNeedServerFirst,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp),
                    )
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RunleafPageIndicator(pageCount = pages.size, currentPage = pagerState.currentPage)
                    RunleafButton(
                        variant =
                            RunleafButtonVariant.FullWidthText(
                                stringResource(if (lastPage) R.string.onboarding_connect else R.string.onboarding_next),
                            ),
                        onClick = {
                            if (lastPage) {
                                ProductAnalytics.logUserAction(
                                    screenId = ProductAnalytics.Screen.APP_ONBOARDING,
                                    actionId = ProductAnalytics.Action.ONBOARDING_CONNECT,
                                )
                                onConnect()
                            } else {
                                ProductAnalytics.logUserAction(
                                    screenId = ProductAnalytics.Screen.APP_ONBOARDING,
                                    actionId = ProductAnalytics.Action.ONBOARDING_NEXT,
                                )
                                advancedByNextButton = true
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppOnboardingPageContent(
    page: AppOnboardingPage,
    onNeedServerFirst: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        RunleafSkeletonIllustration(
            topic = page.illustration,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(modifier = Modifier.height(16.dp))
        page.badge?.let { badge ->
            RunleafTag(title = stringResource(badge))
            Spacer(modifier = Modifier.height(10.dp))
        }
        Text(
            text = stringResource(page.title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (page.features.isNotEmpty()) {
            AppOnboardingFeatureList(features = page.features)
        } else {
            page.body?.let { body ->
                Text(
                    text = stringResource(body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            page.setupLink?.let { link ->
                Spacer(modifier = Modifier.height(8.dp))
                RunleafButton(
                    variant = RunleafButtonVariant.Link(stringResource(link)),
                    onClick = onNeedServerFirst,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AppOnboardingFeatureList(
    features: List<AppOnboardingFeatureRow>,
    modifier: Modifier = Modifier,
) {
    RunleafListGroup(itemCount = features.size, modifier = modifier) { index ->
        val row = features[index]
        RunleafListItem(
            title = stringResource(row.title),
            subtitle = stringResource(row.detail),
            textFlow = RunleafListItemTextFlow.Wrapped,
            startDecorator =
                StartDecorator.Icon(
                    imageVector = featureIcon(row.id),
                    contentDescription = null,
                ),
        )
    }
}

private fun featureIcon(id: String) =
    when (id) {
        "sessions" -> RunleafIcons.List
        "chat" -> RunleafIcons.StopCircle
        "permissions" -> RunleafIcons.Check
        "changes" -> RunleafIcons.Description
        "live" -> RunleafIcons.Cloud
        else -> RunleafIcons.Widgets
    }

@Composable
private fun AppOnboardingSetupGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val externalOpener = LocalExternalOpener.current
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        RunleafTopBar(
            leading = RunleafTopBarLeading.Back(onClick = onBack),
        )
        RunleafReadableColumn(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_setup_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_setup_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    SetupStep(
                        number = 1,
                        title = stringResource(R.string.onboarding_setup_step1_title),
                        body = stringResource(R.string.onboarding_setup_step1_body),
                        code = "opencode serve",
                    )
                    SetupStep(
                        number = 2,
                        title = stringResource(R.string.onboarding_setup_step2_title),
                        body = stringResource(R.string.onboarding_setup_step2_body),
                    )
                    SetupStep(
                        number = 3,
                        title = stringResource(R.string.onboarding_setup_step3_title),
                        body = stringResource(R.string.onboarding_setup_step3_body),
                    )
                    SetupStep(
                        number = 4,
                        title = stringResource(R.string.onboarding_setup_step4_title),
                        body = stringResource(R.string.onboarding_setup_step4_body),
                        showDivider = false,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                ) {
                    RunleafButton(
                        variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.onboarding_setup_open_docs)),
                        onClick = {
                            ProductAnalytics.logUserAction(
                                screenId = ProductAnalytics.Screen.APP_ONBOARDING_SETUP_GUIDE,
                                actionId = ProductAnalytics.Action.SETUP_GUIDE_OPEN_DOCS,
                            )
                            externalOpener.open(ExternalTarget.Web(AppOnboardingCopy.SERVER_DOCS_URL))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    body: String,
    code: String? = null,
    showDivider: Boolean = true,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_setup_step_number, number).uppercase(currentLocale()),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (code != null) {
            Spacer(modifier = Modifier.height(8.dp))
            RunleafCodeSnippet(code = code)
        }
        if (showDivider) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}
