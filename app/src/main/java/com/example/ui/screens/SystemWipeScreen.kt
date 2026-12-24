package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SuperAnalyzerEngine
import com.example.ui.components.KatroActionCard
import com.example.ui.components.KatroHeroHeader
import com.example.ui.components.KatroLogPanel
import com.example.ui.components.RootRequiredBanner
import com.example.ui.state.SystemWipeUiState
import com.example.ui.theme.LocalKatroDesignSpec
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusRed

@Composable
fun SystemWipeScreen(
    state: SystemWipeUiState,
    isRooted: Boolean,
    onSystemFilePicked: (Uri) -> Unit,
    onDsuFilePicked: (Uri) -> Unit,
    onToggleWipeData: (Boolean) -> Unit,
    onOpenRomGsiPreview: () -> Unit,
    onLaunchDsu: () -> Unit,
    onOpenFactoryResetPreview: () -> Unit,
    onOpenSuperReallocatePreview: () -> Unit,
    onRefreshSuper: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalKatroDesignSpec.current
    val systemFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSystemFilePicked(uri)
    }
    val dsuFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onDsuFilePicked(uri)
    }

    val isSystemFlashBlocked = state.spaceVerdict is SuperAnalyzerEngine.SystemSpaceVerdict.BlockedInsufficientSpace
    val needsReallocation = state.spaceVerdict is SuperAnalyzerEngine.SystemSpaceVerdict.NeedsReallocation

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        KatroHeroHeader(
            icon = Icons.Rounded.Settings,
            title = "System & Wipe",
            subtitle = "Прошивка системы, DSU и сброс данных",
        )

        AnimatedVisibility(visible = !isRooted) {
            Column {
                RootRequiredBanner(
                    message = "Анализ super, OpenRecoveryScript и Factory Reset требуют Root (su). Предпросмотр сценариев остаётся доступным.",
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Card 1: Прошить ROM / GSI
        KatroActionCard(
            icon = Icons.Rounded.Layers,
            title = "Прошить ROM / GSI",
            subtitle = if (state.selectedSystemName.isNotBlank()) {
                "${state.selectedSystemName} (${SuperAnalyzerEngine.formatMb(state.selectedSystemSizeBytes)})"
            } else {
                "Выбор .zip или system.img"
            },
            enabled = !state.isExecuting,
            onClick = { systemFileLauncher.launch(arrayOf("*/*")) },
            testTag = "pick_rom_gsi_card",
        )

        // Expanded ROM / GSI options when file selected
        AnimatedVisibility(visible = state.selectedSystemName.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(spec.cardRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isSystemFlashBlocked) StatusRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Сделать сброс данных (Wipe Data)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Добавить wipe data и wipe cache перед прошивкой",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.wipeDataBeforeFlash,
                            onCheckedChange = onToggleWipeData,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("wipe_before_flash_switch"),
                        )
                    }

                    // Super space verdict banner (isolates block strictly to system flash!)
                    when (val v = state.spaceVerdict) {
                        is SuperAnalyzerEngine.SystemSpaceVerdict.BlockedInsufficientSpace -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = StatusRed, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Заблокирована только прошивка системы: не хватает ${SuperAnalyzerEngine.formatMb(v.deficitBytes)} даже с учётом запаса _a. Вкладки APK / XAPK, Flash и Terminal полностью доступны.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                        }
                        is SuperAnalyzerEngine.SystemSpaceVerdict.NeedsReallocation -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "В слоте _b не хватает ${SuperAnalyzerEngine.formatMb(v.extraBytesNeeded)}, но на _a есть запас. Используйте перераспределение ниже.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenRomGsiPreview,
                        enabled = !isSystemFlashBlocked && !state.isExecuting,
                        shape = RoundedCornerShape(spec.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_recovery_script_button"),
                    ) {
                        Text(
                            text = if (isSystemFlashBlocked) "Недостаточно места в super" else "Предпросмотр OpenRecoveryScript",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Card 2: Запустить GSI (DSU)
        KatroActionCard(
            icon = Icons.Rounded.LocalShipping,
            title = "Запустить GSI (DSU)",
            subtitle = if (state.selectedSystemUri != null) {
                "Запустить ${state.selectedSystemName} через DSU"
            } else {
                "Выбрать system.img / .gz и запустить через DSU"
            },
            enabled = !state.isExecuting,
            onClick = {
                if (state.selectedSystemUri == null) {
                    dsuFileLauncher.launch(arrayOf("*/*"))
                } else {
                    onLaunchDsu()
                }
            },
            testTag = "launch_dsu_card",
        )
        AnimatedVisibility(visible = state.statusMessage.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(spec.chipRadius),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Card 3: Сброс данных (Factory Reset)
        KatroActionCard(
            icon = Icons.Rounded.RestartAlt,
            title = "Сброс данных",
            subtitle = "Factory Reset (двойное подтверждение)",
            enabled = !state.isExecuting,
            onClick = onOpenFactoryResetPreview,
            testTag = "factory_reset_card",
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Section: Менеджер super
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Менеджер super",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onRefreshSuper,
                enabled = isRooted && !state.isAnalyzing,
                modifier = Modifier.testTag("refresh_super_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Обновить анализ super",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(spec.cardRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            val analysis = state.superAnalysis
            Column(modifier = Modifier.fillMaxWidth()) {
                if (state.isAnalyzing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (analysis.analyzed) {
                            Text(
                                text = "Super раздел: ${SuperAnalyzerEngine.formatGb(analysis.totalBytes)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Занято: ${"%.1f ГБ".format(analysis.usedGb)} • Свободно: ${"%.1f ГБ".format(analysis.freeGb)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val ratio = if (analysis.totalBytes > 0L) {
                                (analysis.slotAAllocatedBytes.toFloat() / analysis.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = analysis.rawSummary,
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                text = "Super раздел: недоступно",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = analysis.errorMessage ?: "Ожидание lpdump...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val reallocateEnabled = analysis.analyzed && (analysis.slotAFreeBytes > 0L || needsReallocation)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (reallocateEnabled) 1f else 0.5f)
                        .clickable(enabled = reallocateEnabled) { onOpenSuperReallocatePreview() }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("reallocate_super_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Перераспределить место (_a → _b)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.statusMessage.isNotBlank() || state.logs.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                KatroLogPanel(
                    title = state.statusMessage.ifBlank { "Лог System & Wipe" },
                    lines = state.logs,
                    onClear = onClearLogs,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
