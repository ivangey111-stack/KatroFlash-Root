package com.example.simulator

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoTextStyle

private enum class RecoveryPage { MENU, INSTALL_ROM, INSTALL_ROOT, WIPE, SWITCH_RECOVERY }

@Composable
fun RecoveryScreen(
    state: SimulatorUiState,
    onSelectRecovery: (SimRecovery) -> Unit,
    onFlashRom: (SimRom, Boolean) -> Unit,
    onFlashRoot: (SimRoot) -> Unit,
    onWipe: (String) -> Unit,
    onImportSystemImg: (Uri) -> Unit,
    onImportLogoImg: (Uri) -> Unit,
    onResetLogo: () -> Unit,
    onReboot: (BootTarget) -> Unit,
    onOpenKatroFlash: () -> Unit,
) {
    val rec = state.activeRecovery
    var page by remember { mutableStateOf(RecoveryPage.MENU) }
    var wipeBeforeRom by remember { mutableStateOf(false) }

    val sysImgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSystemImg(uri)
    }
    val logoImgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportLogoImg(uri)
    }
    val splashPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogoImg(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(rec.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Authentic Recovery Top Header (TWRP blue / OrangeFox orange / PBRP crimson black)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (rec == SimRecovery.PBRP) Color(0xFF140707) else rec.accentColor)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rec.displayName,
                        color = if (rec == SimRecovery.PBRP) rec.accentColor else Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${rec.version} • Tecno Pova 7 Neo • ROM: ${state.activeRom.displayName}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MonoTextStyle.copy(fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier.clickable { page = RecoveryPage.SWITCH_RECOVERY },
                ) {
                    Text(
                        text = "Сменить",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Scrollable Recovery body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            when (page) {
                RecoveryPage.MENU -> {
                    if (rec == SimRecovery.TWRP) {
                        // Classic TWRP 2x4 tile grid
                        val tiles = listOf(
                            Triple("Install", Icons.Rounded.FolderOpen) { page = RecoveryPage.INSTALL_ROM },
                            Triple("Wipe", Icons.Rounded.CleaningServices) { page = RecoveryPage.WIPE },
                            Triple("Root", Icons.Rounded.Security) { page = RecoveryPage.INSTALL_ROOT },
                            Triple("system.img", Icons.Rounded.Layers) { sysImgLauncher.launch(arrayOf("*/*")) },
                            Triple("logo.img", Icons.Rounded.Image) { logoImgLauncher.launch(arrayOf("*/*")) },
                            Triple("KatroFlash", Icons.Rounded.Build, onOpenKatroFlash),
                            Triple("Recovery", Icons.Rounded.SwapHoriz) { page = RecoveryPage.SWITCH_RECOVERY },
                            Triple("Reboot", Icons.Rounded.PowerSettingsNew) { onReboot(BootTarget.HOME) },
                        )
                        tiles.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { (label, icon, action) ->
                                    RecoveryTile(
                                        label = label,
                                        icon = icon,
                                        rec = rec,
                                        onClick = action,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    } else {
                        // OrangeFox & PBRP modern card menu
                        RecoveryActionRow(rec, Icons.Rounded.Layers, "Установить прошивку (ROM)", "EvolutionX, LineageOS, Pixel Experience, crDroid, OriginOS") {
                            page = RecoveryPage.INSTALL_ROM
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RecoveryActionRow(rec, Icons.Rounded.Security, "Установить Root", "Текущий: ${state.activeRoot.displayName} (Magisk / KSU-Next / KSU)") {
                            page = RecoveryPage.INSTALL_ROOT
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RecoveryActionRow(rec, Icons.Rounded.Storage, "Импортировать реальный system.img", state.customSystemImage?.fileName ?: "Выбрать GSI образ .img через проводник") {
                            sysImgLauncher.launch(arrayOf("*/*"))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RecoveryActionRow(rec, Icons.Rounded.Image, "Залить logo.img / экран загрузки", state.customLogoInfo) {
                            splashPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { logoImgLauncher.launch(arrayOf("*/*")) },
                                border = BorderStroke(1.dp, rec.accentColor.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Выбрать logo.img", color = Color.White, maxLines = 1, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onResetLogo,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Сток лого", color = Color.White, maxLines = 1, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RecoveryActionRow(rec, Icons.Rounded.CleaningServices, "Wipe (Data / Cache / Dalvik)", "Очистка разделов перед установкой ROM") {
                            page = RecoveryPage.WIPE
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        RecoveryActionRow(rec, Icons.Rounded.Build, "Открыть реальный KatroFlash", "Перейти к настоящему Root-прошивальщику устройства", onOpenKatroFlash)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onReboot(BootTarget.HOME) },
                        colors = ButtonDefaults.buttonColors(containerColor = rec.accentColor, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reboot System (${state.activeRom.displayName})", fontWeight = FontWeight.Bold)
                    }
                }

                RecoveryPage.INSTALL_ROM -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Выбор прошивки (ROM)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { page = RecoveryPage.MENU }) { Text("Назад", color = Color.White) }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FilterChip(
                        selected = wipeBeforeRom,
                        onClick = { wipeBeforeRom = !wipeBeforeRom },
                        label = { Text(if (wipeBeforeRom) "Clean Flash (Wipe Data: ВКЛ)" else "Dirty Flash (без Wipe Data)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = rec.accentColor, selectedLabelColor = Color.White, labelColor = Color.White),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SimRom.entries.filter { it != SimRom.CUSTOM_SYSTEM_IMG }.forEach { rom ->
                        val active = state.activeRom == rom
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onFlashRom(rom, wipeBeforeRom)
                                    onReboot(BootTarget.HOME)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = rec.surfaceColor,
                            border = BorderStroke(1.dp, if (active) rec.accentColor else Color.White.copy(alpha = 0.14f)),
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Android, contentDescription = null, tint = rom.accentColor, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rom.displayName} (${rom.version})", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${rom.androidVersion} • ${rom.subtitle}", color = Color(0xFFAAAAAA), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                RecoveryPage.INSTALL_ROOT -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Установка Root в эмулятор", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { page = RecoveryPage.MENU }) { Text("Назад", color = Color.White) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SimRoot.entries.forEach { root ->
                        val active = state.activeRoot == root
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onFlashRoot(root) },
                            shape = RoundedCornerShape(14.dp),
                            color = rec.surfaceColor,
                            border = BorderStroke(1.dp, if (active) rec.accentColor else Color.White.copy(alpha = 0.14f)),
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = if (active) rec.accentColor else Color.White)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(root.displayName, color = Color.White, fontWeight = FontWeight.Bold)
                                    if (root.version.isNotBlank()) {
                                        Text(root.version, color = Color(0xFFAAAAAA), style = MonoTextStyle)
                                    }
                                }
                                if (active) Text("Активно", color = rec.accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                RecoveryPage.WIPE -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Wipe разделов", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { page = RecoveryPage.MENU }) { Text("Назад", color = Color.White) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf("Dalvik / ART Cache", "Cache", "Metadata", "Data (Factory Reset)").forEach { part ->
                        RecoveryActionRow(rec, Icons.Rounded.DeleteForever, "Wipe $part", "Очистить только внутри симулятора") {
                            onWipe(part)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                RecoveryPage.SWITCH_RECOVERY -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Выбор кастомного Recovery", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { page = RecoveryPage.MENU }) { Text("Назад", color = Color.White) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SimRecovery.entries.forEach { option ->
                        val active = state.activeRecovery == option
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clickable {
                                    onSelectRecovery(option)
                                    page = RecoveryPage.MENU
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = option.surfaceColor,
                            border = BorderStroke(1.5.dp, if (active) option.accentColor else Color.White.copy(alpha = 0.16f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(option.displayName, color = option.accentColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(option.version, color = Color(0xFFAAAAAA), style = MonoTextStyle)
                            }
                        }
                    }
                }
            }

            // Recovery console output
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color.Black,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = state.recoveryLogs.takeLast(6).joinToString("\n"),
                        color = Color(0xFFCCCCCC),
                        style = MonoTextStyle.copy(fontSize = 11.sp),
                    )
                }
            }
        }

        // Bottom recovery navigation bar (matches OrangeFox / PBRP feel)
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            RecoveryBottomItem("Files", Icons.Rounded.FolderOpen, rec, page == RecoveryPage.INSTALL_ROM) { page = RecoveryPage.INSTALL_ROM }
            RecoveryBottomItem("Wipe", Icons.Rounded.CleaningServices, rec, page == RecoveryPage.WIPE) { page = RecoveryPage.WIPE }
            RecoveryBottomItem("Menu", Icons.Rounded.Settings, rec, page == RecoveryPage.MENU) { page = RecoveryPage.MENU }
            RecoveryBottomItem("Reboot", Icons.Rounded.PowerSettingsNew, rec, false) { onReboot(BootTarget.HOME) }
        }
    }
}

@Composable
private fun RecoveryTile(
    label: String,
    icon: ImageVector,
    rec: SimRecovery,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        color = rec.surfaceColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = label, tint = rec.accentColor, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
        }
    }
}

@Composable
private fun RecoveryActionRow(
    rec: SimRecovery,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = rec.surfaceColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = rec.accentColor, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Color(0xFFAAAAAA), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RecoveryBottomItem(
    label: String,
    icon: ImageVector,
    rec: SimRecovery,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) rec.accentColor else Color(0xFFAAAAAA),
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = if (selected) rec.accentColor else Color(0xFFAAAAAA),
            fontSize = 11.sp,
        )
    }
}

@Composable
fun FastbootScreen(
    state: SimulatorUiState,
    onReboot: (BootTarget) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "FASTBOOTD",
            color = Color(0xFFFFD54F),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 5.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "PRODUCT: TECNO POVA 7 NEO (LJ6)\nLOCK STATE: UNLOCKED\nACTIVE ROM: ${state.activeRom.displayName}",
            color = Color(0xFFCCCCCC),
            style = MonoTextStyle,
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = { onReboot(BootTarget.RECOVERY) },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Enter Recovery (${state.activeRecovery.shortName})", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { onReboot(BootTarget.HOME) },
            border = BorderStroke(1.dp, Color(0xFF424242)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reboot System", color = Color.White)
        }
    }
}
