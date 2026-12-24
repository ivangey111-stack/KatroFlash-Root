package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.KatroTopHeader
import com.example.ui.components.ScriptPreviewDialog
import com.example.ui.easteregg.CatsScreenOverlay
import com.example.ui.easteregg.EasterEggChooserDialog
import com.example.ui.easteregg.MinesweeperDialog
import com.example.ui.screens.FlashScreen
import com.example.ui.screens.InstallerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemWipeScreen
import com.example.ui.screens.TerminalScreen
import com.example.simulator.KatroDroidShell
import com.example.simulator.SimulatorViewModel
import com.example.ui.state.KatroTab
import com.example.ui.state.KatroViewModel
import com.example.ui.theme.KatroFlashTheme
import com.example.ui.theme.KatroMotion
import com.example.ui.theme.LocalKatroDesignSpec

private enum class AppEntryMode { HUB, KATRO_FLASH, KATRO_DROID }

class MainActivity : ComponentActivity() {
    private val viewModel: KatroViewModel by viewModels()
    private val simulatorViewModel: SimulatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
            val env by viewModel.environment.collectAsStateWithLifecycle()
            val simState by simulatorViewModel.state.collectAsStateWithLifecycle()
            val splashBmp by simulatorViewModel.customSplashBitmap.collectAsStateWithLifecycle()
            var entryMode by rememberSaveable { mutableStateOf(AppEntryMode.HUB) }

            KatroFlashTheme(settings = appearanceSettings) {
                when (entryMode) {
                    AppEntryMode.HUB -> KatroHubScreen(
                        rootBadge = if (env.isChecking) "Проверка Root..." else env.rootSolution.badgeLabel(),
                        romSummary = "${simState.activeRom.displayName} • ${simState.activeRecovery.shortName} • ${simState.activeRoot.displayName}",
                        hostBanner = simState.hostNotice.bannerText,
                        onOpenKatroFlash = { entryMode = AppEntryMode.KATRO_FLASH },
                        onOpenKatroDroid = { entryMode = AppEntryMode.KATRO_DROID },
                    )
                    AppEntryMode.KATRO_FLASH -> {
                        BackHandler { entryMode = AppEntryMode.HUB }
                        KatroFlashApp(viewModel = viewModel)
                    }
                    AppEntryMode.KATRO_DROID -> {
                        KatroDroidShell(
                            state = simState,
                            customSplashBitmap = splashBmp,
                            viewModel = simulatorViewModel,
                            onOpenKatroFlash = { entryMode = AppEntryMode.KATRO_FLASH },
                            onExitToHub = { entryMode = AppEntryMode.HUB },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KatroHubScreen(
    rootBadge: String,
    romSummary: String,
    hostBanner: String?,
    onOpenKatroFlash: () -> Unit,
    onOpenKatroDroid: () -> Unit,
) {
    val spec = LocalKatroDesignSpec.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            hostBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Surface(
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Katro",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Katro",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Выберите режим запуска",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Option 1: KatroFlash
            HubModeCard(
                icon = Icons.Rounded.Bolt,
                title = "KatroFlash",
                subtitle = "APK / XAPK установщик, прошивка разделов, модули, super и терминал",
                badge = rootBadge,
                radius = spec.cardRadius,
                onClick = onOpenKatroFlash,
                testTag = "hub_open_katroflash",
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Option 2: KatroDroid
            HubModeCard(
                icon = Icons.Rounded.Android,
                title = "KatroDroid",
                subtitle = "Симулятор Tecno Pova 7 Neo, ROM, TWRP / OrangeFox / PBRP, Root, браузер и Katro AI",
                badge = romSummary,
                radius = spec.cardRadius,
                onClick = onOpenKatroDroid,
                testTag = "hub_open_katrodroid",
            )
        }
    }
}

@Composable
private fun HubModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    radius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(radius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class NavDestination(
    val tab: KatroTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val KatroDestinations = listOf(
    NavDestination(
        tab = KatroTab.APK_XAPK,
        label = "APK / XAPK",
        selectedIcon = Icons.Rounded.Android,
        unselectedIcon = Icons.Outlined.Android,
        testTag = "nav_apk_xapk",
    ),
    NavDestination(
        tab = KatroTab.FLASH,
        label = "Flash",
        selectedIcon = Icons.Rounded.Bolt,
        unselectedIcon = Icons.Outlined.Bolt,
        testTag = "nav_flash",
    ),
    NavDestination(
        tab = KatroTab.SYSTEM_WIPE,
        label = "System & Wipe",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_system_wipe",
    ),
    NavDestination(
        tab = KatroTab.TERMINAL,
        label = "Terminal",
        selectedIcon = Icons.Rounded.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
        testTag = "nav_terminal",
    ),
)

@Composable
private fun KatroFlashApp(viewModel: KatroViewModel) {
    val appearanceSettings by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val env by viewModel.environment.collectAsStateWithLifecycle()
    val installerState by viewModel.installerState.collectAsStateWithLifecycle()
    val flashState by viewModel.flashState.collectAsStateWithLifecycle()
    val systemState by viewModel.systemState.collectAsStateWithLifecycle()
    val terminalState by viewModel.terminalState.collectAsStateWithLifecycle()
    val spec = LocalKatroDesignSpec.current

    var currentTab by rememberSaveable { mutableStateOf(KatroTab.APK_XAPK) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showEasterEggMenu by rememberSaveable { mutableStateOf(false) }
    var catsOnScreen by rememberSaveable { mutableStateOf(false) }
    var showMinesweeper by rememberSaveable { mutableStateOf(false) }

    // Return to start tab on back from secondary tabs
    BackHandler(enabled = !showSettings && currentTab != KatroTab.APK_XAPK) {
        currentTab = KatroTab.APK_XAPK
    }

    AnimatedContent(
        targetState = showSettings,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(KatroMotion.uiSpring(spec.isExpressive)) { it / 3 } + fadeIn()) togetherWith
                    fadeOut()
            } else {
                fadeIn() togetherWith
                    (slideOutHorizontally(KatroMotion.uiSpring(spec.isExpressive)) { it / 3 } + fadeOut())
            }
        },
        label = "settings_transition",
    ) { inSettings ->
        if (inSettings) {
            SettingsScreen(
                settings = appearanceSettings,
                env = env,
                onBack = { showSettings = false },
                onSetThemeMode = viewModel::setThemeMode,
                onSetGeometryStyle = viewModel::setGeometryStyle,
                onSetDynamicColors = viewModel::setDynamicColorsEnabled,
                onSetCustomAccent = viewModel::setCustomAccentArgb,
                onOpenEasterEggMenu = { showEasterEggMenu = true },
            )
        } else {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    KatroTopHeader(
                        env = env,
                        onOpenSettings = { showSettings = true },
                        onRefreshEnvironment = viewModel::refreshEnvironment,
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            KatroDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content",
                        ) { tab ->
                            when (tab) {
                                KatroTab.APK_XAPK -> InstallerScreen(
                                    state = installerState,
                                    isRooted = env.rootSolution.isRooted,
                                    onInstallPackage = viewModel::installPackage,
                                    onForceLaunch = viewModel::forceLaunch,
                                    onSelectApp = viewModel::selectForceLaunchTarget,
                                    onRefreshApps = viewModel::loadInstalledApps,
                                    onClearLogs = viewModel::clearInstallerLogs,
                                )
                                KatroTab.FLASH -> FlashScreen(
                                    state = flashState,
                                    rootSolution = env.rootSolution,
                                    onRescan = viewModel::scanPartitions,
                                    onSelectPartition = viewModel::selectPartition,
                                    onImgPicked = viewModel::onImgSelected,
                                    onBackupClick = viewModel::backupSelectedPartition,
                                    onConfirmFlashImg = viewModel::flashSelectedImg,
                                    onModuleZipPicked = viewModel::installModuleZip,
                                    onClearLogs = viewModel::clearFlashLogs,
                                )
                                KatroTab.SYSTEM_WIPE -> SystemWipeScreen(
                                    state = systemState,
                                    isRooted = env.rootSolution.isRooted,
                                    onSystemFilePicked = viewModel::onSystemFileSelected,
                                    onDsuFilePicked = viewModel::onDsuFileSelected,
                                    onToggleWipeData = viewModel::setWipeDataBeforeFlash,
                                    onOpenRomGsiPreview = viewModel::openRomGsiScriptPreview,
                                    onLaunchDsu = viewModel::launchDsuFlow,
                                    onOpenFactoryResetPreview = viewModel::openFactoryResetPreview,
                                    onOpenSuperReallocatePreview = viewModel::openSuperReallocatePreview,
                                    onRefreshSuper = viewModel::analyzeSuper,
                                    onClearLogs = viewModel::clearSystemLogs,
                                )
                                KatroTab.TERMINAL -> TerminalScreen(
                                    state = terminalState,
                                    isRooted = env.rootSolution.isRooted,
                                    onEnsureStarted = viewModel::ensureTerminalStarted,
                                    onSendCommand = viewModel::sendTerminalCommand,
                                    onInterrupt = viewModel::sendTerminalInterrupt,
                                    onClear = viewModel::clearTerminal,
                                    onHistoryUp = viewModel::stepHistoryUp,
                                    onHistoryDown = viewModel::stepHistoryDown,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Shared Script Preview modal dialog for recovery, super resize, Factory Reset, and DSU fallback
    systemState.scriptPreview?.let { payload ->
        ScriptPreviewDialog(
            payload = payload,
            isRooted = env.rootSolution.isRooted,
            onDismiss = viewModel::dismissScriptPreview,
            onConfirmExecute = viewModel::confirmExecuteScript,
        )
    }

    // Global roaming cats overlay when enabled from Easter egg menu
    CatsScreenOverlay(
        visible = catsOnScreen,
        onDisable = { catsOnScreen = false },
    )

    if (showEasterEggMenu) {
        EasterEggChooserDialog(
            catsEnabled = catsOnScreen,
            onToggleCats = { catsOnScreen = it },
            onOpenMinesweeper = { showMinesweeper = true },
            onDismiss = { showEasterEggMenu = false },
        )
    }

    if (showMinesweeper) {
        MinesweeperDialog(
            onDismiss = { showMinesweeper = false },
        )
    }
}
