package com.example.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DevicePartition(
    val name: String,
    val resolvedName: String,
    val blockPath: String,
    val sizeBytes: Long,
    val requiresAndroidHeader: Boolean,
) {
    val sizeMbLabel: String
        get() = if (sizeBytes > 0L) {
            val mb = sizeBytes / (1024.0 * 1024.0)
            if (mb >= 10.0) "${mb.toLong()} МБ" else "%.1f МБ".format(mb)
        } else {
            "— МБ"
        }
}

data class ImgInspection(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val hasAndroidHeader: Boolean,
    val exceedsPartition: Boolean,
    val validationNote: String,
)

object PartitionEngine {

    private val targetPartitions = listOf(
        "boot" to true,
        "init_boot" to true,
        "vendor_boot" to true,
        "recovery" to true,
        "dtbo" to false,
        "vbmeta" to false,
        "logo" to false,
    )

    suspend fun scanPartitions(activeSlot: String, isRooted: Boolean): List<DevicePartition> =
        withContext(Dispatchers.IO) {
            if (!isRooted) return@withContext emptyList()
            val slotSuffix = if (activeSlot == "_a" || activeSlot == "_b") activeSlot else ""
            val found = mutableListOf<DevicePartition>()

            val listRes = ShellExecutor.execSu("ls /dev/block/by-name/", 8L)
            if (!listRes.isSuccess) return@withContext emptyList()
            val availableNames = listRes.stdout.lines().map { it.trim() }.filter { it.isNotBlank() }.toSet()

            for ((baseName, checkHeader) in targetPartitions) {
                val resolved = when {
                    slotSuffix.isNotEmpty() && availableNames.contains("$baseName$slotSuffix") -> "$baseName$slotSuffix"
                    availableNames.contains(baseName) -> baseName
                    availableNames.contains("${baseName}_a") -> "${baseName}_a"
                    availableNames.contains("${baseName}_b") -> "${baseName}_b"
                    else -> continue
                }
                val blockPath = "/dev/block/by-name/$resolved"
                val sizeRes = ShellExecutor.execSu("blockdev --getsize64 ${ShellExecutor.shQuote(blockPath)}", 5L)
                val sizeBytes = sizeRes.stdout.trim().toLongOrNull() ?: 0L
                found.add(
                    DevicePartition(
                        name = baseName,
                        resolvedName = resolved,
                        blockPath = blockPath,
                        sizeBytes = sizeBytes,
                        requiresAndroidHeader = checkHeader,
                    )
                )
            }
            found
        }

    suspend fun inspectImg(
        context: Context,
        uri: Uri,
        partition: DevicePartition,
    ): ImgInspection = withContext(Dispatchers.IO) {
        val (displayName, reportedSize) = PackageInstallerEngine.queryDisplayNameAndSize(context, uri)
        val header = ByteArray(8)
        var actualBytes = reportedSize
        var headerRead = 0
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                headerRead = input.read(header)
                if (actualBytes <= 0L) {
                    var total = headerRead.coerceAtLeast(0).toLong()
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                    }
                    actualBytes = total
                }
            }
        } catch (_: Exception) {
        }

        val magic = if (headerRead >= 8) String(header, Charsets.US_ASCII) else ""
        val hasAndroidMagic = magic == "ANDROID!"
        val exceeds = partition.sizeBytes > 0L && actualBytes > partition.sizeBytes

        val note = when {
            exceeds -> {
                val overflowMb = (actualBytes - partition.sizeBytes) / (1024.0 * 1024.0)
                "Заблокировано: файл больше раздела ${partition.resolvedName} на %.2f МБ (${actualBytes - partition.sizeBytes} байт)".format(overflowMb)
            }
            partition.requiresAndroidHeader && !hasAndroidMagic ->
                "Предупреждение: не найден заголовок ANDROID! для ${partition.resolvedName}"
            partition.requiresAndroidHeader && hasAndroidMagic ->
                "Заголовок ANDROID! подтверждён • размер в пределах раздела"
            else ->
                "Образ готов к прошивке в ${partition.resolvedName}"
        }

        ImgInspection(
            uri = uri,
            displayName = displayName,
            sizeBytes = actualBytes,
            hasAndroidHeader = hasAndroidMagic,
            exceedsPartition = exceeds,
            validationNote = note,
        )
    }

    suspend fun dumpPartition(
        partition: DevicePartition,
        activeSlot: String,
        onLog: (String) -> Unit,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val slotTag = activeSlot.replace("_", "").ifBlank { "default" }
        val backupDir = "/sdcard/Download/KatroFlash_Backups"
        val outPath = "$backupDir/${partition.name}_${slotTag}_$stamp.img"
        val cmd = "mkdir -p ${ShellExecutor.shQuote(backupDir)} && dd if=${ShellExecutor.shQuote(partition.blockPath)} of=${ShellExecutor.shQuote(outPath)} bs=4096"
        onLog("Создание бэкапа ${partition.resolvedName} → $outPath")
        val res = ShellExecutor.execSuStreaming(cmd) { onLog(it) }
        if (res.isSuccess) {
            true to "Бэкап сохранён: $outPath"
        } else {
            false to "Ошибка бэкапа: ${res.combinedOutput}"
        }
    }

    suspend fun flashPartitionImg(
        context: Context,
        inspection: ImgInspection,
        partition: DevicePartition,
        onProgress: (Float) -> Unit,
        onLog: (String) -> Unit,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (inspection.exceedsPartition) {
            return@withContext false to "Прошивка заблокирована: образ превышает размер раздела"
        }
        val cacheImg = File(context.cacheDir, "katro_flash.img")
        val tmpImg = "/data/local/tmp/katro_flash.img"
        try {
            onProgress(0.15f)
            onLog("Подготовка образа ${inspection.displayName}...")
            context.contentResolver.openInputStream(inspection.uri)?.use { input ->
                FileOutputStream(cacheImg).use { out ->
                    input.copyTo(out, 64 * 1024)
                }
            } ?: return@withContext false to "Не удалось прочитать образ"

            if (partition.sizeBytes > 0L && cacheImg.length() > partition.sizeBytes) {
                return@withContext false to "Размер файла (${cacheImg.length()} байт) больше раздела (${partition.sizeBytes} байт)"
            }

            onProgress(0.4f)
            onLog("Копирование во временный каталог $tmpImg...")
            val cpRes = ShellExecutor.execSu(
                "cp ${ShellExecutor.shQuote(cacheImg.absolutePath)} ${ShellExecutor.shQuote(tmpImg)} && chmod 644 ${ShellExecutor.shQuote(tmpImg)}",
                timeoutSec = 90L,
            )
            if (!cpRes.isSuccess) {
                return@withContext false to "Ошибка копирования образа: ${cpRes.combinedOutput}"
            }

            onProgress(0.65f)
            onLog("Запись: dd if=$tmpImg of=${partition.blockPath} bs=4096")
            val ddRes = ShellExecutor.execSuStreaming(
                "dd if=${ShellExecutor.shQuote(tmpImg)} of=${ShellExecutor.shQuote(partition.blockPath)} bs=4096 && sync",
            ) { onLog(it) }

            onProgress(1f)
            if (ddRes.isSuccess) {
                true to "Раздел ${partition.resolvedName} успешно прошит"
            } else {
                false to "Ошибка записи dd: ${ddRes.combinedOutput}"
            }
        } catch (e: Exception) {
            false to "Ошибка прошивки: ${e.message}"
        } finally {
            ShellExecutor.execSu("rm -f ${ShellExecutor.shQuote(tmpImg)}", 10L)
            cacheImg.delete()
        }
    }

    suspend fun installRootModule(
        context: Context,
        uri: Uri,
        rootSolution: RootSolution,
        onLog: (String) -> Unit,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (!rootSolution.isRooted) {
            return@withContext false to "Root не обнаружен"
        }
        val (name, _) = PackageInstallerEngine.queryDisplayNameAndSize(context, uri)
        val cacheZip = File(context.cacheDir, "katro_module.zip")
        val tmpZip = "/data/local/tmp/katro_module.zip"
        try {
            onLog("Подготовка модуля $name...")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cacheZip).use { out ->
                    input.copyTo(out, 64 * 1024)
                }
            } ?: return@withContext false to "Не удалось открыть архив модуля"

            val cpRes = ShellExecutor.execSu(
                "cp ${ShellExecutor.shQuote(cacheZip.absolutePath)} ${ShellExecutor.shQuote(tmpZip)} && chmod 644 ${ShellExecutor.shQuote(tmpZip)}",
                timeoutSec = 60L,
            )
            if (!cpRes.isSuccess) {
                return@withContext false to "Ошибка копирования модуля: ${cpRes.combinedOutput}"
            }

            val cmd = rootSolution.moduleInstallCommand(ShellExecutor.shQuote(tmpZip))
            onLog("Команда (${rootSolution.displayName}): $cmd")
            val res = ShellExecutor.execSuStreaming(cmd) { onLog(it) }
            if (res.isSuccess) {
                true to "Модуль $name установлен (требуется перезагрузка)"
            } else {
                false to "Ошибка установки модуля (код ${res.exitCode})"
            }
        } catch (e: Exception) {
            false to "Ошибка: ${e.message}"
        } finally {
            ShellExecutor.execSu("rm -f ${ShellExecutor.shQuote(tmpZip)}", 10L)
            cacheZip.delete()
        }
    }
}
