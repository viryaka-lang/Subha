package com.subha.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.data.textScaleFactor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Distraction-free counting: tap anywhere to count, swipe down to undo.
 * Hides the system bars and dims the UI (AppContent keeps the screen on).
 */
@Composable
fun FocusOverlay(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val f = vm.fmt
    val item = vm.activeItem
    val target = vm.currentTarget
    val count = vm.active.count
    val scale = textScaleFactor(vm.settings.textScale)
    val scope = rememberCoroutineScope()

    BackHandler { vm.setFocus(false) }

    // Immersive: hide status & navigation bars.
    val activity = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    var showHint by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(3500)
        showHint = false
    }

    val pulse = remember { Animatable(1f) }
    val firstHit = remember { vm.voice.hits }
    LaunchedEffect(vm.voice.hits) {
        if (vm.voice.hits != firstHit) {
            pulse.snapTo(1.06f)
            pulse.animateTo(1f, tween(160))
        }
    }
    val onCount by rememberUpdatedState {
        if (vm.increment()) scope.launch {
            pulse.snapTo(1.06f)
            pulse.animateTo(1f, tween(160))
        }
    }
    val onUndo by rememberUpdatedState { vm.undo() }
    val slop = LocalViewConfiguration.current.touchSlop
    val ringLabel = stringResource(R.string.ring_label, f.plain(count))
    val undoLabel = stringResource(R.string.undo)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF050807))
            .pointerInput(Unit) {
                val swipePx = 64.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var delta = Offset.Zero
                    var released = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        delta = change.position - down.position
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    if (released) {
                        when {
                            delta.y > swipePx && abs(delta.y) > abs(delta.x) -> onUndo()
                            abs(delta.x) < slop && abs(delta.y) < slop -> onCount()
                        }
                    }
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = ringLabel
                onClick { onCount(); true }
                customActions = listOf(CustomAccessibilityAction(undoLabel) { onUndo(); true })
            }
    ) {
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                item.title.ifEmpty { item.text },
                color = p.textMuted.copy(alpha = 0.55f),
                fontFamily = Amiri,
                fontSize = (20 * scale).sp,
                lineHeight = (36 * scale).sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(28.dp))
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                val progress = if (target > 0) (count.toFloat() / target).coerceAtMost(1f) else 0f
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    val r = size.minDimension / 2 - stroke
                    val tl = Offset(center.x - r, center.y - r)
                    drawCircle(Color.White.copy(alpha = 0.06f), r, center, style = Stroke(stroke))
                    if (progress > 0f) drawArc(
                        Brush.linearGradient(p.accentGradient), -90f, 360f * progress, false, tl, Size(r * 2, r * 2),
                        alpha = 0.7f, style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        f.plain(count),
                        Modifier.scale(pulse.value),
                        style = TextStyle(
                            brush = p.accentBrush, fontFamily = Tajawal, fontWeight = FontWeight.Black,
                            fontSize = if (count >= 10000) 64.sp else 88.sp
                        ),
                        maxLines = 1
                    )
                    Text(
                        if (target > 0) stringResource(R.string.target_value, f.plain(target)) else stringResource(R.string.open_target_label),
                        color = Color.White.copy(alpha = 0.35f), fontFamily = Tajawal, fontSize = 15.sp
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showHint,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 40.dp, start = 24.dp, end = 24.dp),
            exit = fadeOut(tween(600))
        ) {
            Text(
                stringResource(R.string.focus_hint),
                color = Color.White.copy(alpha = 0.6f), fontFamily = Tajawal, fontSize = 14.sp, textAlign = TextAlign.Center
            )
        }

        if (vm.voice.isOn && !showHint) VoiceHint(
            vm,
            Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 40.dp),
            color = Color.White.copy(alpha = 0.5f)
        )

        IconCircleButton(
            Icons.Filled.Close,
            stringResource(R.string.exit_focus),
            Modifier
                .align(Alignment.TopStart)
                .safeDrawingPadding()
                .padding(16.dp),
            size = 40.dp,
            tint = Color.White.copy(alpha = 0.5f),
            background = Color.White.copy(alpha = 0.06f)
        ) { vm.setFocus(false) }
    }
}
