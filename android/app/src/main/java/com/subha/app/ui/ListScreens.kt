package com.subha.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subha.app.R
import com.subha.app.SubhaViewModel
import com.subha.app.data.AthkarData
import com.subha.app.data.DhikrGroup
import com.subha.app.data.FREE_MODE_ID
import com.subha.app.data.LIB_PREFIX
import com.subha.app.data.NumberFmt
import com.subha.app.data.parseDateKey
import com.subha.app.data.textScaleFactor
import com.subha.app.domain.StatsLogic

private val listPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)

@Composable
private fun athkarCount(f: NumberFmt, n: Int): String = when {
    n == 1 -> stringResource(R.string.athkar_one)
    n == 2 -> stringResource(R.string.athkar_two)
    n in 3..10 -> stringResource(R.string.athkar_few, f.plain(n))
    else -> stringResource(R.string.athkar_many, f.plain(n))
}

// =====================================================================
// GROUPS
// =====================================================================
@Composable
fun GroupsScreen(vm: SubhaViewModel, onEditGroup: (DhikrGroup?, Boolean) -> Unit) {
    val p = LocalPalette.current
    val f = vm.fmt
    val copySuffix = stringResource(R.string.copy_suffix)
    fun copyOf(g: DhikrGroup) = g.copy(id = "", title = "${g.title} $copySuffix")

    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            GlassCard(
                Modifier.fillMaxWidth(),
                highlighted = vm.active.groupId == FREE_MODE_ID,
                onClick = { vm.selectGroup(FREE_MODE_ID) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconAvatar(Icons.Filled.Bolt)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.free_mode), color = p.textMain, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text(stringResource(R.string.free_mode_desc), color = p.textMuted, fontFamily = Tajawal, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.start_now), color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        item { SectionHeader(stringResource(R.string.preset_groups)) }
        items(AthkarData.PRESET_GROUPS, key = { it.id }) { g ->
            GroupCard(vm, g, "${g.description} · ${athkarCount(f, g.items.size)}") {
                SmallButton(stringResource(R.string.copy), icon = Icons.Outlined.ContentCopy) { onEditGroup(copyOf(g), true) }
            }
        }
        item {
            SectionHeader(stringResource(R.string.custom_groups), Modifier.padding(top = 10.dp)) {
                PrimaryButton(stringResource(R.string.create_group), icon = Icons.Filled.Add) { onEditGroup(null, true) }
            }
        }
        if (vm.customGroups.isEmpty()) {
            item { EmptyState(stringResource(R.string.custom_groups_empty)) }
        } else {
            items(vm.customGroups, key = { it.id }) { g ->
                GroupCard(vm, g, athkarCount(f, g.items.size)) {
                    IconCircleButton(Icons.Outlined.Edit, stringResource(R.string.edit_named, g.title), size = 38.dp, shape = RadiusMd) { onEditGroup(g, false) }
                    IconCircleButton(Icons.Outlined.ContentCopy, stringResource(R.string.copy_named, g.title), size = 38.dp, shape = RadiusMd) { onEditGroup(copyOf(g), true) }
                    IconCircleButton(Icons.Outlined.Delete, stringResource(R.string.delete_named, g.title), size = 38.dp, shape = RadiusMd, tint = p.danger) { vm.requestDeleteGroup(g) }
                }
            }
        }
    }
}

@Composable
private fun IconAvatar(icon: ImageVector) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(46.dp)
            .clip(RadiusMd)
            .background(p.accent(0.15f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = p.textGold, modifier = Modifier.size(26.dp)) }
}

@Composable
private fun EmojiAvatar(icon: String) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(46.dp)
            .clip(RadiusMd)
            .background(p.accent(0.15f))
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center
    ) { Text(icon.ifEmpty { "📿" }, fontSize = 22.sp) }
}

@Composable
private fun GroupCard(vm: SubhaViewModel, g: DhikrGroup, description: String, actions: @Composable () -> Unit) {
    val p = LocalPalette.current
    val f = vm.fmt
    val active = g.id == vm.active.groupId
    val done = vm.isDoneToday(g.id)
    val paused = vm.pausedProgress(g.id)
    val doneLabel = stringResource(R.string.done_today)
    GlassCard(Modifier.fillMaxWidth(), highlighted = active, padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RadiusMd)
                    .clickable(role = Role.Button) { vm.selectGroup(g.id) }
                    .semantics { if (done) stateDescription = doneLabel }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiAvatar(g.icon)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        g.title, color = p.textMain, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(description, color = p.textMuted, fontFamily = Tajawal, fontSize = 12.sp, lineHeight = 18.sp)
                    if (done || paused != null) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (done) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow, null,
                                tint = p.textGold, modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (done) doneLabel
                                else stringResource(R.string.resume_at, f.plain(paused!!.index + 1), f.plain(g.items.size)),
                                color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { actions() }
        }
    }
}

// =====================================================================
// LIBRARY
// =====================================================================
@Composable
fun LibraryScreen(vm: SubhaViewModel, onAddDhikr: () -> Unit) {
    val p = LocalPalette.current
    val f = vm.fmt
    val scale = textScaleFactor(vm.settings.textScale)
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, vm.userCustomAthkar) { vm.filterLibrary(query) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionHeader(stringResource(R.string.library_title)) {
                PrimaryButton(stringResource(R.string.add_dhikr), icon = Icons.Filled.Add, onClick = onAddDhikr)
            }
        }
        item {
            SubhaTextField(
                query, { query = it }, Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.search_placeholder), leadingIcon = Icons.Filled.Search
            )
        }
        if (results.isEmpty()) {
            item { EmptyState(stringResource(R.string.no_results)) }
        }
        items(results, key = { it.id }) { item ->
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    CategoryTag(item.category, Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.target_value, f.plain(item.defaultTarget)), color = p.textMuted, fontFamily = Tajawal, fontSize = 12.sp)
                }
                if (item.title.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(item.title, color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    item.text, color = p.textMain, fontFamily = Amiri, fontSize = (19 * scale).sp, lineHeight = (34 * scale).sp,
                    maxLines = 6, overflow = TextOverflow.Ellipsis
                )
                if (item.virtue.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(item.virtue, color = p.textMuted, fontFamily = Tajawal, fontSize = 13.sp, lineHeight = 20.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (item.isCustom) SmallButton(stringResource(R.string.delete), icon = Icons.Outlined.Delete, kind = SmallKind.Danger) { vm.requestDeleteLibraryItem(item) }
                    SmallButton(stringResource(R.string.count_this_now), icon = Icons.Filled.PlayArrow, kind = SmallKind.Gold) { vm.selectGroup(LIB_PREFIX + item.id) }
                }
            }
        }
    }
}

// =====================================================================
// STATS
// =====================================================================
private val WEEKDAYS = listOf(
    R.string.day_mon, R.string.day_tue, R.string.day_wed, R.string.day_thu,
    R.string.day_fri, R.string.day_sat, R.string.day_sun
) // ISO Monday..Sunday

@Composable
fun StatsScreen(vm: SubhaViewModel) {
    val p = LocalPalette.current
    val f = vm.fmt
    val today = vm.today
    val days = StatsLogic.lastDays(vm.stats, today)
    val max = maxOf(1, days.maxOf { it.second })
    val chartLabel = stringResource(R.string.chart_a11y, days.joinToString("، ") { f.grouped(it.second) })

    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeader(stringResource(R.string.stats_title)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(stringResource(R.string.stat_today), f.grouped(vm.todayCount), null, Modifier.weight(1f))
                    StatBox(stringResource(R.string.stat_total), f.grouped(vm.stats.total), null, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(stringResource(R.string.stat_streak), f.grouped(vm.displayStreak), Icons.Filled.LocalFireDepartment, Modifier.weight(1f))
                    StatBox(stringResource(R.string.stat_best), f.grouped(vm.stats.best), Icons.Filled.EmojiEvents, Modifier.weight(1f))
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.last_7_days), color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clearAndSetSemantics { contentDescription = chartLabel },
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    days.forEach { (key, count) ->
                        val isToday = key == today
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                if (count > 0) f.grouped(count) else "",
                                color = if (isToday) p.textGold else p.textMuted,
                                fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 10.sp,
                                maxLines = 1, textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxHeight(maxOf(0.02f, count.toFloat() / max))
                                    .fillMaxWidth()
                                    .widthIn(max = 28.dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .then(if (count > 0) Modifier.background(p.accentBrush) else Modifier.background(p.ringTrack))
                            )
                            Spacer(Modifier.height(6.dp))
                            val weekday = parseDateKey(key)?.dayOfWeek?.value ?: 1
                            Text(
                                stringResource(if (isToday) R.string.today else WEEKDAYS[weekday - 1]),
                                color = if (isToday) p.textGold else p.textMuted,
                                fontFamily = Tajawal, fontSize = 11.sp, maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, icon: ImageVector?, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    GlassCard(modifier.semantics(mergeDescendants = true) { }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label, Modifier.weight(1f, fill = false), color = p.textMuted, fontFamily = Tajawal,
                fontWeight = FontWeight.Bold, fontSize = 12.sp, minLines = 2, maxLines = 2
            )
            if (icon != null) {
                Spacer(Modifier.width(4.dp))
                Icon(icon, null, tint = p.textGold, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(value, color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.Black, fontSize = 28.sp, maxLines = 1)
    }
}
