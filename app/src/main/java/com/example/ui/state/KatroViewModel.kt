package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceEnvironment
import com.example.core.DevicePartition
import com.example.core.ImgInspection
import com.example.core.InstalledAppItem
import com.example.core.PackageInstallerEngine
import com.example.core.PackageType
import com.example.core.PartitionEngine
import com.example.core.PendingScriptAction
import com.example.core.RootDetector
import com.example.core.ScriptPreviewPayload
import com.example.core.SuTerminalSession
import com.example.core.SuperAnalysis
import com.example.core.SuperAnalyzerEngine
import com.example.data.AppearancePreferences
import com.example.data.AppearanceSettings
import com.example.data.GeometryStyle
import com.example.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KatroTab(val route: String) {
    APK_XAPK("apk_xapk"),
    FLASH("flash"),
    SYSTEM_WIPE("system_wipe"),
    TERMINAL("terminal"),
}

data class InstallerUiState(
    val isInstalling: Boolean = false,
    val selectedType: PackageType? = null,
    val lastResultSuccess: Boolean? = null,
    val lastResultSummary: String = "",
    val logs: List<String> = emptyList(),
    val lastInstalledPackage: String = "",
    val installedApps: List<InstalledAppItem> = emptyList(),
    val isLoadingApps: Boolean = false,
    val forceLaunchFeedback: String = "",
)

data class FlashUiState(
    val isScanning: Boolean = false,
    val partitions: List<DevicePartition> = emptyList(),
    val selectedPartition: DevicePartition? = null,
    val imgInspection: ImgInspection? = null,
    val isBusy: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val logs: List<String> = emptyList(),
)

data class SystemWipeUiState(
    val isAnalyzing: Boolean = false,
    val superAnalysis: SuperAnalysis = SuperAnalysis(),
    val selectedSystemUri: Uri? = null,
    val selectedSystemName: String = "",
    val selectedSystemSizeBytes: Long = 0L,
    val wipeDataBeforeFlash: Boolean = false,
    val spaceVerdict: SuperAnalyzerEngine.SystemSpaceVerdict = SuperAnalyzerEngine.SystemSpaceVerdict.Unknown,
    val scriptPreview: ScriptPreviewPayload? = null,
    val statusMessage: String = "",
    val logs: List<String> = emptyList(),
    val isExecuting: Boolean = false,
)

data class TerminalLine(
    val id: Long,
    val text: String,
    val isError: Boolean = false,
    val isCommand: Boolean = false,
)

data class TerminalUiState(
    val isConnected: Boolean = false,
    val lines: List<TerminalLine> = listOf(
        TerminalLine(1L, "KatroFlash Terminal v1.0", isCommand = false),
        TerminalLine(2L, "Ожидание подключения su...", isCommand = false),
    ),
    val commandHistory: List<String> = emptyList(),
    val historyIndex: Int = -1,
)

class KatroViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = AppearancePreferences(application)

    val appearanceSettings: StateFlow<AppearanceSettings> = prefs.settings

    private val _environment = MutableStateFlow(DeviceEnvironment())
    val environment: StateFlow<DeviceEnvironment> = _environment.asStateFlow()

    private val _installerState = MutableStateFlow(
        InstallerUiState(lastInstalledPackage = prefs.getLastInstalledPackage())
    )
    val installerState: StateFlow<InstallerUiState> = _installerState.asStateFlow()

    private val _flashState = MutableStateFlow(FlashUiState())
    val flashState: StateFlow<FlashUiState> = _flashState.asStateFlow()

    private val _systemState = MutableStateFlow(SystemWipeUiState())
    val systemState: StateFlow<SystemWipeUiState> = _systemState.asStateFlow()

    private val _terminalState = MutableStateFlow(TerminalUiState())
    val terminalState: StateFlow<TerminalUiState> = _terminalState.asStateFlow()

    private var lineCounter = 10L
    private var terminalSession: SuTerminalSession? = null

    init {
        refreshEnvironment()
    }

    // --- Appearance Settings ---
    fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    fun setGeometryStyle(style: GeometryStyle) = prefs.setGeometryStyle(style)
    fun setDynamicColorsEnabled(enabled: Boolean) = prefs.setDynamicColorsEnabled(enabled)
    fun setCustomAccentArgb(argb: Int) = prefs.setCustomAccentArgb(argb)

    // --- Environment Detection ---
    fun refreshEnvironment() {
        viewModelScope.launch {
            _environment.update { it.copy(isChecking = true) }
            val env = RootDetector.detect()
            _environment.value = env
            // Automatically refresh dependent system data when environment is resolved
            scanPartitions()
            analyzeSuper()
            loadInstalledApps()
        }
    }

    // --- Tab 1: APK / XAPK / APKS Installer ---
    fun installPackage(uri: Uri, type: PackageType) {
        if (!_environment.value.rootSolution.isRooted) {
            _installerState.update {
                it.copy(
                    lastResultSuccess = false,
                    lastResultSummary = "Root (su) не обнаружен — установка заблокирована",
                    logs = listOf("Ошибка: для установки через pm необходим активный Root."),
                )
            }
            return
        }
        val context = getApplication<Application>()
        val (displayName, _) = PackageInstallerEngine.queryDisplayNameAndSize(context, uri)
        viewModelScope.launch {
            _installerState.update {
                it.copy(
                    isInstalling = true,
                    selectedType = type,
                    lastResultSuccess = null,
                    lastResultSummary = "Выполняется установка $displayName...",
                    logs = listOf("Старт задачи: $displayName (${type.title})"),
                )
            }
            val outcome = if (type == PackageType.APK) {
                PackageInstallerEngine.installSingleApk(context, uri, displayName) { line ->
                    appendInstallerLog(line)
                }
            } else {
                PackageInstallerEngine.installSplitArchive(context, uri, displayName) { line ->
                    appendInstallerLog(line)
                }
            }
            if (outcome.success && !outcome.detectedPackage.isNullOrBlank()) {
                prefs.setLastInstalledPackage(outcome.detectedPackage)
            }
            _installerState.update {
                it.copy(
                    isInstalling = false,
                    lastResultSuccess = outcome.success,
                    lastResultSummary = outcome.summary,
                    lastInstalledPackage = outcome.detectedPackage?.takeIf { p -> p.isNotBlank() } ?: it.lastInstalledPackage,
                )
            }
            if (outcome.success) loadInstalledApps()
        }
    }

    private fun appendInstallerLog(line: String) {
        _installerState.update { state ->
            state.copy(logs = (state.logs + line).takeLast(120))
        }
    }

    fun clearInstallerLogs() {
        _installerState.update { it.copy(logs = emptyList(), lastResultSummary = "", lastResultSuccess = null) }
    }

    fun loadInstalledApps() {
        val context = getApplication<Application>()
        val rooted = _environment.value.rootSolution.isRooted
        viewModelScope.launch {
            _installerState.update { it.copy(isLoadingApps = true) }
            val apps = PackageInstallerEngine.loadInstalledApps(context, rooted)
            _installerState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun selectForceLaunchTarget(packageName: String) {
        prefs.setLastInstalledPackage(packageName)
        _installerState.update { it.copy(lastInstalledPackage = packageName) }
    }

    fun forceLaunch(packageName: String) {
        if (!_environment.value.rootSolution.isRooted) {
            _installerState.update {
                it.copy(forceLaunchFeedback = "Требуется Root (su) для вызова am start")
            }
            return
        }
        val target = packageName.trim()
        if (target.isBlank()) {
            _installerState.update { it.copy(forceLaunchFeedback = "Сначала выберите приложение") }
            return
        }
        prefs.setLastInstalledPackage(target)
        viewModelScope.launch {
            _installerState.update { it.copy(forceLaunchFeedback = "Запуск $target...") }
            val (ok, msg) = PackageInstallerEngine.forceLaunchPackage(target)
            _installerState.update {
                it.copy(
                    lastInstalledPackage = target,
                    forceLaunchFeedback = msg,
                    logs = (it.logs + "[Force Launch] $msg").takeLast(120),
                    lastResultSuccess = ok,
                )
            }
        }
    }

    // --- Tab 2: Flash & Backups ---
    fun scanPartitions() {
        val env = _environment.value
        viewModelScope.launch {
            _flashState.update { it.copy(isScanning = true) }
            val parts = PartitionEngine.scanPartitions(env.activeSlot, env.rootSolution.isRooted)
            _flashState.update { state ->
                val keptSelection = parts.firstOrNull { it.resolvedName == state.selectedPartition?.resolvedName }
                    ?: parts.firstOrNull()
                state.copy(
                    isScanning = false,
                    partitions = parts,
                    selectedPartition = keptSelection,
                )
            }
        }
    }

    fun selectPartition(partition: DevicePartition) {
        _flashState.update { it.copy(selectedPartition = partition, imgInspection = null, statusMessage = "") }
    }

    fun onImgSelected(uri: Uri) {
        val partition = _flashState.value.selectedPartition ?: return
        val context = getApplication<Application>()
        viewModelScope.launch {
            val inspection = PartitionEngine.inspectImg(context, uri, partition)
            _flashState.update {
                it.copy(
                    imgInspection = inspection,
                    statusMessage = inspection.validationNote,
                    logs = (it.logs + "[IMG] ${inspection.displayName} (${inspection.sizeBytes} байт) — ${inspection.validationNote}").takeLast(120),
                )
            }
        }
    }

    fun backupSelectedPartition() {
        val partition = _flashState.value.selectedPartition ?: return
        if (!_environment.value.rootSolution.isRooted) return
        viewModelScope.launch {
            _flashState.update { it.copy(isBusy = true, progress = 0.3f, statusMessage = "Дамп ${partition.resolvedName}...") }
            val (ok, msg) = PartitionEngine.dumpPartition(partition, _environment.value.activeSlot) { line ->
                appendFlashLog(line)
            }
            _flashState.update { it.copy(isBusy = false, progress = if (ok) 1f else 0f, statusMessage = msg) }
        }
    }

    fun flashSelectedImg() {
        val partition = _flashState.value.selectedPartition ?: return
        val inspection = _flashState.value.imgInspection ?: return
        if (inspection.exceedsPartition || !_environment.value.rootSolution.isRooted) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _flashState.update { it.copy(isBusy = true, progress = 0.05f, statusMessage = "Прошивка ${partition.resolvedName}...") }
            val (ok, msg) = PartitionEngine.flashPartitionImg(
                context = context,
                inspection = inspection,
                partition = partition,
                onProgress = { p -> _flashState.update { it.copy(progress = p) } },
                onLog = { line -> appendFlashLog(line) },
            )
            _flashState.update { it.copy(isBusy = false, statusMessage = msg) }
        }
    }

    fun installModuleZip(uri: Uri) {
        val rootSol = _environment.value.rootSolution
        if (!rootSol.isRooted) return
        val context = getApplication<Application>()
        viewModelScope.launch {
            _flashState.update { it.copy(isBusy = true, progress = 0.25f, statusMessage = "Установка Root-модуля...") }
            val (ok, msg) = PartitionEngine.installRootModule(context, uri, rootSol) { line ->
                appendFlashLog(line)
            }
            _flashState.update { it.copy(isBusy = false, progress = if (ok) 1f else 0f, statusMessage = msg) }
        }
    }

    private fun appendFlashLog(line: String) {
        _flashState.update { it.copy(logs = (it.logs + line).takeLast(120)) }
    }

    fun clearFlashLogs() {
        _flashState.update { it.copy(logs = emptyList(), statusMessage = "", progress = 0f) }
    }

    // --- Tab 3: System & Wipe + Super Manager ---
    fun analyzeSuper() {
        val rooted = _environment.value.rootSolution.isRooted
        viewModelScope.launch {
            _systemState.update { it.copy(isAnalyzing = true) }
            val analysis = SuperAnalyzerEngine.analyze(rooted)
            _systemState.update { state ->
                val verdict = SuperAnalyzerEngine.evaluateSystemImage(analysis, state.selectedSystemSizeBytes)
                state.copy(
                    isAnalyzing = false,
                    superAnalysis = analysis,
                    spaceVerdict = verdict,
                )
            }
        }
    }

    fun onSystemFileSelected(uri: Uri) {
        val context = getApplication<Application>()
        val (name, size) = PackageInstallerEngine.queryDisplayNameAndSize(context, uri)
        _systemState.update { state ->
            val verdict = SuperAnalyzerEngine.evaluateSystemImage(state.superAnalysis, size)
            state.copy(
                selectedSystemUri = uri,
                selectedSystemName = name,
                selectedSystemSizeBytes = size,
                spaceVerdict = verdict,
                statusMessage = "Выбран файл: $name (${SuperAnalyzerEngine.formatMb(size)})",
            )
        }
    }

    fun setWipeDataBeforeFlash(wipe: Boolean) {
        _systemState.update { it.copy(wipeDataBeforeFlash = wipe) }
    }

    fun openRomGsiScriptPreview() {
        val state = _systemState.value
        if (state.selectedSystemName.isBlank()) {
            _systemState.update { it.copy(statusMessage = "Сначала выберите .zip или system.img") }
            return
        }
        val isImg = state.selectedSystemName.endsWith(".img", ignoreCase = true)
        val preview = SuperAnalyzerEngine.buildOpenRecoveryScriptPreview(
            fileName = state.selectedSystemName,
            isSystemImg = isImg,
            wipeData = state.wipeDataBeforeFlash,
        )
        _systemState.update { it.copy(scriptPreview = preview) }
    }

    fun openSuperReallocatePreview() {
        val state = _systemState.value
        val extraNeeded = when (val v = state.spaceVerdict) {
            is SuperAnalyzerEngine.SystemSpaceVerdict.NeedsReallocation -> v.extraBytesNeeded
            else -> state.superAnalysis.slotAFreeBytes / 2L
        }
        val preview = SuperAnalyzerEngine.buildReallocateScriptPreview(state.superAnalysis, extraNeeded)
        _systemState.update { it.copy(scriptPreview = preview) }
    }

    fun openFactoryResetPreview() {
        _systemState.update { it.copy(scriptPreview = SuperAnalyzerEngine.buildFactoryResetPreview()) }
    }

    fun onDsuFileSelected(uri: Uri) {
        onSystemFileSelected(uri)
        launchDsuWithUri(uri)
    }

    fun launchDsuFlow() {
        val state = _systemState.value
        val uri = state.selectedSystemUri
        if (uri == null) {
            _systemState.update {
                it.copy(statusMessage = "Выберите образ system.img для запуска через DSU")
            }
            return
        }
        launchDsuWithUri(uri)
    }

    private fun launchDsuWithUri(uri: Uri) {
        val state = _systemState.value
        val context = getApplication<Application>()
        val (name, size) = PackageInstallerEngine.queryDisplayNameAndSize(context, uri)
        val effectiveName = name.ifBlank { state.selectedSystemName }
        val effectiveSize = if (size > 0L) size else state.selectedSystemSizeBytes

        if (effectiveName.endsWith(".zip", ignoreCase = true) && !effectiveName.endsWith(".img.zip", ignoreCase = true)) {
            val msg = "DSU работает только с system.img (или .gz), а не с recovery .zip"
            _systemState.update { it.copy(statusMessage = msg, logs = (it.logs + msg).takeLast(120)) }
            return
        }

        val started = SuperAnalyzerEngine.launchDsuIntent(context, uri, effectiveSize)
        if (started) {
            val msg = "Intent отправлен в com.android.dynsystem (DSU): $effectiveName"
            _systemState.update { it.copy(statusMessage = msg, logs = (it.logs + msg).takeLast(120)) }
        } else {
            // Fallback to previewing root command if direct Intent is blocked by OS
            val preview = SuperAnalyzerEngine.buildDsuRootCommand(uri.toString(), effectiveSize)
            _systemState.update {
                it.copy(
                    scriptPreview = preview,
                    statusMessage = "Прямой запуск DSU недоступен — открыт предпросмотр Root-команды",
                )
            }
        }
    }

    fun dismissScriptPreview() {
        _systemState.update { it.copy(scriptPreview = null) }
    }

    fun confirmExecuteScript() {
        val payload = _systemState.value.scriptPreview ?: return
        _systemState.update { it.copy(scriptPreview = null, isExecuting = true, statusMessage = "Выполнение сценария...") }
        viewModelScope.launch {
            val (ok, msg) = SuperAnalyzerEngine.executeScript(payload.scriptContent) { line ->
                _systemState.update { s -> s.copy(logs = (s.logs + line).takeLast(120)) }
            }
            _systemState.update {
                it.copy(
                    isExecuting = false,
                    statusMessage = when (payload.actionType) {
                        PendingScriptAction.OPEN_RECOVERY_SCRIPT -> if (ok) "OpenRecoveryScript записан" else msg
                        PendingScriptAction.SUPER_REALLOCATE_SCRIPT -> if (ok) "Скрипт fastbootd подготовлен" else msg
                        PendingScriptAction.FACTORY_RESET -> if (ok) "Команда Factory Reset отправлена" else msg
                        PendingScriptAction.DSU_ROOT_COMMAND -> if (ok) "Команда DSU выполнена" else msg
                    },
                )
            }
        }
    }

    fun clearSystemLogs() {
        _systemState.update { it.copy(logs = emptyList(), statusMessage = "") }
    }

    // --- Tab 4: Persistent Root Terminal ---
    fun ensureTerminalStarted() {
        if (terminalSession?.isRunning == true) return
        if (!_environment.value.rootSolution.isRooted) {
            _terminalState.update {
                it.copy(
                    isConnected = false,
                    lines = listOf(
                        TerminalLine(nextLineId(), "KatroFlash Terminal v1.0"),
                        TerminalLine(nextLineId(), "Root (su) не обнаружен. Терминал находится в режиме ожидания.", isError = true),
                    ),
                )
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (terminalSession == null) {
                terminalSession = SuTerminalSession(
                    onOutput = { line, isErr -> appendTerminalLine(line, isError = isErr) },
                    onStateChange = { connected, _ ->
                        _terminalState.update { it.copy(isConnected = connected) }
                    },
                )
            }
            _terminalState.update {
                it.copy(
                    lines = listOf(
                        TerminalLine(nextLineId(), "KatroFlash Terminal v1.0"),
                        TerminalLine(nextLineId(), "$ su", isCommand = true),
                    ),
                )
            }
            terminalSession?.start()
        }
    }

    fun sendTerminalCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        if (cmd == "clear") {
            _terminalState.update { it.copy(lines = emptyList()) }
            return
        }
        appendTerminalLine("# $cmd", isCommand = true)
        _terminalState.update { state ->
            val updatedHistory = (listOf(cmd) + state.commandHistory.filterNot { it == cmd }).take(40)
            state.copy(commandHistory = updatedHistory, historyIndex = -1)
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (terminalSession?.isRunning != true) {
                appendTerminalLine("Сессия su не активна. Проверьте Root-права.", isError = true)
            } else {
                terminalSession?.sendCommand(cmd)
            }
        }
    }

    fun sendTerminalInterrupt() {
        viewModelScope.launch(Dispatchers.IO) {
            terminalSession?.sendInterrupt()
        }
    }

    fun clearTerminal() {
        _terminalState.update { it.copy(lines = listOf(TerminalLine(nextLineId(), "KatroFlash Terminal v1.0"))) }
    }

    fun stepHistoryUp(): String? {
        val state = _terminalState.value
        if (state.commandHistory.isEmpty()) return null
        val nextIdx = (state.historyIndex + 1).coerceAtMost(state.commandHistory.lastIndex)
        _terminalState.update { it.copy(historyIndex = nextIdx) }
        return state.commandHistory[nextIdx]
    }

    fun stepHistoryDown(): String {
        val state = _terminalState.value
        if (state.historyIndex <= 0) {
            _terminalState.update { it.copy(historyIndex = -1) }
            return ""
        }
        val nextIdx = state.historyIndex - 1
        _terminalState.update { it.copy(historyIndex = nextIdx) }
        return state.commandHistory[nextIdx]
    }

    private fun appendTerminalLine(text: String, isError: Boolean = false, isCommand: Boolean = false) {
        _terminalState.update { state ->
            val newLines = (state.lines + TerminalLine(nextLineId(), text, isError, isCommand)).takeLast(400)
            state.copy(lines = newLines)
        }
    }

    private fun nextLineId(): Long {
        lineCounter += 1L
        return lineCounter
    }

    override fun onCleared() {
        terminalSession?.stop()
        super.onCleared()
    }
}
