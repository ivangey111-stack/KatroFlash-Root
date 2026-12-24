package com.example.core

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class RootSolution(val displayName: String, val version: String, val isRooted: Boolean) {
    data class KernelSuNext(val ver: String) : RootSolution("KernelSU-Next", ver, true)
    data class KernelSu(val ver: String) : RootSolution("KernelSU", ver, true)
    data class KitsuneMagisk(val ver: String) : RootSolution("Kitsune Magisk", ver, true)
    data class Magisk(val ver: String) : RootSolution("Magisk", ver, true)
    data class APatch(val ver: String) : RootSolution("APatch", ver, true)
    data class OtherFork(val name: String, val ver: String) : RootSolution(name, ver, true)
    data object NotDetected : RootSolution("Not detected", "", false)

    fun badgeLabel(): String = when {
        !isRooted -> "Root: Not detected"
        version.isNotBlank() -> {
            val clean = if (version.startsWith("v", ignoreCase = true)) version else "v$version"
            "Root: $displayName $clean"
        }
        else -> "Root: $displayName"
    }

    fun moduleInstallCommand(quotedZipPath: String): String = when (this) {
        is KernelSuNext, is KernelSu -> "ksud module install $quotedZipPath"
        is APatch -> "apd module install $quotedZipPath"
        is KitsuneMagisk, is Magisk, is OtherFork -> "magisk --install-module $quotedZipPath"
        NotDetected -> ""
    }
}

data class DeviceEnvironment(
    val rootSolution: RootSolution = RootSolution.NotDetected,
    val activeSlot: String = "_a",
    val slotDetected: Boolean = false,
    val androidVersion: String = "Android ${Build.VERSION.RELEASE}",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val kernelVersion: String = System.getProperty("os.version") ?: "Unknown",
    val isChecking: Boolean = true,
)

object RootDetector {

    suspend fun detect(): DeviceEnvironment = withContext(Dispatchers.IO) {
        val fallbackKernel = System.getProperty("os.version")?.substringBefore("-") ?: "Unknown"
        val androidLabel = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"

        // Read slot and kernel safely without requiring root first
        val slotRes = ShellExecutor.execSh("getprop ro.boot.slot_suffix")
        val kernelRes = ShellExecutor.execSh("uname -r")
        val rawSlot = slotRes.stdout.trim()
        val detectedSlot = rawSlot.takeIf { it == "_a" || it == "_b" }
        val kernelShort = kernelRes.stdout.trim()
            .takeIf { it.isNotBlank() }
            ?.substringBefore("-android")
            ?.substringBefore("-g")
            ?: fallbackKernel

        // Verify actual su root access first
        val idCheck = ShellExecutor.execSu("id", timeoutSec = 8L)
        if (!idCheck.isSuccess || !idCheck.stdout.contains("uid=0")) {
            return@withContext DeviceEnvironment(
                rootSolution = RootSolution.NotDetected,
                activeSlot = detectedSlot ?: "N/A",
                slotDetected = detectedSlot != null,
                androidVersion = androidLabel,
                sdkInt = Build.VERSION.SDK_INT,
                kernelVersion = kernelShort,
                isChecking = false,
            )
        }

        // Strict single-active-solution detection priority order
        val detectedRoot = detectActiveRootSolution()

        // Re-check slot via root in case SELinux restricts normal shell
        val slotValue = detectedSlot ?: ShellExecutor.execSu("getprop ro.boot.slot_suffix", 5L)
            .stdout.trim().takeIf { it == "_a" || it == "_b" }

        DeviceEnvironment(
            rootSolution = detectedRoot,
            activeSlot = slotValue ?: "A-only",
            slotDetected = slotValue != null,
            androidVersion = androidLabel,
            sdkInt = Build.VERSION.SDK_INT,
            kernelVersion = kernelShort,
            isChecking = false,
        )
    }

    private suspend fun detectActiveRootSolution(): RootSolution {
        // 1. KernelSU-Next
        val ksudPathCheck = ShellExecutor.execSu(
            "if [ -x /data/adb/ksud ]; then echo FOUND_ADB; elif command -v ksud >/dev/null 2>&1; then echo FOUND_PATH; fi",
            5L
        )
        if (ksudPathCheck.stdout.contains("FOUND")) {
            val ksudVerRes = ShellExecutor.execSu("(/data/adb/ksud -V 2>&1 || ksud -V 2>&1)", 5L)
            val ksudVer = ksudVerRes.combinedOutput.trim()
            val nextMarkers = ShellExecutor.execSu(
                "ls /data/adb/ksu /sys/kernel/ksu 2>/dev/null; strings /data/adb/ksud 2>/dev/null | grep -i -m 1 'KernelSU-Next' || true",
                6L
            )
            val isNext = ksudVer.contains("next", ignoreCase = true) ||
                ksudVer.contains("ksun", ignoreCase = true) ||
                nextMarkers.stdout.contains("KernelSU-Next", ignoreCase = true) ||
                nextMarkers.stdout.contains("next", ignoreCase = true)
            val parsedVer = extractVersion(ksudVer)
            if (isNext) {
                return RootSolution.KernelSuNext(parsedVer)
            }
            return RootSolution.KernelSu(parsedVer)
        }

        // KernelSU kernel node check even if ksud not in default path
        val ksuSysCheck = ShellExecutor.execSu("[ -d /sys/kernel/ksu ] && echo KSU", 4L)
        if (ksuSysCheck.stdout.contains("KSU")) {
            val suVer = ShellExecutor.execSu("su -v 2>&1 || su -V 2>&1", 4L)
            return RootSolution.KernelSu(extractVersion(suVer.combinedOutput))
        }

        // 2. APatch check
        val apdCheck = ShellExecutor.execSu(
            "if [ -x /data/adb/apd ]; then /data/adb/apd -V 2>&1; elif command -v apd >/dev/null 2>&1; then apd -V 2>&1; fi",
            5L
        )
        if (apdCheck.stdout.isNotBlank()) {
            return RootSolution.APatch(extractVersion(apdCheck.stdout))
        }

        // 3. Kitsune Magisk (Delta) vs Official Magisk
        val magiskVerRes = ShellExecutor.execSu("magisk -v 2>&1", 5L)
        val magiskCodeRes = ShellExecutor.execSu("magisk -c 2>&1", 5L)
        if (magiskVerRes.isSuccess && magiskVerRes.stdout.isNotBlank()) {
            val vText = magiskVerRes.stdout.trim()
            val cText = magiskCodeRes.stdout.trim()
            val combined = "$vText $cText"
            val isKitsune = combined.contains("kitsune", ignoreCase = true) ||
                combined.contains("delta", ignoreCase = true) ||
                ShellExecutor.execSu("[ -f /data/adb/magisk/util_functions.sh ] && grep -qiE 'kitsune|delta' /data/adb/magisk/util_functions.sh && echo YES", 5L)
                    .stdout.contains("YES")
            val parsedVer = extractVersion(vText.substringBefore(":"))
            return if (isKitsune) {
                RootSolution.KitsuneMagisk(parsedVer)
            } else {
                RootSolution.Magisk(parsedVer)
            }
        }

        // 4. Other compatible su forks
        val suV = ShellExecutor.execSu("su -v 2>&1 || su -V 2>&1", 5L).combinedOutput.trim()
        val forkName = when {
            suV.contains("kitsune", ignoreCase = true) -> "Kitsune Magisk"
            suV.contains("delta", ignoreCase = true) -> "Magisk Delta"
            suV.contains("apatch", ignoreCase = true) -> "APatch"
            suV.contains("ksu", ignoreCase = true) -> "KernelSU"
            suV.contains("magisk", ignoreCase = true) -> "Magisk"
            else -> "Root (su)"
        }
        return RootSolution.OtherFork(forkName, extractVersion(suV))
    }

    private fun extractVersion(raw: String): String {
        val cleaned = raw.trim()
        val regex = Regex("""v?(\d+\.\d+(?:\.\d+)?(?:-[A-Za-z0-9_.]+)?)""")
        return regex.find(cleaned)?.groupValues?.get(1) ?: ""
    }
}
