package com.mtzinstaller.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mtzinstaller.app.data.MtzParser
import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.data.MtzTools
import com.mtzinstaller.app.data.ThemeInstaller
import com.mtzinstaller.app.data.ThemePart
import com.mtzinstaller.app.data.ThemeStore
import com.mtzinstaller.app.shell.LinkState
import com.mtzinstaller.app.shell.Method
import com.mtzinstaller.app.shell.ShellBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class Screen { HOME, THEMES, MIX, TOOLS, GUARD, LINK, DETAIL, INSTALL, HELP }

enum class Phase { WORKING, OPENED, DONE, FAILED }

/** Keadaan layar "Memasang". */
data class InstallState(
    val theme: MtzTheme,
    val phase: Phase = Phase.WORKING,
    val prepared: Boolean = false,
    /** Bagian yang dipilih; null = seluruh tema. */
    val parts: Set<ThemePart>? = null,
    val routeLabel: String? = null,
    val hasNext: Boolean = false,
    val error: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()
    private val store = ThemeStore(app)
    private val prefs = app.getSharedPreferences("pasang_tema", Context.MODE_PRIVATE)
    private val logFile = File(app.filesDir, "aktivitas.log")

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    var themes by mutableStateOf(store.load().sortedByDescending { it.addedAt })
        private set
    var busy by mutableStateOf<String?>(null)
        private set

    // ---------- Navigasi ----------
    val stack = mutableStateListOf(Screen.HOME)
    val screen: Screen get() = stack.last()

    fun open(s: Screen) {
        if (s == screen) return
        if (s.ordinal <= Screen.GUARD.ordinal) {
            stack.clear()
            if (s != Screen.HOME) stack.add(Screen.HOME)
        }
        stack.add(s)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    // ---------- Popup Facebook ----------
    var showFollow by mutableStateOf(!prefs.getBoolean("follow_hidden", false))
        private set

    fun closeFollow(never: Boolean) {
        if (never) prefs.edit().putBoolean("follow_hidden", true).apply()
        showFollow = false
    }

    // ---------- Koneksi ----------
    var method by mutableStateOf(if (prefs.getString("method", null) == Method.ROOT.name) Method.ROOT else Method.SHIZUKU)
        private set
    var shizuku by mutableStateOf(LinkState.NOT_RUNNING)
        private set
    var root by mutableStateOf(LinkState.NO_PERMISSION)
        private set
    val connected: Boolean get() = (if (method == Method.ROOT) root else shizuku) == LinkState.READY

    var themeAppVersion by mutableStateOf<String?>(null)
        private set
    var tester by mutableStateOf(ThemeInstaller.TesterState.MISSING)
        private set
    var themeAppUpdated by mutableStateOf(false)
        private set

    fun refresh() {
        shizuku = ShellBridge.shizukuState(ctx)
        themeAppVersion = ThemeInstaller.themeManagerVersion(ctx)
        tester = ThemeInstaller.testerState(ctx)
        themeAppUpdated = ThemeInstaller.isThemeManagerUpdated(ctx)
    }

    fun connectShizuku() {
        refresh()
        when (shizuku) {
            LinkState.READY -> useMethod(Method.SHIZUKU)
            LinkState.NO_PERMISSION -> { useMethod(Method.SHIZUKU); ShellBridge.requestShizukuPermission() }
            LinkState.NOT_RUNNING -> openApp(ShellBridge.SHIZUKU_PACKAGE)
            else -> openStore(ShellBridge.SHIZUKU_PACKAGE)
        }
    }

    fun connectRoot() = work("Meminta izin root…") {
        val ok = ShellBridge.checkRoot()
        root = if (ok) LinkState.READY else LinkState.NOT_RUNNING
        if (ok) useMethod(Method.ROOT)
        log(if (ok) "Root diizinkan" else "Root tidak tersedia")
        say(if (ok) "Root terhubung" else "Root tidak tersedia atau ditolak")
    }

    private fun useMethod(m: Method) {
        method = m
        prefs.edit().putString("method", m.name).apply()
    }

    fun openApp(pkg: String) {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) openStore(pkg) else ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openStore(pkg: String) = openUrl("market://details?id=$pkg", "https://play.google.com/store/apps/details?id=$pkg")

    fun openUrl(vararg urls: String) {
        val opened = urls.any { url ->
            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        }
        if (!opened) say("Tidak ada aplikasi untuk membuka tautan ini")
    }

    private val stopObserving = ShellBridge.observe { viewModelScope.launch { refresh() } }

    init {
        refresh()
    }

    override fun onCleared() = stopObserving()

    // ---------- Impor ----------
    var selected by mutableStateOf<MtzTheme?>(null)
        private set
    var report by mutableStateOf<MtzTools.Report?>(null)
        private set
    var picked by mutableStateOf<Set<ThemePart>>(emptySet())
        private set

    fun importFile(uri: Uri) = work("Membaca file tema…") {
        val name = displayName(uri)
        val theme = withContext(Dispatchers.IO) {
            val tmp = File(ctx.cacheDir, "impor.mtz")
            try {
                val input = ctx.contentResolver.openInputStream(uri) ?: error("File tidak bisa dibuka")
                input.use { src -> tmp.outputStream().use { src.copyTo(it) } }
                register(tmp, name)
            } finally {
                tmp.delete()
            }
        }
        save(listOf(theme) + themes)
        log("Impor ${theme.title} (${name ?: "?"})")
        show(theme)
    }

    fun show(theme: MtzTheme) {
        selected = theme
        report = null
        picked = emptySet()
        open(Screen.DETAIL)
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { MtzTools.inspect(File(theme.filePath)) }
            if (selected?.id == theme.id) {
                report = r
                picked = r.parts
            }
        }
    }

    fun togglePart(p: ThemePart) {
        picked = if (p in picked) picked - p else picked + p
    }

    fun delete(theme: MtzTheme) {
        (listOf(theme.filePath) + listOfNotNull(theme.previewPath) + theme.extraPreviews).forEach { File(it).delete() }
        save(themes.filterNot { it.id == theme.id })
        log("Hapus ${theme.title}")
        back()
        say("${theme.title} dihapus dari koleksi")
    }

    // ---------- Pasang ----------
    var install by mutableStateOf<InstallState?>(null)
        private set
    private var routes: List<ThemeInstaller.Route> = emptyList()
    private var routeIndex by mutableIntStateOf(0)

    fun startInstall(theme: MtzTheme, parts: Set<ThemePart>? = null) {
        if (install?.phase == Phase.WORKING) return
        install = InstallState(theme, parts = parts)
        open(Screen.INSTALL)
        viewModelScope.launch {
            try {
                refresh()
                val exported = withContext(Dispatchers.IO) {
                    val source = File(theme.filePath)
                    // Tema utuh dikirim apa adanya, karena sebagian versi Tema menolak file yang diubah
                    val all = MtzTools.inspect(source)
                    all.broken?.let { error("File rusak: $it") }
                    if (parts == null || parts == all.parts) {
                        ThemeInstaller.exportToPublic(ctx, theme)
                    } else {
                        val tmp = File(ctx.cacheDir, "sebagian.mtz")
                        try {
                            MtzTools.filter(source, tmp, parts)
                            ThemeInstaller.exportToPublic(ctx, theme.copy(filePath = tmp.absolutePath))
                        } finally {
                            tmp.delete()
                        }
                    }
                }
                log("Siapkan ${theme.title} di ${exported.path}")
                install = install?.copy(prepared = true)
                routes = ThemeInstaller.routes(ctx, exported, connected) { ShellBridge.exec(method, it) }
                routeIndex = 0
                runRoute()
            } catch (e: Exception) {
                fail(e.localizedMessage ?: e.javaClass.simpleName)
            }
        }
    }

    /** Mengulang dari awal dengan bagian yang sama seperti pilihan pengguna. */
    fun retryInstall() {
        install?.let { startInstall(it.theme, it.parts) }
    }

    fun tryNextRoute() {
        if (install == null) return
        routeIndex++
        viewModelScope.launch { runRoute() }
    }

    /** Mencoba cara mulai dari [routeIndex] sampai ada yang berhasil membuka aplikasi Tema. */
    private suspend fun runRoute() {
        install = install?.copy(phase = Phase.WORKING, error = null)
        var last: String? = null
        while (routeIndex < routes.size) {
            val r = routes[routeIndex]
            val err = r.run()
            log("${r.label}: ${err ?: "aplikasi Tema terbuka"}")
            if (err == null) {
                install = install?.copy(phase = Phase.OPENED, routeLabel = r.label, hasNext = routeIndex < routes.lastIndex)
                return
            }
            last = err
            routeIndex++
        }
        fail(last ?: if (connected) "Semua cara sudah dicoba" else "Aplikasi Tema mengunci pemasangan. Hubungkan Shizuku lalu coba lagi.")
    }

    private fun fail(message: String) {
        log("Gagal: $message")
        install = install?.copy(phase = Phase.FAILED, error = message)
    }

    fun confirmInstalled() {
        val t = install?.theme ?: return
        val now = System.currentTimeMillis()
        save(themes.map { if (it.id == t.id) it.copy(lastInstalledAt = now, installCount = it.installCount + 1) else it })
        log("Berhasil: ${t.title} lewat ${install?.routeLabel}")
        install = install?.copy(phase = Phase.DONE)
    }

    val lastInstalled: MtzTheme? get() = themes.filter { it.lastInstalledAt != null }.maxByOrNull { it.lastInstalledAt ?: 0 }

    // ---------- Gabung ----------
    fun merge(title: String, sources: Map<ThemePart, MtzTheme>, thenInstall: Boolean) = work("Menggabungkan tema…") {
        val theme = withContext(Dispatchers.IO) {
            val tmp = File(ctx.cacheDir, "gabung.mtz")
            try {
                MtzTools.merge(title.ifBlank { "Campuran" }, sources, tmp)
                register(tmp, "$title.mtz").copy(sourceId = MERGED)
            } finally {
                tmp.delete()
            }
        }
        save(listOf(theme) + themes)
        log("Gabung ${theme.title} dari ${sources.values.map { it.title }.distinct()}")
        if (thenInstall) startInstall(theme) else { open(Screen.THEMES); say("${theme.title} tersimpan di koleksi") }
    }

    suspend fun partsOf(theme: MtzTheme): Set<ThemePart> = withContext(Dispatchers.IO) { MtzTools.inspect(File(theme.filePath)).parts }

    // ---------- Alat ----------
    fun share(theme: MtzTheme) = work("Menyiapkan file…") {
        val exported = withContext(Dispatchers.IO) { ThemeInstaller.exportToPublic(ctx, theme) }
        if (!ThemeInstaller.openWithOtherApp(ctx, exported)) say("Tidak ada aplikasi untuk membagikan file")
    }

    /** Mengembalikan aplikasi Tema ke versi pabrik; hanya dipanggil setelah pengguna menyetujui dialog. */
    fun revertThemeApp() = work("Menghapus update aplikasi Tema…") {
        val before = themeAppVersion
        val r = ShellBridge.exec(method, listOf("pm", "uninstall-system-updates", ThemeInstaller.THEME_MANAGER))
        refresh()
        log("Hapus update Tema: $before menjadi $themeAppVersion, ${r.output.take(200)}")
        say(
            when {
                !themeAppUpdated && themeAppVersion != before -> "Aplikasi Tema kembali ke versi $themeAppVersion"
                r.ok && r.output.contains("Success") -> "Selesai. Versi Tema sekarang $themeAppVersion"
                else -> "Gagal: ${r.output.lineSequence().firstOrNull().orEmpty().take(120)}"
            },
        )
    }

    fun openThemeApp() {
        if (!ThemeInstaller.openThemeManager(ctx)) say("Aplikasi Tema tidak ditemukan")
    }

    fun openThemeAppInfo() {
        ThemeInstaller.openThemeManagerAppInfo(ctx)
    }

    var logLines by mutableStateOf(runCatching { logFile.readLines() }.getOrDefault(emptyList()))
        private set

    fun fullReport(): String = ThemeInstaller.diagnose(ctx) +
        "\nShizuku   : $shizuku, metode $method\nVersi app : ${BuildConfig.VERSION_NAME}\n\n-- Aktivitas --\n" + logLines.joinToString("\n")

    private fun log(text: String) {
        val line = SimpleDateFormat("dd/MM HH.mm", Locale.ROOT).format(Date()) + "  " + text.replace('\n', ' ')
        logLines = (logLines + line).takeLast(120)
        val snapshot = logLines
        viewModelScope.launch(Dispatchers.IO) { runCatching { logFile.writeText(snapshot.joinToString("\n")) } }
    }

    // ---------- Pembantu ----------
    fun say(text: String) {
        _messages.tryEmit(text)
    }

    private fun work(label: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = label
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                log("Galat: ${e.message}")
                say(e.localizedMessage ?: "Terjadi kesalahan")
            } finally {
                busy = null
            }
        }
    }

    private fun save(list: List<MtzTheme>) {
        themes = list
        store.save(list)
    }

    private fun register(source: File, displayName: String?): MtzTheme {
        val id = UUID.randomUUID().toString()
        val dest = File(File(ctx.filesDir, "themes").apply { mkdirs() }, "$id.mtz")
        source.copyTo(dest, overwrite = true)
        val meta = try {
            MtzParser.parse(dest)
        } catch (e: Exception) {
            dest.delete()
            throw e
        }
        return MtzTheme(
            id = id,
            title = meta.title ?: displayName?.substringBeforeLast('.') ?: "Tema tanpa nama",
            author = meta.author ?: "Tidak diketahui",
            version = meta.version ?: "-",
            description = meta.description.orEmpty(),
            sizeBytes = dest.length(),
            filePath = dest.absolutePath,
            previewPath = meta.preview?.let { savePreview(id, it) },
            extraPreviews = meta.previews.drop(1).mapIndexedNotNull { i, b -> savePreview("${id}_${i + 1}", b) },
            addedAt = System.currentTimeMillis(),
        )
    }

    private fun displayName(uri: Uri): String? = if (uri.scheme == "file") uri.lastPathSegment else runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

    private fun savePreview(id: String, bytes: ByteArray): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outHeight / sample > 1200 || bounds.outWidth / sample > 1200) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return@runCatching null
        val out = File(File(ctx.filesDir, "previews").apply { mkdirs() }, "$id.jpg")
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bmp.recycle()
        out.absolutePath
    }.getOrNull()

    companion object {
        const val MERGED = "gabungan"
        const val FACEBOOK = "https://www.facebook.com/share/1dkTiYyxLe/"
    }
}
