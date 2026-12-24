package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SuperAnalysis(
    val analyzed: Boolean = false,
    val totalBytes: Long = 0L,
    val slotAAllocatedBytes: Long = 0L,
    val slotAUsedBytes: Long = 0L,
    val slotAFreeBytes: Long = 0L,
    val slotBSizeBytes: Long = 0L,
    val unallocatedBytes: Long = 0L,
    val rawSummary: String = "",
    val errorMessage: String? = null,
) {
    val totalGb: Double get() = totalBytes / (1024.0 * 1024.0 * 1024.0)
    val usedGb: Double get() = (slotAAllocatedBytes + slotBSizeBytes - slotAFreeBytes).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
    val freeGb: Double get() = (totalBytes - slotAAllocatedBytes - slotBSizeBytes + slotAFreeBytes).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
    val availableForSlotBBytes: Long get() = slotBSizeBytes + unallocatedBytes
    val maxPotentialSlotBBytes: Long get() = slotBSizeBytes + unallocatedBytes + slotAFreeBytes
}

data class ScriptPreviewPayload(
    val title: String,
    val description: String,
    val scriptContent: String,
    val warningText: String,
    val requiresDoubleConfirm: Boolean = false,
    val executeActionLabel: String = "Выполнить и перезагрузить",
    val actionType: PendingScriptAction,
)

enum class PendingScriptAction {
    OPEN_RECOVERY_SCRIPT,
    SUPER_REALLOCATE_SCRIPT,
    FACTORY_RESET,
    DSU_ROOT_COMMAND,
}

object SuperAnalyzerEngine {

    suspend fun analyze(isRooted: Boolean): SuperAnalysis = withContext(Dispatchers.IO) {
        if (!isRooted) {
            return@withContext SuperAnalysis(
                analyzed = false,
                errorMessage = "Требуется Root (su) для анализа раздела super через lpdump и df",
            )
        }

        val superBlockSizeRes = ShellExecutor.execSu(
            "blockdev --getsize64 /dev/block/by-name/super 2>/dev/null || echo 0",
            8L,
        )
        var totalBytes = superBlockSizeRes.stdout.trim().toLongOrNull() ?: 0L

        val lpdumpRes = ShellExecutor.execSu("lpdump 2>/dev/null", 15L)
        val lpText = lpdumpRes.stdout

        // Parse super size fallback from lpdump
        if (totalBytes <= 0L) {
            val sizeMatch = Regex("""Size:\s*(\d+)\s*bytes""").find(lpText)
            totalBytes = sizeMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        }

        // Parse logical partition sizes from lpdump
        val partSizes = linkedMapOf<String, Long>()
        var currentName: String? = null
        for (line in lpText.lineSequence()) {
            val nameMatch = Regex("""^\s*Name:\s*(\S+)""").find(line)
            if (nameMatch != null) {
                currentName = nameMatch.groupValues[1]
                continue
            }
            val extentMatch = Regex("""^\s*Extents:\s*(.+)$""").find(line)
            if (extentMatch != null && currentName != null) {
                val sectors = Regex("""linear\s+\S+\s+(\d+)""").findAll(extentMatch.groupValues[1])
                var sumBytes = 0L
                val numSectorsMatch = Regex("""\b(\d+)\s+linear\b""").findAll(extentMatch.groupValues[1])
                for (m in numSectorsMatch) {
                    sumBytes += (m.groupValues[1].toLongOrNull() ?: 0L) * 512L
                }
                if (sumBytes > 0L) {
                    partSizes[currentName] = sumBytes
                }
                currentName = null
            }
        }

        val slotAParts = partSizes.filterKeys { it.endsWith("_a") }
        val slotBParts = partSizes.filterKeys { it.endsWith("_b") }
        val slotAAllocated = slotAParts.values.sum()
        val slotBSize = slotBParts.values.sum()
        val unallocated = (totalBytes - slotAAllocated - slotBSize).coerceAtLeast(0L)

        // Read actual free space inside / /vendor /product via df -k
        val dfRes = ShellExecutor.execSu("df -k / /vendor /product /system_ext 2>/dev/null", 8L)
        var slotAUsed = 0L
        var slotAFree = 0L
        for (line in dfRes.stdout.lineSequence().drop(1)) {
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size >= 4) {
                val usedKb = cols[2].toLongOrNull() ?: 0L
                val availKb = cols[3].toLongOrNull() ?: 0L
                slotAUsed += usedKb * 1024L
                slotAFree += availKb * 1024L
            }
        }

        if (totalBytes <= 0L) {
            return@withContext SuperAnalysis(
                analyzed = false,
                errorMessage = "Раздел super не обнаружен (возможно, устройство без dynamic partitions).",
            )
        }

        val summary = buildString {
            appendLine("super: ${formatGb(totalBytes)}")
            appendLine("Слот _a (выделено): ${formatGb(slotAAllocated)} | свободно внутри: ${formatGb(slotAFree)}")
            appendLine("Слот _b (текущий): ${formatGb(slotBSize)}")
            appendLine("Не размечено в super: ${formatGb(unallocated)}")
        }.trimEnd()

        SuperAnalysis(
            analyzed = true,
            totalBytes = totalBytes,
            slotAAllocatedBytes = slotAAllocated,
            slotAUsedBytes = slotAUsed,
            slotAFreeBytes = slotAFree,
            slotBSizeBytes = slotBSize,
            unallocatedBytes = unallocated,
            rawSummary = summary,
        )
    }

    fun evaluateSystemImage(analysis: SuperAnalysis, imageSizeBytes: Long): SystemSpaceVerdict {
        if (!analysis.analyzed || imageSizeBytes <= 0L) {
            return SystemSpaceVerdict.Unknown
        }
        return when {
            imageSizeBytes <= analysis.availableForSlotBBytes -> SystemSpaceVerdict.FitsInB
            imageSizeBytes <= analysis.maxPotentialSlotBBytes -> {
                val needBytes = imageSizeBytes - analysis.availableForSlotBBytes
                SystemSpaceVerdict.NeedsReallocation(needBytes)
            }
            else -> {
                val deficit = imageSizeBytes - analysis.maxPotentialSlotBBytes
                SystemSpaceVerdict.BlockedInsufficientSpace(deficit)
            }
        }
    }

    sealed class SystemSpaceVerdict {
        data object Unknown : SystemSpaceVerdict()
        data object FitsInB : SystemSpaceVerdict()
        data class NeedsReallocation(val extraBytesNeeded: Long) : SystemSpaceVerdict()
        data class BlockedInsufficientSpace(val deficitBytes: Long) : SystemSpaceVerdict()
    }

    fun buildReallocateScriptPreview(analysis: SuperAnalysis, targetSlotBExtraBytes: Long): ScriptPreviewPayload {
        val targetNewBSize = analysis.slotBSizeBytes + targetSlotBExtraBytes
        val shrinkDelta = (targetSlotBExtraBytes - analysis.unallocatedBytes).coerceAtLeast(0L)
        val script = buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# KatroFlash — Скрипт перераспределения super (_a -> _b)")
            appendLine("# Общий super: ${formatGb(analysis.totalBytes)}")
            appendLine("# Свободно внутри _a: ${formatGb(analysis.slotAFreeBytes)}")
            appendLine("# Требуется перенести: ${formatMb(shrinkDelta)} (${shrinkDelta} байт)")
            appendLine("# Целевой объём _b: ${formatMb(targetNewBSize)} (${targetNewBSize} байт)")
            appendLine()
            appendLine("echo 'Сохранение инструкций в /sdcard/Download/katro_resize_super.txt'")
            appendLine("# В режиме fastbootd выполните следующие команды:")
            appendLine("# fastboot resize-logical-partition system_b $targetNewBSize")
            appendLine("# (при необходимости предварительно уменьшив system_a на $shrinkDelta байт)")
            appendLine("mkdir -p /sdcard/Download/KatroFlash_Backups")
            appendLine("cat <<'EOF' > /sdcard/Download/KatroFlash_Backups/katro_fastbootd_resize.sh")
            appendLine("fastboot delete-logical-partition product_b")
            appendLine("fastboot resize-logical-partition system_b $targetNewBSize")
            appendLine("EOF")
            appendLine("sync")
            appendLine("reboot fastboot")
        }
        return ScriptPreviewPayload(
            title = "Перераспределение super (_a → _b)",
            description = "Скрипт сохранит расчёт границ разделов в Downloads и перезагрузит устройство в режим fastbootd.",
            scriptContent = script,
            warningText = "Убедитесь, что у вас есть бэкап и заряженный аккумулятор (>50%). Прерывание изменения разделов может привести к потере загружаемости слота.",
            requiresDoubleConfirm = false,
            executeActionLabel = "Сохранить и перезагрузить в fastbootd",
            actionType = PendingScriptAction.SUPER_REALLOCATE_SCRIPT,
        )
    }

    fun buildOpenRecoveryScriptPreview(
        fileName: String,
        isSystemImg: Boolean,
        wipeData: Boolean,
    ): ScriptPreviewPayload {
        val safePath = "/sdcard/Download/$fileName"
        val ors = buildString {
            if (wipeData) {
                appendLine("wipe data")
                appendLine("wipe cache")
            }
            if (isSystemImg) {
                appendLine("flash system $safePath")
            } else {
                appendLine("install $safePath")
            }
        }.trimEnd()

        val shell = buildString {
            appendLine("mkdir -p /cache/recovery")
            appendLine("cat <<'EOF' > /cache/recovery/openrecoveryscript")
            appendLine(ors)
            appendLine("EOF")
            appendLine("sync")
            appendLine("reboot recovery")
        }

        return ScriptPreviewPayload(
            title = "Сценарий OpenRecoveryScript",
            description = "Перед прошивкой проверьте путь к файлу ($safePath). Команды будут записаны в /cache/recovery/openrecoveryscript.",
            scriptContent = shell,
            warningText = if (wipeData) {
                "Включён Wipe Data — все пользовательские данные будут удалены!"
            } else {
                "Устройство перезагрузится в Recovery для выполнения сценария."
            },
            requiresDoubleConfirm = false,
            executeActionLabel = "Записать скрипт и Reboot Recovery",
            actionType = PendingScriptAction.OPEN_RECOVERY_SCRIPT,
        )
    }

    fun buildFactoryResetPreview(): ScriptPreviewPayload {
        val shell = buildString {
            appendLine("mkdir -p /cache/recovery")
            appendLine("echo '--wipe_data' > /cache/recovery/command")
            appendLine("sync")
            appendLine("reboot recovery")
        }
        return ScriptPreviewPayload(
            title = "Сброс данных (Factory Reset)",
            description = "Будет записана команда --wipe_data в /cache/recovery/command и выполнена перезагрузка в Recovery.",
            scriptContent = shell,
            warningText = "ЭТО НЕОБРАТИМО: все личные файлы, приложения, аккаунты и настройки будут полностью удалены!",
            requiresDoubleConfirm = true,
            executeActionLabel = "Выполнить Factory Reset",
            actionType = PendingScriptAction.FACTORY_RESET,
        )
    }

    fun buildDsuRootCommand(uriString: String, systemSizeBytes: Long): ScriptPreviewPayload {
        val userdataBytes = 8L * 1024L * 1024L * 1024L
        val cmd = buildString {
            appendLine("am start-activity \\")
            appendLine("  -n com.android.dynsystem/com.android.dynsystem.VerificationActivity \\")
            appendLine("  -a android.os.image.action.START_INSTALL \\")
            appendLine("  -d ${ShellExecutor.shQuote(uriString)} \\")
            appendLine("  --el KEY_SYSTEM_SIZE $systemSizeBytes \\")
            appendLine("  --el KEY_USERDATA_SIZE $userdataBytes")
        }
        return ScriptPreviewPayload(
            title = "Запуск GSI через DSU",
            description = "Динамическое обновление системы (Dynamic System Update) загружает GSI из внутренней памяти userdata без изменения раздела super.",
            scriptContent = cmd,
            warningText = "Служба com.android.dynsystem создаст временный образ на userdata (~8 ГБ). При перезагрузке в основную систему он не затронет слот _a.",
            requiresDoubleConfirm = false,
            executeActionLabel = "Запустить DSU",
            actionType = PendingScriptAction.DSU_ROOT_COMMAND,
        )
    }

    fun launchDsuIntent(context: Context, uri: Uri, systemSizeBytes: Long): Boolean {
        return try {
            val intent = Intent("android.os.image.action.START_INSTALL").apply {
                setClassName("com.android.dynsystem", "com.android.dynsystem.VerificationActivity")
                setData(uri)
                putExtra("KEY_SYSTEM_SIZE", systemSizeBytes.coerceAtLeast(1024L * 1024L))
                putExtra("KEY_USERDATA_SIZE", 8L * 1024L * 1024L * 1024L)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun executeScript(scriptContent: String, onLog: (String) -> Unit): Pair<Boolean, String> {
        val res = ShellExecutor.execSuStreaming(scriptContent) { onLog(it) }
        return if (res.isSuccess) {
            true to "Сценарий выполнен"
        } else {
            false to "Ошибка выполнения (код ${res.exitCode})"
        }
    }

    fun formatGb(bytes: Long): String = "%.2f ГБ".format(bytes.coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0))
    fun formatMb(bytes: Long): String = "%.0f МБ".format(bytes.coerceAtLeast(0L) / (1024.0 * 1024.0))
}
