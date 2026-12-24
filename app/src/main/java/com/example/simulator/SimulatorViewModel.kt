package com.example.simulator

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

data class HostRingtoneInfo(
    val title: String,
    val uriString: String,
)

data class HostRamInfo(
    val usedMb: Long = 0L,
    val totalMb: Long = 0L,
    val freeMb: Long = 0L,
)

data class SimulatorUiState(
    val activeRom: SimRom = SimRom.EVOLUTION_X,
    val activeRecovery: SimRecovery = SimRecovery.ORANGE_FOX,
    val activeRoot: SimRoot = SimRoot.KERNELSU_NEXT,
    val evolver: EvolverSettings = EvolverSettings(),
    val optimization: OptimizationSettings = OptimizationSettings(),
    val sounds: SoundSettings = SoundSettings(),
    val customSplashPath: String? = null,
    val customLogoInfo: String = "Стоковый экран Tecno Pova 7 Neo",
    val customSystemImage: CustomSystemImageInfo? = null,
    val importedApps: List<ImportedAppEntry> = emptyList(),
    val hostRingtones: List<HostRingtoneInfo> = emptyList(),
    val hostRam: HostRamInfo = HostRamInfo(),
    val hostNotice: HostDeviceNotice = HostDeviceDetector.detect(),
    val currentApp: SimAppId = SimAppId.HOME,
    val inRecovery: Boolean = false,
    val inFastboot: Boolean = false,
    val bootRequest: BootRequest? = null,
    val recoveryLogs: List<String> = listOf("Recovery готов. Выберите действие."),
    val otaStatus: String = "Доступно обновление: безопасность 2026-12",
    val otaProgress: Float = 0f,
    val otaDownloading: Boolean = false,
    val toastMessage: String? = null,
    val browserStartUrl: String = "https://www.google.com",
    val katroAiUrl: String = "https://www.google.com/ai",
)

class SimulatorViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("katrodroid_prefs", Context.MODE_PRIVATE)
    private var mediaPlayer: MediaPlayer? = null
    private var bootCounter = 1L

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<SimulatorUiState> = _state.asStateFlow()

    val customSplashBitmap: StateFlow<Bitmap?>
        get() = _customSplashBitmap.asStateFlow()
    private val _customSplashBitmap = MutableStateFlow<Bitmap?>(null)

    init {
        refreshHostRam()
        loadHostRingtones()
        reloadCustomSplashBitmap()
    }

    private fun loadInitialState(): SimulatorUiState {
        val rom = SimRom.fromId(prefs.getString("active_rom", SimRom.EVOLUTION_X.id))
        val rec = SimRecovery.fromId(prefs.getString("active_recovery", SimRecovery.ORANGE_FOX.id))
        val root = SimRoot.fromId(prefs.getString("active_root", SimRoot.KERNELSU_NEXT.id))
        val splashPath = prefs.getString("custom_splash_path", null)?.takeIf { File(it).exists() }
        val logoInfo = prefs.getString("custom_logo_info", "Стоковый экран Tecno Pova 7 Neo") ?: "Стоковый экран Tecno Pova 7 Neo"
        val ringName = prefs.getString("sound_ring_name", "Системный рингтон (по умолчанию)") ?: "Системный рингтон"
        val ringUri = prefs.getString("sound_ring_uri", "") ?: ""
        val imported = readImportedApps()
        val savedSysImg = prefs.getString("custom_sys_img_name", null)?.let { imgName ->
            CustomSystemImageInfo(
                fileName = imgName,
                sizeBytes = prefs.getLong("custom_sys_img_size", 0L),
                formatLabel = prefs.getString("custom_sys_img_fmt", "Raw Partition Image") ?: "Raw Partition Image",
                isValidImage = prefs.getBoolean("custom_sys_img_valid", true),
            )
        }
        val savedAiUrl = prefs.getString("katro_ai_url", "https://www.google.com/ai") ?: "https://www.google.com/ai"
        val savedBrowserUrl = prefs.getString("browser_start_url", "https://www.google.com") ?: "https://www.google.com"
        val savedOtaStatus = prefs.getString("ota_status", "Доступно обновление: безопасность 2026-12") ?: "Доступно обновление: безопасность 2026-12"
        val savedOtaProgress = prefs.getFloat("ota_progress", 0f)

        return SimulatorUiState(
            activeRom = rom,
            activeRecovery = rec,
            activeRoot = root,
            evolver = EvolverSettings(
                clockCentered = prefs.getBoolean("ev_clock_center", false),
                showSeconds = prefs.getBoolean("ev_seconds", false),
                showNetworkTraffic = prefs.getBoolean("ev_traffic", true),
                batteryStylePercentOnly = prefs.getBoolean("ev_battery_text", false),
                quickSettingsBlur = prefs.getBoolean("ev_blur", true),
                doubleTapToSleep = prefs.getBoolean("ev_dt2s", true),
                forceHighRefresh = prefs.getBoolean("ev_hr", true),
                customAccentArgb = prefs.getLong("ev_accent", rom.accentHex),
            ),
            optimization = OptimizationSettings(
                reducedAnimations = prefs.getBoolean("opt_reduced_anim", false),
                limitBootParticles = prefs.getBoolean("opt_limit_particles", false),
                targetRefreshHz = prefs.getInt("opt_hz", 120),
                cacheCleanedCount = prefs.getInt("opt_cache_count", 0),
            ),
            sounds = SoundSettings(
                bootSoundEnabled = prefs.getBoolean("snd_boot", true),
                uiClickEnabled = prefs.getBoolean("snd_click", true),
                ringtoneName = ringName,
                ringtoneUri = ringUri,
                volume = prefs.getFloat("snd_vol", 0.8f),
            ),
            customSplashPath = splashPath,
            customLogoInfo = logoInfo,
            customSystemImage = savedSysImg,
            importedApps = imported,
            otaStatus = savedOtaStatus,
            otaProgress = savedOtaProgress,
            browserStartUrl = savedBrowserUrl,
            katroAiUrl = savedAiUrl,
            bootRequest = BootRequest(
                rom = rom,
                targetAfterBoot = BootTarget.HOME,
                customSplashPath = splashPath,
                rebootId = bootCounter,
            ),
        )
    }

    // --- Navigation & Boot Flow ---
    fun openApp(app: SimAppId) {
        if (app == SimAppId.EVOLVER && !_state.value.activeRom.hasEvolver) {
            showToast("Evolver доступен только на прошивке EvolutionX")
            return
        }
        _state.update { it.copy(currentApp = app) }
    }

    fun openBrowserUrl(url: String) {
        prefs.edit { putString("browser_start_url", url) }
        _state.update { it.copy(browserStartUrl = url, currentApp = SimAppId.BROWSER) }
    }

    fun setKatroAiUrl(url: String) {
        prefs.edit { putString("katro_ai_url", url) }
        _state.update { it.copy(katroAiUrl = url) }
    }

    fun goHome() {
        _state.update { it.copy(currentApp = SimAppId.HOME, inRecovery = false, inFastboot = false) }
    }

    fun onBootAnimationFinished() {
        val req = _state.value.bootRequest ?: return
        _state.update { state ->
            when (req.targetAfterBoot) {
                BootTarget.HOME -> state.copy(bootRequest = null, inRecovery = false, inFastboot = false, currentApp = SimAppId.HOME)
                BootTarget.RECOVERY -> state.copy(bootRequest = null, inRecovery = true, inFastboot = false)
                BootTarget.FASTBOOT -> state.copy(bootRequest = null, inRecovery = false, inFastboot = true)
            }
        }
    }

    fun rebootTo(target: BootTarget, romOverride: SimRom? = null) {
        bootCounter += 1L
        val rom = romOverride ?: _state.value.activeRom
        _state.update {
            it.copy(
                activeRom = rom,
                inRecovery = false,
                inFastboot = false,
                bootRequest = BootRequest(
                    rom = rom,
                    targetAfterBoot = target,
                    customSplashPath = it.customSplashPath,
                    rebootId = bootCounter,
                ),
            )
        }
    }

    // --- Recovery & ROM Flashing ---
    fun selectRecovery(recovery: SimRecovery) {
        prefs.edit { putString("active_recovery", recovery.id) }
        _state.update {
            it.copy(
                activeRecovery = recovery,
                recoveryLogs = (it.recoveryLogs + "Активное рекавери переключено на ${recovery.shortName} ${recovery.version}").takeLast(50),
            )
        }
    }

    fun flashRom(rom: SimRom, wipeData: Boolean = false) {
        prefs.edit { putString("active_rom", rom.id) }
        val logItems = buildList {
            if (wipeData) {
                add("Formatting /data, /cache, /dalvik-cache...")
                add("Wipe completed successfully.")
            }
            add("Flashing ${rom.displayName} (${rom.version})...")
            add("Extracting system, vendor, product...")
            add("Patching boot.img for Tecno Pova 7 Neo...")
            add("Done! Ready to reboot into ${rom.displayName}.")
        }
        _state.update {
            it.copy(
                activeRom = rom,
                recoveryLogs = (it.recoveryLogs + logItems).takeLast(50),
            )
        }
        showToast("${rom.displayName} прошита!")
    }

    fun flashRoot(root: SimRoot) {
        prefs.edit { putString("active_root", root.id) }
        val msg = if (root == SimRoot.NONE) {
            "Root удалён из виртуальной системы."
        } else {
            "Установлен ${root.displayName} ${root.version} (boot/init_boot patched)."
        }
        _state.update {
            it.copy(
                activeRoot = root,
                recoveryLogs = (it.recoveryLogs + msg).takeLast(50),
            )
        }
        showToast(msg)
    }

    fun wipePartitions(label: String) {
        _state.update {
            it.copy(
                recoveryLogs = (it.recoveryLogs + listOf(
                    "Wiping $label...",
                    "Done in 0.4s.",
                )).takeLast(50),
            )
        }
        showToast("$label очищен")
    }

    fun appendRecoveryLog(line: String) {
        _state.update { it.copy(recoveryLogs = (it.recoveryLogs + line).takeLast(50)) }
    }

    fun clearRecoveryLog() {
        _state.update { it.copy(recoveryLogs = listOf("Журнал очищен.")) }
    }

    // --- Real system.img Import & Header Inspection ---
    fun importSystemImage(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val (name, reportedSize) = queryNameAndSize(context, uri)
            val header = ByteArray(4096)
            var readCount = 0
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    readCount = input.read(header)
                }
            } catch (_: Exception) {
            }

            val isSparse = readCount >= 4 &&
                ByteBuffer.wrap(header, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int == 0xED26FF3A.toInt()
            val isExt4 = readCount >= 1082 &&
                ByteBuffer.wrap(header, 1080, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF == 0xEF53
            val formatLabel = when {
                isSparse -> "Android Sparse Image"
                isExt4 -> "EXT4 Raw System Image"
                name.endsWith(".img", ignoreCase = true) -> "Raw Partition Image"
                else -> "Неизвестный формат"
            }

            val info = CustomSystemImageInfo(
                fileName = name,
                sizeBytes = reportedSize.coerceAtLeast(readCount.toLong()),
                formatLabel = formatLabel,
                isValidImage = isSparse || isExt4 || name.endsWith(".img", ignoreCase = true),
            )

            prefs.edit {
                putString("active_rom", SimRom.CUSTOM_SYSTEM_IMG.id)
                putString("custom_sys_img_name", info.fileName)
                putLong("custom_sys_img_size", info.sizeBytes)
                putString("custom_sys_img_fmt", info.formatLabel)
                putBoolean("custom_sys_img_valid", info.isValidImage)
            }
            _state.update {
                it.copy(
                    customSystemImage = info,
                    activeRom = SimRom.CUSTOM_SYSTEM_IMG,
                    recoveryLogs = (it.recoveryLogs + listOf(
                        "Импортирован system.img: $name",
                        "Формат: $formatLabel (${formatMb(info.sizeBytes)})",
                        "Смонтирован как активный образ в симуляторе!",
                    )).takeLast(50),
                )
            }
            showToast("system.img загружен: $formatLabel")
        }
    }

    // --- Real logo.img / Custom Boot Splash Uploader ---
    fun importCustomLogoOrSplash(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val (name, _) = queryNameAndSize(context, uri)
            val outFile = File(context.filesDir, "custom_boot_splash.png")
            val extracted = extractImageFromUriOrLogoImg(context, uri, outFile)
            if (extracted != null) {
                prefs.edit {
                    putString("custom_splash_path", outFile.absolutePath)
                    putString("custom_logo_info", "Свой экран: $name")
                }
                _customSplashBitmap.value = extracted
                _state.update {
                    it.copy(
                        customSplashPath = outFile.absolutePath,
                        customLogoInfo = "Свой экран: $name",
                        recoveryLogs = (it.recoveryLogs + "Загружен кастомный лого/boot screen: $name").takeLast(50),
                    )
                }
                showToast("Экран загрузки обновлён ($name)")
            } else {
                showToast("Не удалось извлечь картинку из $name (выберите PNG/JPG или logo.img с JPEG/PNG)")
            }
        }
    }

    fun resetCustomLogo() {
        val path = _state.value.customSplashPath
        if (path != null) File(path).delete()
        prefs.edit {
            remove("custom_splash_path")
            putString("custom_logo_info", "Стоковый экран Tecno Pova 7 Neo")
        }
        _customSplashBitmap.value = null
        _state.update {
            it.copy(
                customSplashPath = null,
                customLogoInfo = "Стоковый экран Tecno Pova 7 Neo",
            )
        }
        showToast("Восстановлен стоковый логотип")
    }

    private fun reloadCustomSplashBitmap() {
        val path = _state.value.customSplashPath ?: return
        if (File(path).exists()) {
            _customSplashBitmap.value = BitmapFactory.decodeFile(path)
        }
    }

    private fun extractImageFromUriOrLogoImg(context: Context, uri: Uri, dest: File): Bitmap? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            // Direct image decode first (PNG/JPG/WebP from Photo Picker)
            val direct = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (direct != null) {
                FileOutputStream(dest).use { out -> direct.compress(Bitmap.CompressFormat.PNG, 95, out) }
                return direct
            }
            // Search embedded JPEG (FF D8 FF) or PNG (89 50 4E 47) inside logo.img
            val pngOffset = findSequence(bytes, byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            if (pngOffset >= 0) {
                val bmp = BitmapFactory.decodeByteArray(bytes, pngOffset, bytes.size - pngOffset)
                if (bmp != null) {
                    FileOutputStream(dest).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
                    return bmp
                }
            }
            val jpgOffset = findSequence(bytes, byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
            if (jpgOffset >= 0) {
                val bmp = BitmapFactory.decodeByteArray(bytes, jpgOffset, bytes.size - jpgOffset)
                if (bmp != null) {
                    FileOutputStream(dest).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
                    return bmp
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun findSequence(data: ByteArray, pattern: ByteArray): Int {
        val limit = (data.size - pattern.size).coerceAtMost(2 * 1024 * 1024)
        for (i in 0..limit) {
            var matched = true
            for (j in pattern.indices) {
                if (data[i + j] != pattern[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return i
        }
        return -1
    }

    // --- Real APK & Honest IPA Inspector ---
    fun importApkOrIpa(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val (name, size) = queryNameAndSize(context, uri)
            val lower = name.lowercase()
            when {
                lower.endsWith(".ipa") -> {
                    val info = inspectIpaArchive(context, uri, name, size)
                    addImportedApp(info)
                    showToast("IPA разобран: ${info.name} (iOS не запускается нативно на Android)")
                }
                lower.endsWith(".apk") -> {
                    val info = cacheAndInspectApk(context, uri, name, size)
                    addImportedApp(info)
                    showToast("APK добавлен: ${info.name}")
                }
                else -> {
                    showToast("Выберите файл .apk или .ipa")
                }
            }
        }
    }

    private fun cacheAndInspectApk(context: Context, uri: Uri, name: String, reportedSize: Long): ImportedAppEntry {
        val dir = File(context.cacheDir, "sim_apks").apply { mkdirs() }
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dest = File(dir, safeName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { out -> input.copyTo(out) }
        }
        val pm = context.packageManager
        val archiveInfo = try {
            pm.getPackageArchiveInfo(dest.absolutePath, 0)
        } catch (_: Exception) {
            null
        }
        val label = archiveInfo?.applicationInfo?.let { appInfo ->
            appInfo.sourceDir = dest.absolutePath
            appInfo.publicSourceDir = dest.absolutePath
            try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                name.removeSuffix(".apk")
            }
        } ?: name.removeSuffix(".apk")
        val pkg = archiveInfo?.packageName ?: "unknown.apk"
        val ver = archiveInfo?.versionName ?: "1.0"
        return ImportedAppEntry(
            id = "apk_${pkg}_${System.currentTimeMillis()}",
            name = label,
            packageOrBundleId = pkg,
            version = ver,
            sizeLabel = formatMb(if (reportedSize > 0) reportedSize else dest.length()),
            kind = ImportedAppKind.APK,
            localCachePath = dest.absolutePath,
            extraNote = "Реальный Android APK (готов к установке)",
        )
    }

    private fun inspectIpaArchive(context: Context, uri: Uri, name: String, size: Long): ImportedAppEntry {
        var bundleName = name.removeSuffix(".ipa")
        var bundleId = "ios.bundle.unknown"
        var version = "1.0"
        var execInfo = "iOS Mach-O"
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val eName = entry.name
                        if (eName.startsWith("Payload/") && eName.endsWith(".app/Info.plist")) {
                            val appFolder = eName.substringAfter("Payload/").substringBefore(".app/")
                            if (appFolder.isNotBlank()) bundleName = appFolder
                            val plistBytes = zis.readBytes()
                            val text = String(plistBytes, Charsets.UTF_8)
                            Regex("""<key>CFBundleDisplayName</key>\s*<string>([^<]+)</string>""").find(text)?.let {
                                bundleName = it.groupValues[1]
                            }
                            Regex("""<key>CFBundleIdentifier</key>\s*<string>([^<]+)</string>""").find(text)?.let {
                                bundleId = it.groupValues[1]
                            }
                            Regex("""<key>CFBundleShortVersionString</key>\s*<string>([^<]+)</string>""").find(text)?.let {
                                version = it.groupValues[1]
                            }
                            if (plistBytes.size > 4 && String(plistBytes, 0, 6, Charsets.US_ASCII).startsWith("bplist")) {
                                execInfo = "Binary Info.plist (iOS ARM64)"
                            }
                            break
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
        } catch (_: Exception) {
        }
        return ImportedAppEntry(
            id = "ipa_${System.currentTimeMillis()}",
            name = bundleName,
            packageOrBundleId = bundleId,
            version = version,
            sizeLabel = formatMb(size),
            kind = ImportedAppKind.IPA_PREVIEW,
            extraNote = "$execInfo • Нативный запуск iOS .ipa на Android не поддерживается (режим инспектора)",
        )
    }

    fun installApkOnHost(entry: ImportedAppEntry) {
        val context = getApplication<Application>()
        val file = File(entry.localCachePath)
        if (!file.exists()) {
            showToast("Файл APK не найден в кэше")
            return
        }
        try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            showToast("Не удалось открыть установщик: ${e.message}")
        }
    }

    fun portHostApp(packageName: String, label: String) {
        val entry = ImportedAppEntry(
            id = "host_$packageName",
            name = label,
            packageOrBundleId = packageName,
            version = "Host",
            sizeLabel = "Порт",
            kind = ImportedAppKind.HOST_PORT,
            extraNote = "Портировано с вашего телефона",
        )
        addImportedApp(entry)
        showToast("«$label» добавлено на экран KatroDroid")
    }

    fun launchPortedHostApp(packageName: String) {
        val context = getApplication<Application>()
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        } else {
            showToast("Не удалось запустить $packageName")
        }
    }

    fun removeImportedApp(id: String) {
        val updated = _state.value.importedApps.filterNot { it.id == id }
        saveImportedApps(updated)
        _state.update { it.copy(importedApps = updated) }
    }

    private fun addImportedApp(entry: ImportedAppEntry) {
        val updated = (listOf(entry) + _state.value.importedApps.filterNot { it.packageOrBundleId == entry.packageOrBundleId && it.kind == entry.kind }).take(24)
        saveImportedApps(updated)
        _state.update { it.copy(importedApps = updated) }
    }

    private fun readImportedApps(): List<ImportedAppEntry> {
        val raw = prefs.getString("imported_apps_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ImportedAppEntry(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    packageOrBundleId = obj.optString("pkg"),
                    version = obj.optString("ver"),
                    sizeLabel = obj.optString("size"),
                    kind = runCatching { ImportedAppKind.valueOf(obj.optString("kind")) }.getOrDefault(ImportedAppKind.APK),
                    localCachePath = obj.optString("path"),
                    extraNote = obj.optString("note"),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveImportedApps(items: List<ImportedAppEntry>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("pkg", item.packageOrBundleId)
                    put("ver", item.version)
                    put("size", item.sizeLabel)
                    put("kind", item.kind.name)
                    put("path", item.localCachePath)
                    put("note", item.extraNote)
                }
            )
        }
        prefs.edit { putString("imported_apps_json", arr.toString()) }
    }

    // --- Evolver Settings (EvolutionX exclusive) ---
    fun updateEvolver(transform: (EvolverSettings) -> EvolverSettings) {
        val next = transform(_state.value.evolver)
        prefs.edit {
            putBoolean("ev_clock_center", next.clockCentered)
            putBoolean("ev_seconds", next.showSeconds)
            putBoolean("ev_traffic", next.showNetworkTraffic)
            putBoolean("ev_battery_text", next.batteryStylePercentOnly)
            putBoolean("ev_blur", next.quickSettingsBlur)
            putBoolean("ev_dt2s", next.doubleTapToSleep)
            putBoolean("ev_hr", next.forceHighRefresh)
            putLong("ev_accent", next.customAccentArgb)
        }
        _state.update { it.copy(evolver = next) }
    }

    // --- Optimization Mode ---
    fun updateOptimization(transform: (OptimizationSettings) -> OptimizationSettings) {
        val next = transform(_state.value.optimization)
        prefs.edit {
            putBoolean("opt_reduced_anim", next.reducedAnimations)
            putBoolean("opt_limit_particles", next.limitBootParticles)
            putInt("opt_hz", next.targetRefreshHz)
            putInt("opt_cache_count", next.cacheCleanedCount)
        }
        _state.update { it.copy(optimization = next) }
    }

    fun cleanEmulatorCache() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile && !it.path.contains("sim_apks") }.sumOf { it.length() }
            context.cacheDir.listFiles()?.forEach { f ->
                if (f.name != "sim_apks") f.deleteRecursively()
            }
            val cleanedCount = _state.value.optimization.cacheCleanedCount + 1
            prefs.edit { putInt("opt_cache_count", cleanedCount) }
            refreshHostRam()
            _state.update { it.copy(optimization = it.optimization.copy(cacheCleanedCount = cleanedCount)) }
            showToast("Кэш очищен: освобождено ${formatMb(cacheBytes)}")
        }
    }

    fun refreshHostRam() {
        val am = getApplication<Application>().getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val total = memInfo.totalMem / (1024L * 1024L)
        val free = memInfo.availMem / (1024L * 1024L)
        _state.update { it.copy(hostRam = HostRamInfo(usedMb = (total - free).coerceAtLeast(0L), totalMb = total, freeMb = free)) }
    }

    // --- Real Sounds Porting & Playback ---
    fun loadHostRingtones() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<HostRingtoneInfo>()
            try {
                val mgr = RingtoneManager(context)
                mgr.setType(RingtoneManager.TYPE_RINGTONE or RingtoneManager.TYPE_NOTIFICATION)
                mgr.cursor?.use { cursor ->
                    while (cursor.moveToNext() && list.size < 25) {
                        val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: "Звук"
                        val uri = mgr.getRingtoneUri(cursor.position)?.toString() ?: continue
                        list.add(HostRingtoneInfo(title, uri))
                    }
                }
            } catch (_: Exception) {
            }
            _state.update { it.copy(hostRingtones = list) }
        }
    }

    fun selectSound(title: String, uriString: String) {
        prefs.edit {
            putString("sound_ring_name", title)
            putString("sound_ring_uri", uriString)
        }
        _state.update { it.copy(sounds = it.sounds.copy(ringtoneName = title, ringtoneUri = uriString)) }
        playSoundPreview(uriString)
    }

    fun importCustomAudioFile(uri: Uri) {
        val (name, _) = queryNameAndSize(getApplication(), uri)
        selectSound(name, uri.toString())
        showToast("Звук импортирован: $name")
    }

    fun updateSoundVolume(vol: Float) {
        prefs.edit { putFloat("snd_vol", vol) }
        _state.update { it.copy(sounds = it.sounds.copy(volume = vol)) }
    }

    fun toggleBootSound(enabled: Boolean) {
        prefs.edit { putBoolean("snd_boot", enabled) }
        _state.update { it.copy(sounds = it.sounds.copy(bootSoundEnabled = enabled)) }
    }

    fun playSoundPreview(uriString: String) {
        if (uriString.isBlank()) return
        val context = getApplication<Application>()
        try {
            mediaPlayer?.release()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                val v = _state.value.sounds.volume.coerceIn(0f, 1f)
                setVolume(v, v)
                prepare()
                start()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            showToast("Не удалось воспроизвести звук")
        }
    }

    fun stopSoundPreview() {
        mediaPlayer?.release()
        mediaPlayer = null
    }

    // --- OTA Updater ---
    fun startOtaDownload() {
        if (_state.value.otaDownloading) return
        viewModelScope.launch {
            _state.update { it.copy(otaDownloading = true, otaProgress = 0f, otaStatus = "Загрузка обновления ${_state.value.activeRom.displayName}...") }
            for (step in 1..20) {
                delay(120L)
                _state.update { it.copy(otaProgress = step / 20f) }
            }
            val doneStatus = "Обновление загружено! Нажмите «Установить через ${_state.value.activeRecovery.shortName}»."
            prefs.edit {
                putString("ota_status", doneStatus)
                putFloat("ota_progress", 1f)
            }
            _state.update {
                it.copy(
                    otaDownloading = false,
                    otaProgress = 1f,
                    otaStatus = doneStatus,
                )
            }
        }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    private fun showToast(message: String) {
        _state.update { it.copy(toastMessage = message) }
    }

    private fun queryNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "selected_file"
        var size = -1L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val ni = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0 && !cursor.isNull(ni)) name = cursor.getString(ni)
                    if (si >= 0 && !cursor.isNull(si)) size = cursor.getLong(si)
                }
            }
        } catch (_: Exception) {
        }
        return name to size
    }

    private fun formatMb(bytes: Long): String = "%.1f МБ".format(bytes.coerceAtLeast(0L) / (1024.0 * 1024.0))

    override fun onCleared() {
        mediaPlayer?.release()
        mediaPlayer = null
        super.onCleared()
    }
}
