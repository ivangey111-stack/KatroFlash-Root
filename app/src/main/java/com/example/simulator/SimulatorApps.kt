package com.example.simulator

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen

@Composable
fun SimAppHeader(
    title: String,
    subtitle: String? = null,
    accent: Color,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0C))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = accent, style = MonoTextStyle.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) trailing()
    }
}

// ============================================================
// Real Embedded WebView Browser
// ============================================================

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RealWebViewApp(
    title: String,
    initialUrl: String,
    accent: Color,
    quickUrls: List<Pair<String, String>>,
    onBackHome: () -> Unit,
) {
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var addressInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val context = LocalContext.current

    BackHandler {
        if (webViewRef?.canGoBack() == true) {
            webViewRef?.goBack()
        } else {
            onBackHome()
        }
    }

    fun navigate(raw: String) {
        val trimmed = raw.trim()
        val url = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        currentUrl = url
        addressInput = url
        webViewRef?.loadUrl(url)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Address & navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101012))
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBackHome) {
                Icon(Icons.Rounded.Close, contentDescription = "Домой", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                singleLine = true,
                placeholder = { Text(title, fontSize = 13.sp) },
                textStyle = MonoTextStyle.copy(color = Color.White, fontSize = 12.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigate(addressInput) }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color(0xFF292929),
                    focusedContainerColor = Color.Black,
                    unfocusedContainerColor = Color.Black,
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Открыть снаружи", tint = Color(0xFFAAAAAA), modifier = Modifier.size(18.dp))
            }
        }

        // Quick URL switcher pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0A0C))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = false,
                onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() },
                label = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(containerColor = Color(0xFF181818), labelColor = Color.White),
            )
            FilterChip(
                selected = false,
                onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() },
                label = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Вперёд", modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(containerColor = Color(0xFF181818), labelColor = Color.White),
            )
            quickUrls.forEach { (label, url) ->
                val selected = currentUrl.startsWith(url)
                FilterChip(
                    selected = selected,
                    onClick = { navigate(url) },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = Color.Black,
                        containerColor = Color(0xFF181818),
                        labelColor = Color.White,
                    ),
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = accent,
                trackColor = Color(0xFF1A1A1A),
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (url != null) {
                                currentUrl = url
                                addressInput = url
                            }
                        }
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(initialUrl)
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

// ============================================================
// Virtual Settings App
// ============================================================

@Composable
fun SimSettingsApp(
    state: SimulatorUiState,
    onBack: () -> Unit,
    onOpenApp: (SimAppId) -> Unit,
    onReboot: (BootTarget) -> Unit,
    onImportLogo: (Uri) -> Unit,
    onResetLogo: () -> Unit,
) {
    val accent = state.activeRom.accentColor
    val splashPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportLogo(uri)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportLogo(uri)
    }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        SimAppHeader("Настройки", "${state.activeRom.displayName} • Tecno Pova 7 Neo", accent, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Device identity card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("TECNO POVA 7 NEO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        "${state.activeRom.displayName} (${state.activeRom.version}) • ${state.activeRom.androidVersion}",
                        color = accent,
                        style = MonoTextStyle,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "6.78\" 120Hz • 8/256 ГБ (эмуляция) • 7000 мАч\nRecovery: ${state.activeRecovery.shortName} • Root: ${state.activeRoot.displayName}\nХост: ${state.hostNotice.hostModel}",
                        color = Color(0xFFAAAAAA),
                        style = MonoTextStyle.copy(fontSize = 11.sp),
                    )
                }
            }

            // Evolver appears STRICTLY on EvolutionX!
            if (state.activeRom.hasEvolver) {
                SimSettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = "Evolver",
                    subtitle = "Эксклюзивная кастомизация EvolutionX",
                    accent = accent,
                    onClick = { onOpenApp(SimAppId.EVOLVER) },
                )
            }

            SimSettingsRow(Icons.Rounded.SystemUpdate, "Обновление системы (OTA)", state.otaStatus, accent) { onOpenApp(SimAppId.OTA_UPDATER) }
            SimSettingsRow(Icons.Rounded.Layers, "Recovery и смена прошивки", "${state.activeRecovery.shortName} • ${state.activeRom.displayName}", accent) { onReboot(BootTarget.RECOVERY) }
            SimSettingsRow(Icons.Rounded.Security, "Root-менеджер", "${state.activeRoot.displayName} ${state.activeRoot.version}", accent) { onOpenApp(SimAppId.ROOT_MANAGER) }
            SimSettingsRow(Icons.Rounded.Image, "Кастомный экран загрузки / logo.img", state.customLogoInfo, accent) {
                splashPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { logoPicker.launch(arrayOf("*/*")) },
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Файл logo.img", color = Color.White, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onResetLogo,
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Сброс лого", color = Color.White, fontSize = 12.sp)
                }
            }
            SimSettingsRow(Icons.Rounded.VolumeUp, "Звуки и портирование", state.sounds.ringtoneName, accent) { onOpenApp(SimAppId.SOUNDS) }
            SimSettingsRow(Icons.Rounded.Speed, "Оптимизация (анти-лаг)", "${state.optimization.targetRefreshHz}Hz • ОЗУ свободно ${state.hostRam.freeMb} МБ", accent) { onOpenApp(SimAppId.OPTIMIZE) }
            SimSettingsRow(Icons.Rounded.RestartAlt, "Перезагрузить сейчас", "Запуск анимации загрузки ${state.activeRom.displayName}", accent) { onReboot(BootTarget.HOME) }
        }
    }
}

@Composable
private fun SimSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF101010),
        border = BorderStroke(1.dp, Color(0xFF292929)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Color(0xFFAAAAAA), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ============================================================
// Evolver (EvolutionX exclusive!)
// ============================================================

@Composable
fun EvolverApp(
    state: SimulatorUiState,
    onUpdate: ((EvolverSettings) -> EvolverSettings) -> Unit,
    onBack: () -> Unit,
) {
    val ev = state.evolver
    val accent = Color(ev.customAccentArgb)
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Evolver", "EvolutionX • #KeepEvolving", accent, onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EvolverToggle("Часы по центру", "Статус-бар как на EvolutionX", ev.clockCentered, accent) { onUpdate { s -> s.copy(clockCentered = it) } }
            EvolverToggle("Секунды в часах", "Отображать HH:mm:ss", ev.showSeconds, accent) { onUpdate { s -> s.copy(showSeconds = it) } }
            EvolverToggle("Индикатор скорости сети", "KB/s в верхней панели", ev.showNetworkTraffic, accent) { onUpdate { s -> s.copy(showNetworkTraffic = it) } }
            EvolverToggle("Батарея только текстом", "Компактный процент 92%", ev.batteryStylePercentOnly, accent) { onUpdate { s -> s.copy(batteryStylePercentOnly = it) } }
            EvolverToggle("Размытие QS и рабочего стола", "Плавный OriginOS/Evo эффект", ev.quickSettingsBlur, accent) { onUpdate { s -> s.copy(quickSettingsBlur = it) } }
            EvolverToggle("Двойной тап для сна", "Жест блокировки", ev.doubleTapToSleep, accent) { onUpdate { s -> s.copy(doubleTapToSleep = it) } }
            EvolverToggle("Форсировать 120Hz", "Плавные системные переходы", ev.forceHighRefresh, accent) { onUpdate { s -> s.copy(forceHighRefresh = it) } }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Акцентный цвет Evolver", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(0xFF4F8BFFL, 0xFF00E5FFL, 0xFF69F0AEL, 0xFFFFD54FL, 0xFFFF6B6BL, 0xFFFFFFFFL).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(hex))
                                    .clickable { onUpdate { s -> s.copy(customAccentArgb = hex) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvolverToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF101010),
        border = BorderStroke(1.dp, Color(0xFF292929)),
        modifier = Modifier.fillMaxWidth().clickable { onChange(!checked) },
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Medium)
                Text(subtitle, color = Color(0xFFAAAAAA), fontSize = 12.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent),
            )
        }
    }
}

// ============================================================
// Root Manager App
// ============================================================

@Composable
fun RootManagerApp(
    state: SimulatorUiState,
    onSelectRoot: (SimRoot) -> Unit,
    onRebootRecovery: () -> Unit,
    onOpenKatroFlash: () -> Unit,
    onBack: () -> Unit,
) {
    val accent = state.activeRom.accentColor
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Root-менеджер", "${state.activeRoot.displayName} ${state.activeRoot.version}", accent, onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SimRoot.entries.forEach { root ->
                val active = state.activeRoot == root
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF101010),
                    border = BorderStroke(1.dp, if (active) accent else Color(0xFF292929)),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectRoot(root) },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = if (active) accent else Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(root.displayName, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(if (root.version.isNotBlank()) root.version else "Отключить Root в эмуляторе", color = Color(0xFFAAAAAA), style = MonoTextStyle)
                        }
                        if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRebootRecovery,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Прошить через ${state.activeRecovery.shortName}", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onOpenKatroFlash,
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Открыть реальный KatroFlash (настоящий su)", color = Color.White)
            }
        }
    }
}

// ============================================================
// Real APK Installer, Honest IPA Inspector & Host App Porting
// ============================================================

@Composable
fun ApkIpaInstallerApp(
    state: SimulatorUiState,
    onImportFile: (Uri) -> Unit,
    onInstallApkHost: (ImportedAppEntry) -> Unit,
    onPortHostApp: (String, String) -> Unit,
    onLaunchHostApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onOpenKatroFlash: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val accent = state.activeRom.accentColor
    var showHostApps by remember { mutableStateOf(false) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportFile(uri)
    }

    val hostApps = remember(showHostApps) {
        if (!showHostApps) emptyList()
        else runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }.getOrDefault(emptyList())
    }

    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("APK / IPA", "Реальная установка .apk и инспектор .ipa", accent, onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { filePicker.launch(arrayOf("*/*")) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Icon(Icons.Rounded.InstallMobile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Выбрать .apk или .ipa файл", fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showHostApps = !showHostApps },
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (showHostApps) "Скрыть порт" else "Портировать с телефона", color = Color.White, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onOpenKatroFlash,
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Root APK/XAPK", color = Color.White, fontSize = 12.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Важно: .apk устанавливаются по-настоящему через системный установщик Android (или Root в KatroFlash). Файлы .ipa (iOS) нельзя нативно запустить на Android, но KatroDroid распакует и покажет Info.plist, Bundle ID и версию.",
                    color = Color(0xFFCCCCCC),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp),
                )
            }

            if (showHostApps) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF101010),
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Доступные приложения на вашем телефоне", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        hostApps.take(25).forEach { (pkg, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPortHostApp(pkg, label) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(pkg, color = Color(0xFF888888), style = MonoTextStyle.copy(fontSize = 10.sp), maxLines = 1)
                                }
                                Text("+ Порт", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            HorizontalDivider(color = Color(0xFF222222))
                        }
                    }
                }
            }

            if (state.importedApps.isNotEmpty()) {
                Text("Установленные / импортированные", color = Color.White, fontWeight = FontWeight.Bold)
                state.importedApps.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF101010),
                        border = BorderStroke(1.dp, Color(0xFF292929)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (entry.kind) {
                                        ImportedAppKind.APK -> Icons.Rounded.Android
                                        ImportedAppKind.IPA_PREVIEW -> Icons.Rounded.AutoAwesome
                                        ImportedAppKind.HOST_PORT -> Icons.Rounded.OpenInNew
                                    },
                                    contentDescription = null,
                                    tint = if (entry.kind == ImportedAppKind.IPA_PREVIEW) StatusAmber else accent,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("${entry.packageOrBundleId} • v${entry.version} • ${entry.sizeLabel}", color = Color(0xFFAAAAAA), style = MonoTextStyle.copy(fontSize = 10.sp))
                                }
                                IconButton(onClick = { onRemoveApp(entry.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = Color(0xFFAAAAAA), modifier = Modifier.size(18.dp))
                                }
                            }
                            if (entry.extraNote.isNotBlank()) {
                                Text(entry.extraNote, color = Color(0xFF888888), fontSize = 11.sp)
                            }
                            if (entry.kind == ImportedAppKind.APK) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { onInstallApkHost(entry) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Установить этот .apk", fontWeight = FontWeight.Bold)
                                }
                            } else if (entry.kind == ImportedAppKind.HOST_PORT) {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { onLaunchHostApp(entry.packageOrBundleId) },
                                    border = BorderStroke(1.dp, accent),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Запустить", color = accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// Real Sounds Porting & Audio Manager
// ============================================================

@Composable
fun SoundsApp(
    state: SimulatorUiState,
    onImportAudio: (Uri) -> Unit,
    onSelectSound: (String, String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleBootSound: (Boolean) -> Unit,
    onStopAudio: () -> Unit,
    onBack: () -> Unit,
) {
    val accent = state.activeRom.accentColor
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportAudio(uri)
    }
    var sliderVal by remember(state.sounds.volume) { mutableFloatStateOf(state.sounds.volume) }
    BackHandler {
        onStopAudio()
        onBack()
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Звуки и портирование", state.sounds.ringtoneName, accent, {
            onStopAudio()
            onBack()
        })
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Свой звук", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onStopAudio,
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Стоп", tint = Color.White)
                    Text("Стоп", color = Color.White)
                }
            }

            EvolverToggle("Звук при загрузке", "Проигрывать системный тон на boot", state.sounds.bootSoundEnabled, accent, onToggleBootSound)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Громкость предпрослушивания: ${(sliderVal * 100).toInt()}%", color = Color.White)
                    Slider(
                        value = sliderVal,
                        onValueChange = {
                            sliderVal = it
                            onVolumeChange(it)
                        },
                    )
                }
            }

            Text("Портированные рингтоны вашего телефона", color = Color.White, fontWeight = FontWeight.Bold)
            state.hostRingtones.forEach { r ->
                val selected = state.sounds.ringtoneUri == r.uriString
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF101010),
                    border = BorderStroke(1.dp, if (selected) accent else Color(0xFF292929)),
                    modifier = Modifier.fillMaxWidth().clickable { onSelectSound(r.title, r.uriString) },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = if (selected) accent else Color.White)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(r.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (selected) Text("Выбрано", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============================================================
// Optimization (Anti-lag) App
// ============================================================

@Composable
fun OptimizeApp(
    state: SimulatorUiState,
    onUpdate: ((OptimizationSettings) -> OptimizationSettings) -> Unit,
    onCleanCache: () -> Unit,
    onRefreshRam: () -> Unit,
    onBack: () -> Unit,
) {
    val opt = state.optimization
    val ram = state.hostRam
    val accent = state.activeRom.accentColor
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Оптимизация", "Анти-лаг и производительность", accent, onBack) {
            IconButton(onClick = onRefreshRam) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить ОЗУ", tint = Color.White)
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("ОЗУ устройства (реальное)", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    val ratio = if (ram.totalMb > 0L) (ram.usedMb.toFloat() / ram.totalMb.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = Color(0xFF262626),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Занято: ${ram.usedMb} МБ • Свободно: ${ram.freeMb} МБ • Всего: ${ram.totalMb} МБ",
                        color = Color(0xFFAAAAAA),
                        style = MonoTextStyle.copy(fontSize = 11.sp),
                    )
                }
            }

            EvolverToggle("Упрощённые анимации", "Ускоряет переходы и загрузку на слабых телефонах", opt.reducedAnimations, accent) {
                onUpdate { s -> s.copy(reducedAnimations = it) }
            }
            EvolverToggle("Ограничить частицы загрузки", "Меньше нагрузки на GPU при старте ROM", opt.limitBootParticles, accent) {
                onUpdate { s -> s.copy(limitBootParticles = it) }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Целевая плавность экрана", color = Color.White, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120).forEach { hz ->
                            FilterChip(
                                selected = opt.targetRefreshHz == hz,
                                onClick = { onUpdate { s -> s.copy(targetRefreshHz = hz) } },
                                label = { Text("${hz}Hz") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent, selectedLabelColor = Color.Black, labelColor = Color.White),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onCleanCache,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Очистить кэш эмулятора (${opt.cacheCleanedCount} раз)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================
// OTA Updater & App Store Catalog
// ============================================================

@Composable
fun OtaUpdaterApp(
    state: SimulatorUiState,
    onStartDownload: () -> Unit,
    onApplyInRecovery: () -> Unit,
    onBack: () -> Unit,
) {
    val accent = state.activeRom.accentColor
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Обновление системы", state.activeRom.displayName, accent, onBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF101010),
                border = BorderStroke(1.dp, Color(0xFF292929)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(state.activeRom.displayName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${state.activeRom.version} • ${state.activeRom.androidVersion}", color = accent, style = MonoTextStyle)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(state.otaStatus, color = Color(0xFFCCCCCC), fontSize = 13.sp)
                    if (state.otaProgress > 0f) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { state.otaProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = accent,
                            trackColor = Color(0xFF262626),
                        )
                    }
                }
            }
            if (state.otaProgress < 1f) {
                Button(
                    onClick = onStartDownload,
                    enabled = !state.otaDownloading,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Скачать обновление", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onApplyInRecovery,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Установить через ${state.activeRecovery.shortName}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SimStoreApp(
    state: SimulatorUiState,
    onOpenUrl: (String) -> Unit,
    onOpenKatroAi: () -> Unit,
    onOpenApkInstaller: () -> Unit,
    onBack: () -> Unit,
) {
    val accent = state.activeRom.accentColor
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        SimAppHeader("Загрузки", "Приложения и веб-сервисы", accent, onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DefaultStoreCatalog.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF101010),
                    border = BorderStroke(1.dp, Color(0xFF292929)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${item.category} • ${item.version} • ${item.sizeLabel}", color = accent, style = MonoTextStyle.copy(fontSize = 11.sp))
                            Text(item.description, color = Color(0xFFAAAAAA), fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (item.id == "katro_ai") onOpenKatroAi()
                                else if (item.targetUrl != null) onOpenUrl(item.targetUrl)
                                else onOpenApkInstaller()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) {
                            Text("Открыть", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
