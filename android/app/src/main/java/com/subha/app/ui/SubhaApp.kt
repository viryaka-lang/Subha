package com.subha.app.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.Tab
import com.subha.app.data.DhikrGroup
import com.subha.app.voice.VoiceMode

private data class EditorRequest(val group: DhikrGroup?, val asNew: Boolean)

@Composable
fun SubhaApp(vm: SubhaViewModel) {
    val theme = vm.settings.theme.resolve(isSystemInDarkTheme())
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SubhaTheme(theme) { AppContent(vm) }
    }
}

@Composable
private fun AppContent(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }
    var showAddDhikr by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<EditorRequest?>(null) }

    var showVoiceAdjust by remember { mutableStateOf(false) }

    // Keep the screen on in focus mode, while listening, and while counting if enabled.
    val view = LocalView.current
    val keepScreenOn = vm.settings.keepAwake || vm.focusMode || vm.voice.isOn
    DisposableEffect(keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val activity = LocalActivity.current
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.startVoice()
        else vm.onVoicePermissionDenied(activity?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) ?: true)
    }
    val askForMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
    LaunchedEffect(vm.activeItem.id, vm.isReadingItem) { vm.onItemShown() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) }
                    ?: error("no stream")
            }.isSuccess
            vm.toastExportResult(ok)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            }.getOrNull()
            vm.importJson(text ?: "")
        }
    }

    BackHandler(enabled = vm.tab != Tab.Counter && !vm.focusMode) { vm.switchTab(Tab.Counter) }

    Box(
        Modifier
            .fillMaxSize()
            .background(p.bgBrush)
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(onSettings = { showSettings = true })
            Box(Modifier.weight(1f)) {
                Crossfade(vm.tab, label = "tab") { tab ->
                    when (tab) {
                        Tab.Counter -> CounterScreen(
                            vm,
                            onVoice = { vm.toggleVoice(askForMic) },
                            onVoiceAdjust = { showVoiceAdjust = true }
                        )
                        Tab.Groups -> GroupsScreen(vm) { g, asNew -> editor = EditorRequest(g, asNew) }
                        Tab.Library -> LibraryScreen(vm) { showAddDhikr = true }
                        Tab.Stats -> StatsScreen(vm)
                    }
                }
            }
            BottomNav(vm)
        }

        if (vm.focusMode) FocusOverlay(vm)

        // Toast
        val toast = vm.toast
        LaunchedEffect(toast?.id) {
            if (toast != null) {
                kotlinx.coroutines.delay(toast.durationMs)
                vm.clearToast(toast.id)
            }
        }
        AnimatedVisibility(
            visible = toast != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp, start = 24.dp, end = 24.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            var last by remember { mutableStateOf("") }
            if (toast != null) last = toast.text
            ToastPill(last)
        }
    }

    vm.celebration?.let { c ->
        CelebrationDialog(c, onPrimary = { vm.celebrationPrimary() }, onClose = { vm.dismissCelebration() })
    }
    if (showSettings) {
        SettingsSheet(
            vm,
            onExport = { exportLauncher.launch(vm.backupFileName()) },
            onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            onClose = { showSettings = false }
        )
    }
    if (vm.voiceIntro) VoiceIntroDialog(
        vm,
        onStart = { if (vm.voice.hasPermission) vm.startVoice() else askForMic() },
        onClose = { vm.closeVoiceIntro() }
    )
    if (vm.voice.mode == VoiceMode.Teaching) VoiceTeachDialog(vm)
    if (showVoiceAdjust && vm.voice.mode == VoiceMode.Listening) VoiceAdjustSheet(vm) { showVoiceAdjust = false }
    if (showAddDhikr) AddDhikrDialog(vm) { showAddDhikr = false }
    editor?.let { req -> GroupEditorDialog(vm, req.group, req.asNew) { editor = null } }
    vm.confirm?.let { ConfirmDialog(it) { vm.dismissConfirm() } }
}

@Composable
private fun Header(onSettings: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painterResource(R.drawable.brand), null,
            Modifier
                .size(34.dp)
                .clip(RadiusMd)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.app_title),
            Modifier
                .weight(1f)
                .semantics { heading() },
            style = TextStyle(brush = p.accentBrush, fontFamily = Tajawal, fontWeight = FontWeight.Black, fontSize = 21.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconCircleButton(Icons.Outlined.Settings, stringResource(R.string.settings), onClick = onSettings)
    }
}

@Composable
private fun BottomNav(vm: SubhaViewModel) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(p.glass)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.borderGlass)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavItem(BeadsIcon, stringResource(R.string.tab_counter), vm.tab == Tab.Counter) { vm.switchTab(Tab.Counter) }
            NavItem(Icons.Filled.CollectionsBookmark, stringResource(R.string.tab_groups), vm.tab == Tab.Groups) { vm.switchTab(Tab.Groups) }
            NavItem(Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.tab_library), vm.tab == Tab.Library) { vm.switchTab(Tab.Library) }
            NavItem(Icons.Filled.BarChart, stringResource(R.string.tab_stats), vm.tab == Tab.Stats) { vm.switchTab(Tab.Stats) }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .clip(RadiusMd)
            .selectable(selected = active, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon, null,
            tint = if (active) p.textGold else p.textMuted,
            modifier = Modifier
                .offset(y = if (active) (-1).dp else 0.dp)
                .size(if (active) 26.dp else 24.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            color = if (active) p.textGold else p.textMuted,
            fontFamily = Tajawal,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1
        )
        Box(
            Modifier
                .padding(top = 3.dp)
                .size(width = 18.dp, height = 3.dp)
                .clip(Pill)
                .background(if (active) Brush.horizontalGradient(p.accentGradient) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
        )
    }
}
