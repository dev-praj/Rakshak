package com.rakshak.ui.components

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import kotlin.math.hypot

class RevealOrigin(val center: Offset)

class RevealController {
    var lastOrigin: Offset? = null
    val originByRoute = mutableMapOf<String, Offset>()
    private val sourceCenters = mutableMapOf<String, Offset>()
    var isTransitioning by mutableStateOf(false)

    fun rememberSource(route: String, center: Offset) {
        sourceCenters[route] = center
    }

    fun recordOrigin(destinationRoute: String): Offset? {
        val origin = sourceCenters[destinationRoute] ?: lastOrigin
        lastOrigin = origin
        if (origin != null) originByRoute[destinationRoute] = origin
        return origin
    }

    fun originFor(route: String, fallback: Offset): Offset =
        originByRoute[route] ?: lastOrigin ?: fallback
}

val LocalRevealController = compositionLocalOf<RevealController> {
    error("RevealController is not provided")
}

@Composable
fun rememberRevealController(): RevealController = remember { RevealController() }

@Composable
fun ProvideRevealController(
    controller: RevealController,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRevealController provides controller, content = content)
}

fun Modifier.revealSource(route: String): Modifier = composed {
    val controller = LocalRevealController.current
    onGloballyPositioned { coordinates ->
        controller.rememberSource(route, coordinates.boundsInRoot().center)
    }
}

fun Modifier.circularReveal(progress: State<Float>, origin: Offset): Modifier {
    return composed {
        var topLeft by remember { mutableStateOf(Offset.Zero) }
        onGloballyPositioned { topLeft = it.positionInRoot() }
            .drawWithContent {
            val rawProgress = progress.value
            val fraction = if (rawProgress.isFinite()) rawProgress.coerceIn(0f, 1f) else 0f
            if (fraction >= 1f) {
                drawContent()
                return@drawWithContent
            }
            val center = origin - topLeft
            val furthestX = maxOf(center.x, size.width - center.x)
            val furthestY = maxOf(center.y, size.height - center.y)
            val candidateRadius = hypot(furthestX, furthestY) * fraction
            val radius = if (candidateRadius.isFinite()) candidateRadius.coerceAtLeast(0f) else 0f
            val clip = Path().apply {
                addOval(Rect(center = center, radius = radius))
            }
            drawContext.canvas.save()
            try {
                drawContext.canvas.clipPath(clip)
                drawContent()
            } finally {
                drawContext.canvas.restore()
            }
        }
    }
}

@Composable
fun rememberRevealReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

object RakshakMotion {
    const val ShortDuration = 150
    const val StandardDuration = 250
    const val RevealDuration = 450
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val spring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}
