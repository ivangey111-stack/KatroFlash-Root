package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DevicePartition
import com.example.core.RootSolution
import com.example.ui.components.KatroActionCard
import com.example.ui.components.KatroHeroHeader
import com.example.ui.components.KatroLogPanel
import com.example.ui.components.RootRequiredBanner
import com.example.ui.state.FlashUiState
import com.example.ui.theme.LocalKatroDesignSpec
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun FlashScreen(
    state: FlashUiState,
    rootSolution: RootSolution,
    onRescan: () -> Unit,
    onSelectPartition: (DevicePartition) -> Unit,
    onImgPicked: (Uri) -> Unit,
    onBackupClick: () -> Unit,
    onConfirmFlashImg: () -> Unit,
    onModuleZipPicked: (Uri) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalKatroDesignSpec.current
    val isRooted = rootSolution.isRooted

    val imgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImgPicked(uri)
    }
    val moduleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onModuleZipPicked(uri)
    }

    val previewNames = listOf("boot", "init_boot", "vendor_boot", "recovery", "dtbo", "vbmeta", "logo")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        KatroHeroHeader(
            icon = Icons.Rounded.Bolt,
            title = "Flash",
            subtitle = "Прошивка разделов, бэкапы и Root-модули",
        )

        AnimatedVisibility(visible = !isRooted) {
            Column {
                RootRequiredBanner(
                    message = "Для сканирования /dev/block/by-name/, дампа и прошивки разделов требуется активный Root (su).",
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Section header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Разделы устройства",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onRescan,
                enabled = isRooted && !state.isScanning,
                modifier = Modifier.testTag("rescan_partitions_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Пересканировать разделы",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Partitions list card matching reference screen
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(spec.cardRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (state.isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
                if (state.partitions.isNotEmpty()) {
                    state.partitions.forEachIndexed { index, part ->
                        val selected = state.selectedPartition?.resolvedName == part.resolvedName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                )
                                .clickable(enabled = !state.isBusy) { onSelectPartition(part) }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .testTag("partition_row_${part.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = part.name,
                                    style = MonoTextStyle.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (selected && part.resolvedName != part.name) {
                                    Text(
                                        text = part.blockPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = part.sizeMbLabel,
                                style = MonoTextStyle,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (index < state.partitions.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                } else {
                    // Honest unrooted / empty table layout showing expected target slots as unavailable
                    previewNames.forEachIndexed { index, name ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "—",
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        if (index < previewNames.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Side-by-side Backup & Flash buttons matching reference screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onBackupClick,
                enabled = isRooted && state.selectedPartition != null && !state.isBusy,
                shape = RoundedCornerShape(spec.buttonRadius),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp)
                    .testTag("dump_partition_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Сделать бэкап",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = { imgLauncher.launch(arrayOf("*/*")) },
                enabled = isRooted && state.selectedPartition != null && !state.isBusy,
                shape = RoundedCornerShape(spec.buttonRadius),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp)
                    .testTag("pick_img_button"),
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Прошить .img",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // IMG inspection & strict size lock card
        val inspection = state.imgInspection
        AnimatedVisibility(visible = inspection != null) {
            if (inspection != null) {
                val borderColor = when {
                    inspection.exceedsPartition -> StatusRed
                    state.selectedPartition?.requiresAndroidHeader == true && !inspection.hasAndroidHeader -> StatusAmber
                    else -> StatusGreen
                }
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(spec.cardRadius),
                        color = borderColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (inspection.exceedsPartition) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = inspection.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Размер: %.2f МБ (${inspection.sizeBytes} байт) → ${state.selectedPartition?.resolvedName}".format(
                                    inspection.sizeBytes / (1024.0 * 1024.0),
                                ),
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = inspection.validationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onConfirmFlashImg,
                                enabled = isRooted && !inspection.exceedsPartition && !state.isBusy,
                                shape = RoundedCornerShape(spec.buttonRadius),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_flash_img_button"),
                            ) {
                                Text(
                                    text = if (inspection.exceedsPartition) {
                                        "Прошивка заблокирована (превышен размер)"
                                    } else {
                                        "Записать dd в ${state.selectedPartition?.resolvedName}"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = state.isBusy) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                LinearProgressIndicator(
                    progress = { state.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Root-модули section matching reference screen
        Text(
            text = "Root-модули",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        val moduleSubtitle = when {
            !isRooted -> "Требуется Root (ksud / magisk / apd)"
            else -> "Через ${rootSolution.displayName} (работает независимо от super)"
        }
        KatroActionCard(
            icon = Icons.Rounded.Extension,
            title = "Установить .zip",
            subtitle = moduleSubtitle,
            enabled = isRooted && !state.isBusy,
            onClick = { moduleLauncher.launch(arrayOf("application/zip", "*/*")) },
            testTag = "install_module_zip_card",
        )

        AnimatedVisibility(visible = state.logs.isNotEmpty() || (!state.isBusy && state.statusMessage.isNotBlank())) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                KatroLogPanel(
                    title = if (state.statusMessage.isNotBlank()) state.statusMessage else "Лог Flash & модулей",
                    lines = state.logs,
                    onClear = onClearLogs,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
