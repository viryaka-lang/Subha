package com.subha.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.Tab
import com.subha.app.data.FREE_TARGETS
import com.subha.app.data.ResolvedItem
import com.subha.app.data.textScaleFactor
import kotlinx.coroutines.launch

@Composable
fun CounterScreen(vm: SubhaViewModel, onVoice: () -> Unit, onVoiceAdjust: () -> Unit) {
    val group = vm.activeGroup
    val idx = vm.safeIndex
    val total = group.items.size
    val isFree = group.isFreeMode
    val itemKey = "${group.id}:$idx"
    val showNav = !isFree && total > 1

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ActiveGroupBar(vm)

        if (isFree) {
            Spacer(Modifier.height(8.dp))
            FreeTargetPills(vm)
        }
        Spacer(Modifier.height(10.dp))

        if (vm.isReadingItem) {
            ReadingPanel(vm, itemKey, showNav, idx, total, Modifier.weight(1f))
        } else {
            DhikrCard(vm, itemKey, showNav, idx, total)
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val ringSize = min(min(maxWidth * 0.8f, maxHeight * 0.86f), 300.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CounterRing(vm, ringSize, vm.currentTarget)
                    Spacer(Modifier.height(6.dp))
                    if (vm.voice.isOn) VoiceHint(vm, onAdjust = onVoiceAdjust)
                    else Row(Modifier.alpha(0.8f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TouchApp, null, tint = LocalPalette.current.textMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.tap_ring_hint),
                            color = LocalPalette.current.textMuted, fontFamily = Tajawal, fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth(), shape = RadiusXl, padding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ToolButton(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo), enabled = vm.active.count > 0) { vm.undo() }
                ToolButton(
                    if (vm.voice.isOn) Icons.Filled.Stop else Icons.Filled.Mic, stringResource(R.string.voice),
                    enabled = vm.voice.isOn || vm.canUseVoice, highlight = vm.voice.isOn,
                    action = if (vm.voice.isOn) stringResource(R.string.voice_stop) else null, onClick = onVoice
                )
                ToolButton(Icons.Filled.CenterFocusStrong, stringResource(R.string.focus_mode), highlight = true) { vm.setFocus(true) }
                ToolButton(Icons.Filled.RestartAlt, stringResource(R.string.reset), enabled = vm.active.count > 0) { vm.requestResetCounter() }
            }
        }
    }
}

@Composable
private fun ActiveGroupBar(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val group = vm.activeGroup
    val f = vm.fmt
    val total = group.items.size
    GlassCard(
        Modifier.fillMaxWidth(),
        shape = RadiusLg,
        onClick = { vm.switchTab(Tab.Groups) },
        padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RadiusMd)
                    .background(p.accent(0.15f)),
                contentAlignment = Alignment.Center
            ) { Text(group.icon.ifEmpty { "📿" }, fontSize = 20.sp, modifier = Modifier.clearAndSetSemantics { }) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    group.title, color = p.textMain, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        group.isFreeMode -> stringResource(R.string.free_mode_sub)
                        total > 1 -> stringResource(R.string.item_of, f.plain(vm.safeIndex + 1), f.plain(total))
                        else -> stringResource(R.string.single_item)
                    },
                    color = p.textMuted, fontFamily = Tajawal, fontSize = 12.sp
                )
            }
            Text(stringResource(R.string.change), color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Icon(Icons.Filled.ArrowDropDown, null, tint = p.textGold)
        }
    }
}

@Composable
private fun FreeTargetPills(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val f = vm.fmt
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(stringResource(R.string.target_label), color = p.textMuted, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        FREE_TARGETS.forEach { t ->
            PillChip(
                if (t == 0) stringResource(R.string.open_target) else f.plain(t),
                vm.settings.freeModeTarget == t
            ) { vm.setFreeTarget(t) }
        }
    }
}

@Composable
private fun DhikrHeaderRow(vm: SubhaViewModel, item: ResolvedItem, showNav: Boolean, idx: Int, total: Int) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (showNav) Arrangement.SpaceBetween else Arrangement.Center
    ) {
        // In RTL the "previous" arrow sits on the right and points right (auto-mirrored).
        if (showNav) IconCircleButton(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.prev_dhikr),
            size = 36.dp, enabled = idx > 0
        ) { vm.goToDhikr(idx - 1) }
        CategoryTag(item.title.ifEmpty { item.category.ifEmpty { "أذكار" } }, Modifier.weight(1f, fill = false))
        if (showNav) IconCircleButton(
            Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_dhikr),
            size = 36.dp, enabled = idx < total - 1
        ) { vm.goToDhikr(idx + 1) }
    }
}

@Composable
private fun DhikrCard(vm: SubhaViewModel, itemKey: String, showNav: Boolean, idx: Int, total: Int) {
    val p = LocalPalette.current
    val item = vm.activeItem
    val len = item.text.length
    val scale = textScaleFactor(vm.settings.textScale)
    val (fontSize, lineHeight) = when {
        len > 120 -> 17f to 32f
        len > 45 -> 20f to 36f
        else -> 26f to 44f
    }
    val scroll = remember(itemKey) { ScrollState(0) }
    var expanded by remember(itemKey) { mutableStateOf(false) }

    GlassCard(Modifier.fillMaxWidth(), shape = RadiusXl, padding = PaddingValues(14.dp)) {
        DhikrHeaderRow(vm, item, showNav, idx, total)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = (150 * scale).dp)
                .verticalScroll(scroll)
        ) {
            Text(
                item.text,
                Modifier.fillMaxWidth(),
                color = p.textMain,
                fontFamily = Amiri,
                fontSize = (fontSize * scale).sp,
                lineHeight = (lineHeight * scale).sp,
                textAlign = if (len > 120) TextAlign.Justify else TextAlign.Center
            )
        }
        if (item.virtue.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                item.virtue,
                Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(if (expanded) R.string.collapse else R.string.expand)) { expanded = !expanded },
                color = p.textMuted,
                fontFamily = Tajawal,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Long passages read 1–3 times: full text, a progress dot per reading, and a big "done" button. */
@Composable
private fun ReadingPanel(vm: SubhaViewModel, itemKey: String, showNav: Boolean, idx: Int, total: Int, modifier: Modifier) {
    val p = LocalPalette.current
    val f = vm.fmt
    val item = vm.activeItem
    val target = vm.currentTarget
    val count = vm.active.count
    val scale = textScaleFactor(vm.settings.textScale)
    val scroll = remember(itemKey) { ScrollState(0) }
    val done = count >= target

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RadiusXl,
            padding = PaddingValues(14.dp)
        ) {
            DhikrHeaderRow(vm, item, showNav, idx, total)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
            ) {
                Text(
                    item.text,
                    Modifier.fillMaxWidth(),
                    color = p.textMain,
                    fontFamily = Amiri,
                    fontSize = (21 * scale).sp,
                    lineHeight = (40 * scale).sp,
                    textAlign = TextAlign.Center
                )
                if (item.virtue.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        item.virtue, Modifier.fillMaxWidth(), color = p.textMuted, fontFamily = Tajawal,
                        fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.semantics(mergeDescendants = true) {
                stateDescription = "${f.plain(count)} / ${f.plain(target)}"
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(target) { i ->
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .then(if (i < count) Modifier.background(p.accentBrush) else Modifier.background(p.ringTrack))
                        .border(1.dp, p.accent(0.5f), CircleShape)
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.reading_progress, f.plain(count), f.plain(target)),
                color = p.textMuted, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
        }
        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            stringResource(if (done) R.string.reading_done else R.string.reading_mark),
            Modifier.fillMaxWidth(0.8f),
            icon = Icons.Filled.Check,
            enabled = !done && !vm.isAdvancing,
            large = true
        ) { vm.increment() }
    }
}

@Composable
private fun CounterRing(vm: SubhaViewModel, size: Dp, target: Int) {
    val p = LocalPalette.current
    val count = vm.active.count
    val f = vm.fmt
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val progress = if (target > 0) (count.toFloat() / target).coerceAtMost(1f) else if (count > 0) 1f else 0f
    val animatedProgress by animateFloatAsState(progress, tween(250), label = "ring")

    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(90), label = "press")

    val ripple = remember { Animatable(1f) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }

    // A count by voice ripples from the middle of the ring.
    val firstHit = remember { vm.voice.hits }
    LaunchedEffect(vm.voice.hits) {
        if (vm.voice.hits != firstHit) {
            rippleOrigin = with(density) { Offset(size.toPx() / 2f, size.toPx() / 2f) }
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(450, easing = LinearEasing))
        }
    }

    val glow = remember { Animatable(0f) }
    LaunchedEffect(vm.completionPulse) {
        if (vm.completionPulse > 0) {
            glow.snapTo(0f)
            glow.animateTo(1f, tween(320))
            glow.animateTo(0f, tween(580))
        }
    }

    val countText = f.plain(count)
    val digits = maxOf(3, count.toString().length)
    val numberSize = with(density) {
        (size * when (digits) {
            3 -> 0.24f
            4 -> 0.2f
            5 -> 0.16f
            else -> 0.13f
        }).toSp()
    }
    val targetText = if (target > 0) stringResource(R.string.target_value, f.plain(target)) else stringResource(R.string.open_target_label)
    val ringLabel = stringResource(R.string.ring_label, countText)
    val onTap by rememberUpdatedState { pos: Offset ->
        if (vm.increment()) {
            rippleOrigin = pos
            scope.launch {
                ripple.snapTo(0f)
                ripple.animateTo(1f, tween(450, easing = LinearEasing))
            }
        }
    }

    Box(
        Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .pointerInput(Unit) {
                // Count on finger-down for zero-latency tapping.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    onTap(down.position)
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = "$ringLabel. $targetText"
                onClick { vm.increment(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val stroke = w * 12f / 240f
            val radius = w * 110f / 240f
            val c = Offset(w / 2f, w / 2f)

            drawCircle(p.card, radius = radius - stroke, center = c)
            drawCircle(p.borderGlass, radius = radius - stroke, center = c, style = Stroke(1.dp.toPx()))

            if (ripple.value < 1f) {
                drawCircle(p.goldMain.copy(alpha = 0.35f * (1f - ripple.value)), radius = w * ripple.value, center = rippleOrigin)
            }

            drawCircle(p.ringTrack, radius = radius, center = c, style = Stroke(stroke))

            val topLeft = Offset(c.x - radius, c.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            val brush = Brush.linearGradient(p.accentGradient, start = Offset.Zero, end = Offset(w, w))

            if (glow.value > 0f) {
                drawArc(
                    p.goldMain.copy(alpha = 0.35f * glow.value), -90f, 360f, false, topLeft, arcSize,
                    style = Stroke(stroke * (1f + 2.2f * glow.value), cap = StrokeCap.Round)
                )
            }
            if (animatedProgress > 0f) {
                drawArc(brush, -90f, 360f * animatedProgress, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                countText,
                style = TextStyle(
                    brush = p.accentBrush,
                    fontFamily = Tajawal,
                    fontWeight = FontWeight.Black,
                    fontSize = numberSize,
                    lineHeight = numberSize
                ),
                maxLines = 1
            )
            Text(targetText, color = p.textMuted, fontFamily = Tajawal, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    highlight: Boolean = false,
    action: String? = null,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Column(
        Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RadiusMd)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = action ?: label, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(if (highlight) p.accent(0.2f) else p.surface)
                .border(1.dp, if (highlight) p.accent(0.6f) else p.surfaceBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = if (highlight) p.textGold else p.textMain, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(
            label, color = if (highlight) p.textGold else p.textMuted,
            fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1
        )
    }
}
