package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DeviceEnvironment
import com.example.data.AppearanceSettings
import com.example.data.GeometryStyle
import com.example.data.ThemeMode
import com.example.ui.theme.AccentPresetColors
import com.example.ui.theme.LocalKatroDesignSpec
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.toHexRgb

@Composable
fun SettingsScreen(
    settings: AppearanceSettings,
    env: DeviceEnvironment,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetGeometryStyle: (GeometryStyle) -> Unit,
    onSetDynamicColors: (Boolean) -> Unit,
    onSetCustomAccent: (Int) -> Unit,
    onOpenEasterEggMenu: () -> Unit,
) {
    BackHandler { onBack() }

    val spec = LocalKatroDesignSpec.current
    val clipboard = LocalClipboardManager.current
    val currentColor = Color(settings.customAccentArgb)
    var hexText by remember(settings.customAccentArgb) { mutableStateOf(currentColor.toHexRgb()) }

    val initialHue = remember(settings.customAccentArgb) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(settings.customAccentArgb, hsv)
        hsv[0]
    }
    var hue by remember { mutableFloatStateOf(initialHue) }
    var materialTapCount by remember { mutableStateOf(0) }
    var lastMaterialTapMs by remember { mutableStateOf(0L) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        // TopAppBar matching reference Settings screen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Назад",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Card 1: Стиль интерфейса
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(spec.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Стиль интерфейса",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    SettingsToggleRow(
                        title = "Material You 3",
                        subtitle = "Классический (скругления 16.dp)",
                        checked = settings.geometryStyle == GeometryStyle.CLASSIC_M3,
                        onRowClick = {
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - lastMaterialTapMs < 900L) {
                                materialTapCount += 1
                            } else {
                                materialTapCount = 1
                            }
                            lastMaterialTapMs = now
                            if (materialTapCount >= 3) {
                                materialTapCount = 0
                                onOpenEasterEggMenu()
                            } else {
                                onSetGeometryStyle(GeometryStyle.CLASSIC_M3)
                            }
                        },
                        onCheckedChange = {
                            onSetGeometryStyle(if (it) GeometryStyle.CLASSIC_M3 else GeometryStyle.EXPRESSIVE_M3)
                        },
                        testTag = "toggle_classic_m3",
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsToggleRow(
                        title = "Material 3 Expressive",
                        subtitle = "Более выразительный дизайн (24–28.dp, spring)",
                        checked = settings.geometryStyle == GeometryStyle.EXPRESSIVE_M3,
                        onCheckedChange = {
                            onSetGeometryStyle(if (it) GeometryStyle.EXPRESSIVE_M3 else GeometryStyle.CLASSIC_M3)
                        },
                        testTag = "toggle_expressive_m3",
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card 2: Цветовая схема
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(spec.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "Цветовая схема",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    SettingsRadioRow(
                        title = "Монохром (Чёрный / Белый)",
                        subtitle = "AMOLED тема по умолчанию",
                        selected = !settings.dynamicColorsEnabled && settings.themeMode == ThemeMode.AMOLED_MONO,
                        onClick = {
                            onSetDynamicColors(false)
                            onSetThemeMode(ThemeMode.AMOLED_MONO)
                        },
                        testTag = "theme_amoled_mono",
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsRadioRow(
                        title = "Чистый белый режим",
                        subtitle = "Инвертированная светлая тема",
                        selected = !settings.dynamicColorsEnabled && settings.themeMode == ThemeMode.PURE_WHITE,
                        onClick = {
                            onSetDynamicColors(false)
                            onSetThemeMode(ThemeMode.PURE_WHITE)
                        },
                        testTag = "theme_pure_white",
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsToggleRow(
                        title = "Динамические цвета",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Material You (Monet) из обоев системы"
                        } else {
                            "Доступно начиная с Android 12"
                        },
                        checked = settings.dynamicColorsEnabled,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        onCheckedChange = onSetDynamicColors,
                        testTag = "toggle_dynamic_colors",
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    SettingsRadioRow(
                        title = "Свой цвет",
                        subtitle = "Выбрать акцент вручную поверх AMOLED",
                        selected = !settings.dynamicColorsEnabled && settings.themeMode == ThemeMode.CUSTOM_ACCENT,
                        onClick = {
                            onSetDynamicColors(false)
                            onSetThemeMode(ThemeMode.CUSTOM_ACCENT)
                        },
                        testTag = "theme_custom_accent",
                    )

                    // Swatch row matching reference screen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccentPresetColors.forEach { color ->
                            val isSelected = settings.themeMode == ThemeMode.CUSTOM_ACCENT &&
                                !settings.dynamicColorsEnabled &&
                                color.toArgb() == settings.customAccentArgb
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        onSetCustomAccent(color.toArgb())
                                    },
                            )
                        }
                    }

                    // Rainbow hue bar matching reference screen
                    val rainbowColors = remember {
                        (0..360 step 30).map { Color.hsv(it.toFloat(), 0.85f, 1f) }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val h = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    hue = h
                                    val picked = Color.hsv(h, 0.72f, 0.98f)
                                    onSetCustomAccent(picked.toArgb())
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val h = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    hue = h
                                    val picked = Color.hsv(h, 0.72f, 0.98f)
                                    onSetCustomAccent(picked.toArgb())
                                }
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(brush = Brush.horizontalGradient(rainbowColors))
                            val indicatorX = (hue / 360f) * size.width
                            drawCircle(
                                color = Color.White,
                                radius = 9.dp.toPx(),
                                center = Offset(indicatorX, size.height / 2f),
                            )
                            drawCircle(
                                color = Color.Black,
                                radius = 5.dp.toPx(),
                                center = Offset(indicatorX, size.height / 2f),
                            )
                        }
                    }

                    // HEX input field + copy button matching reference screen
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().take(7)
                            hexText = clean
                            if (Regex("^#[0-9A-F]{6}$").matches(clean)) {
                                try {
                                    onSetCustomAccent(android.graphics.Color.parseColor(clean))
                                } catch (_: Exception) {
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = MonoTextStyle.copy(color = MaterialTheme.colorScheme.onBackground),
                        trailingIcon = {
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(hexText)) },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Копировать HEX",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("custom_hex_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card 3: О приложении
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(spec.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "О приложении",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "KatroFlash v1.0",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${env.androidVersion} • Kernel ${env.kernelVersion} • ${env.rootSolution.badgeLabel()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    testTag: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                if (onRowClick != null) onRowClick() else onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }
}

@Composable
private fun SettingsRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}
