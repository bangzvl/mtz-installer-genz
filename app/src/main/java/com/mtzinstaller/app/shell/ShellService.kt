package com.mtzinstaller.app.shell

import androidx.annotation.Keep
import kotlin.system.exitProcess

/** Berjalan di proses Shizuku atau iAdb (uid shell). Perintah dikirim sebagai daftar argumen, bukan teks shell. */
@Keep
class ShellService : IShellService.Stub() {
    override fun destroy() {
        exitProcess(0)
    }

    override fun destroyIadb() = destroy()

    override fun run(command: Array<String>): String = runProcess(command.toList()).let { "${it.code}\n${it.output}" }
}

data class ShellResult(val code: Int, val output: String) {
    val ok get() = code == 0
}

internal fun runProcess(command: List<String>): ShellResult = try {
    val p = ProcessBuilder(command).redirectErrorStream(true).start()
    p.outputStream.close()
    val out = p.inputStream.bufferedReader().use { it.readText() }.take(400_000)
    ShellResult(p.waitFor(), out.trim())
} catch (e: Exception) {
    ShellResult(-1, "Exception: ${e.message ?: e.javaClass.simpleName}")
}
