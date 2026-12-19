package com.rakshak.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.painterResource
import com.rakshak.R
import com.rakshak.ui.components.onboarding.DiagonalPosterShape
import com.rakshak.ui.components.onboarding.OnboardingActionButton
import com.rakshak.ui.components.onboarding.OnboardingCounter
import com.rakshak.ui.components.onboarding.OnboardingMutedAction
import com.rakshak.ui.components.onboarding.OnboardingPageCopy
import com.rakshak.ui.components.onboarding.OnboardingPermissionCard
import com.rakshak.ui.components.onboarding.OnboardingPosterArtwork
import com.rakshak.ui.components.onboarding.OnboardingStoryProgress
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.theme.LocalRakshakPalette
import com.rakshak.ui.theme.RakshakTheme
import com.rakshak.ui.theme.RakshakType
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

private data class OnboardingPage(val title: String, val body: String, val note: String)
private data class PermissionStep(val permission: String, val title: String, val reason: String, val skip: String)

private val pages = listOf(
    OnboardingPage("A little more peace of mind", "Rakshak watches for falls and crashes while you go about your day.", "You can turn monitoring off at any time."),
    OnboardingPage("Choose who we contact", "Add up to five people Rakshak can reach if you need help.", "Without contacts, Rakshak cannot text someone you trust."),
    OnboardingPage("Share helpful medical details", "Your medical ID can help contacts understand what responders may need to know.", "This is optional and stays on this phone."),
    OnboardingPage("You stay in control", "You get time to cancel a possible accident alert before Rakshak sends help.", "You can review your choices in Settings."),
)

private val permissions = listOf(
    PermissionStep(Manifest.permission.SEND_SMS, "Allow emergency texts", "Rakshak uses your SIM to text your emergency contacts if an alert is not cancelled.", "If skipped, Rakshak cannot text your contacts."),
    PermissionStep(Manifest.permission.CALL_PHONE, "Allow emergency calls", "Rakshak can call 112 or 108 after sending an alert.", "If skipped, Rakshak can still try to text your contacts."),
    PermissionStep(Manifest.permission.ACCESS_FINE_LOCATION, "Share your location", "Rakshak adds your current location to emergency texts.", "If skipped, texts will say that location is unavailable."),
    PermissionStep(Manifest.permission.ACCESS_BACKGROUND_LOCATION, "Allow location while monitoring", "Rakshak can locate you when an alert starts while the app is closed.", "If skipped, location may be unavailable when the app is closed."),
    PermissionStep(Manifest.permission.ACTIVITY_RECOGNITION, "Recognize vehicle travel", "Rakshak uses activity recognition to help detect vehicle crashes.", "If skipped, crash detection can use available GPS speed only."),
    PermissionStep(Manifest.permission.POST_NOTIFICATIONS, "Show monitoring and alert notices", "Rakshak uses notifications to show when monitoring is active and when an alert is running.", "If skipped, Android may hide these notices."),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalRakshakPalette.current
    val reducedMotion = rememberReducedMotion()
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var permissionIndex by remember { mutableIntStateOf(0) }
    var showRationale by remember { mutableStateOf(false) }
    var askingPermissions by remember { mutableStateOf(false) }
    var completionStarted by remember { mutableStateOf(false) }
    val currentStep = permissions.getOrNull(permissionIndex)

    fun completeOnboarding() {
        if (completionStarted) return
        completionStarted = true
        if (reducedMotion) {
            onFinish()
        } else {
            scope.launch {
                delay(550L)
                onFinish()
            }
        }
    }

    fun skipCurrentPermission() {
        permissionIndex++
        if (permissionIndex >= permissions.size) {
            askingPermissions = false
            completeOnboarding()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionIndex++
        showRationale = permissionIndex < permissions.size
        if (permissionIndex >= permissions.size) {
            askingPermissions = false
            completeOnboarding()
        }
    }

    BackHandler(enabled = askingPermissions && showRationale) {
        skipCurrentPermission()
    }

    if (askingPermissions && showRationale && currentStep != null) {
        val alreadyGranted = ContextCompat.checkSelfPermission(context, currentStep.permission) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            LaunchedEffect(permissionIndex) {
                permissionIndex++
                if (permissionIndex >= permissions.size) {
                    askingPermissions = false
                    completeOnboarding()
                }
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val permissionPanelHeight by animateDpAsState(
            targetValue = maxHeight * if (askingPermissions) 0.22f else 0.56f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "onboardingPanelHeight",
        )
        val panelAngle by animateFloatAsState(
            targetValue = if (askingPermissions) 4f else 7f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "onboardingPanelAngle",
        )

        AnimatedContent(
            targetState = askingPermissions,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (targetState) {
                    (slideInVertically { it / 14 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 18 } + fadeOut())
                } else {
                    (slideInVertically { -it / 18 } + fadeIn()) togetherWith
                        (slideOutVertically { it / 14 } + fadeOut())
                }
            },
            label = "onboardingMode",
        ) { permissionMode ->
            if (permissionMode) {
                PermissionSetup(
                    panelHeight = permissionPanelHeight,
                    panelAngle = panelAngle,
                    permissionIndex = permissionIndex,
                    currentStep = currentStep,
                    showRationale = showRationale,
                    onSkip = ::skipCurrentPermission,
                    onContinue = {
                        val step = currentStep
                        if (step != null) {
                            showRationale = false
                            if (step.permission == Manifest.permission.ACCESS_BACKGROUND_LOCATION && Build.VERSION.SDK_INT >= 30) {
                                com.rakshak.monitoring.safeRun("Rakshak/Onboarding", "App settings intent unavailable", Unit) {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            android.net.Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                }
                                permissionIndex++
                                showRationale = permissionIndex < permissions.size
                            } else {
                                permissionLauncher.launch(step.permission)
                            }
                        }
                    },
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    key = { it },
                ) { pageIndex ->
                    StoryPage(
                        page = pages[pageIndex],
                        pageIndex = pageIndex,
                        pagerState = pagerState,
                        reducedMotion = reducedMotion,
                        panelHeight = permissionPanelHeight,
                        panelAngle = panelAngle,
                        onBack = {
                            scope.launch { pagerState.animateScrollToPage(pageIndex - 1) }
                        },
                        onContinue = {
                            if (pageIndex < pages.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pageIndex + 1) }
                            } else {
                                askingPermissions = true
                                permissionIndex = 0
                                showRationale = true
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryPage(
    page: OnboardingPage,
    pageIndex: Int,
    pagerState: androidx.compose.foundation.pager.PagerState,
    reducedMotion: Boolean,
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = LocalRakshakPalette.current
    val pageSplitAngle by animateFloatAsState(
        targetValue = panelAngle + when (pagerState.currentPage) {
            1 -> -1.5f
            2 -> 1.5f
            else -> 0f
        },
        animationSpec = if (reducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "onboardingPageSplitAngle",
    )
    var activationCount by remember(pageIndex) { mutableIntStateOf(0) }
    val pageDistance = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
    val visibility = (1f - abs(pageDistance)).coerceIn(0f, 1f)
    LaunchedEffect(pagerState, pageIndex) {
        snapshotFlow {
            pagerState.settledPage == pageIndex &&
                (1f - abs((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)).coerceIn(0f, 1f) > 0.60f
        }.distinctUntilChanged().collect { visibleEnough ->
            if (visibleEnough) activationCount++
        }
    }
    val panelColor = when (pageIndex) {
        1 -> palette.secondary
        2 -> palette.text
        else -> palette.primary
    }
    Column(Modifier.fillMaxSize().background(palette.background)) {
        PosterHeader(
            pageIndex = pageIndex,
            panelHeight = panelHeight,
            panelAngle = pageSplitAngle,
            panelColor = panelColor,
            active = pagerState.settledPage == pageIndex,
            visibility = visibility,
            activationCount = activationCount,
        )
        OnboardingFooter(Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val boxWidth = maxWidth
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    OnboardingCounter(
                        current = pagerState.currentPage + 1,
                        total = pages.size,
                        pagerState = pagerState,
                        pageIndex = pageIndex,
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                    OnboardingPageCopy(
                        title = page.title,
                        emphasis = listOf("peace", "contact", "medical", "control")[pageIndex],
                        body = page.body,
                        note = page.note,
                        pageIndex = pageIndex,
                        pagerState = pagerState,
                        reducedMotion = reducedMotion,
                        headlineSize = if (boxWidth < 360.dp) 36.sp else 40.sp,
                        bodyMaxWidth = boxWidth * 0.88f,
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    )
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))
            if (pageIndex > 0) {
                OnboardingMutedAction(
                    text = "Back",
                    onClick = onBack,
                    modifier = Modifier.padding(start = 12.dp, bottom = 2.dp),
                )
            }
            OnboardingActionButton(
                text = if (pageIndex == pages.lastIndex) "Continue to permissions" else "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun OnboardingFooter(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, content = content)
}

@Composable
private fun PosterHeader(
    pageIndex: Int,
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    panelColor: Color,
    active: Boolean = true,
    visibility: Float = 1f,
    activationCount: Int = 0,
) = OnboardingTopBar(pageIndex, panelHeight, panelAngle, panelColor, active, visibility, activationCount)

@Composable
private fun OnboardingTopBar(
    pageIndex: Int,
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    panelColor: Color,
    active: Boolean = true,
    visibility: Float = 1f,
    activationCount: Int = 0,
) {
    val palette = LocalRakshakPalette.current
    val shape = remember(panelAngle) { DiagonalPosterShape(panelAngle) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .clip(shape)
            .background(panelColor),
    ) {
        OnboardingPosterArtwork(
            pageIndex = pageIndex,
            active = active,
            visibility = visibility,
            activationCount = activationCount,
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 24.dp, end = 24.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.rakshak_logo),
                contentDescription = "Rakshak",
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = "Rakshak",
                modifier = Modifier.padding(start = 7.dp),
                color = if (pageIndex == 2) palette.background else palette.text,
                style = RakshakType.onboardingWordmark,
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            OnboardingStoryProgress(
                currentPage = pageIndex,
                modifier = Modifier.width(142.dp),
            )
        }
    }
}

@Composable
private fun PermissionSetup(
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    permissionIndex: Int,
    currentStep: PermissionStep?,
    showRationale: Boolean,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = LocalRakshakPalette.current
    Column(Modifier.fillMaxSize().background(palette.background)) {
        PosterHeader(
            pageIndex = pages.lastIndex,
            panelHeight = panelHeight,
            panelAngle = panelAngle,
            panelColor = palette.primary,
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 10.dp),
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 10.dp),
            ) {
                itemsIndexed(permissions, key = { _, step -> step.permission }) { index, step ->
                    val granted = ContextCompat.checkSelfPermission(
                        androidx.compose.ui.platform.LocalContext.current,
                        step.permission,
                    ) == PackageManager.PERMISSION_GRANTED
                    OnboardingPermissionCard(
                        title = step.title,
                        description = step.reason,
                        permission = step.permission,
                        granted = granted,
                        active = index == permissionIndex && showRationale,
                    )
                }
            }
            if (showRationale && currentStep != null) {
                OnboardingMutedAction(
                    text = "Skip",
                    onClick = onSkip,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
                OnboardingActionButton(
                    text = "Continue",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().revealSource("home"),
                )
            }
        }
    }
}

@Composable
private fun OnboardingStoryPreview(pageIndex: Int) {
    val pagerState = rememberPagerState(initialPage = pageIndex, pageCount = { pages.size })
    RakshakTheme {
        StoryPage(
            page = pages[pageIndex],
            pageIndex = pageIndex,
            pagerState = pagerState,
            reducedMotion = true,
            panelHeight = 350.dp,
            panelAngle = 6f,
            onBack = {},
            onContinue = {},
        )
    }
}

@Preview(name = "Onboarding page 1 light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun OnboardingPage1LightPreview() = OnboardingStoryPreview(0)

@Preview(name = "Onboarding page 1 dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun OnboardingPage1DarkPreview() = OnboardingStoryPreview(0)

@Preview(name = "Onboarding page 2 light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun OnboardingPage2LightPreview() = OnboardingStoryPreview(1)

@Preview(name = "Onboarding page 2 dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun OnboardingPage2DarkPreview() = OnboardingStoryPreview(1)

@Preview(name = "Onboarding page 3 light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun OnboardingPage3LightPreview() = OnboardingStoryPreview(2)

@Preview(name = "Onboarding page 3 dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun OnboardingPage3DarkPreview() = OnboardingStoryPreview(2)

@Preview(name = "Onboarding page 4 light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
private fun OnboardingPage4LightPreview() = OnboardingStoryPreview(3)

@Preview(name = "Onboarding page 4 dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun OnboardingPage4DarkPreview() = OnboardingStoryPreview(3)
