package com.mtzinstaller.app.data

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** Isi tema yang bisa dipasang lewat API resmi Android, tanpa aplikasi Tema, Shizuku, atau iAdb. */
enum class DirectItem(val label: String, val sound: Boolean = false) {
    HOME("Wallpaper layar utama"), LOCK("Wallpaper layar kunci"),
    RINGTONE("Nada dering", true), NOTIFICATION("Nada notifikasi", true), ALARM("Nada alarm", true),
}

object DirectInstaller {
    class Outcome(val done: List<DirectItem>, val failed: Map<DirectItem, String>, val needsPermission: Boolean)

    private fun entry(z: ZipFile, base: String, vararg ext: String): ZipEntry? = ext.firstNotNullOfOrNull { z.getEntry("$base.$it") }
    private fun image(z: ZipFile, name: String) = entry(z, "wallpaper/$name", "jpg", "png", "webp", "jpeg")
    private fun audio(z: ZipFile, name: String) = entry(z, "ringtones/$name", "mp3", "ogg", "wav", "m4a")

    private fun find(z: ZipFile, item: DirectItem): ZipEntry? = when (item) {
        DirectItem.HOME -> image(z, "default_wallpaper")
        // Tema tanpa gambar khusus layar kunci memakai gambar yang sama
        DirectItem.LOCK -> image(z, "default_lock_wallpaper") ?: image(z, "default_wallpaper")
        DirectItem.RINGTONE -> audio(z, "ringtone")
        DirectItem.NOTIFICATION -> audio(z, "notification")
        DirectItem.ALARM -> audio(z, "alarm")
    }

    fun available(mtz: File): List<DirectItem> = runCatching { ZipFile(mtz).use { z -> DirectItem.entries.filter { find(z, it) != null } } }.getOrDefault(emptyList())

    fun apply(context: Context, mtz: File, title: String, items: Set<DirectItem>): Outcome {
        val canSound = Settings.System.canWrite(context)
        val done = mutableListOf<DirectItem>()
        val failed = mutableMapOf<DirectItem, String>()
        ZipFile(mtz).use { z ->
            items.sorted().filter { !it.sound || canSound }.forEach { item ->
                val e = find(z, item) ?: return@forEach
                runCatching { if (item.sound) sound(context, z, e, title, item) else wallpaper(context, z, e, item) }
                    .onSuccess { done += item }
                    .onFailure { failed[item] = it.message ?: it.javaClass.simpleName }
            }
        }
        return Outcome(done, failed, !canSound && items.any { it.sound })
    }

    private fun wallpaper(context: Context, z: ZipFile, e: ZipEntry, item: DirectItem) {
        val where = if (item == DirectItem.HOME) WallpaperManager.FLAG_SYSTEM else WallpaperManager.FLAG_LOCK
        val id = z.getInputStream(e).use { WallpaperManager.getInstance(context).setStream(it, null, true, where) }
        check(id != 0) { "ditolak sistem" }
    }

    private fun sound(context: Context, z: ZipFile, e: ZipEntry, title: String, item: DirectItem) {
        val (folder, flag, type) = when (item) {
            DirectItem.RINGTONE -> Triple(Environment.DIRECTORY_RINGTONES, MediaStore.Audio.Media.IS_RINGTONE, RingtoneManager.TYPE_RINGTONE)
            DirectItem.NOTIFICATION -> Triple(Environment.DIRECTORY_NOTIFICATIONS, MediaStore.Audio.Media.IS_NOTIFICATION, RingtoneManager.TYPE_NOTIFICATION)
            else -> Triple(Environment.DIRECTORY_ALARMS, MediaStore.Audio.Media.IS_ALARM, RingtoneManager.TYPE_ALARM)
        }
        val ext = e.name.substringAfterLast('.').lowercase()
        val cr = context.contentResolver
        val uri = cr.insert(
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "${title.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim()} ${item.label}.$ext")
                put(MediaStore.MediaColumns.MIME_TYPE, when (ext) { "ogg" -> "audio/ogg"; "wav" -> "audio/x-wav"; "m4a" -> "audio/mp4"; else -> "audio/mpeg" })
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/MTZet")
                put(flag, true)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            },
        ) ?: error("file suara tidak bisa disimpan")
        try {
            cr.openOutputStream(uri)!!.use { out -> z.getInputStream(e).use { it.copyTo(out) } }
            cr.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            RingtoneManager.setActualDefaultRingtoneUri(context, type, uri)
        } catch (ex: Exception) {
            cr.delete(uri, null, null)
            throw ex
        }
    }
}
