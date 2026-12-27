package com.subha.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.voice.RUN_REPEATS
import com.subha.app.voice.SOLO_EXAMPLES
import com.subha.app.voice.TeachNote
import com.subha.app.voice.TeachStep

/** A microphone that swells with the voice, so it's clear that the phone hears it. */
@Composable
private fun LiveMic(vm: SubhaViewModel, size: Dp, tint: Color) {
    val p = LocalPalette.current
    val level by animateFloatAsState(vm.voice.level, tween(80), label = "mic")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    val s = 0.55f + 0.45f * level
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(p.accent(0.3f))
        )
        Icon(Icons.Filled.Mic, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Shown while listening, in place of "tap the ring". */
@Composable
fun VoiceHint(vm: SubhaViewModel, modifier: Modifier = Modifier, color: Color? = null, onAdjust: (() -> Unit)? = null) {
    val p = LocalPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LiveMic(vm, 30.dp, color ?: p.textGold)
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.voice_listening),
            color = color ?: p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 13.sp
        )
        if (onAdjust != null) {
            Spacer(Modifier.width(10.dp))
            SmallButton(stringResource(R.string.voice_adjust), icon = Icons.Filled.Tune, onClick = onAdjust)
        }
    }
}

@Composable
private fun VoiceDialog(vm: SubhaViewModel, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(dismissOnClickOutside = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RadiusXl)
                .background(p.bgSecondary)
                .border(1.dp, p.borderGlass, RadiusXl)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                // Free mode has no text of its own: it counts whatever phrase it is taught.
                if (vm.activeGroup.isFreeMode) stringResource(R.string.voice_free_phrase) else vm.activeItem.text,
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 130.dp)
                    .verticalScroll(rememberScrollState()),
                color = p.textMain, fontFamily = Amiri, fontSize = 22.sp, lineHeight = 38.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

/** Says what the learning step is before the microphone opens. */
@Composable
fun VoiceIntroDialog(vm: SubhaViewModel, onStart: () -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    VoiceDialog(vm, onClose) {
        Text(
            stringResource(R.string.voice_teach_title), Modifier.semantics { heading() },
            color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Black, fontSize = 20.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.voice_teach_intro),
            color = p.textMain, fontFamily = Tajawal, fontSize = 15.sp, lineHeight = 23.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.voice_privacy),
            color = p.textMuted, fontFamily = Tajawal, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(stringResource(R.string.voice_start), icon = Icons.Filled.Mic, onClick = onStart)
            SmallButton(stringResource(R.string.cancel), onClick = onClose)
        }
    }
}

/** The learning step itself: one instruction at a time, and a dot for each part done. */
@Composable
fun VoiceTeachDialog(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val f = vm.fmt
    val step = vm.voice.step
    VoiceDialog(vm, onClose = { vm.voice.stop() }) {
        LiveMic(vm, 76.dp, p.textGold)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .heightIn(min = 76.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (step.inARow) stringResource(R.string.voice_say_run, f.plain(RUN_REPEATS)) else stringResource(R.string.voice_say_once),
                color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Black, fontSize = 20.sp,
                lineHeight = 28.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                teachHint(vm, step),
                color = p.textMuted, fontFamily = Tajawal, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(SOLO_EXAMPLES + 1) { i ->
                Box(
                    Modifier
                        .size(width = if (i == SOLO_EXAMPLES) 34.dp else 14.dp, height = 14.dp)
                        .clip(CircleShape)
                        .then(if (i < step.heard) Modifier.background(p.accentBrush) else Modifier.background(p.ringTrack))
                        .border(1.dp, p.accent(0.5f), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        SmallButton(stringResource(R.string.cancel)) { vm.voice.stop() }
    }
}

@Composable
private fun teachHint(vm: SubhaViewModel, step: TeachStep): String {
    val f = vm.fmt
    return when (step.note) {
        TeachNote.TooLong -> stringResource(R.string.voice_note_too_long)
        TeachNote.AllDifferent -> stringResource(R.string.voice_note_all_different)
        TeachNote.OneDifferent -> stringResource(R.string.voice_note_one_different)
        TeachNote.WrongCount -> stringResource(R.string.voice_note_wrong_count, f.plain(step.repeatsHeard), f.plain(RUN_REPEATS))
        TeachNote.NotClear -> stringResource(R.string.voice_note_not_clear)
        TeachNote.TooNoisy -> stringResource(R.string.voice_note_too_noisy)
        TeachNote.None -> when {
            step.inARow -> stringResource(R.string.voice_say_run_hint)
            step.heard == 0 -> stringResource(R.string.voice_say_first_hint)
            else -> stringResource(R.string.voice_say_heard, f.plain(step.heard), f.plain(SOLO_EXAMPLES))
        }
    }
}

/** Corrections while listening goes on: stricter, looser, or learn this dhikr again. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceAdjustSheet(vm: SubhaViewModel, onClose: () -> Unit) {
    val p = LocalPalette.current
    ModalBottomSheet(onDismissRequest = onClose, containerColor = p.bgSecondary, contentColor = p.textMain) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.voice_adjust_title), Modifier.semantics { heading() },
                color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp
            )
            SmallButton(stringResource(R.string.voice_missed), Modifier.fillMaxWidth()) { vm.adjustVoice(looser = true); onClose() }
            SmallButton(stringResource(R.string.voice_extra), Modifier.fillMaxWidth()) { vm.adjustVoice(looser = false); onClose() }
            SmallButton(stringResource(R.string.voice_teach_again), Modifier.fillMaxWidth(), kind = SmallKind.Gold) { onClose(); vm.teachVoiceAgain() }
        }
    }
}
