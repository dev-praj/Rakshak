package com.rakshak.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rakshak.ui.components.RakshakPrimaryButton
import com.rakshak.ui.components.RakshakTextAction
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class Page(val title: String, val body: String, val note: String)
private data class PermissionStep(val permission: String, val title: String, val reason: String, val skip: String)

private val pages = listOf(
    Page("A little more peace of mind", "Rakshak watches for falls and crashes while you go about your day.", "You can turn monitoring off at any time."),
    Page("Choose who we contact", "Add up to five people Rakshak can reach if you need help.", "Without contacts, Rakshak cannot text someone you trust."),
    Page("Share helpful medical details", "Your medical ID can help contacts understand what responders may need to know.", "This is optional and stays on this phone."),
    Page("You stay in control", "You get time to cancel a possible accident alert before Rakshak sends help.", "You can review your choices in Settings."),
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
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var permissionIndex by remember { mutableIntStateOf(0) }
    var showRationale by remember { mutableStateOf(false) }
    var askingPermissions by remember { mutableStateOf(false) }
    var confettiVisible by remember { mutableStateOf(false) }
    var completionStarted by remember { mutableStateOf(false) }
    var previousPage by remember { mutableIntStateOf(-1) }
    val currentStep = permissions.getOrNull(permissionIndex)

    fun completeOnboarding() {
        if (completionStarted) return
        completionStarted = true
        if (reducedMotion) {
            onFinish()
        } else {
            confettiVisible = true
            scope.launch {
                delay(550L)
                confettiVisible = false
                onFinish()
            }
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

    LaunchedEffect(pagerState.currentPage) {
        if (previousPage >= 0 && previousPage != pagerState.currentPage) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        previousPage = pagerState.currentPage
    }

    Box(Modifier.fillMaxSize().background(MachaTheme.colors.background)) {
        OnboardingBackdrop(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Rakshak",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                key = { it },
            ) { pageIndex ->
                val pageDistance = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                OnboardingPage(
                    page = pages[pageIndex],
                    pageIndex = pageIndex,
                    pageDistance = pageDistance,
                    active = pagerState.currentPage == pageIndex,
                    reducedMotion = reducedMotion,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${pagerState.currentPage + 1} of ${pages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pages.indices.forEach { index ->
                            val width by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (index == pagerState.currentPage) 28.dp else 8.dp,
                                animationSpec = if (reducedMotion) tween(0) else spring(),
                                label = "onboardingProgress$index",
                            )
                            Box(
                                Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == pagerState.currentPage) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                    ),
                            )
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RakshakPrimaryButton(
                        text = if (pagerState.currentPage == pages.lastIndex) "Continue to permissions" else "Continue",
                        onClick = {
                            if (pagerState.currentPage < pages.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            } else {
                                askingPermissions = true
                                permissionIndex = 0
                                showRationale = true
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                    if (pagerState.currentPage > 0) {
                        RakshakTextAction(
                            text = "Back",
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        )
                    }
                }
            }
        }
        if (confettiVisible) ConfettiBurst(Modifier.fillMaxSize())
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
        } else {
            AlertDialog(
                onDismissRequest = {
                    permissionIndex++
                    if (permissionIndex >= permissions.size) {
                        askingPermissions = false
                        completeOnboarding()
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionStepCard(currentStep, alreadyGranted)
                        Text(currentStep.skip, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = {
                    RakshakPrimaryButton(
                        text = "Continue",
                        modifier = Modifier.revealSource("home"),
                        onClick = {
                            showRationale = false
                            if (currentStep.permission == Manifest.permission.ACCESS_BACKGROUND_LOCATION && Build.VERSION.SDK_INT >= 30) {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            android.net.Uri.parse("package:${context.packageName}"),
                                        ),
                                    )
                                }
                                permissionIndex++
                                showRationale = permissionIndex < permissions.size
                            } else permissionLauncher.launch(currentStep.permission)
                        },
                    )
                },
                dismissButton = {
                    RakshakTextAction(
                        text = "Skip",
                        onClick = {
                            permissionIndex++
                            if (permissionIndex >= permissions.size) {
                                askingPermissions = false
                                completeOnboarding()
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun OnboardingPage(
    page: Page,
    pageIndex: Int,
    pageDistance: Float,
    active: Boolean,
    reducedMotion: Boolean,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        HeroIllustration(
            pageIndex = pageIndex,
            active = active,
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .graphicsLayer {
                    translationX = size.width * pageDistance * 0.22f
                    alpha = (1f - abs(pageDistance).coerceIn(0f, 1f) * 0.35f)
                },
        )
        Spacer(Modifier.height(18.dp))
        StaggeredCopy(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            delayMs = 0L,
            pageIndex = pageIndex,
            active = active,
            pageDistance = pageDistance,
            reducedMotion = reducedMotion,
        )
        Spacer(Modifier.height(12.dp))
        StaggeredCopy(
            text = page.body,
            style = MaterialTheme.typography.bodyLarge,
            delayMs = 60L,
            pageIndex = pageIndex,
            active = active,
            pageDistance = pageDistance,
            reducedMotion = reducedMotion,
        )
        Spacer(Modifier.height(16.dp))
        StaggeredCopy(
            text = page.note,
            style = MaterialTheme.typography.bodyMedium,
            delayMs = 120L,
            pageIndex = pageIndex,
            active = active,
            pageDistance = pageDistance,
            reducedMotion = reducedMotion,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StaggeredCopy(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    delayMs: Long,
    pageIndex: Int,
    active: Boolean,
    pageDistance: Float,
    reducedMotion: Boolean,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground,
) {
    var entered by remember(pageIndex, delayMs) { mutableStateOf(false) }
    LaunchedEffect(pageIndex, active) {
        entered = false
        if (active) {
            if (!reducedMotion) delay(40L + delayMs)
            entered = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(250, easing = FastOutSlowInEasing),
        label = "onboardingCopyAlpha$delayMs",
    )
    Text(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = (1f - alpha) * 24.dp.toPx()
            translationX = size.width * pageDistance * 0.72f
        },
    )
}

@Composable
private fun HeroIllustration(pageIndex: Int, active: Boolean, modifier: Modifier = Modifier) {
    when (pageIndex) {
        0 -> MonitoringHero(active, modifier)
        1 -> ContactsHero(active, modifier)
        2 -> MedicalHero(active, modifier)
        else -> CancelHero(active, modifier)
    }
}

@Composable
private fun MonitoringHero(active: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.height * 0.4f
        drawCircle(
            if (active) colors.tertiary else colors.secondary,
            radius * 0.74f,
            center,
            style = Stroke(1.5.dp.toPx()),
        )
        val shield = Path().apply {
            moveTo(center.x, center.y - radius * 0.76f)
            lineTo(center.x + radius * 0.62f, center.y - radius * 0.5f)
            lineTo(center.x + radius * 0.54f, center.y + radius * 0.22f)
            cubicTo(center.x + radius * 0.42f, center.y + radius * 0.66f, center.x + radius * 0.1f, center.y + radius * 0.82f, center.x, center.y + radius * 0.9f)
            cubicTo(center.x - radius * 0.1f, center.y + radius * 0.82f, center.x - radius * 0.42f, center.y + radius * 0.66f, center.x - radius * 0.54f, center.y + radius * 0.22f)
            lineTo(center.x - radius * 0.62f, center.y - radius * 0.5f)
            close()
        }
        drawPath(shield, colors.primary, style = Stroke(width = 3.dp.toPx()))
        val waveform = Path().apply {
            moveTo(center.x - radius * 0.38f, center.y + radius * 0.12f)
            lineTo(center.x - radius * 0.19f, center.y + radius * 0.12f)
            lineTo(center.x - radius * 0.07f, center.y - radius * 0.18f)
            lineTo(center.x + radius * 0.08f, center.y + radius * 0.34f)
            lineTo(center.x + radius * 0.2f, center.y + radius * 0.02f)
            lineTo(center.x + radius * 0.38f, center.y + radius * 0.02f)
        }
        drawPath(waveform, colors.tertiary, style = Stroke(width = 2.5.dp.toPx()))
    }
}

@Composable
private fun ContactsHero(active: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "contactsHero")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200), repeatMode = RepeatMode.Restart),
        label = "contactConnections",
    )
    Canvas(modifier) {
        val width = size.width * 0.62f
        val height = size.height * 0.82f
        val left = (size.width - width) / 2f
        val top = (size.height - height) / 2f
        drawRoundRect(colors.surface, Offset(left, top), androidx.compose.ui.geometry.Size(width, height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()))
        drawRoundRect(colors.secondary.copy(alpha = 0.7f), Offset(left, top), androidx.compose.ui.geometry.Size(width, height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()), style = Stroke(2.dp.toPx()))
        val lineStart = left + width * 0.3f
        for (index in 0..2) {
            val y = top + height * (0.28f + index * 0.25f)
            val step = (progress * 3f - index).coerceIn(0f, 1f)
            drawLine(colors.primary.copy(alpha = 0.5f * step), Offset(lineStart + 10.dp.toPx(), y), Offset(left + width * 0.83f, y), 2.dp.toPx())
            drawCircle(colors.secondary.copy(alpha = 0.2f + 0.8f * step), 10.dp.toPx() * step.coerceAtLeast(0.1f), Offset(lineStart, y))
            drawCircle(colors.onSecondary.copy(alpha = step), 4.dp.toPx() * step.coerceAtLeast(0.1f), Offset(lineStart, y))
        }
    }
}

@Composable
private fun MedicalHero(active: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val cardWidth = size.width * 0.76f
        val cardHeight = size.height * 0.68f
        val topLeft = Offset((size.width - cardWidth) / 2f, (size.height - cardHeight) / 2f)
        val corner = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
        drawRoundRect(colors.surface, topLeft, androidx.compose.ui.geometry.Size(cardWidth, cardHeight), cornerRadius = corner)
        drawRoundRect(colors.outline.copy(alpha = 0.75f), topLeft, androidx.compose.ui.geometry.Size(cardWidth, cardHeight), cornerRadius = corner, style = Stroke(2.dp.toPx()))
        val mark = Offset(topLeft.x + cardHeight * 0.38f, size.height / 2f)
        drawCircle(colors.primary.copy(alpha = 0.14f), cardHeight * 0.25f, mark)
        drawLine(colors.primary, Offset(mark.x - 12.dp.toPx(), mark.y), Offset(mark.x + 12.dp.toPx(), mark.y), 4.dp.toPx())
        drawLine(colors.primary, Offset(mark.x, mark.y - 12.dp.toPx()), Offset(mark.x, mark.y + 12.dp.toPx()), 4.dp.toPx())
        val lineStart = topLeft.x + cardHeight * 0.78f
        for (index in 0..2) {
            val y = topLeft.y + cardHeight * (0.32f + index * 0.2f)
            drawLine(colors.onSurface.copy(alpha = 0.18f), Offset(lineStart, y), Offset(topLeft.x + cardWidth * 0.88f, y), 4.dp.toPx())
            drawLine(
                if (active) colors.tertiary else colors.secondary,
                Offset(lineStart, y),
                Offset(topLeft.x + cardWidth * 0.64f, y),
                4.dp.toPx(),
            )
        }
    }
}

@Composable
private fun CancelHero(active: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val reducedMotion = rememberReducedMotion()
    val transition = rememberInfiniteTransition(label = "cancelHero")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), repeatMode = RepeatMode.Reverse),
        label = "cancelSlide",
    )
    Canvas(modifier) {
        val trackWidth = size.width * 0.72f
        val trackHeight = 48.dp.toPx()
        val left = (size.width - trackWidth) / 2f
        val top = (size.height - trackHeight) / 2f
        drawRoundRect(colors.surfaceVariant, Offset(left, top), androidx.compose.ui.geometry.Size(trackWidth, trackHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f))
        drawRoundRect(colors.secondary.copy(alpha = 0.75f), Offset(left, top), androidx.compose.ui.geometry.Size(trackWidth, trackHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f), style = Stroke(2.dp.toPx()))
        val x = left + 6.dp.toPx() + (trackWidth - trackHeight) * if (reducedMotion) 0.35f else progress
        drawCircle(colors.primary, trackHeight * 0.42f, Offset(x + trackHeight / 2f, top + trackHeight / 2f))
    }
}

@Composable
private fun OnboardingBackdrop(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        drawCircle(
            color = colors.outline.copy(alpha = 0.3f),
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.08f, size.height * 0.22f),
            style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(
            color = colors.outline.copy(alpha = 0.3f),
            radius = size.minDimension * 0.24f,
            center = Offset(size.width * 0.92f, size.height * 0.78f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun PermissionStepCard(step: PermissionStep, granted: Boolean) {
    val colors = MaterialTheme.colorScheme
    val checkProgress by animateFloatAsState(
        targetValue = if (granted) 1f else 0f,
        animationSpec = spring(),
        label = "permissionCheck",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.8f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            PermissionGlyph(step.permission, Modifier.size(24.dp), colors.primary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(step.title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(step.reason, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (granted) {
            Canvas(Modifier.size(24.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.18f, size.height * 0.52f)
                    lineTo(size.width * 0.42f, size.height * 0.76f)
                    lineTo(size.width * 0.84f, size.height * 0.26f)
                }
                drawPath(path, colors.tertiary, style = Stroke(width = 3.dp.toPx() * checkProgress))
            }
        } else {
            Text("Not granted", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionGlyph(permission: String, modifier: Modifier, color: androidx.compose.ui.graphics.Color) {
    Canvas(modifier) {
        val stroke = Stroke(width = 2.dp.toPx())
        when (permission) {
            Manifest.permission.SEND_SMS -> {
                drawRoundRect(color, Offset(size.width * 0.1f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 0.62f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = stroke)
                drawLine(color, Offset(size.width * 0.3f, size.height * 0.42f), Offset(size.width * 0.7f, size.height * 0.42f), stroke.width)
            }
            Manifest.permission.CALL_PHONE -> {
                drawArc(color, 135f, 220f, false, Offset(size.width * 0.17f, size.height * 0.12f), androidx.compose.ui.geometry.Size(size.width * 0.66f, size.height * 0.76f), style = stroke)
            }
            Manifest.permission.ACTIVITY_RECOGNITION -> {
                drawLine(color, Offset(size.width * 0.08f, size.height * 0.55f), Offset(size.width * 0.3f, size.height * 0.55f), stroke.width)
                drawLine(color, Offset(size.width * 0.3f, size.height * 0.55f), Offset(size.width * 0.43f, size.height * 0.25f), stroke.width)
                drawLine(color, Offset(size.width * 0.43f, size.height * 0.25f), Offset(size.width * 0.58f, size.height * 0.75f), stroke.width)
                drawLine(color, Offset(size.width * 0.58f, size.height * 0.75f), Offset(size.width * 0.72f, size.height * 0.45f), stroke.width)
                drawLine(color, Offset(size.width * 0.72f, size.height * 0.45f), Offset(size.width * 0.92f, size.height * 0.45f), stroke.width)
            }
            Manifest.permission.POST_NOTIFICATIONS -> {
                drawCircle(color, size.width * 0.32f, Offset(size.width / 2f, size.height * 0.42f), style = stroke)
                drawLine(color, Offset(size.width * 0.24f, size.height * 0.8f), Offset(size.width * 0.76f, size.height * 0.8f), stroke.width)
            }
            else -> {
                drawCircle(color, size.width * 0.3f, Offset(size.width / 2f, size.height * 0.42f), style = stroke)
                drawLine(color, Offset(size.width * 0.5f, size.height * 0.72f), Offset(size.width * 0.5f, size.height * 0.9f), stroke.width)
            }
        }
    }
}

@Composable
private fun ConfettiBurst(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "finishConfetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(550), repeatMode = RepeatMode.Restart),
        label = "confettiProgress",
    )
    Canvas(modifier) {
        val palette = listOf(colors.primary, colors.secondary, colors.tertiary, colors.error)
        repeat(24) { index ->
            val angle = (index * 2.399f)
            val distance = size.minDimension * 0.36f * progress
            val center = Offset(
                size.width / 2f + cos(angle) * distance,
                size.height * 0.62f + sin(angle) * distance,
            )
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(palette[index % palette.size].copy(alpha = alpha), 2.dp.toPx() + (index % 3).dp.toPx(), center)
        }
    }
}
