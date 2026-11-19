package com.subha.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subha.app.ConfirmRequest
import com.subha.app.R
import com.subha.app.data.Choice

val RadiusXl = RoundedCornerShape(24.dp)
val RadiusLg = RoundedCornerShape(16.dp)
val RadiusMd = RoundedCornerShape(12.dp)
val Pill = RoundedCornerShape(50)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RadiusLg,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    Column(
        modifier
            .clip(shape)
            .background(if (highlighted) p.accent(0.14f) else p.card)
            .border(1.dp, if (highlighted) p.goldMain else p.borderGlass, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    large: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(Pill)
            .background(p.accentBrush)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (large) 15.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = p.onAccent, modifier = Modifier.size(if (large) 22.dp else 18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text, color = p.onAccent, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold,
            fontSize = if (large) 17.sp else 14.sp, maxLines = 1
        )
    }
}

enum class SmallKind { Normal, Gold, Danger }

@Composable
fun SmallButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    kind: SmallKind = SmallKind.Normal,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    val (bg, fg, border) = when (kind) {
        SmallKind.Normal -> Triple(p.surface, p.textMain, p.surfaceBorder)
        SmallKind.Gold -> Triple(p.accent(0.16f), p.textGold, p.accent(0.45f))
        SmallKind.Danger -> Triple(p.danger.copy(alpha = 0.12f), p.danger, p.danger.copy(alpha = 0.4f))
    }
    Row(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RadiusMd)
            .background(bg)
            .border(1.dp, border, RadiusMd)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, color = fg, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

/** Icon-only button; [label] is read by TalkBack. */
@Composable
fun IconCircleButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    enabled: Boolean = true,
    tint: Color? = null,
    background: Color? = null,
    shape: Shape = CircleShape,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(shape)
            .background(background ?: p.surface)
            .border(1.dp, p.surfaceBorder, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = tint ?: p.textGold, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: @Composable RowScope.() -> Unit = {}) {
    val p = LocalPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title, Modifier
                .weight(1f, fill = false)
                .semantics { heading() },
            color = p.textGold, fontFamily = Tajawal, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = action)
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .clip(RadiusLg)
            .border(1.dp, p.surfaceBorder, RadiusLg)
            .background(p.inset)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.textMuted, fontFamily = Tajawal, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun CategoryTag(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        text,
        modifier
            .clip(Pill)
            .background(p.accent(0.14f))
            .border(1.dp, p.accent(0.35f), Pill)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = p.textGold,
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun PillChip(text: String, selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(Pill)
            .then(if (selected) Modifier.background(p.accentBrush) else Modifier.background(p.surface))
            .border(1.dp, if (selected) Color.Transparent else p.surfaceBorder, Pill)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) p.onAccent else p.textMain,
            fontFamily = Tajawal,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptionChips(options: List<Choice>, selected: String, enabled: Boolean = true, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { choice ->
            PillChip(stringResource(choice.label), choice.key == selected, enabled = enabled) { onSelect(choice.key) }
        }
    }
}

@Composable
fun FieldLabel(text: String) {
    val p = LocalPalette.current
    Text(
        text,
        Modifier.padding(bottom = 6.dp),
        color = p.textMuted,
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp
    )
}

@Composable
fun SubhaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    numeric: Boolean = false,
    isError: Boolean = false,
    leadingIcon: ImageVector? = null,
    label: String? = null,
    textStyle: TextStyle = TextStyle(fontFamily = Tajawal, fontSize = 15.sp),
    centered: Boolean = false
) {
    val p = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = {
            Text(
                placeholder, color = p.textMuted.copy(alpha = 0.7f), fontFamily = Tajawal, fontSize = 14.sp,
                modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            )
        },
        label = label?.let { { Text(it, fontFamily = Tajawal) } },
        leadingIcon = leadingIcon?.let { { Icon(it, null, tint = p.textMuted) } },
        singleLine = singleLine,
        minLines = minLines,
        isError = isError,
        textStyle = textStyle.copy(color = p.textMain, textAlign = if (centered) TextAlign.Center else TextAlign.Start),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        shape = RadiusMd,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.goldMain,
            unfocusedBorderColor = p.surfaceBorder,
            errorBorderColor = p.danger,
            focusedContainerColor = p.inset,
            unfocusedContainerColor = p.inset,
            errorContainerColor = p.inset,
            cursorColor = p.goldMain,
            focusedLabelColor = p.textGold,
            unfocusedLabelColor = p.textMuted
        )
    )
}

@Composable
fun ConfirmDialog(request: ConfirmRequest, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.bgSecondary,
        shape = RadiusXl,
        text = { Text(request.message, color = p.textMain, fontFamily = Tajawal, fontSize = 16.sp, lineHeight = 24.sp) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                request.onConfirm()
            }) {
                Text(
                    request.confirmLabel,
                    color = if (request.danger) p.danger else p.textGold,
                    fontFamily = Tajawal,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = p.textMuted, fontFamily = Tajawal, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun ToastPill(text: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Text(
        text,
        modifier
            .clip(Pill)
            .background(if (p.isLight) Color(0xF00F172A) else Color(0xF0FFFFFF))
            .border(BorderStroke(1.dp, p.accent(0.4f)), Pill)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        color = if (p.isLight) Color.White else Color(0xFF0F172A),
        fontFamily = Tajawal,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        textAlign = TextAlign.Center
    )
}
