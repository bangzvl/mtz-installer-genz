package com.mtzinstaller.app.data

import android.app.WallpaperManager
import android.content.Context
import java.io.File
import java.util.zip.ZipFile

/** Memasang wallpaper dari .mtz lewat API resmi Android, tanpa aplikasi Tema dan tanpa izin khusus. */
object WallpaperSetter {
    private fun find(z: ZipFile, name: String) = listOf("jpg", "png", "webp", "jpeg").firstNotNullOfOrNull { z.getEntry("wallpaper/$name.$it") }

    /** Mengembalikan tempat yang berhasil dipasangi, misalnya "layar utama". */
    fun apply(context: Context, mtz: File): List<String> = ZipFile(mtz).use { z ->
        val wm = WallpaperManager.getInstance(context)
        val home = find(z, "default_wallpaper")
        val lock = find(z, "default_lock_wallpaper")
        buildList {
            home?.let { e -> z.getInputStream(e).use { wm.setStream(it, null, true, WallpaperManager.FLAG_SYSTEM) }; add("layar utama") }
            (lock ?: home)?.let { e -> z.getInputStream(e).use { wm.setStream(it, null, true, WallpaperManager.FLAG_LOCK) }; add("layar kunci") }
        }
    }
}
