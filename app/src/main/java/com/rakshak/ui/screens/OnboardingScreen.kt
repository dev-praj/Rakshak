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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.painterResource
import com.rakshak.R
import com.rakshak.ui.components.onboarding.DiagonalPosterShape
import com.rakshak.ui.components.onboarding.OnboardingActionButton
import com.rakshak.ui.components.onboarding.OnboardingMutedAction
import com.rakshak.ui.components.onboarding.OnboardingPermissionCard
import com.rakshak.ui.components.onboarding.OnboardingPosterArtwork
import com.rakshak.ui.components.onboarding.OnboardingStoryProgress
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.theme.RakshakPalette
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
            .background(RakshakPalette.Dark.background),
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
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = RakshakPalette.Dark
    val panelColor = when (pageIndex) {
        1 -> palette.secondary
        2 -> palette.text
        else -> palette.primary
    }
    Column(Modifier.fillMaxSize().background(palette.background)) {
        PosterHeader(
            pageIndex = pageIndex,
            panelHeight = panelHeight,
            panelAngle = panelAngle,
            panelColor = panelColor,
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 40.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Text(
                text = "${pageIndex + 1} of ${pages.size}",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = page.title,
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.text,
                    fontSize = 36.sp,
                    lineHeight = 35.sp,
                    letterSpacing = (-0.5).sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 3,
                )
                Text(
                    text = page.body,
                    modifier = Modifier.padding(top = 9.dp),
                    color = palette.text.copy(alpha = 0.85f),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = page.note,
                    modifier = Modifier.padding(top = 8.dp),
                    color = palette.muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (pageIndex > 0) {
                OnboardingMutedAction(
                    text = "Back",
                    onClick = onBack,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))
            }
            OnboardingActionButton(
                text = if (pageIndex == pages.lastIndex) "Continue to permissions" else "Continue",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PosterHeader(
    pageIndex: Int,
    panelHeight: androidx.compose.ui.unit.Dp,
    panelAngle: Float,
    panelColor: Color,
) {
    val palette = RakshakPalette.Dark
    val shape = remember(panelAngle) { DiagonalPosterShape(panelAngle) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .clip(shape)
            .background(panelColor),
    ) {
        OnboardingPosterArtwork(pageIndex, Modifier.fillMaxSize())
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
                color = palette.background,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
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
    val palette = RakshakPalette.Dark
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
