package com.mtzinstaller.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipFile

/**
 * Menyusun tema menjadi susunan koleksi lokal aplikasi Tema (`MIUI/theme/.data`), dipakai jika pintu lama
 * ApplyThemeForScreenshot sudah tidak ada. Tema dicatat apa adanya sebagai tema pihak ketiga: tidak ada berkas
 * lisensi yang dibuat atau diubah, jadi keputusan menerima tema tetap di aplikasi Tema.
 */
object ThemeLibrary {
    const val REMOTE_ROOT = "/sdcard/Android/data/com.android.thememanager/files/MIUI/theme"

    /** [files] = jalur relatif terhadap folder tema beserta SHA-1 isinya. */
    class Staged(val themeId: String, val dir: File, val files: Map<String, String>)

    /** Kode bagian menurut aplikasi Tema, atau null jika entri bukan bagian tema. */
    fun codeOf(entry: String): String? = when (entry.lowercase()) {
        "description.xml" -> null
        "framework-res" -> "framework"
        "lockscreen" -> "lockstyle"
        "com.android.systemui" -> "statusbar"
        "com.miui.home" -> "launcher"
        "com.android.contacts" -> "contact"
        "com.android.mms" -> "mms"
        "wallpaper/default_wallpaper.jpg", "wallpaper/default_wallpaper.png" -> "wallpaper"
        "wallpaper/default_lock_wallpaper.jpg", "wallpaper/default_lock_wallpaper.png" -> "lockscreen"
        "fonts/roboto-regular.ttf" -> "fonts"
        "fonts/droidsansfallback.ttf" -> "fonts_fallback"
        "boots/bootanimation.zip" -> "bootanimation"
        "ringtones/ringtone.mp3" -> "ringtone"
        "ringtones/notification.mp3" -> "notification"
        "ringtones/alarm.mp3" -> "alarm"
        else -> entry.takeIf { Regex("[A-Za-z0-9_.-]+").matches(it) && !it.startsWith(".") && !it.contains("..") }
    }

    fun stage(mtz: File, theme: MtzTheme, dir: File, now: Long = System.currentTimeMillis()): Staged {
        dir.deleteRecursively()
        val seed = sha1(mtz)
        val themeId = id("mtzet-theme:$seed")
        val files = linkedMapOf<String, String>()
        val subs = JSONArray()
        val previews = JSONArray()

        fun put(path: String, write: (File) -> Unit): File {
            val f = File(dir, path)
            f.parentFile?.mkdirs()
            write(f)
            files[path] = sha1(f)
            return f
        }

        ZipFile(mtz).use { z ->
            val platform = z.getEntry("description.xml")?.let { e ->
                Regex("<uiVersion>\\s*(\\d+)", RegexOption.IGNORE_CASE).find(z.getInputStream(e).use { it.readBytes().decodeToString() })?.groupValues?.get(1)?.toIntOrNull()
            } ?: 17
            val used = mutableSetOf<String>()
            z.entries().asSequence().filterNot { it.isDirectory }.forEach { e ->
                val copy = { f: File -> z.getInputStream(e).use { input -> f.outputStream().use { input.copyTo(it) } }; Unit }
                if (e.name.startsWith("preview/", true)) {
                    val name = e.name.substringAfterLast('/')
                    if (Regex("[A-Za-z0-9_.-]+\\.(jpg|jpeg|png|webp)", RegexOption.IGNORE_CASE).matches(name) && previews.length() < 12) {
                        put(".data/preview/theme/$themeId/$name", copy)
                        previews.put(name)
                    }
                    return@forEach
                }
                val code = codeOf(e.name) ?: return@forEach
                if (!used.add(code)) return@forEach
                val partId = id("mtzet-part:$seed:$code")
                val content = put(".data/content/$code/$partId.mrc", copy)
                val meta = meta(theme, partId, content, platform, now, JSONArray())
                    .put("parentResources", JSONArray().put(link("theme", themeId)))
                put(".data/meta/$code/$partId.mrm") { it.writeText(meta.toString()) }
                subs.put(link(code, partId))
            }
            check(subs.length() > 0) { "Tidak ada bagian tema yang dikenali di file ini" }
            val body = put(".data/content/theme/$themeId.mrc") { it.writeBytes(ByteArray(0)) }
            val meta = meta(theme, themeId, body, platform, now, previews)
                .put("contentPath", "$REMOTE_ROOT/.data/content/theme/$themeId.mrc")
                .put("subResources", subs)
            put(".data/meta/theme/$themeId.mrm") { it.writeText(meta.toString()) }
        }
        return Staged(themeId, dir, files)
    }

    private fun meta(t: MtzTheme, id: String, content: File, platform: Int, now: Long, previews: JSONArray) = JSONObject().apply {
        put("localId", id)
        put("hash", sha1(content))
        put("size", content.length())
        put("updatedTime", now)
        put("platform", platform)
        put("version", t.version)
        put("miuiAdapterVersion", "4.0")
        put("themeType", 0)
        put("price", -1)
        put("isThirdParties", true)
        put("titles", text(t.title))
        put("designers", text(t.author))
        put("authors", text(t.author))
        put("descriptions", text(t.description))
        put("builtInThumbnails", JSONObject().put("fallback", previews))
        put("builtInPreviews", JSONObject().put("fallback", previews))
        listOf("thumbnails", "previews", "parentResources", "subResources").forEach { put(it, JSONArray()) }
        put("extraMeta", JSONObject())
        listOf("onlineId", "assemblyId", "productId", "metaPath", "rightsPath", "contentPath").forEach { put(it, JSONObject.NULL) }
    }

    private fun text(s: String) = JSONObject().put("fallback", s)
    private fun link(code: String, id: String) = JSONObject().put("resourceCode", code).put("localId", id)
    private fun id(s: String) = UUID.nameUUIDFromBytes(s.toByteArray()).toString()

    fun sha1(f: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
