package com.mtzinstaller.app

import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.data.MtzTools
import com.mtzinstaller.app.data.ThemeLibrary
import com.mtzinstaller.app.data.ThemePart
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class MtzToolsTest {
    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { b ->
        ZipOutputStream(b).use { z -> entries.forEach { (n, d) -> z.putNextEntry(ZipEntry(n)); z.write(d); z.closeEntry() } }
    }.toByteArray()

    private fun file(vararg entries: Pair<String, ByteArray>): File = File.createTempFile("ujit", ".mtz").apply { writeBytes(zip(*entries)); deleteOnExit() }

    private fun theme(id: String, title: String, author: String, f: File) = MtzTheme(id, title, author, "1", "", f.length(), f.path, null, 0)

    private fun names(f: File) = ZipFile(f).use { z -> z.entries().asSequence().map { it.name }.toSet() }

    private val desc = "description.xml" to "<theme><title>A</title><uiVersion>17</uiVersion></theme>".toByteArray()
    private val icons = "icons" to zip("res/x.png" to byteArrayOf(1))
    private val lock = "lockscreen" to zip("advance/manifest.xml" to "<Lockscreen/>".toByteArray())
    private val wall = "wallpaper/default_wallpaper.jpg" to byteArrayOf(2)

    @Test
    fun inspectFindsPartsAndScript() {
        val r = MtzTools.inspect(file(desc, icons, lock, wall))
        assertEquals(setOf(ThemePart.ICONS, ThemePart.LOCK, ThemePart.WALLPAPER), r.parts)
        assertTrue(r.lockScript)
        assertEquals(null, r.broken)
    }

    @Test
    fun inspectReportsTruncatedFile() {
        val f = file(desc, icons)
        f.writeBytes(f.readBytes().copyOf(40))
        assertNotNull(MtzTools.inspect(f).broken)
    }

    @Test
    fun filterKeepsOnlyChosenParts() {
        val out = File.createTempFile("ujio", ".mtz")
        MtzTools.filter(file(desc, icons, lock, wall), out, setOf(ThemePart.ICONS))
        assertEquals(setOf("description.xml", "icons"), names(out))
    }

    @Test
    fun filterDropsUnsafeNames() {
        val out = File.createTempFile("ujio", ".mtz")
        MtzTools.filter(file(desc, icons, "fonts/../../x.ttf" to byteArrayOf(1)), out, ThemePart.entries.toSet())
        assertFalse(names(out).any { ".." in it })
    }

    @Test
    fun mergeTakesEachPartFromItsSourceAndKeepsAuthors() {
        val a = theme("a", "A", "Budi & Co", file(desc, icons, "wallpaper/default_wallpaper.jpg" to byteArrayOf(9)))
        val b = theme("b", "B", "Sari", file(desc, wall, lock))
        val out = File.createTempFile("ujim", ".mtz")
        MtzTools.merge("Campuran <1>", mapOf(ThemePart.ICONS to a, ThemePart.WALLPAPER to b), out)
        assertEquals(setOf("description.xml", "icons", "wallpaper/default_wallpaper.jpg"), names(out))
        ZipFile(out).use { z ->
            assertEquals(2, z.getInputStream(z.getEntry("wallpaper/default_wallpaper.jpg")).read())
            val xml = z.getInputStream(z.getEntry("description.xml")).readBytes().decodeToString()
            assertTrue("Budi &amp; Co, Sari" in xml)
            assertTrue("Campuran &lt;1&gt;" in xml)
            assertTrue("<uiVersion>17</uiVersion>" in xml)
        }
    }

    @Test
    fun libraryLinksPartsAndRecordsHashes() {
        val src = file(desc, icons, lock, wall, "preview/preview_launcher_0.jpg" to byteArrayOf(3), "../jahat" to byteArrayOf(1))
        val dir = File.createTempFile("koleksi", "").apply { delete() }
        val st = ThemeLibrary.stage(src, theme("a", "A \"x\"", "Budi", src), dir, 5)
        val root = File(dir, ".data")
        val meta = JSONObject(File(root, "meta/theme/${st.themeId}.mrm").readText())
        val subs = meta.getJSONArray("subResources").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        assertEquals(setOf("icons", "lockstyle", "wallpaper"), subs.map { it.getString("resourceCode") }.toSet())
        subs.forEach { sub ->
            val code = sub.getString("resourceCode")
            val part = JSONObject(File(root, "meta/$code/${sub.getString("localId")}.mrm").readText())
            assertEquals(ThemeLibrary.sha1(File(root, "content/$code/${sub.getString("localId")}.mrc")), part.getString("hash"))
            assertEquals(st.themeId, part.getJSONArray("parentResources").getJSONObject(0).getString("localId"))
        }
        assertEquals(17, meta.getInt("platform"))
        assertTrue(meta.getBoolean("isThirdParties"))
        assertTrue(File(root, "preview/theme/${st.themeId}/preview_launcher_0.jpg").exists())
        assertFalse(dir.walk().any { "jahat" in it.name || it.extension == "mra" })
    }
}
