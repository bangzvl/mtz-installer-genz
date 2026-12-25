package com.mtzinstaller.app.data

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Bagian tema yang bisa dipilih atau digabung. */
enum class ThemePart(val label: String) {
    ICONS("Ikon"), WALLPAPER("Wallpaper"), LOCK("Layar kunci"), FONT("Font"),
    STATUS_BAR("Bilah status"), SOUND("Suara"), OTHER("Aplikasi lain"),
}

object MtzTools {

    data class Report(val parts: Set<ThemePart>, val lockScript: Boolean, val entries: Int, val broken: String? = null)

    /** null = data umum (deskripsi, pratinjau) yang selalu ikut. */
    fun partOf(entry: String): ThemePart? {
        val n = entry.lowercase()
        return when {
            n == "description.xml" || n.startsWith("preview/") || n.startsWith("plugin_config") -> null
            n.startsWith("icons") -> ThemePart.ICONS
            n.startsWith("wallpaper/") || n.startsWith("miwallpaper") || n.startsWith("videowallpaper") -> ThemePart.WALLPAPER
            n.startsWith("lockscreen") || n.startsWith("lockstyle") -> ThemePart.LOCK
            n.startsWith("fonts") -> ThemePart.FONT
            n.startsWith("com.android.systemui") || n.startsWith("miui.systemui") -> ThemePart.STATUS_BAR
            n.startsWith("ringtones/") || n.startsWith("audioeffect") -> ThemePart.SOUND
            else -> ThemePart.OTHER
        }
    }

    /** Membaca semua entri supaya file yang terpotong atau rusak ketahuan. */
    fun inspect(file: File): Report {
        val parts = mutableSetOf<ThemePart>()
        var script = false
        var count = 0
        return try {
            ZipFile(file).use { z ->
                z.entries().asSequence().filterNot { it.isDirectory }.forEach { e ->
                    count++
                    val part = partOf(e.name)
                    part?.let(parts::add)
                    val buf = ByteArray(64 * 1024)
                    z.getInputStream(e).use { while (it.read(buf) >= 0) Unit }
                    if (part == ThemePart.LOCK && !script) script = hasScript(z, e)
                }
            }
            Report(parts, script, count)
        } catch (e: Exception) {
            Report(parts, script, count, e.message ?: "tidak bisa dibaca")
        }
    }

    /** Layar kunci MAML menyimpan skripnya di advance/manifest.xml. */
    private fun hasScript(z: ZipFile, e: ZipEntry): Boolean {
        if (e.name.endsWith("advance/manifest.xml", true)) return true
        return runCatching {
            ZipInputStream(z.getInputStream(e)).use { zis ->
                generateSequence { zis.nextEntry }.any { it.name.endsWith("advance/manifest.xml", true) }
            }
        }.getOrDefault(false)
    }

    /** Menyalin [source] ke [dest] dengan hanya bagian [keep]. */
    fun filter(source: File, dest: File, keep: Set<ThemePart>) {
        ZipFile(source).use { z ->
            ZipOutputStream(dest.outputStream().buffered()).use { out ->
                z.entries().asSequence()
                    .filter { !it.isDirectory && safe(it.name) }
                    .filter { e -> partOf(e.name).let { it == null || it in keep } }
                    .forEach { copy(z, it, out) }
            }
        }
    }

    /** Membuat tema baru dari bagian beberapa tema. Nama desainer asli tetap dicantumkan. */
    fun merge(title: String, sources: Map<ThemePart, MtzTheme>, dest: File) {
        require(sources.isNotEmpty()) { "Pilih minimal satu bagian" }
        val authors = sources.values.map { it.author }.distinct().joinToString(", ")
        ZipOutputStream(dest.outputStream().buffered()).use { out ->
            val written = mutableSetOf("description.xml")
            out.putNextEntry(ZipEntry("description.xml"))
            out.write(
                """<?xml version="1.0" encoding="utf-8"?>
<theme>
  <title>${escape(title)}</title>
  <designer>${escape(authors)}</designer>
  <author>${escape(authors)}</author>
  <version>1.0</version>
  <uiVersion>${uiVersion(File(sources.values.first().filePath))}</uiVersion>
  <description>${escape("Gabungan dari " + sources.values.map { it.title }.distinct().joinToString(", "))}</description>
</theme>
""".toByteArray(),
            )
            out.closeEntry()
            val previewFrom = sources[ThemePart.ICONS] ?: sources[ThemePart.WALLPAPER] ?: sources.values.first()
            sources.entries.groupBy({ it.value }, { it.key }).forEach { (theme, parts) ->
                ZipFile(File(theme.filePath)).use { z ->
                    z.entries().asSequence().filter { !it.isDirectory && safe(it.name) }.forEach { e ->
                        val part = partOf(e.name)
                        val take = if (part == null) theme.id == previewFrom.id && e.name.startsWith("preview/", true) else part in parts
                        if (take && written.add(e.name)) copy(z, e, out)
                    }
                }
            }
        }
    }

    private fun uiVersion(file: File): String = runCatching {
        ZipFile(file).use { z ->
            val xml = z.getInputStream(z.getEntry("description.xml")).use { it.readBytes().decodeToString() }
            Regex("<uiVersion>\\s*(\\d+)\\s*</uiVersion>", RegexOption.IGNORE_CASE).find(xml)?.groupValues?.get(1)
        }
    }.getOrNull() ?: "14"

    private fun copy(z: ZipFile, e: ZipEntry, out: ZipOutputStream) {
        out.putNextEntry(ZipEntry(e.name))
        z.getInputStream(e).use { it.copyTo(out) }
        out.closeEntry()
    }

    private fun safe(name: String) = !name.startsWith("/") && name.split('/').none { it == ".." }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
