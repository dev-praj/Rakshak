package com.rakshak.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rakshak.ui.icons.Phosphor
import com.rakshak.ui.screens.ContactsScreen
import com.rakshak.ui.screens.DeliveryStatusScreen
import com.rakshak.ui.screens.HomeScreen
import com.rakshak.ui.screens.MedicalIdScreen
import com.rakshak.ui.screens.OnboardingScreen
import com.rakshak.ui.screens.SettingsScreen
import com.rakshak.ui.theme.GrapeMatcha
import com.rakshak.ui.theme.IconSizeNav
import com.rakshak.ui.theme.MinTouchDp
import com.rakshak.ui.theme.rakshakSpring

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
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = currentDestination?.hierarchy?.any { destination ->
        tabs.any { it.route == destination.route }
    } == true
    val colors = GrapeMatcha.colors

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (showBottomBar) {
                RakshakBottomBar(
                    selectedRoute = tabs.firstOrNull { tab ->
                        currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    }?.route ?: "home",
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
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
        ) {
            composable("onboarding") {
                OnboardingScreen(onFinish = {
                    context.getSharedPreferences("rakshak_settings", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("onboarding_complete", true).apply()
                    navController.navigate("home") {
                        popUpTo("onboarding") { inclusive = true }
                    }
                })
            }
            composable("home") { HomeScreen(onDelivery = { navController.navigate("delivery") }) }
            composable("contacts") { ContactsScreen() }
            composable("medical") { MedicalIdScreen() }
            composable("settings") { SettingsScreen(onDelivery = { navController.navigate("delivery") }) }
            composable("delivery") { DeliveryStatusScreen() }
        }
    }
}

@Composable
private fun RakshakBottomBar(selectedRoute: String, onSelect: (String) -> Unit) {
    val colors = GrapeMatcha.colors
    val selectedIndex = tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    BoxWithConstraints(
        Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(colors.panel),
    ) {
        val tabWidth = maxWidth / tabs.size
        val pillX by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = rakshakSpring(),
            label = "pillSlide",
        )
        Box(
            Modifier
                .offset(x = pillX, y = 8.dp)
                .width(tabWidth)
                .height(56.dp)
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.grape),
        )
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val bounce by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = rakshakSpring(),
                    label = "tabBounce$index",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .height(MinTouchDp.dp + 24.dp)
                        .clickable(role = Role.Tab) { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(72.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (selected) tab.selected else tab.idle,
                                contentDescription = tab.label,
                                tint = if (selected) colors.onGrape else colors.muted,
                                modifier = Modifier.size(IconSizeNav.dp).scale(bounce),
                            )
                            Text(
                                tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.onGrape else colors.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}
