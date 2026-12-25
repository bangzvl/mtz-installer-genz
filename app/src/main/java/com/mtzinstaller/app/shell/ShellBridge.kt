package com.mtzinstaller.app.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.iadb.Iadb
import com.mtzinstaller.app.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

enum class LinkState {
    /** Aplikasinya belum ada di HP. */
    NOT_INSTALLED,
    /** Terpasang, tetapi layanannya belum dinyalakan. */
    NOT_RUNNING,
    /** Menyala, tinggal memberi izin. */
    NO_PERMISSION,
    /** Izin pernah ditolak permanen; harus diubah dari aplikasinya. */
    DENIED,
    READY,
    /** Versi Android tidak didukung. */
    UNSUPPORTED,
}

/** Aplikasi yang memberi izin shell tanpa root. Cara kerjanya sama, hanya pustakanya berbeda. */
enum class Method(val label: String, val pkg: String) {
    SHIZUKU("Shizuku", "moe.shizuku.privileged.api") {
        override fun ping() = Shizuku.pingBinder() && !Shizuku.isPreV11()
        override fun granted() = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        override fun refused() = Shizuku.shouldShowRequestPermissionRationale()
        override fun ask() = Shizuku.requestPermission(REQUEST)
        override fun bindService(name: ComponentName, conn: ServiceConnection) = Shizuku.bindUserService(
            Shizuku.UserServiceArgs(name).daemon(false).processNameSuffix("shell").debuggable(BuildConfig.DEBUG).version(BuildConfig.VERSION_CODE), conn,
        )
        override fun listen(onChange: () -> Unit, onDead: () -> Unit) {
            Shizuku.addBinderReceivedListenerSticky { onChange() }
            Shizuku.addBinderDeadListener { onDead() }
            Shizuku.addRequestPermissionResultListener { _, _ -> onChange() }
        }
    },
    IADB("iAdb", "com.iadb.helper") {
        override fun supported() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        override fun ping() = Iadb.pingBinder()
        override fun granted() = Iadb.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        override fun refused() = Iadb.shouldShowRequestPermissionRationale()
        override fun ask() = Iadb.requestPermission(REQUEST)
        override fun bindService(name: ComponentName, conn: ServiceConnection) = Iadb.bindUserService(
            Iadb.UserServiceArgs(name).daemon(false).processNameSuffix("shell").debuggable(BuildConfig.DEBUG).version(BuildConfig.VERSION_CODE), conn,
        )
        override fun listen(onChange: () -> Unit, onDead: () -> Unit) {
            Iadb.addBinderReceivedListenerSticky { onChange() }
            Iadb.addBinderDeadListener { onDead() }
            Iadb.addRequestPermissionResultListener { _, _ -> onChange() }
        }
    };

    private val mutex = Mutex()
    private var service: IShellService? = null

    protected open fun supported() = true
    protected abstract fun ping(): Boolean
    protected abstract fun granted(): Boolean
    protected abstract fun refused(): Boolean
    protected abstract fun ask()
    protected abstract fun bindService(name: ComponentName, conn: ServiceConnection)
    protected abstract fun listen(onChange: () -> Unit, onDead: () -> Unit)

    fun state(context: Context): LinkState = runCatching {
        when {
            !supported() -> LinkState.UNSUPPORTED
            ping() -> if (granted()) LinkState.READY else if (refused()) LinkState.DENIED else LinkState.NO_PERMISSION
            isInstalled(context) -> LinkState.NOT_RUNNING
            else -> LinkState.NOT_INSTALLED
        }
    }.getOrDefault(LinkState.NOT_RUNNING)

    private fun isInstalled(context: Context) = runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess

    /** Pesan galat, atau null jika permintaan izin terkirim. */
    fun requestPermission(): String? = runCatching { ask() }.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName }

    /** [onChange] dipanggil saat layanan menyala, mati, atau izinnya berubah. */
    fun observe(onChange: () -> Unit) = listen(onChange) {
        service = null
        onChange()
    }

    /** Menjalankan satu perintah dengan izin shell. Argumen dikirim terpisah, bukan sebagai teks shell. */
    suspend fun exec(command: List<String>): ShellResult = withContext(Dispatchers.IO) {
        try {
            val s = bind()
            val raw = s.run(command.toTypedArray())
            ShellResult(raw.substringBefore('\n').toIntOrNull() ?: -1, raw.substringAfter('\n', ""))
        } catch (e: Exception) {
            service = null
            ShellResult(-1, "Exception: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private suspend fun bind(): IShellService = mutex.withLock {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return@withLock it }
        val ready = CompletableDeferred<IShellService>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                if (binder != null && binder.pingBinder()) ready.complete(IShellService.Stub.asInterface(binder))
                else ready.completeExceptionally(IllegalStateException("$label mengirim layanan yang tidak aktif"))
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        bindService(ComponentName(BuildConfig.APPLICATION_ID, ShellService::class.java.name), connection)
        (withTimeoutOrNull(15_000) { ready.await() } ?: error("Layanan $label tidak menjawab")).also { service = it }
    }

    private companion object {
        const val REQUEST = 71
    }
}
