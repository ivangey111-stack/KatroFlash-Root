package com.example.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

enum class PackageType(val extension: String, val title: String) {
    APK(".apk", "Одиночный APK"),
    XAPK(".xapk", "XAPK (сплиты + OBB)"),
    APKS(".apks", "APKS (мульти-пакет)"),
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
)

data class InstallOutcome(
    val success: Boolean,
    val summary: String,
    val detectedPackage: String? = null,
    val logs: List<String> = emptyList(),
)

object PackageInstallerEngine {

    fun queryDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "selected_file"
        var size = -1L
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }
        return name to size
    }

    suspend fun installSingleApk(
        context: Context,
        uri: Uri,
        displayName: String,
        onLog: (String) -> Unit,
    ): InstallOutcome = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        fun log(msg: String) {
            logs.add(msg)
            onLog(msg)
        }

        val cacheFile = File(context.cacheDir, "katro_single.apk")
        val tmpPath = "/data/local/tmp/katro_single.apk"
        try {
            log("Копирование $displayName в кэш приложения...")
            copyUriToFile(context, uri, cacheFile)
            val sizeMb = "%.2f МБ".format(cacheFile.length() / (1024.0 * 1024.0))
            log("Размер APK: $sizeMb")

            // Read package name before install for Force Launch memory
            val pkgName = extractPackageName(context, cacheFile)
            if (!pkgName.isNullOrBlank()) {
                log("Обнаружен пакет: $pkgName")
            }

            log("Перенос во временный раздел $tmpPath...")
            val copyRes = ShellExecutor.execSu(
                "cp ${ShellExecutor.shQuote(cacheFile.absolutePath)} ${ShellExecutor.shQuote(tmpPath)} && chmod 644 ${ShellExecutor.shQuote(tmpPath)}",
                timeoutSec = 60L,
            )
            if (!copyRes.isSuccess) {
                log("Ошибка копирования: ${copyRes.combinedOutput}")
                return@withContext InstallOutcome(false, "Не удалось подготовить файл", pkgName, logs)
            }

            log("Запуск: pm install -r -d -g --bypass-low-target-sdk-block")
            val installRes = ShellExecutor.execSuStreaming(
                "pm install -r -d -g --bypass-low-target-sdk-block ${ShellExecutor.shQuote(tmpPath)}",
            ) { line -> log(line) }

            val output = installRes.combinedOutput
            val isSuccess = installRes.isSuccess && output.contains("Success", ignoreCase = true)
            val failureCode = Regex("""INSTALL_FAILED_[A-Z0-9_]+""").find(output)?.value

            val summary = when {
                isSuccess -> "Success — APK успешно установлен"
                failureCode != null -> failureCode
                else -> "Ошибка установки (код ${installRes.exitCode})"
            }
            return@withContext InstallOutcome(isSuccess, summary, pkgName, logs)
        } catch (e: Exception) {
            log("Исключение: ${e.message}")
            return@withContext InstallOutcome(false, e.message ?: "Ошибка установки APK", null, logs)
        } finally {
            log("Очистка /data/local/tmp/katro_single.apk...")
            ShellExecutor.execSu("rm -f ${ShellExecutor.shQuote(tmpPath)}", 10L)
            cacheFile.delete()
        }
    }

    suspend fun installSplitArchive(
        context: Context,
        uri: Uri,
        displayName: String,
        onLog: (String) -> Unit,
    ): InstallOutcome = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        fun log(msg: String) {
            logs.add(msg)
            onLog(msg)
        }

        val workDir = File(context.cacheDir, "katro_xapk_work")
        val remoteTmpDir = "/data/local/tmp/katro_xapk"
        var detectedPackage: String? = null

        try {
            if (workDir.exists()) workDir.deleteRecursively()
            workDir.mkdirs()

            log("Распаковка архива $displayName...")
            val extractedApks = mutableListOf<File>()
            val extractedObbs = mutableListOf<Pair<String, File>>()
            var manifestPackage: String? = null

            val canonicalWork = workDir.canonicalPath
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input.buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val entryName = entry.name
                        if (!entry.isDirectory) {
                            val outFile = File(workDir, entryName)
                            if (!outFile.canonicalPath.startsWith(canonicalWork)) {
                                throw SecurityException("Небезопасный путь в архиве: $entryName")
                            }
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                            when {
                                entryName.equals("manifest.json", ignoreCase = true) -> {
                                    manifestPackage = parseManifestPackage(outFile)
                                    if (!manifestPackage.isNullOrBlank()) {
                                        log("manifest.json → пакет: $manifestPackage")
                                    }
                                }
                                entryName.endsWith(".apk", ignoreCase = true) -> {
                                    extractedApks.add(outFile)
                                    log("Найден APK: ${outFile.name} (${outFile.length()} байт)")
                                }
                                entryName.contains("Android/obb/", ignoreCase = true) &&
                                    entryName.endsWith(".obb", ignoreCase = true) -> {
                                    val afterObb = entryName.substringAfter("Android/obb/", "")
                                    val pkg = afterObb.substringBefore("/", "")
                                    if (pkg.isNotBlank()) {
                                        extractedObbs.add(pkg to outFile)
                                        log("Найден OBB: $pkg/${outFile.name}")
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: throw IllegalStateException("Не удалось открыть архив")

            if (extractedApks.isEmpty()) {
                log("В архиве не найдено ни одного .apk файла")
                return@withContext InstallOutcome(false, "Архив не содержит APK-файлов", null, logs)
            }

            // Sort base.apk first for cleaner session logging
            val sortedApks = extractedApks.sortedWith(
                compareBy<File> { !it.name.equals("base.apk", ignoreCase = true) }.thenBy { it.name }
            )
            detectedPackage = manifestPackage ?: extractPackageName(context, sortedApks.first())

            val totalBytes = sortedApks.sumOf { it.length() }
            log("Всего APK: ${sortedApks.size}, суммарный размер: $totalBytes байт")

            log("Подготовка $remoteTmpDir...")
            val prepRes = ShellExecutor.execSu("rm -rf $remoteTmpDir && mkdir -p $remoteTmpDir && chmod 755 $remoteTmpDir", 15L)
            if (!prepRes.isSuccess) {
                log("Ошибка подготовки каталога: ${prepRes.combinedOutput}")
                return@withContext InstallOutcome(false, "Ошибка подготовки /data/local/tmp", detectedPackage, logs)
            }

            log("Создание сессии: pm install-create -r -d -g --bypass-low-target-sdk-block -S $totalBytes")
            val createRes = ShellExecutor.execSu(
                "pm install-create -r -d -g --bypass-low-target-sdk-block -S $totalBytes",
                timeoutSec = 30L,
            )
            log(createRes.combinedOutput)
            val sessionId = Regex("""\[(\d+)]""").find(createRes.combinedOutput)?.groupValues?.get(1)
            if (sessionId == null) {
                return@withContext InstallOutcome(false, "Не удалось получить SESSION_ID", detectedPackage, logs)
            }
            log("SESSION_ID = $sessionId")

            sortedApks.forEachIndexed { index, apkFile ->
                val remoteApk = "$remoteTmpDir/${index}_${apkFile.name.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
                val cpRes = ShellExecutor.execSu(
                    "cp ${ShellExecutor.shQuote(apkFile.absolutePath)} ${ShellExecutor.shQuote(remoteApk)} && chmod 644 ${ShellExecutor.shQuote(remoteApk)}",
                    timeoutSec = 60L,
                )
                if (!cpRes.isSuccess) {
                    log("Ошибка копирования ${apkFile.name}: ${cpRes.combinedOutput}")
                    ShellExecutor.execSu("pm install-abandon $sessionId", 10L)
                    return@withContext InstallOutcome(false, "Ошибка копирования split-пакета", detectedPackage, logs)
                }

                log("Запись [$index] ${apkFile.name} (${apkFile.length()} байт)...")
                val writeRes = ShellExecutor.execSu(
                    "pm install-write -S ${apkFile.length()} $sessionId $index ${ShellExecutor.shQuote(remoteApk)}",
                    timeoutSec = 60L,
                )
                if (writeRes.combinedOutput.isNotBlank()) log(writeRes.combinedOutput)
                if (!writeRes.isSuccess) {
                    ShellExecutor.execSu("pm install-abandon $sessionId", 10L)
                    return@withContext InstallOutcome(false, "Ошибка pm install-write для ${apkFile.name}", detectedPackage, logs)
                }
            }

            log("Фиксация сессии: pm install-commit $sessionId")
            val commitRes = ShellExecutor.execSuStreaming("pm install-commit $sessionId") { line -> log(line) }
            val commitOut = commitRes.combinedOutput
            val isSuccess = commitRes.isSuccess && commitOut.contains("Success", ignoreCase = true)
            val failureCode = Regex("""INSTALL_FAILED_[A-Z0-9_]+""").find(commitOut)?.value

            if (isSuccess && extractedObbs.isNotEmpty()) {
                log("Копирование OBB-кэша (${extractedObbs.size} файл(ов))...")
                for ((pkg, obbFile) in extractedObbs) {
                    val targetPkg = pkg.ifBlank { detectedPackage.orEmpty() }
                    if (targetPkg.isNotBlank()) {
                        val destDir = "/sdcard/Android/obb/$targetPkg"
                        val destFile = "$destDir/${obbFile.name}"
                        val obbRes = ShellExecutor.execSu(
                            "mkdir -p ${ShellExecutor.shQuote(destDir)} && cp ${ShellExecutor.shQuote(obbFile.absolutePath)} ${ShellExecutor.shQuote(destFile)} && chmod 644 ${ShellExecutor.shQuote(destFile)}",
                            timeoutSec = 120L,
                        )
                        if (obbRes.isSuccess) {
                            log("OBB скопирован: $destFile")
                        } else {
                            log("Предупреждение OBB: ${obbRes.combinedOutput}")
                        }
                    }
                }
            }

            val summary = when {
                isSuccess && extractedObbs.isNotEmpty() -> "Success — пакеты и OBB установлены"
                isSuccess -> "Success — split-пакет успешно установлен"
                failureCode != null -> failureCode
                else -> "Ошибка установки (код ${commitRes.exitCode})"
            }
            return@withContext InstallOutcome(isSuccess, summary, detectedPackage, logs)
        } catch (e: Exception) {
            log("Исключение: ${e.message}")
            return@withContext InstallOutcome(false, e.message ?: "Ошибка установки архива", detectedPackage, logs)
        } finally {
            log("Очистка $remoteTmpDir...")
            ShellExecutor.execSu("rm -rf $remoteTmpDir", 15L)
            if (workDir.exists()) workDir.deleteRecursively()
        }
    }

    suspend fun forceLaunchPackage(packageName: String): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val pkg = packageName.trim()
        if (pkg.isBlank()) return@withContext false to "Укажите имя пакета"
        val resolveCmd = "cmd package resolve-activity --brief ${ShellExecutor.shQuote(pkg)}"
        val res = ShellExecutor.execSu(resolveCmd, 10L)
        val lines = res.stdout.lines().map { it.trim() }.filter { it.contains("/") }
        val component = lines.lastOrNull()
            ?: return@withContext false to "Не найдена главная активность для $pkg\n${res.combinedOutput}"
        val startCmd = "am start -n ${ShellExecutor.shQuote(component)}"
        val startRes = ShellExecutor.execSu(startCmd, 10L)
        if (startRes.isSuccess && !startRes.combinedOutput.contains("Error:", ignoreCase = true)) {
            true to "Запущено: $component"
        } else {
            false to "Ошибка запуска $component\n${startRes.combinedOutput}"
        }
    }

    suspend fun loadInstalledApps(context: Context, isRooted: Boolean): List<InstalledAppItem> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val map = linkedMapOf<String, String>()

            try {
                val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(mainIntent, 0)
                for (info in resolved) {
                    val pkg = info.activityInfo.packageName
                    val label = info.loadLabel(pm).toString()
                    map[pkg] = label
                }
            } catch (_: Exception) {
            }

            if (isRooted) {
                val res = ShellExecutor.execSu("pm list packages -3", 10L)
                if (res.isSuccess) {
                    res.stdout.lineSequence()
                        .map { it.removePrefix("package:").trim() }
                        .filter { it.isNotBlank() }
                        .forEach { pkg ->
                            if (!map.containsKey(pkg)) {
                                map[pkg] = pkg.substringAfterLast('.')
                            }
                        }
                }
            }

            map.entries
                .map { InstalledAppItem(it.key, it.value) }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        }

    private fun parseManifestPackage(manifestFile: File): String? = try {
        val json = JSONObject(manifestFile.readText())
        json.optString("package_name").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    private fun extractPackageName(context: Context, apkFile: File): String? = try {
        val info = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_META_DATA)
        info?.packageName
    } catch (_: Exception) {
        null
    }

    private fun copyUriToFile(context: Context, uri: Uri, dest: File) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: throw IllegalStateException("Не удалось прочитать выбранный файл")
    }
}
