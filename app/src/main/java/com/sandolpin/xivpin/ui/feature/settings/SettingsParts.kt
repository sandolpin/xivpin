package com.sandolpin.xivpin.ui.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 設定のまとまりの見出し。 */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = Xivpin.colors.accent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        )
        content()
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            color = Xivpin.colors.divider,
        )
    }
}

/** 1行の土台。左に題名と補足、右に操作部分(スイッチや現在の値)。 */
@Composable
private fun RowBase(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    trailing: @Composable () -> Unit = {},
) {
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = Xivpin.colors.onBackground.copy(alpha = alpha),
            )
            if (summary != null) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Xivpin.colors.subText.copy(alpha = alpha),
                )
            }
        }
        trailing()
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    summary: String? = null,
    enabled: Boolean = true,
) {
    RowBase(
        title = title,
        summary = summary,
        enabled = enabled,
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    ) {
        // 行全体が操作対象なので、スイッチ自体は押せない見た目だけの部品にする
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** 押すとダイアログで選ぶ行。右に現在の値を出す。 */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    summary: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    RowBase(
        title = title,
        summary = summary,
        modifier = Modifier.clickable { open = true },
    ) {
        Text(
            text = label(selected),
            style = MaterialTheme.typography.bodyMedium,
            color = Xivpin.colors.subText,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column {
                    options.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = option == selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(option)
                                        open = false
                                    },
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option == selected, onClick = null)
                            Text(
                                text = label(option),
                                modifier = Modifier.padding(start = 12.dp),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("閉じる") } },
        )
    }
}

/** 押すと別の画面や操作に進む行(右に矢印)。 */
@Composable
fun NavRow(title: String, onClick: () -> Unit, summary: String? = null) {
    RowBase(
        title = title,
        summary = summary,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Xivpin.colors.subText)
    }
}

/** まだ使えない項目。薄く表示し、押せない。 */
@Composable
fun DisabledRow(title: String, summary: String) {
    RowBase(title = title, summary = summary, enabled = false)
}

/** 5〜100%のようなスライダー行。指を離したときに保存する(ドラッグ中に何度も保存しないため)。 */
@Composable
fun SliderRow(
    title: String,
    value: Int,
    range: IntRange,
    onValueChangeFinished: (Int) -> Unit,
    enabled: Boolean = true,
) {
    var current by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${current.toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = Xivpin.colors.subText,
            )
        }
        Slider(
            value = current,
            onValueChange = {
                // きざみを越えるたびに、小さく振動する
                if (it.toInt() != current.toInt()) {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                }
                current = it
            },
            onValueChangeFinished = { onValueChangeFinished(current.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            // 5%きざみ
            steps = (range.last - range.first) / 5 - 1,
            enabled = enabled,
        )
    }
}

/** 確認ダイアログ(ログアウトなど)。 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}
