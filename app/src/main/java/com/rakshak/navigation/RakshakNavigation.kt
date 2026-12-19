package com.rakshak.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import com.rakshak.ui.icons.Phosphor
import com.rakshak.ui.components.LocalRevealController
import com.rakshak.ui.components.ProvideRevealController
import com.rakshak.ui.components.RevealController
import com.rakshak.ui.components.RakshakMotion
import com.rakshak.ui.components.circularReveal
import com.rakshak.ui.components.rememberRevealController
import com.rakshak.ui.components.rememberRevealReducedMotion
import com.rakshak.ui.components.revealSource
import com.rakshak.ui.screens.ContactsScreen
import com.rakshak.ui.screens.DeliveryStatusScreen
import com.rakshak.ui.screens.HomeScreen
import com.rakshak.ui.screens.MedicalIdScreen
import com.rakshak.ui.screens.OnboardingScreen
import com.rakshak.ui.screens.SettingsScreen
import com.rakshak.ui.theme.MachaTheme
import com.rakshak.ui.theme.IconSizeNav
import com.rakshak.ui.theme.MinTouchDp
import com.rakshak.ui.theme.rakshakSpring
import kotlinx.coroutines.delay

private data class Tab(
    val route: String,
    val label: String,
    val idle: ImageVector,
    val selected: ImageVector,
)

private val tabs = listOf(
    Tab("home", "Home", Phosphor.Regular.House, Phosphor.Fill.House),
    Tab("contacts", "People", Phosphor.Regular.Users, Phosphor.Fill.Users),
    Tab("medical", "ID", Phosphor.Regular.IdentificationCard, Phosphor.Fill.IdentificationCard),
    Tab("settings", "Settings", Phosphor.Regular.Gear, Phosphor.Fill.Gear),
)

@Composable
fun RakshakNavigation() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = rememberNavController()
    val revealController = rememberRevealController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hierarchy?.any { destination ->
        tabs.any { it.route == destination.route }
    } == true
    val selectedRoute = tabs.firstOrNull { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }?.route ?: "home"
    val colors = MachaTheme.colors
    val reducedMotion = rememberRevealReducedMotion()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val fallbackOrigin = with(density) {
        Offset(configuration.screenWidthDp.dp.toPx() / 2f, configuration.screenHeightDp.dp.toPx())
    }
    val motionDuration = if (reducedMotion) 0 else RakshakMotion.RevealDuration

    LaunchedEffect(backStackEntry) {
        if (revealController.isTransitioning) {
            delay(RakshakMotion.RevealDuration.toLong() + 30L)
            revealController.isTransitioning = false
        }
    }

    ProvideRevealController(revealController) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                if (showBottomBar) {
                    RakshakBottomBar(
                        selectedRoute = selectedRoute,
                        onSelect = { route ->
                            if (!revealController.isTransitioning) {
                                if (route != selectedRoute) {
                                    revealController.recordOrigin(route)
                                    revealController.isTransitioning = true
                                }
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            },
        ) { padding ->
            val startRoute = remember {
                if (context.getSharedPreferences("rakshak_settings", android.content.Context.MODE_PRIVATE)
                        .getBoolean("onboarding_complete", false)
                ) "home" else "onboarding"
            }
            NavHost(
                navController = navController,
                startDestination = startRoute,
                modifier = androidx.compose.ui.Modifier.padding(padding),
                enterTransition = {
                    fadeIn(tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate))
                },
                exitTransition = {
                    scaleOut(
                        targetScale = if (reducedMotion) 1f else 0.94f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    ) + fadeOut(
                        targetAlpha = 0.7f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    )
                },
                popEnterTransition = {
                    scaleIn(
                        initialScale = if (reducedMotion) 1f else 0.94f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    ) + fadeIn(
                        initialAlpha = 0.7f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    )
                },
                popExitTransition = {
                    scaleOut(
                        targetScale = if (reducedMotion) 1f else 0.94f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    ) + fadeOut(
                        targetAlpha = 0.7f,
                        animationSpec = tween(motionDuration, easing = RakshakMotion.emphasizedDecelerate),
                    )
                },
            ) {
                composable("onboarding") {
                    OnboardingScreen(onFinish = {
                        if (!revealController.isTransitioning) {
                            revealController.recordOrigin("home")
                            revealController.isTransitioning = true
                            context.getSharedPreferences("rakshak_settings", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("onboarding_complete", true).apply()
                            navController.navigate("home") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    })
                }
                composable("home") {
                    val progress = routeRevealProgress(reducedMotion)
                    val origin = revealController.originFor("home", fallbackOrigin)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                            .then(
                                if (!reducedMotion) {
                                    Modifier.circularReveal(progress, origin)
                                } else Modifier,
                            ),
                    ) {
                        HomeScreen(onDelivery = {
                            if (!revealController.isTransitioning) {
                                revealController.recordOrigin("delivery")
                                revealController.isTransitioning = true
                                navController.navigate("delivery")
                            }
                        })
                    }
                }
                composable("contacts") {
                    val progress = routeRevealProgress(reducedMotion)
                    val origin = revealController.originFor("contacts", fallbackOrigin)
                    Box(
                        Modifier.fillMaxSize().zIndex(1f).then(
                            if (!reducedMotion) {
                                Modifier.circularReveal(progress, origin)
                            } else Modifier,
                        ),
                    ) { ContactsScreen() }
                }
                composable("medical") {
                    val progress = routeRevealProgress(reducedMotion)
                    val origin = revealController.originFor("medical", fallbackOrigin)
                    Box(
                        Modifier.fillMaxSize().zIndex(1f).then(
                            if (!reducedMotion) {
                                Modifier.circularReveal(progress, origin)
                            } else Modifier,
                        ),
                    ) { MedicalIdScreen() }
                }
                composable("settings") {
                    val progress = routeRevealProgress(reducedMotion)
                    val origin = revealController.originFor("settings", fallbackOrigin)
                    Box(
                        Modifier.fillMaxSize().zIndex(1f).then(
                            if (!reducedMotion) {
                                Modifier.circularReveal(progress, origin)
                            } else Modifier,
                        ),
                    ) {
                        SettingsScreen(onDelivery = {
                            if (!revealController.isTransitioning) {
                                revealController.recordOrigin("delivery")
                                revealController.isTransitioning = true
                                navController.navigate("delivery")
                            }
                        })
                    }
                }
                composable("delivery") {
                    val progress = routeRevealProgress(reducedMotion)
                    val origin = revealController.originFor("delivery", fallbackOrigin)
                    Box(
                        Modifier.fillMaxSize().zIndex(1f).then(
                            if (!reducedMotion) {
                                Modifier.circularReveal(progress, origin)
                            } else Modifier,
                        ),
                    ) { DeliveryStatusScreen() }
                }
            }
        }
    }
}

@Composable
private fun RakshakBottomBar(selectedRoute: String, onSelect: (String) -> Unit) {
    val colors = MachaTheme.colors
    val reducedMotion = rememberRevealReducedMotion()
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val haptics = LocalHapticFeedback.current
    val selectedStickerScale = remember { Animatable(1f) }
    LaunchedEffect(selectedIndex, reducedMotion) {
        if (reducedMotion) {
            selectedStickerScale.snapTo(1f)
        } else {
            selectedStickerScale.snapTo(0.88f)
            selectedStickerScale.animateTo(1f, rakshakSpring())
        }
    }
    val barShape = RoundedCornerShape(28.dp)
    val stickerShape = RoundedCornerShape(20.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .height(72.dp),
    ) {
        val tabWidth = maxWidth / tabs.size
        val pillX = animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = if (reducedMotion) tween(0) else rakshakSpring(),
            label = "pillSlide",
        )
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .clip(barShape)
                .background(MachaTheme.colors.primaryText),
        )
        Box(
            Modifier
                .matchParentSize()
                .clip(barShape)
                .background(colors.surface)
                .border(2.dp, colors.text, barShape),
        )
        Box(
            Modifier
                .offset { IntOffset(pillX.value.roundToPx(), 8.dp.roundToPx()) }
                .width(tabWidth)
                .height(56.dp)
                .padding(horizontal = 5.dp)
                .graphicsLayer {
                    scaleX = selectedStickerScale.value
                    rotationZ = -2f
                }
                .offset(x = 2.dp, y = 2.dp)
                .clip(stickerShape)
                .background(MachaTheme.colors.primaryText),
        )
        Box(
            Modifier
                .offset { IntOffset(pillX.value.roundToPx(), 8.dp.roundToPx()) }
                .width(tabWidth)
                .height(56.dp)
                .padding(horizontal = 5.dp)
                .graphicsLayer {
                    scaleX = selectedStickerScale.value
                    rotationZ = -2f
                }
                .clip(stickerShape)
                .background(colors.primary),
        )
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val bounce = animateFloatAsState(
                    targetValue = if (selected && !reducedMotion) 1.08f else 1f,
                    animationSpec = if (reducedMotion) tween(0) else rakshakSpring(),
                    label = "tabBounce$index",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .height(MinTouchDp.dp + 24.dp)
                        .revealSource(tab.route)
                        .clickable(role = Role.Tab) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(tab.route)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(72.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (selected) tab.selected else tab.idle,
                                contentDescription = tab.label,
                                tint = if (selected) colors.primaryText else colors.text.copy(alpha = 0.7f),
                                modifier = Modifier.size(IconSizeNav.dp).graphicsLayer {
                                    scaleX = bounce.value
                                    scaleY = bounce.value
                                },
                            )
                            Text(
                                tab.label,
                                style = if (selected) {
                                    MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (selected) colors.primaryText else colors.text.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedVisibilityScope.routeRevealProgress(reducedMotion: Boolean): State<Float> {
    if (reducedMotion) return remember { mutableStateOf(1f) }
    return transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = RakshakMotion.RevealDuration,
                easing = RakshakMotion.emphasizedDecelerate,
            )
        },
        label = "routeReveal",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
}
