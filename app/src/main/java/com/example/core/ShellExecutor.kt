package com.example.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.concurrent.TimeUnit

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
    val combinedOutput: String
        get() = buildString {
            if (stdout.isNotBlank()) append(stdout.trimEnd())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(stderr.trimEnd())
            }
        }
}

object ShellExecutor {

    /**
     * Safely single-quotes an argument for POSIX sh execution to avoid command injection.
     */
    fun shQuote(value: String): String {
        return "'" + value.replace("'", "'\"'\"'") + "'"
    }

    suspend fun execSu(command: String, timeoutSec: Long = 30L): ShellResult =
        withContext(Dispatchers.IO) {
            execInternal(listOf("su", "-c", command), timeoutSec)
        }

    suspend fun execSh(command: String, timeoutSec: Long = 15L): ShellResult =
        withContext(Dispatchers.IO) {
            execInternal(listOf("sh", "-c", command), timeoutSec)
        }

    suspend fun execSuStreaming(
        command: String,
        onLine: (String) -> Unit,
    ): ShellResult = withContext(Dispatchers.IO) {
        val stdoutBuf = StringBuilder()
        val stderrBuf = StringBuilder()
        var process: Process? = null
        try {
            process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(false)
                .start()

            val stdReader = BufferedReader(InputStreamReader(process.inputStream))
            val errReader = BufferedReader(InputStreamReader(process.errorStream))

            val errThread = Thread {
                try {
                    errReader.forEachLine { line ->
                        synchronized(stderrBuf) {
                            stderrBuf.appendLine(line)
                        }
                        onLine(line)
                    }
                } catch (_: Exception) {
                }
            }
            errThread.start()

            stdReader.forEachLine { line ->
                stdoutBuf.appendLine(line)
                onLine(line)
            }

            errThread.join(2000L)
            val exitCode = process.waitFor()
            ShellResult(exitCode, stdoutBuf.toString(), stderrBuf.toString())
        } catch (e: Exception) {
            val msg = e.message ?: "Ошибка запуска su"
            onLine(msg)
            ShellResult(-1, stdoutBuf.toString(), msg)
        } finally {
            process?.destroy()
        }
    }

    private fun execInternal(cmd: List<String>, timeoutSec: Long): ShellResult {
        var process: Process? = null
        return try {
            process = ProcessBuilder(cmd)
                .redirectErrorStream(false)
                .start()

            val stdout = StringBuilder()
            val stderr = StringBuilder()

            val outThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.inputStream)).forEachLine {
                        stdout.appendLine(it)
                    }
                } catch (_: Exception) {
                }
            }
            val errThread = Thread {
                try {
                    BufferedReader(InputStreamReader(process.errorStream)).forEachLine {
                        stderr.appendLine(it)
                    }
                } catch (_: Exception) {
                }
            }
            outThread.start()
            errThread.start()

            val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(500L)
                errThread.join(500L)
                return ShellResult(-124, stdout.toString(), "Таймаут выполнения команды (${timeoutSec}с)")
            }
            outThread.join(1000L)
            errThread.join(1000L)
            ShellResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        } catch (e: Exception) {
            ShellResult(-1, "", e.message ?: "Не удалось выполнить команду")
        } finally {
            process?.destroy()
        }
    }
}

/**
 * Persistent interactive ProcessBuilder("su") session with live stdout/stderr streaming
 * and Ctrl+C interruption support.
 */
class SuTerminalSession(
    private val onOutput: (line: String, isError: Boolean) -> Unit,
    private val onStateChange: (connected: Boolean, pidInfo: String) -> Unit,
) {
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var outJob: Thread? = null
    private var errJob: Thread? = null
    @Volatile
    private var active = false

    val isRunning: Boolean get() = active && process?.isAlive == true

    fun start() {
        stop()
        try {
            val proc = ProcessBuilder("su")
                .redirectErrorStream(false)
                .start()
            process = proc
            writer = BufferedWriter(OutputStreamWriter(proc.outputStream))
            active = true

            outJob = Thread {
                try {
                    val reader = BufferedReader(InputStreamReader(proc.inputStream))
                    while (active) {
                        val line = reader.readLine() ?: break
                        onOutput(line, false)
                    }
                } catch (_: Exception) {
                } finally {
                    if (active) {
                        active = false
                        onStateChange(false, "")
                    }
                }
            }.also { it.start() }

            errJob = Thread {
                try {
                    val reader = BufferedReader(InputStreamReader(proc.errorStream))
                    while (active) {
                        val line = reader.readLine() ?: break
                        onOutput(line, true)
                    }
                } catch (_: Exception) {
                }
            }.also { it.start() }

            onStateChange(true, "su session active")
            sendCommand("id")
        } catch (e: Exception) {
            active = false
            onOutput("Ошибка запуска su: ${e.message ?: "su недоступен"}", true)
            onStateChange(false, "")
        }
    }

    fun sendCommand(command: String) {
        if (!isRunning) {
            onOutput("Сессия su не активна. Нажмите «Переподключить».", true)
            return
        }
        try {
            writer?.apply {
                write(command)
                newLine()
                flush()
            }
        } catch (e: Exception) {
            onOutput("Ошибка записи в su: ${e.message}", true)
            active = false
            onStateChange(false, "")
        }
    }

    fun sendInterrupt() {
        if (!isRunning) return
        try {
            // Send ASCII ETX (Ctrl+C) to interactive shell
            writer?.apply {
                write(3)
                flush()
            }
            onOutput("^C", false)
        } catch (_: Exception) {
            onOutput("^C (перезапуск сессии...)", true)
            start()
        }
    }

    fun stop() {
        active = false
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        try {
            process?.destroy()
        } catch (_: Exception) {
        }
        writer = null
        process = null
        outJob?.interrupt()
        errJob?.interrupt()
        outJob = null
        errJob = null
    }
}
