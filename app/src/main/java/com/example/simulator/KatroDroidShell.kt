package com.example.simulator

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoTextStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomeAppIconSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit,
)

@Composable
fun KatroDroidShell(
    state: SimulatorUiState,
    customSplashBitmap: Bitmap?,
    viewModel: SimulatorViewModel,
    onOpenKatroFlash: () -> Unit,
    onExitToHub: () -> Unit,
) {
    BackHandler(enabled = state.currentApp == SimAppId.HOME && !state.inRecovery && !state.inFastboot && state.bootRequest == null) {
        onExitToHub()
    }
    // Clock ticker for realistic status bar & home widget
    var nowText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(state.evolver.showSeconds) {
        val pattern = if (state.evolver.showSeconds) "HH:mm:ss" else "HH:mm"
        val fmt = SimpleDateFormat(pattern, Locale.getDefault())
        val dFmt = SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru"))
        while (true) {
            val d = Date()
            nowText = fmt.format(d)
            dateText = dFmt.format(d).replaceFirstChar { it.uppercase() }
            delay(1000L)
        }
    }

    // Auto-dismiss transient toast banner
    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2800L)
            viewModel.clearToast()
        }
    }

    val bootReq = state.bootRequest
    if (bootReq != null) {
        BootAnimationOverlay(
            request = bootReq,
            customSplashBitmap = customSplashBitmap,
            optimization = state.optimization,
            onFinished = viewModel::onBootAnimationFinished,
        )
        return
    }

    if (state.inRecovery) {
        RecoveryScreen(
            state = state,
            onSelectRecovery = viewModel::selectRecovery,
            onFlashRom = viewModel::flashRom,
            onFlashRoot = viewModel::flashRoot,
            onWipe = viewModel::wipePartitions,
            onImportSystemImg = viewModel::importSystemImage,
            onImportLogoImg = viewModel::importCustomLogoOrSplash,
            onResetLogo = viewModel::resetCustomLogo,
            onReboot = viewModel::rebootTo,
            onOpenKatroFlash = onOpenKatroFlash,
        )
        return
    }

    if (state.inFastboot) {
        FastbootScreen(
            state = state,
            onReboot = viewModel::rebootTo,
        )
        return
    }

    val accent = if (state.activeRom.hasEvolver) Color(state.evolver.customAccentArgb) else state.activeRom.accentColor
    val animSpring = spring<Float>(
        dampingRatio = if (state.optimization.reducedAnimations) Spring.DampingRatioNoBouncy else 0.68f,
        stiffness = if (state.optimization.reducedAnimations) Spring.StiffnessHigh else 360f,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(state.activeRom.wallpaperTop, state.activeRom.wallpaperBottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Host device detection banner for real Tecno Pova 7 Neo
            state.hostNotice.bannerText?.let { banner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accent.copy(alpha = 0.22f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = banner,
                        color = Color.White,
                        style = MonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Virtual Android status bar (reacts live to EvolutionX Evolver settings!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!state.evolver.clockCentered || !state.activeRom.hasEvolver) {
                    Text(nowText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (state.activeRom.hasEvolver && state.evolver.showNetworkTraffic) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("420 KB/s", color = accent, style = MonoTextStyle.copy(fontSize = 9.sp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Text("420 KB/s", color = if (state.evolver.showNetworkTraffic) accent else Color.Transparent, style = MonoTextStyle.copy(fontSize = 9.sp), modifier = Modifier.weight(1f))
                    Text(nowText, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.weight(1f))
                }

                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                if (state.activeRom.hasEvolver && state.evolver.batteryStylePercentOnly) {
                    Text("92%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("92", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Main app content with OriginOS-style fluid spring transition
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = state.currentApp,
                    transitionSpec = {
                        (fadeIn() + scaleIn(initialScale = if (state.optimization.reducedAnimations) 0.98f else 0.92f)) togetherWith
                            (fadeOut() + scaleOut(targetScale = 1.02f))
                    },
                    label = "sim_app_switch",
                ) { app ->
                    when (app) {
                        SimAppId.HOME -> VirtualHomeScreen(
                            state = state,
                            nowText = nowText,
                            dateText = dateText,
                            accent = accent,
                            animSpring = animSpring,
                            onOpenApp = viewModel::openApp,
                            onRebootRecovery = { viewModel.rebootTo(BootTarget.RECOVERY) },
                            onOpenKatroFlash = onOpenKatroFlash,
                            onLaunchHostApp = viewModel::launchPortedHostApp,
                            onInstallApk = viewModel::installApkOnHost,
                        )
                        SimAppId.BROWSER -> RealWebViewApp(
                            title = "Katro Browser",
                            initialUrl = state.browserStartUrl,
                            accent = accent,
                            quickUrls = listOf(
                                "Google" to "https://www.google.com",
                                "Google AI" to "https://www.google.com/ai",
                                "AI Studio" to "https://aistudio.google.com/",
                                "GitHub" to "https://github.com",
                            ),
                            onBackHome = viewModel::goHome,
                        )
                        SimAppId.KATRO_AI -> RealWebViewApp(
                            title = "Katro AI",
                            initialUrl = state.katroAiUrl,
                            accent = accent,
                            quickUrls = listOf(
                                "Google AI" to "https://www.google.com/ai",
                                "AI Studio" to "https://aistudio.google.com/",
                            ),
                            onBackHome = viewModel::goHome,
                        )
                        SimAppId.SETTINGS -> SimSettingsApp(
                            state = state,
                            onBack = viewModel::goHome,
                            onOpenApp = viewModel::openApp,
                            onReboot = { viewModel.rebootTo(it) },
                            onImportLogo = viewModel::importCustomLogoOrSplash,
                            onResetLogo = viewModel::resetCustomLogo,
                        )
                        SimAppId.EVOLVER -> EvolverApp(
                            state = state,
                            onUpdate = viewModel::updateEvolver,
                            onBack = viewModel::goHome,
                        )
                        SimAppId.ROOT_MANAGER -> RootManagerApp(
                            state = state,
                            onSelectRoot = viewModel::flashRoot,
                            onRebootRecovery = { viewModel.rebootTo(BootTarget.RECOVERY) },
                            onOpenKatroFlash = onOpenKatroFlash,
                            onBack = viewModel::goHome,
                        )
                        SimAppId.APK_IPA_INSTALLER -> ApkIpaInstallerApp(
                            state = state,
                            onImportFile = viewModel::importApkOrIpa,
                            onInstallApkHost = viewModel::installApkOnHost,
                            onPortHostApp = viewModel::portHostApp,
                            onLaunchHostApp = viewModel::launchPortedHostApp,
                            onRemoveApp = viewModel::removeImportedApp,
                            onOpenKatroFlash = onOpenKatroFlash,
                            onBack = viewModel::goHome,
                        )
                        SimAppId.SOUNDS -> SoundsApp(
                            state = state,
                            onImportAudio = viewModel::importCustomAudioFile,
                            onSelectSound = viewModel::selectSound,
                            onVolumeChange = viewModel::updateSoundVolume,
                            onToggleBootSound = viewModel::toggleBootSound,
                            onStopAudio = viewModel::stopSoundPreview,
                            onBack = viewModel::goHome,
                        )
                        SimAppId.OPTIMIZE -> OptimizeApp(
                            state = state,
                            onUpdate = viewModel::updateOptimization,
                            onCleanCache = viewModel::cleanEmulatorCache,
                            onRefreshRam = viewModel::refreshHostRam,
                            onBack = viewModel::goHome,
                        )
                        SimAppId.OTA_UPDATER -> OtaUpdaterApp(
                            state = state,
                            onStartDownload = viewModel::startOtaDownload,
                            onApplyInRecovery = { viewModel.rebootTo(BootTarget.RECOVERY) },
                            onBack = viewModel::goHome,
                        )
                        SimAppId.DOWNLOADS_STORE -> SimStoreApp(
                            state = state,
                            onOpenUrl = viewModel::openBrowserUrl,
                            onOpenKatroAi = { viewModel.openApp(SimAppId.KATRO_AI) },
                            onOpenApkInstaller = { viewModel.openApp(SimAppId.APK_IPA_INSTALLER) },
                            onBack = viewModel::goHome,
                        )
                        SimAppId.KATRO_FLASH -> {
                            LaunchedEffect(Unit) {
                                viewModel.goHome()
                                onOpenKatroFlash()
                            }
                        }
                    }
                }
            }

            // Bottom gesture pill (tap to return Home, matches OriginOS / Pixel feel)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = viewModel::goHome,
                    )
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.72f)),
                )
            }
        }

        // Real Realme Note 70T / 80 side greeting badge ("Привит Мотвийко")
        state.hostNotice.sideGreetingText?.let { greeting ->
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .rotate(-90f)
                    .padding(bottom = 2.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = greeting,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Toast notification overlay
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp, start = 20.dp, end = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1E1E22),
                border = BorderStroke(1.dp, Color(0xFF3A3A3A)),
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun VirtualHomeScreen(
    state: SimulatorUiState,
    nowText: String,
    dateText: String,
    accent: Color,
    animSpring: androidx.compose.animation.core.SpringSpec<Float>,
    onOpenApp: (SimAppId) -> Unit,
    onRebootRecovery: () -> Unit,
    onOpenKatroFlash: () -> Unit,
    onLaunchHostApp: (String) -> Unit,
    onInstallApk: (ImportedAppEntry) -> Unit,
) {
    val icons = buildList {
        add(HomeAppIconSpec("browser", "Браузер", Icons.Rounded.Language, Color.Black, Color.White) { onOpenApp(SimAppId.BROWSER) })
        add(HomeAppIconSpec("katro_ai", "Katro AI", Icons.Rounded.AutoAwesome, Color.White, Color(0xFF4F8BFF)) { onOpenApp(SimAppId.KATRO_AI) })
        add(HomeAppIconSpec("settings", "Настройки", Icons.Rounded.Settings, Color.White, Color(0xFF202226)) { onOpenApp(SimAppId.SETTINGS) })
        if (state.activeRom.hasEvolver) {
            add(HomeAppIconSpec("evolver", "Evolver", Icons.Rounded.Tune, Color.Black, accent) { onOpenApp(SimAppId.EVOLVER) })
        }
        add(HomeAppIconSpec("recovery", state.activeRecovery.shortName, Icons.Rounded.Layers, Color.White, state.activeRecovery.accentColor, onRebootRecovery))
        add(HomeAppIconSpec("root", if (state.activeRoot.isInstalled) state.activeRoot.displayName else "Root", Icons.Rounded.Security, Color.White, Color(0xFF1B5E20)) { onOpenApp(SimAppId.ROOT_MANAGER) })
        add(HomeAppIconSpec("apk_ipa", "APK / IPA", Icons.Rounded.InstallMobile, Color.White, Color(0xFF2A2A2E)) { onOpenApp(SimAppId.APK_IPA_INSTALLER) })
        add(HomeAppIconSpec("store", "Загрузки", Icons.Rounded.Download, Color.Black, Color(0xFF80DEEA)) { onOpenApp(SimAppId.DOWNLOADS_STORE) })
        add(HomeAppIconSpec("sounds", "Звуки", Icons.Rounded.GraphicEq, Color.White, Color(0xFF3949AB)) { onOpenApp(SimAppId.SOUNDS) })
        add(HomeAppIconSpec("optimize", "Оптимиз.", Icons.Rounded.Speed, Color.Black, Color(0xFF69F0AE)) { onOpenApp(SimAppId.OPTIMIZE) })
        add(HomeAppIconSpec("ota", "Обновления", Icons.Rounded.SystemUpdate, Color.White, Color(0xFF00695C)) { onOpenApp(SimAppId.OTA_UPDATER) })
        add(HomeAppIconSpec("katroflash", "KatroFlash", Icons.Rounded.Bolt, Color.White, Color.Black, onOpenKatroFlash))
        state.importedApps.take(4).forEach { entry ->
            add(
                HomeAppIconSpec(
                    id = entry.id,
                    label = entry.name,
                    icon = if (entry.kind == ImportedAppKind.IPA_PREVIEW) Icons.Rounded.AutoAwesome else Icons.Rounded.Android,
                    tint = Color.White,
                    bg = Color(0xFF1E232A),
                    onClick = {
                        when (entry.kind) {
                            ImportedAppKind.HOST_PORT -> onLaunchHostApp(entry.packageOrBundleId)
                            ImportedAppKind.APK -> onInstallApk(entry)
                            ImportedAppKind.IPA_PREVIEW -> onOpenApp(SimAppId.APK_IPA_INSTALLER)
                        }
                    },
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Clock & Active ROM widget (OriginOS / Pixel clean card)
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(
                text = nowText,
                color = Color.White,
                fontSize = 52.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1.5).sp,
            )
            Text(
                text = dateText,
                color = Color(0xFFD0D0D0),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            ) {
                Text(
                    text = "Tecno Pova 7 Neo  •  ${state.activeRom.displayName}  •  ${state.activeRecovery.shortName}  •  ${state.activeRoot.displayName}",
                    color = Color.White,
                    style = MonoTextStyle.copy(fontSize = 10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // App icon grid with OriginOS bouncy press physics
        icons.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                row.forEach { spec ->
                    BouncyHomeIcon(
                        spec = spec,
                        animSpring = animSpring,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(4 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun BouncyHomeIcon(
    spec: HomeAppIconSpec,
    animSpring: androidx.compose.animation.core.SpringSpec<Float>,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = animSpring,
        label = "icon_bounce",
    )

    Column(
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = spec.onClick,
            )
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier.size(58.dp),
            shape = RoundedCornerShape(18.dp),
            color = spec.bg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.label,
                    tint = spec.tint,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = spec.label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
