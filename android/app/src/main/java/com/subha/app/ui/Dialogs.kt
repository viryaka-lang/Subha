package com.subha.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.subha.app.Celebration
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.data.AppTheme
import com.subha.app.data.CLICK_SOUNDS
import com.subha.app.data.COMPLETION_SOUNDS
import com.subha.app.data.Choice
import com.subha.app.data.DhikrGroup
import com.subha.app.data.GroupItem
import com.subha.app.data.NUMERALS
import com.subha.app.data.TEXT_SCALES
import com.subha.app.data.VIB_INTENSITIES
import com.subha.app.data.normalizeArabic
import com.subha.app.data.sanitizeTarget

// =====================================================================
// CELEBRATION
// =====================================================================
@Composable
fun CelebrationDialog(c: Celebration, onPrimary: () -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(dismissOnClickOutside = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RadiusXl)
                .background(p.bgSecondary)
                .border(1.dp, p.borderGlass, RadiusXl)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.AutoAwesome, null, tint = p.goldMain, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                c.title, Modifier.semantics { heading() }, color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Black,
                fontSize = 21.sp, textAlign = TextAlign.Center, lineHeight = 30.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(c.sub, color = p.textMuted, fontFamily = Tajawal, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(c.primaryLabel, onClick = onPrimary)
                SmallButton(stringResource(R.string.close), onClick = onClose)
            }
        }
    }
}

// =====================================================================
// ADD DHIKR
// =====================================================================
@Composable
fun AddDhikrDialog(vm: SubhaViewModel, onClose: () -> Unit) {
    val p = LocalPalette.current
    val defaultCategory = stringResource(R.string.default_category)
    var text by remember { mutableStateOf("") }
    var textError by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf(defaultCategory) }
    var virtue by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("33") }
    val categories = vm.categories

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RadiusXl)
                .background(p.bgSecondary)
                .border(1.dp, p.borderGlass, RadiusXl)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            DialogHeader(stringResource(R.string.add_dhikr_title), onClose)
            FieldLabel(stringResource(R.string.field_dhikr_text))
            SubhaTextField(
                text, { if (it.length <= 600) text = it; textError = false }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.field_dhikr_text_hint), singleLine = false, minLines = 2,
                isError = textError, textStyle = TextStyle(fontFamily = Amiri, fontSize = 18.sp)
            )
            Spacer(Modifier.height(12.dp))
            FieldLabel(stringResource(R.string.field_category))
            SubhaTextField(
                category, { if (it.length <= 40) category = it }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.field_category_hint)
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { c -> PillChip(c, c == category.trim()) { category = c } }
            }
            Spacer(Modifier.height(12.dp))
            FieldLabel(stringResource(R.string.field_virtue))
            SubhaTextField(
                virtue, { if (it.length <= 300) virtue = it }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.field_virtue_hint), singleLine = false
            )
            Spacer(Modifier.height(12.dp))
            FieldLabel(stringResource(R.string.field_default_target))
            SubhaTextField(
                target, { v -> target = v.filter { it.isDigit() }.take(5) }, Modifier.width(140.dp),
                numeric = true, centered = true
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(stringResource(R.string.save_add_library), Modifier.fillMaxWidth()) {
                if (text.isBlank()) textError = true
                if (vm.addLibraryDhikr(text, category, virtue, target)) onClose()
            }
        }
    }
}

@Composable
private fun DialogHeader(title: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title, Modifier
                .weight(1f)
                .semantics { heading() },
            color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
        )
        IconCircleButton(Icons.Filled.Close, stringResource(R.string.close), size = 36.dp, tint = p.textMain) { onClose() }
    }
}

// =====================================================================
// GROUP EDITOR
// =====================================================================
private class EditorRow(val key: Long, val id: String, val text: String, target: Int) {
    var target by mutableIntStateOf(target)
    var targetText by mutableStateOf(target.toString())
}

/**
 * [group] null → new empty group. [asNew] → save as a new group (create / duplicate),
 * otherwise update the custom group with the same id.
 */
@Composable
fun GroupEditorDialog(vm: SubhaViewModel, group: DhikrGroup?, asNew: Boolean, onClose: () -> Unit) {
    val p = LocalPalette.current
    val f = vm.fmt
    var nextKey by remember { mutableLongStateOf(0L) }
    val rows = remember {
        mutableStateListOf<EditorRow>().apply {
            group?.items?.forEach {
                val r = vm.resolveItem(it)
                add(EditorRow(nextKey++, r.id, r.text, r.target))
            }
        }
    }
    var name by remember { mutableStateOf(group?.title.orEmpty()) }
    var nameError by remember { mutableStateOf(false) }
    var icon by remember { mutableStateOf(group?.icon?.ifEmpty { null } ?: "📿") }
    var batch by remember { mutableStateOf("100") }
    var filter by remember { mutableStateOf("") }
    val editingId = if (asNew) null else group?.id
    val title = if (editingId != null) stringResource(R.string.edit_group_title, group?.title.orEmpty())
    else stringResource(R.string.create_group_title)
    val pickFirstMsg = stringResource(R.string.toast_pick_first)

    val selectedIds = rows.map { it.id }.toSet()
    val q = normalizeArabic(filter)
    val available = vm.fullLibrary.filter { it.id !in selectedIds && (q.isEmpty() || vm.searchableText(it).contains(q)) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(p.bgPrimary)
                .imePadding()
        ) {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { DialogHeader(title, onClose) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel(stringResource(R.string.field_group_name))
                            SubhaTextField(
                                name, { if (it.length <= 60) name = it; nameError = false }, Modifier.fillMaxWidth(),
                                placeholder = stringResource(R.string.field_group_name_hint), isError = nameError
                            )
                        }
                        Column(Modifier.width(84.dp)) {
                            FieldLabel(stringResource(R.string.field_icon))
                            SubhaTextField(icon, { icon = it.take(8) }, Modifier.fillMaxWidth(), centered = true)
                        }
                    }
                }
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RadiusLg)
                            .background(p.accent(0.08f))
                            .border(1.dp, p.accent(0.3f), RadiusLg)
                            .padding(12.dp)
                    ) {
                        FieldLabel(stringResource(R.string.batch_target_label))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SubhaTextField(
                                batch, { v -> batch = v.filter { it.isDigit() }.take(5) }, Modifier.width(120.dp),
                                numeric = true, centered = true
                            )
                            val appliedMsg = stringResource(R.string.toast_batch_applied, "%s")
                            SmallButton(stringResource(R.string.apply), kind = SmallKind.Gold) {
                                if (rows.isEmpty()) {
                                    vm.showToast(pickFirstMsg)
                                } else {
                                    val value = sanitizeTarget(batch, 100)
                                    batch = value.toString()
                                    rows.forEach { it.target = value; it.targetText = value.toString() }
                                    vm.showToast(appliedMsg.replace("%s", f.plain(value)))
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.selected_athkar, f.plain(rows.size)),
                        Modifier
                            .padding(top = 8.dp)
                            .semantics { heading() },
                        color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
                    )
                }
                if (rows.isEmpty()) {
                    item { EmptyState(stringResource(R.string.selected_empty)) }
                }
                itemsIndexed(rows, key = { _, r -> "sel-${r.key}" }) { index, row ->
                    val lib = vm.findLibraryItem(row.id)
                    EditorRowCard {
                        Text(
                            f.plain(index + 1), color = p.textGold, fontFamily = Tajawal,
                            fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.width(22.dp)
                        )
                        Text(
                            lib?.title?.ifEmpty { null } ?: row.text,
                            Modifier.weight(1f), color = p.textMain, fontFamily = Amiri, fontSize = 15.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        IconCircleButton(
                            Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), size = 32.dp,
                            shape = RadiusMd, enabled = index > 0, tint = p.textMain
                        ) { rows.add(index - 1, rows.removeAt(index)) }
                        IconCircleButton(
                            Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), size = 32.dp,
                            shape = RadiusMd, enabled = index < rows.size - 1, tint = p.textMain
                        ) { rows.add(index + 1, rows.removeAt(index)) }
                        SubhaTextField(
                            row.targetText,
                            { v ->
                                row.targetText = v.filter { it.isDigit() }.take(5)
                                row.target = sanitizeTarget(row.targetText, row.target)
                            },
                            Modifier
                                .width(76.dp)
                                .onFocusChanged { if (!it.isFocused) row.targetText = row.target.toString() },
                            numeric = true, centered = true,
                            textStyle = TextStyle(fontFamily = Tajawal, fontSize = 14.sp)
                        )
                        IconCircleButton(
                            Icons.Filled.Close, stringResource(R.string.remove), size = 32.dp, shape = RadiusMd,
                            tint = p.danger, background = p.danger.copy(alpha = 0.14f)
                        ) { rows.removeAt(index) }
                    }
                }
                item {
                    Column(Modifier.padding(top = 12.dp)) {
                        FieldLabel(stringResource(R.string.add_from_library))
                        SubhaTextField(
                            filter, { filter = it }, Modifier.fillMaxWidth(),
                            placeholder = stringResource(R.string.filter_hint), leadingIcon = Icons.Filled.Search
                        )
                    }
                }
                if (available.isEmpty()) {
                    item { EmptyState(stringResource(if (q.isNotEmpty()) R.string.no_results_short else R.string.all_added)) }
                }
                items(available, key = { "lib-${it.id}" }) { item ->
                    EditorRowCard {
                        Text(
                            item.title.ifEmpty { item.text }, Modifier.weight(1f), color = p.textMain,
                            fontFamily = Amiri, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        SmallButton(stringResource(R.string.add), icon = Icons.Filled.Add, kind = SmallKind.Gold) {
                            rows.add(EditorRow(nextKey++, item.id, item.text, item.defaultTarget))
                        }
                    }
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(p.bgSecondary)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                PrimaryButton(stringResource(R.string.save_group), Modifier.fillMaxWidth()) {
                    if (name.isBlank()) nameError = true
                    val items = rows.map { GroupItem(it.id, it.target, it.text) }
                    if (vm.saveGroup(editingId, name, icon, items)) onClose()
                }
            }
        }
    }
}

@Composable
private fun EditorRowCard(content: @Composable RowScope.() -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RadiusMd)
            .background(p.card)
            .border(1.dp, p.surfaceBorder, RadiusMd)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

// =====================================================================
// SETTINGS
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(vm: SubhaViewModel, onExport: () -> Unit, onImport: () -> Unit, onClose: () -> Unit) {
    val p = LocalPalette.current
    val s = vm.settings
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = state,
        containerColor = p.bgSecondary,
        contentColor = p.textMain
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                stringResource(R.string.settings_title), Modifier.semantics { heading() }, color = p.textGold,
                fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp
            )
            Spacer(Modifier.height(16.dp))

            FieldLabel(stringResource(R.string.setting_theme))
            OptionChips(AppTheme.entries.map { Choice(it.key, it.label) }, s.theme.key) { vm.setTheme(AppTheme.of(it)) }
            Spacer(Modifier.height(14.dp))
            FieldLabel(stringResource(R.string.setting_text_size))
            OptionChips(TEXT_SCALES, s.textScale) { vm.setTextScale(it) }
            Spacer(Modifier.height(14.dp))
            FieldLabel(stringResource(R.string.setting_numerals))
            OptionChips(NUMERALS, s.numerals) { vm.setNumerals(it) }

            SettingsDivider()
            SwitchRow(stringResource(R.string.setting_vibration), s.vibrationEnabled) { vm.setVibration(it) }
            FieldLabel(stringResource(R.string.setting_vibration_strength))
            OptionChips(VIB_INTENSITIES, s.vibrationIntensity, enabled = s.vibrationEnabled) { vm.setVibrationIntensity(it) }
            Spacer(Modifier.height(10.dp))
            SwitchRow(stringResource(R.string.setting_sound), s.soundEnabled, stringResource(R.string.setting_sound_note)) { vm.setSound(it) }
            FieldLabel(stringResource(R.string.setting_click_sound))
            OptionChips(CLICK_SOUNDS, s.soundPreset, enabled = s.soundEnabled) { vm.setSoundPreset(it) }
            Spacer(Modifier.height(14.dp))
            FieldLabel(stringResource(R.string.setting_completion_sound))
            OptionChips(COMPLETION_SOUNDS, s.completionPreset, enabled = s.soundEnabled) { vm.setCompletionPreset(it) }

            SettingsDivider()
            SwitchRow(stringResource(R.string.setting_auto_advance), s.autoAdvance) { vm.setAutoAdvance(it) }
            SwitchRow(stringResource(R.string.setting_reading_mode), s.readingMode, stringResource(R.string.setting_reading_mode_note)) { vm.setReadingMode(it) }
            SwitchRow(stringResource(R.string.setting_keep_awake), s.keepAwake) { vm.setKeepAwake(it) }
            SwitchRow(stringResource(R.string.setting_volume_keys), s.volumeKeys, stringResource(R.string.setting_volume_keys_note)) { vm.setVolumeKeys(it) }

            SettingsDivider()
            FieldLabel(stringResource(R.string.setting_voice))
            Text(
                stringResource(R.string.setting_voice_note) + " " + stringResource(R.string.voice_privacy),
                color = p.textMuted, fontFamily = Tajawal, fontSize = 13.sp, lineHeight = 20.sp
            )
            if (vm.voice.knowsAny) {
                Spacer(Modifier.height(8.dp))
                SmallButton(stringResource(R.string.forget_voice), icon = Icons.Filled.MicOff, kind = SmallKind.Danger) { vm.requestForgetVoice() }
            }

            SettingsDivider()
            FieldLabel(stringResource(R.string.setting_backup))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton(stringResource(R.string.export), icon = Icons.Filled.FileDownload, onClick = onExport)
                SmallButton(stringResource(R.string.import_action), icon = Icons.Filled.FileUpload, onClick = onImport)
            }
            Spacer(Modifier.height(8.dp))
            SmallButton(stringResource(R.string.reset_stats), icon = Icons.Outlined.DeleteSweep, kind = SmallKind.Danger) { vm.requestResetStats() }
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.app_version, com.subha.app.BuildConfig.VERSION_NAME), Modifier.fillMaxWidth(), color = p.textMuted,
                fontFamily = Tajawal, fontSize = 12.sp, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = LocalPalette.current.divider)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, note: String? = null, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RadiusMd)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.textMain, fontFamily = Tajawal, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            if (note != null) Text(note, color = p.textMuted, fontFamily = Tajawal, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null, // the whole row is the toggle (one TalkBack stop)
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onAccent,
                checkedTrackColor = p.goldMain,
                uncheckedThumbColor = p.textMuted,
                uncheckedTrackColor = p.surface,
                uncheckedBorderColor = p.surfaceBorder
            )
        )
    }
}
