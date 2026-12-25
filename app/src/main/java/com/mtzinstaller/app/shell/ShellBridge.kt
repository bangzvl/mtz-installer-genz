package com.mtzinstaller.app.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.mtzinstaller.app.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class Method { SHIZUKU, IADB, ROOT }

enum class LinkState { NOT_INSTALLED, NOT_RUNNING, NO_PERMISSION, READY, UNSUPPORTED }

/** Menjalankan perintah dengan izin shell, lewat Shizuku atau root. */
object ShellBridge {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val IADB_PACKAGE = "com.iadb.helper"
    private const val REQUEST_CODE = 71

    private val mutex = Mutex()
    private var service: IShellService? = null

    fun isInstalled(context: Context, pkg: String): Boolean =
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    fun shizukuState(context: Context): LinkState = runCatching {
        when {
            !Shizuku.pingBinder() -> if (isInstalled(context, SHIZUKU_PACKAGE)) LinkState.NOT_RUNNING else LinkState.NOT_INSTALLED
            Shizuku.isPreV11() -> LinkState.NOT_RUNNING
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> LinkState.READY
            else -> LinkState.NO_PERMISSION
        }
    }.getOrDefault(LinkState.NOT_RUNNING)

    fun requestShizukuPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_CODE) }
    }

    /** [onChange] dipanggil saat Shizuku menyala, mati, atau izinnya berubah. */
    fun observe(onChange: () -> Unit): () -> Unit {
        val received = Shizuku.OnBinderReceivedListener { onChange() }
        val dead = Shizuku.OnBinderDeadListener { service = null; onChange() }
        val permission = Shizuku.OnRequestPermissionResultListener { _, _ -> onChange() }
        Shizuku.addBinderReceivedListenerSticky(received)
        Shizuku.addBinderDeadListener(dead)
        Shizuku.addRequestPermissionResultListener(permission)
        return {
            Shizuku.removeBinderReceivedListener(received)
            Shizuku.removeBinderDeadListener(dead)
            Shizuku.removeRequestPermissionResultListener(permission)
        }
    }

    /** Memunculkan permintaan izin root; true jika diizinkan. */
    suspend fun checkRoot(): Boolean = withContext(Dispatchers.IO) {
        runProcess(listOf("su", "-c", "id")).let { it.ok && "uid=0" in it.output }
    }

    suspend fun exec(method: Method, command: List<String>): ShellResult = withContext(Dispatchers.IO) {
        when (method) {
            Method.ROOT -> runProcess(listOf("su", "-c", command.joinToString(" ") { quote(it) }))
            Method.SHIZUKU -> {
                val s = bind() ?: return@withContext ShellResult(-1, "Exception: layanan Shizuku tidak menjawab")
                try {
                    val raw = s.run(command.toTypedArray())
                    ShellResult(raw.substringBefore('\n').toIntOrNull() ?: -1, raw.substringAfter('\n', ""))
                } catch (e: Exception) {
                    service = null
                    ShellResult(-1, "Exception: ${e.message ?: e.javaClass.simpleName}")
                }
            }
            Method.IADB -> ShellResult(-1, "Exception: iAdb belum didukung")
        }
    }

    private fun quote(s: String) = "'" + s.replace("'", "'\\''") + "'"

    private suspend fun bind(): IShellService? = mutex.withLock {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return@withLock it }
        val ready = CompletableDeferred<IShellService?>()
        val args = Shizuku.UserServiceArgs(ComponentName(BuildConfig.APPLICATION_ID, ShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                ready.complete(if (binder != null && binder.pingBinder()) IShellService.Stub.asInterface(binder) else null)
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        runCatching { Shizuku.bindUserService(args, connection) }.onFailure { ready.complete(null) }
        withTimeoutOrNull(15_000) { ready.await() }.also { service = it }
    }
}
