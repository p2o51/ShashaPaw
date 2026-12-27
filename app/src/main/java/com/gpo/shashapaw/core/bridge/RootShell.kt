package com.gpo.shashapaw.core.bridge

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

data class ShellResult(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
) {
    val ok: Boolean get() = exitCode == 0
}

/**
 * Lightweight, coroutine-safe KernelSU / Magisk root shell runner.
 * Runs each script on Dispatchers.IO via `su` stdin so quoting and newlines stay safe.
 */
object RootShell {
    suspend fun exec(script: String, timeoutSec: Long = 12L): ShellResult = withContext(Dispatchers.IO) {
        runCatching {
            // Keep default mount namespace so Binder CLIs (`content`, `cmd`, `am`, `pm`)
            // always reach IActivityManager cleanly; use `su -mm -c` inline only when
            // accessing other apps' isolated /data/user_de/0/* files.
            val process = ProcessBuilder("su").start()
            process.outputStream.use { out ->
                out.write(script.toByteArray(StandardCharsets.UTF_8))
                if (!script.endsWith("\n")) out.write('\n'.code)
                out.write("exit\n".toByteArray(StandardCharsets.UTF_8))
                out.flush()
            }
            val stdout = StringBuilder()
            val stderr = StringBuilder()
            val outThread = Thread {
                BufferedReader(InputStreamReader(process.inputStream, StandardCharsets.UTF_8)).use { r ->
                    r.forEachLine { stdout.appendLine(it) }
                }
            }.apply { start() }
            val errThread = Thread {
                BufferedReader(InputStreamReader(process.errorStream, StandardCharsets.UTF_8)).use { r ->
                    r.forEachLine { stderr.appendLine(it) }
                }
            }.apply { start() }

            val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(500)
                errThread.join(500)
                return@withContext ShellResult(-1, stdout.toString().trim(), "Root command timed out")
            }
            outThread.join(1000)
            errThread.join(1000)
            ShellResult(process.exitValue(), stdout.toString().trim(), stderr.toString().trim())
        }.getOrElse { e ->
            ShellResult(-1, "", e.message ?: "su unavailable")
        }
    }

    /** Shell-safe single-quoted literal. */
    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
