package com.example.simulator

import android.os.Build
import androidx.compose.ui.graphics.Color

enum class SimRom(
    val id: String,
    val displayName: String,
    val version: String,
    val androidVersion: String,
    val subtitle: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val wallpaperTopHex: Long,
    val wallpaperBottomHex: Long,
    val hasEvolver: Boolean = false,
) {
    EVOLUTION_X(
        id = "evolutionx",
        displayName = "EvolutionX",
        version = "10.6 • Official",
        androidVersion = "Android 16",
        subtitle = "Pixel UI + Evolver кастомизация",
        accentHex = 0xFF4F8BFF,
        secondaryHex = 0xFFFFFFFF,
        wallpaperTopHex = 0xFF0A1428,
        wallpaperBottomHex = 0xFF000000,
        hasEvolver = true,
    ),
    LINEAGE_OS(
        id = "lineageos",
        displayName = "LineageOS",
        version = "24.0 • Nightly",
        androidVersion = "Android 17",
        subtitle = "Чистая, быстрая, open-source",
        accentHex = 0xFF16A085,
        secondaryHex = 0xFF56E0C2,
        wallpaperTopHex = 0xFF062321,
        wallpaperBottomHex = 0xFF000000,
    ),
    PIXEL_EXPERIENCE(
        id = "pixelexperience",
        displayName = "Pixel Experience",
        version = "15/16 • Plus",
        androidVersion = "Android 16",
        subtitle = "Классический Pixel интерфейс",
        accentHex = 0xFF8AB4F8,
        secondaryHex = 0xFF34A853,
        wallpaperTopHex = 0xFF151C2C,
        wallpaperBottomHex = 0xFF06080D,
    ),
    CR_DROID(
        id = "crdroid",
        displayName = "crDroid",
        version = "11.4 • Stable",
        androidVersion = "Android 16",
        subtitle = "Максимальная настройка и скорость",
        accentHex = 0xFF00E5FF,
        secondaryHex = 0xFF00838F,
        wallpaperTopHex = 0xFF041C24,
        wallpaperBottomHex = 0xFF000000,
    ),
    ORIGIN_OS(
        id = "originos",
        displayName = "OriginOS Port",
        version = "5.0 • Fluid",
        androidVersion = "Android 16",
        subtitle = "Плавные пружинистые анимации",
        accentHex = 0xFF7B61FF,
        secondaryHex = 0xFF00D2FF,
        wallpaperTopHex = 0xFF14102E,
        wallpaperBottomHex = 0xFF000000,
    ),
    HIOS_STOCK(
        id = "hios",
        displayName = "HiOS Stock",
        version = "15.1 • Tecno",
        androidVersion = "Android 15",
        subtitle = "Заводская прошивка Pova 7 Neo",
        accentHex = 0xFFFFB300,
        secondaryHex = 0xFF42A5F5,
        wallpaperTopHex = 0xFF1F1605,
        wallpaperBottomHex = 0xFF000000,
    ),
    CUSTOM_SYSTEM_IMG(
        id = "custom_img",
        displayName = "Custom system.img",
        version = "User GSI",
        androidVersion = "Android GSI",
        subtitle = "Пользовательский образ системы",
        accentHex = 0xFFFFFFFF,
        secondaryHex = 0xFFAAAAAA,
        wallpaperTopHex = 0xFF121212,
        wallpaperBottomHex = 0xFF000000,
    ),
    ;

    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val wallpaperTop: Color get() = Color(wallpaperTopHex)
    val wallpaperBottom: Color get() = Color(wallpaperBottomHex)

    companion object {
        fun fromId(id: String?): SimRom = entries.firstOrNull { it.id == id } ?: EVOLUTION_X
    }
}

enum class SimRecovery(
    val id: String,
    val displayName: String,
    val shortName: String,
    val version: String,
    val accentHex: Long,
    val backgroundHex: Long,
    val surfaceHex: Long,
) {
    TWRP(
        id = "twrp",
        displayName = "Team Win Recovery Project",
        shortName = "TWRP",
        version = "3.7.1_12-0",
        accentHex = 0xFF0099CC,
        backgroundHex = 0xFF1B1B1B,
        surfaceHex = 0xFF2B2B2B,
    ),
    ORANGE_FOX(
        id = "orangefox",
        displayName = "OrangeFox Recovery",
        shortName = "OrangeFox",
        version = "R11.2_1",
        accentHex = 0xFFFF6A00,
        backgroundHex = 0xFF141416,
        surfaceHex = 0xFF222226,
    ),
    PBRP(
        id = "pbrp",
        displayName = "PitchBlack Recovery Project",
        shortName = "PBRP",
        version = "4.0 • Official",
        accentHex = 0xFFE53935,
        backgroundHex = 0xFF000000,
        surfaceHex = 0xFF121212,
    ),
    ;

    val accentColor: Color get() = Color(accentHex)
    val bgColor: Color get() = Color(backgroundHex)
    val surfaceColor: Color get() = Color(surfaceHex)

    companion object {
        fun fromId(id: String?): SimRecovery = entries.firstOrNull { it.id == id } ?: ORANGE_FOX
    }
}

enum class SimRoot(val id: String, val displayName: String, val version: String) {
    NONE("none", "Без Root", ""),
    MAGISK("magisk", "Magisk", "v28.1"),
    KERNELSU_NEXT("ksunext", "KernelSU-Next", "v1.0.5"),
    KERNELSU("ksu", "KernelSU", "v1.0.2"),
    ;

    val isInstalled: Boolean get() = this != NONE

    companion object {
        fun fromId(id: String?): SimRoot = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class SimAppId {
    HOME,
    BROWSER,
    KATRO_AI,
    SETTINGS,
    EVOLVER,
    ROOT_MANAGER,
    APK_IPA_INSTALLER,
    SOUNDS,
    OPTIMIZE,
    OTA_UPDATER,
    KATRO_FLASH,
    DOWNLOADS_STORE,
}

data class EvolverSettings(
    val clockCentered: Boolean = false,
    val showSeconds: Boolean = false,
    val showNetworkTraffic: Boolean = true,
    val batteryStylePercentOnly: Boolean = false,
    val quickSettingsBlur: Boolean = true,
    val doubleTapToSleep: Boolean = true,
    val forceHighRefresh: Boolean = true,
    val customAccentArgb: Long = 0xFF4F8BFF,
)

data class OptimizationSettings(
    val reducedAnimations: Boolean = false,
    val limitBootParticles: Boolean = false,
    val targetRefreshHz: Int = 120,
    val cacheCleanedCount: Int = 0,
)

data class SoundSettings(
    val bootSoundEnabled: Boolean = true,
    val uiClickEnabled: Boolean = true,
    val ringtoneName: String = "Системный рингтон (по умолчанию)",
    val ringtoneUri: String = "",
    val notificationName: String = "Системное уведомление",
    val notificationUri: String = "",
    val volume: Float = 0.8f,
)

enum class ImportedAppKind {
    APK,
    IPA_PREVIEW,
    HOST_PORT,
}

data class ImportedAppEntry(
    val id: String,
    val name: String,
    val packageOrBundleId: String,
    val version: String,
    val sizeLabel: String,
    val kind: ImportedAppKind,
    val localCachePath: String = "",
    val extraNote: String = "",
)

data class CustomSystemImageInfo(
    val fileName: String,
    val sizeBytes: Long,
    val formatLabel: String,
    val isValidImage: Boolean,
)

data class HostDeviceNotice(
    val bannerText: String? = null,
    val sideGreetingText: String? = null,
    val hostModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
)

object HostDeviceDetector {
    fun detect(): HostDeviceNotice {
        val mfg = Build.MANUFACTURER.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val device = Build.DEVICE.orEmpty().lowercase()
        val product = Build.PRODUCT.orEmpty().lowercase()
        val all = "$mfg $model $device $product"

        val isPova7Neo = all.contains("pova 7 neo") ||
            all.contains("pova7neo") ||
            (all.contains("tecno") && all.contains("lj6")) ||
            (all.contains("tecno") && all.contains("pova") && all.contains("7") && all.contains("neo"))

        val isRealmeNote70T80 = all.contains("realme") && (
            all.contains("note 80") ||
                all.contains("note80") ||
                all.contains("note 70t") ||
                all.contains("note70t") ||
                all.contains("note 70")
            )

        return HostDeviceNotice(
            bannerText = if (isPova7Neo) "Копирка с телефонами: эмулятор Pova 7 Neo на Pova 7 Neo" else null,
            sideGreetingText = if (isRealmeNote70T80) "Привит Мотвийко" else null,
            hostModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        )
    }
}

data class BootRequest(
    val rom: SimRom,
    val targetAfterBoot: BootTarget = BootTarget.HOME,
    val customSplashPath: String? = null,
    val rebootId: Long = 0L,
)

enum class BootTarget {
    HOME,
    RECOVERY,
    FASTBOOT,
}

data class SimStoreItem(
    val id: String,
    val title: String,
    val category: String,
    val version: String,
    val sizeLabel: String,
    val packageName: String,
    val description: String,
    val targetUrl: String? = null,
)

val DefaultStoreCatalog = listOf(
    SimStoreItem("katro_ai", "Katro AI", "Нейросети", "v1.0", "Web", "com.katrodroid.ai", "Google AI и Google AI Studio прямо внутри эмулятора", "https://www.google.com/ai"),
    SimStoreItem("firefox", "Firefox Nightly", "Браузер", "v136", "94 МБ", "org.mozilla.fenix", "Быстрый браузер с поддержкой расширений", "https://www.mozilla.org"),
    SimStoreItem("telegram", "Telegram Web", "Общение", "Web", "2 МБ", "org.telegram.web", "Открыть веб-клиент Telegram в браузере", "https://web.telegram.org"),
    SimStoreItem("termux", "Termux Info", "Консоль", "v0.119", "28 МБ", "com.termux", "Эмулятор терминала и пакеты Linux для Android", "https://termux.dev"),
    SimStoreItem("github", "GitHub", "Разработка", "Web", "4 МБ", "com.github.android", "Исходный код прошивок, ядер и модулей", "https://github.com"),
    SimStoreItem("magisk_hub", "Magisk & KSU Hub", "Root", "v28.1", "11 МБ", "com.topjohnwu.magisk", "Каталог модулей и ядра KernelSU-Next", "https://github.com/topjohnwu/Magisk"),
)
