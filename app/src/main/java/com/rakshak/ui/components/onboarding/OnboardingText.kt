package com.rakshak.ui.components.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.snapshotFlow
import com.rakshak.ui.theme.LocalRakshakPalette
import com.rakshak.ui.theme.RakshakType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val LINE_REVEAL_MS = 420
private const val LINE_STAGGER_MS = 70
private val lineRevealEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
fun OnboardingPageCopy(
    title: String,
    emphasis: String,
    body: String,
    note: String,
    pageIndex: Int,
    pagerState: PagerState,
    reducedMotion: Boolean,
    headlineSize: TextUnit,
    bodyMaxWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRakshakPalette.current
    val density = LocalDensity.current
    val textLayoutResultState = remember(pageIndex) { mutableStateOf<TextLayoutResult?>(null) }
    val layoutResult = textLayoutResultState.value
    val lineCount = layoutResult?.lineCount ?: 1
    val replayCount = remember(pageIndex) { mutableIntStateOf(0) }
    val headlineTimeline = remember(pageIndex) { Animatable(0f) }
    val underlineProgress = remember(pageIndex) { Animatable(0f) }
    val bodyProgress = remember(pageIndex) { Animatable(0f) }
    val calloutProgress = remember(pageIndex) { Animatable(0f) }
    val headlineSwipeOffset = remember(pageIndex) { Animatable((pagerState.currentPage - pageIndex).toFloat()) }
    val bodySwipeOffset = remember(pageIndex) { Animatable((pagerState.currentPage - pageIndex).toFloat()) }
    val calloutSwipeOffset = remember(pageIndex) { Animatable((pagerState.currentPage - pageIndex).toFloat()) }
    val emphasisStart = remember(title, emphasis) {
        title.indexOf(emphasis, ignoreCase = true).takeIf { it >= 0 }
    }
    val emphasisEnd = emphasisStart?.plus(emphasis.length)?.takeIf { it <= title.length }
    val headline = remember(title, emphasisStart, emphasisEnd, palette.primary) {
        buildAnnotatedString {
            append(title)
            if (emphasisStart != null && emphasisEnd != null) {
                addStyle(
                    SpanStyle(color = palette.primary, fontWeight = FontWeight.Black),
                    emphasisStart,
                    emphasisEnd,
                )
            }
        }
    }
    val underlineSegments = remember(layoutResult, emphasisStart, emphasisEnd) {
        if (layoutResult == null || emphasisStart == null || emphasisEnd == null) {
            emptyList()
        } else {
            collectUnderlineSegments(layoutResult, emphasisStart, emphasisEnd)
        }
    }

    LaunchedEffect(pageIndex, pagerState) {
        val offsets = Channel<Float>(Channel.CONFLATED)
        val collector = launch {
            snapshotFlow {
                (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
            }.collect { offsets.send(it) }
        }
        try {
            for (offset in offsets) {
                headlineSwipeOffset.snapTo(offset)
                delay(40)
                bodySwipeOffset.animateTo(offset, tween(40))
                delay(40)
                calloutSwipeOffset.animateTo(offset, tween(40))
            }
        } finally {
            collector.cancel()
            offsets.close()
        }
    }

    LaunchedEffect(pageIndex, pagerState) {
        snapshotFlow {
            abs((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction) < 0.4f
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { replayCount.intValue++ }
    }

    LaunchedEffect(pageIndex, replayCount.intValue, lineCount, reducedMotion) {
        if (replayCount.intValue == 0) return@LaunchedEffect
        val headlineDuration = LINE_REVEAL_MS + (lineCount - 1) * LINE_STAGGER_MS
        headlineTimeline.snapTo(0f)
        underlineProgress.snapTo(0f)
        bodyProgress.snapTo(0f)
        calloutProgress.snapTo(0f)
        if (reducedMotion) {
            headlineTimeline.snapTo(headlineDuration.toFloat())
            underlineProgress.snapTo(1f)
            bodyProgress.snapTo(1f)
            calloutProgress.snapTo(1f)
            return@LaunchedEffect
        }

        headlineTimeline.animateTo(
            targetValue = headlineDuration.toFloat(),
            animationSpec = tween(headlineDuration, easing = LinearEasing),
        )
        launch {
            delay(250)
            underlineProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 300f,
                ),
            )
        }
        delay(90)
        bodyProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(300, easing = lineRevealEasing),
        )
        delay(90)
        calloutProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(300, easing = lineRevealEasing),
        )
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        val headlineModifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val distance = headlineSwipeOffset.value
                val headlineDuration = LINE_REVEAL_MS + (lineCount - 1) * LINE_STAGGER_MS
                val reveal = (headlineTimeline.value / headlineDuration.coerceAtLeast(1)).coerceIn(0f, 1f)
                val easedReveal = if (reducedMotion) 1f else lineRevealEasing.transform(reveal)
                alpha = easedReveal * (1f - abs(distance).coerceIn(0f, 1f) * 0.55f)
                translationY = (1f - easedReveal) * with(density) { 24.dp.toPx() }
                translationX = size.width * distance * 0.12f
            }
            .drawWithContent {
                val layout = textLayoutResultState.value
                if (layout == null) {
                    drawContent()
                    return@drawWithContent
                }
                val rawProgress = (headlineTimeline.value / (LINE_REVEAL_MS + (layout.lineCount - 1) * LINE_STAGGER_MS))
                    .coerceIn(0f, 1f)
                val progress = if (reducedMotion) 1f else lineRevealEasing.transform(rawProgress)
                drawContent()
                if (emphasisStart != null && emphasisEnd != null && underlineSegments.isNotEmpty()) {
                    val underlineHeight = with(density) { 6.dp.toPx() }
                    for (segment in underlineSegments) {
                        val lineBottom = layout.getLineBottom(segment.line)
                        drawRect(
                            color = palette.highlight,
                            topLeft = Offset(segment.left, lineBottom - underlineHeight),
                            size = Size(
                                (segment.right - segment.left) * underlineProgress.value,
                                underlineHeight,
                            ),
                        )
                    }
                }
            }
        Text(
            text = headline,
            modifier = headlineModifier,
            style = RakshakType.onboardingHeadline.copy(
                fontSize = headlineSize,
                lineHeight = headlineSize,
            ),
            color = palette.text,
            maxLines = 3,
            overflow = TextOverflow.Clip,
            onTextLayout = { result ->
                if (textLayoutResultState.value?.size != result.size ||
                    textLayoutResultState.value?.lineCount != result.lineCount
                ) {
                    textLayoutResultState.value = result
                }
            },
        )

        Text(
            text = body,
            modifier = Modifier
                .padding(top = 14.dp)
                .widthIn(max = bodyMaxWidth)
                .graphicsLayer {
                    val distance = bodySwipeOffset.value
                    val progress = bodyProgress.value
                    alpha = progress * (1f - abs(distance).coerceIn(0f, 1f) * 0.55f)
                    translationY = (1f - progress) * with(density) { 16.dp.toPx() }
                    translationX = size.width * distance * 0.12f
                },
            style = RakshakType.onboardingBody.copy(fontSize = 16.sp, lineHeight = 24.sp),
            color = palette.text.copy(alpha = 0.82f),
        )

        Row(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, palette.text.copy(alpha = 0.48f), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .graphicsLayer {
                    val distance = calloutSwipeOffset.value
                    val progress = calloutProgress.value
                    alpha = progress * (1f - abs(distance).coerceIn(0f, 1f) * 0.55f)
                    translationY = (1f - progress) * with(density) { 16.dp.toPx() }
                    translationX = size.width * distance * 0.12f
                },
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (pageIndex == 0) {
                Canvas(Modifier.size(14.dp)) {
                    val strokeWidth = 1.5.dp.toPx()
                    drawRoundRect(
                        color = palette.text,
                        topLeft = Offset(size.width * 0.17f, size.height * 0.4f),
                        size = Size(size.width * 0.66f, size.height * 0.52f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                        style = Stroke(strokeWidth),
                    )
                    drawArc(
                        color = palette.text,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.29f, size.height * 0.08f),
                        size = Size(size.width * 0.42f, size.height * 0.65f),
                        style = Stroke(strokeWidth),
                    )
                }
            }
            Text(
                text = note,
                modifier = Modifier.weight(1f),
                style = RakshakType.onboardingCallout,
                color = palette.text.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
fun OnboardingCounter(
    current: Int,
    total: Int,
    pagerState: PagerState,
    pageIndex: Int,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRakshakPalette.current
    val density = LocalDensity.current
    StickerChip(modifier) {
        AnimatedContent(
            targetState = current,
            modifier = Modifier
                .graphicsLayer {
                    val distance = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                    alpha = 1f - abs(distance).coerceIn(0f, 1f) * 0.55f
                },
            transitionSpec = {
                (slideInVertically { -with(density) { 8.dp.roundToPx() } } + fadeIn()) togetherWith
                    (slideOutVertically { with(density) { 8.dp.roundToPx() } } + fadeOut())
            },
            label = "onboardingCounterMotion",
        ) { page ->
            val counter: AnnotatedString = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = palette.primaryText,
                        fontFamily = RakshakType.onboardingCounterCurrent.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                ) {
                    append(page.toString())
                }
                withStyle(
                    SpanStyle(
                        color = palette.primaryText,
                        fontFamily = RakshakType.onboardingCounterTotal.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                ) {
                    append(" of $total")
                }
            }
            Text(counter, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun StickerChip(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalRakshakPalette.current
    Box(modifier.height(34.dp)) {
        Box(
            Modifier
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.primaryText)
                .size(width = 58.dp, height = 28.dp),
        )
        Box(
            Modifier
                .rotate(-3f)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.highlight)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            content()
        }
    }
}

private data class UnderlineSegment(
    val line: Int,
    val left: Float,
    val right: Float,
)

private fun collectUnderlineSegments(
    layout: TextLayoutResult,
    start: Int,
    end: Int,
): List<UnderlineSegment> {
    val segments = linkedMapOf<Int, Pair<Float, Float>>()
    for (offset in start until end) {
        if (offset >= layout.layoutInput.text.length) break
        val bounds: Rect = layout.getBoundingBox(offset)
        val line = layout.getLineForOffset(offset)
        val previous = segments[line]
        segments[line] = if (previous == null) {
            bounds.left to bounds.right
        } else {
            minOf(previous.first, bounds.left) to maxOf(previous.second, bounds.right)
        }
    }
    return segments.map { (line, bounds) ->
        UnderlineSegment(line, bounds.first, bounds.second)
    }
}
