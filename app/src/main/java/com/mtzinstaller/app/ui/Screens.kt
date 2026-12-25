package com.mtzinstaller.app.ui

import android.os.Build
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mtzinstaller.app.BuildConfig
import com.mtzinstaller.app.MainViewModel
import com.mtzinstaller.app.Phase
import com.mtzinstaller.app.R
import com.mtzinstaller.app.Screen
import com.mtzinstaller.app.data.DirectItem
import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.data.ThemeInstaller
import com.mtzinstaller.app.data.ThemePart
import com.mtzinstaller.app.shell.LinkState
import com.mtzinstaller.app.shell.Method

private val Sky = Color(0xFF38BDF8)
private val Orange = Color(0xFFFB923C)
private val Violet = Color(0xFF7C5CF6)
private val Leaf = Color(0xFF22C55E)

private fun size(b: Long) = if (b >= 1_000_000) "${b / 1_000_000} MB" else "${(b / 1000).coerceAtLeast(1)} KB"
private fun ago(t: Long?) = t?.let { DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString() } ?: "Belum dipasang"

private const val REVERT_TEXT = "Aplikasi Tema dikembalikan ke versi pabrik. Tema yang sedang dipakai mungkin kembali ke bawaan. " +
    "Cara ini tidak berhasil di semua HP, dan aplikasi Tema bisa diperbarui lagi kapan saja dari GetApps."

// ---------- 1. Beranda ----------
@Composable
fun HomeScreen(vm: MainViewModel, pick: () -> Unit) {
    val direct = vm.direct
    val hasThemes = vm.themeAppVersion != null
    val ready = vm.canInstall
    val via = if (direct) "Langsung" else vm.active?.label
    Page(
        vm,
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(1f)) {
                    Title("MTZet")
                    Text("V${BuildConfig.VERSION_NAME}", color = C.Sub, fontSize = 14.sp, fontStyle = FontStyle.Italic)
                }
                val c = if (ready) C.GreenText else C.OrangeText
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(Color(0xFF1B1C24)).border(1.dp, c.copy(alpha = 0.4f), CircleShape)
                        .clickable(role = Role.Button) { vm.open(Screen.LINK) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                    Text(via ?: if (hasThemes) "Terkunci" else "Tidak siap", color = c, fontSize = 15.sp)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.open(Screen.HELP) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Help, "Bantuan", Modifier.size(28.dp), tint = C.Ink)
                }
            }
        },
        first = {
            // Ponsel sengaja menonjol di atas kartu, seperti di prototipe
            Box {
                Row(
                    Modifier.align(Alignment.BottomStart).padding(top = 22.dp).fillMaxWidth().cardLook(Tint.Violet, 28.dp).clickable(role = Role.Button) { vm.open(Screen.LINK) }
                        .heightIn(min = 90.dp).padding(start = 20.dp, end = 122.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Strong(deviceName(), size = 19)
                        Soft("${systemName()}, Android ${Build.VERSION.RELEASE}")
                    }
                    Arrow()
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp).size(116.dp, 112.dp).clipToBounds()) {
                    Phone(null, 80.dp, 13f, Modifier.align(Alignment.TopCenter).padding(top = 12.dp).wrapContentHeight(Alignment.Top, unbounded = true))
                }
            }
            Card(if (ready) Tint.Green else Tint.Red, padding = PaddingValues(20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val c = if (ready) C.Green else Color(0xFFDC2626)
                    Box(Modifier.size(52.dp).shadow(18.dp, CircleShape, ambientColor = c, spotColor = c).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
                        Icon(if (ready) Icons.Check else Icons.Warn, null, Modifier.size(30.dp), tint = Color.White)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Title(
                            when {
                                !hasThemes -> "Aplikasi Tema tidak ada"
                                ready -> "Siap memasang tema"
                                else -> "Pemasangan terkunci"
                            },
                            size = 21,
                        )
                        Soft(
                            when {
                                direct -> "Langsung, tanpa aplikasi tambahan"
                                via != null -> "Lewat $via"
                                hasThemes -> "Oleh aplikasi Tema versi ${vm.themeAppVersion}"
                                else -> "Diperlukan untuk memasang .mtz"
                            },
                            size = 15,
                        )
                        Soft(
                            when {
                                !hasThemes -> "Aplikasi ini hanya untuk HP Xiaomi, Redmi, dan POCO."
                                ready -> "Pilih file, lalu tekan Terapkan."
                                else -> "Wallpaper dan nada tetap bisa dipasang langsung."
                            },
                        )
                    }
                }
                Timeline(
                    listOf("Buka kunci" to if (ready) "Selesai" else "Berikutnya", "Pilih file" to if (ready) "Berikutnya" else "Nanti", "Terapkan" to "Nanti"),
                    if (ready) 1 else 0,
                )
            }
            if (ready || !hasThemes) BigButton("Pilih file .mtz", Icons.Folder, onClick = pick)
            else {
                BigButton("Buka kunci", Icons.Lock) { vm.showUnlock = true }
                BigButton("Pilih file .mtz", Icons.Folder, primary = false, onClick = pick)
            }
        },
        second = {
            vm.lastInstalled?.let { t ->
                Section("Terakhir dipasang", Sky)
                Card(Tint.Blue, padding = listPadding, onClick = { vm.open(Screen.GUARD) }) {
                    Item(t.title, ago(t.lastInstalledAt), lead = { Phone(t, 40.dp) }) { Arrow() }
                }
            }
            Section("Syarat pemasangan", Leaf)
            Card(padding = listPadding) {
                Item("Aplikasi Tema", vm.themeAppVersion?.let { "Versi $it" } ?: "Tidak ditemukan", lead = { Dot(if (hasThemes) Mood.Good else Mood.Bad) }) {
                    Chip(if (hasThemes) "Siap" else "Tidak ada", if (hasThemes) Mood.Good else Mood.Bad)
                }
                Divider()
                Item(
                    "Pintu pemasangan",
                    when (vm.tester) {
                        ThemeInstaller.TesterState.USABLE -> "Terbuka untuk aplikasi lain"
                        ThemeInstaller.TesterState.LOCKED -> "Dikunci oleh aplikasi Tema"
                        ThemeInstaller.TesterState.MISSING -> if (vm.connected) "Tidak ada, memakai koleksi Tema" else "Tidak ada di versi ini"
                    },
                    lead = { Dot(if (direct) Mood.Good else Mood.Warn) },
                ) { Chip(if (direct) "Terbuka" else if (vm.tester == ThemeInstaller.TesterState.LOCKED) "Terkunci" else "Tidak ada", if (direct) Mood.Good else Mood.Warn) }
                Divider()
                Item(
                    "Shizuku atau iAdb",
                    vm.active?.let { "${it.label} tersambung" } ?: "Cadangan jika terkunci",
                    onClick = { vm.open(Screen.LINK) },
                    lead = { if (vm.connected) Dot(Mood.Good) else IconTile(Icons.Wifi, Tile.Slate, 32.dp) },
                ) { Chip(if (vm.connected) "Aktif" else "Opsional", if (vm.connected) Mood.Good else Mood.Info) }
            }
        },
    )
}

/** Nama pasar ("Xiaomi 17") jika sistem menyediakannya, selain itu kode model. */
private fun deviceName(): String = runCatching {
    Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, "ro.product.marketname") as String
}.getOrNull()?.ifBlank { null } ?: Build.MODEL.let { if (it.startsWith(Build.MANUFACTURER, true)) it else "${Build.MANUFACTURER} $it" }

/** "OS4.0.2.0.XPCIDXM" menjadi "HyperOS 4.0"; versi lain ditampilkan apa adanya. */
private fun systemName(): String {
    val rom = Build.VERSION.INCREMENTAL
    return Regex("^OS(\\d+\\.\\d+)").find(rom)?.let { "HyperOS ${it.groupValues[1]}" } ?: Regex("^V(\\d+)").find(rom)?.let { "MIUI ${it.groupValues[1]}" } ?: rom
}

private val listPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)

// ---------- 2. Koneksi ----------
@Composable
fun LinkScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(vm.preferred.ordinal) }
    val m = Method.entries[tab]
    val name = m.label
    val state = vm.links[m] ?: LinkState.NOT_RUNNING
    val dev = "Buka Opsi pengembang" to "Tekan versi OS tujuh kali di menu Tentang ponsel."
    val wifi = "Nyalakan Proses debug nirkabel" to "Setelan, Setelan tambahan, Opsi pengembang. Wi-Fi harus menyala."
    val steps = when (state) {
        LinkState.NOT_INSTALLED -> listOf("Pasang $name dari Play Store" to "Tekan tombol di bawah, lalu kembali ke sini.", "Sambungkan" to "MTZet membantu langkah berikutnya setelah $name terpasang.")
        LinkState.NO_PERMISSION -> listOf("Tekan Sambungkan" to "$name sudah menyala.", "Izinkan MTZet" to "Setujui permintaan yang muncul.")
        LinkState.DENIED -> listOf("Buka $name" to "Izin untuk MTZet pernah ditolak.", "Nyalakan izin MTZet" to "Cari daftar aplikasi yang diizinkan di dalam $name.")
        else -> listOf(
            dev, wifi,
            if (m == Method.SHIZUKU) "Pasangkan dengan kode" to "Masukkan kode dari menu itu ke notifikasi Shizuku." else "Masukkan kode ke iAdb" to "Kode ada di menu Proses debug nirkabel.",
            if (m == Method.SHIZUKU) "Tekan Mulai, lalu kembali" to "MTZet langsung meminta izin saat Shizuku menyala." else "Jalankan iAdb, lalu kembali" to "MTZet langsung meminta izin saat iAdb menyala.",
        )
    }
    Page(
        vm,
        header = { TopBar(vm, "Koneksi", if (vm.direct) "Tidak diperlukan, HP ini bisa memasang langsung" else "Opsional, dipakai jika pemasangan terkunci") },
        first = {
            Pills(Method.entries.map { it.label }, tab, fill = true) { tab = it }
            Hero(
                Tint.Violet, room = 116.dp, minHeight = 164.dp,
                art = {
                    AppLogo(if (m == Method.SHIZUKU) R.drawable.logo_shizuku else R.drawable.logo_iadb, name, m == Method.IADB, Modifier.align(Alignment.CenterEnd).padding(end = 20.dp))
                },
                foot = { Tag("Tanpa root"); Tag(if (m == Method.SHIZUKU) "Tanpa PC" else "Android 11+") },
            ) {
                Title(name, size = 22)
                Soft(if (m == Method.SHIZUKU) "Pilihan utama untuk kebanyakan HP." else "Alternatif jika Shizuku tidak mau jalan.", size = 15)
            }
        },
        second = {
            if (state != LinkState.READY) {
                Section(if (state == LinkState.NOT_RUNNING) "Cara menyalakan" else "Langkah berikutnya", Violet)
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        steps.forEachIndexed { i, (t, d) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Box(Modifier.size(34.dp).clip(CircleShape).background(Mood.Info.bg), contentAlignment = Alignment.Center) { Strong("${i + 1}", size = 15) }
                                Column(Modifier.weight(1f).padding(top = 4.dp)) { Strong(t); Soft(d) }
                            }
                        }
                    }
                }
            }
        },
        action = {
            val (mood, note) = when (state) {
                LinkState.READY -> Mood.Good to "Terhubung. Izin sudah diberikan."
                LinkState.NOT_INSTALLED -> Mood.Bad to "$name belum terpasang di HP ini."
                LinkState.NO_PERMISSION -> Mood.Warn to "$name menyala, tinggal disambungkan."
                LinkState.DENIED -> Mood.Bad to "Izin ditolak. Ubah dari aplikasi $name."
                LinkState.UNSUPPORTED -> Mood.Bad to "$name perlu Android 11 atau lebih baru."
                LinkState.NOT_RUNNING -> Mood.Warn to "$name terpasang, tetapi belum menyala."
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Dot(mood); Soft(note, color = mood.fg, size = 15) }
            when (state) {
                LinkState.READY -> BigButton("Lanjut pilih tema", Icons.Palette) { vm.open(Screen.THEMES) }
                LinkState.NOT_INSTALLED -> BigButton("Pasang dari Play Store", Icons.Down) { vm.connect(m) }
                LinkState.NO_PERMISSION -> BigButton("Sambungkan", Icons.Sync) { vm.connect(m) }
                LinkState.UNSUPPORTED -> BigButton("Tidak didukung", enabled = false) {}
                else -> BigButton("Buka $name", Icons.Sync) { vm.connect(m) }
            }
        },
    )
}

// ---------- 3. Tema ----------
@Composable
fun ThemesScreen(vm: MainViewModel, pick: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val merged = vm.themes.filter { it.sourceId == MainViewModel.MERGED }
    val list = (if (tab == 0) vm.themes else merged).filter { q.isBlank() || it.title.contains(q.trim(), true) || it.author.contains(q.trim(), true) }
    Page(
        vm,
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Title("Tema", Modifier.weight(1f))
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(C.Surface).border(1.dp, C.Line, CircleShape).clickable(role = Role.Button, onClick = pick).padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) { Icon(Icons.Down, null, Modifier.size(20.dp), tint = Color(0xFFA5B0FF)); Strong("Impor", size = 15) }
            }
        },
        first = {
            vm.lastInstalled?.let { t ->
                Section("Terakhir dipasang", Sky)
                Hero(Tint.Blue, onClick = { vm.show(t) }, art = { Phone(t, 120.dp, 12f, artSpot(22.dp, 24.dp)) }, foot = { Chip("✓ Terpasang") }) {
                    Title(t.title, size = 22)
                    Soft("${size(t.sizeBytes)}, ${t.author}", size = 15, maxLines = 2)
                    Soft(ago(t.lastInstalledAt))
                }
            }
            Section("Koleksi", Violet)
            Field(q, { q = it }, "Cari tema", search = true)
            Pills(listOf("Semua ${vm.themes.size}", "Gabungan ${merged.size}"), tab) { tab = it }
        },
        second = {
            if (list.isEmpty()) {
                Card {
                    Strong(if (vm.themes.isEmpty()) "Belum ada tema" else "Tidak ada tema yang cocok")
                    if (vm.themes.isEmpty()) {
                        Soft("Impor file .mtz dari HP kamu untuk memulai.")
                        Spacer(Modifier.height(14.dp))
                        BigButton("Pilih file .mtz", Icons.Folder, onClick = pick)
                    }
                }
            } else {
                Card(padding = listPadding) {
                    list.forEachIndexed { i, t ->
                        if (i > 0) Divider()
                        Item(t.title, "${size(t.sizeBytes)}, ${t.author}", onClick = { vm.show(t) }, lead = { Phone(t, 40.dp) }) { Arrow() }
                    }
                }
            }
        },
    )
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, search: Boolean = false) = OutlinedTextField(
    value, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(20.dp),
    label = { Text(label) },
    leadingIcon = if (search) ({ Icon(Icons.Search, null, tint = C.Sub) }) else null,
    colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = C.Field, unfocusedContainerColor = C.Field, focusedBorderColor = Color(0xFF7C8CFF),
        unfocusedBorderColor = Color.White.copy(alpha = 0.2f), focusedTextColor = C.Ink, unfocusedTextColor = C.Ink,
        focusedLabelColor = Color(0xFFB4C0FF), unfocusedLabelColor = C.Sub, cursorColor = C.Ink,
    ),
)

// ---------- 4. Detail ----------
@Composable
fun DetailScreen(vm: MainViewModel) {
    val t = vm.selected ?: return
    val r = vm.report
    var askDelete by remember { mutableStateOf(false) }
    Page(
        vm,
        header = { TopBar(vm, t.title, "${size(t.sizeBytes)}, versi ${t.version}") },
        first = {
            Hero(
                Tint.Violet, room = 172.dp, minHeight = 216.dp,
                art = {
                    val behind = t.extraPreviews.firstOrNull()?.let { t.copy(previewPath = it) } ?: t
                    Phone(behind, 104.dp, -8f, artSpot(58.dp, 48.dp), fade = 0.4f)
                    Phone(t, 116.dp, 8f, artSpot(18.dp, 24.dp))
                },
                foot = { if (r != null) Tag("${r.parts.size} bagian") },
            ) {
                Title(if (r?.broken != null) "File rusak" else "Siap dipasang", size = 22)
                Soft("Oleh ${t.author}", size = 15, maxLines = 2)
                if (t.description.isNotBlank()) Soft(t.description, maxLines = 3)
            }
            Card(padding = listPadding) {
                when {
                    r == null -> Item("Memeriksa file", "Tunggu sebentar", lead = { CircularProgressIndicator(Modifier.size(28.dp), color = Color(0xFF7C8CFF), strokeWidth = 3.dp) })
                    r.broken != null -> Item("File rusak", "Unduh ulang filenya. ${r.broken}", lead = { Dot(Mood.Bad) })
                    else -> Item("File utuh", "${r.entries} isi terbaca", lead = { Dot(Mood.Good) })
                }
                if (r?.lockScript == true) {
                    Divider()
                    Item("Layar kunci berisi skrip", "Pasang hanya jika kamu percaya sumbernya", lead = { Dot(Mood.Warn) })
                }
            }
        },
        second = {
            if (r?.broken == null && vm.directItems.isNotEmpty()) {
                Section("Langsung, tanpa aplikasi Tema", Leaf)
                Card(Tint.Green, padding = listPadding) {
                    vm.directItems.forEachIndexed { i, d ->
                        if (i > 0) Divider()
                        val on = d in vm.directPicked
                        Item(d.label, onClick = { vm.toggleDirect(d) }, lead = { IconTile(if (d.sound) Icons.Music else if (d == DirectItem.LOCK) Icons.Lock else Icons.Image, if (d.sound) Tile.Red else if (d == DirectItem.LOCK) Tile.Violet else Tile.Pink) }) { Tick(on) }
                    }
                }
            }
            if (r != null && r.parts.isNotEmpty()) {
                Section(if (vm.direct) "Bagian yang dipasang" else "Tema lengkap", Orange)
                if (!vm.direct) Soft("Ikon, font, dan bilah status hanya bisa diganti oleh aplikasi Tema. Xiaomi memeriksa lisensinya dan bisa menolak.")
                PartGrid(r.parts.sortedBy { it.ordinal }, vm.picked, vm::togglePart)
                if (vm.picked != r.parts) Soft("Tema yang dipasang sebagian bisa ditolak oleh beberapa versi aplikasi Tema.", color = C.OrangeText)
            }
            Card(padding = listPadding) {
                Item("Bagikan file .mtz", onClick = { vm.share(t) }, lead = { IconTile(Icons.Up, Tile.Pink) }) { Arrow() }
                Divider()
                Item("Hapus dari koleksi", onClick = { askDelete = true }, lead = { IconTile(Icons.Close, Tile.Red) }) { Arrow() }
            }
        },
        action = {
            val n = vm.picked.size
            val ok = r != null && r.broken == null
            val canDirect = ok && vm.directItems.isNotEmpty()
            // Selama pintu resmi masih ada, tema lengkap jadi pilihan utama; di HyperOS 4 pemasangan langsung lebih pasti
            if (canDirect && !vm.direct) BigButton("Pasang langsung", Icons.Check, enabled = vm.directPicked.isNotEmpty()) { vm.installDirect(t) }
            BigButton(
                when {
                    r == null -> "Memeriksa file"
                    r.broken != null -> "File tidak bisa dipasang"
                    n == 0 -> "Pilih minimal satu bagian"
                    !vm.direct -> "Coba tema lengkap"
                    n == r.parts.size -> "Pasang semua"
                    else -> "Pasang $n bagian"
                },
                Icons.Palette, primary = vm.direct || !canDirect, enabled = ok && n > 0,
            ) { vm.startInstall(t, vm.picked) }
        },
    )
    if (askDelete) Confirm("Hapus ${t.title}?", "File di koleksi aplikasi ini dihapus. Tema yang sudah terpasang di HP tidak berubah.", "Hapus", { vm.delete(t) }) { askDelete = false }
}

@Composable
private fun Tick(on: Boolean) = Box(
    Modifier.size(24.dp).clip(CircleShape).background(if (on) C.Green else Color.Transparent).border(2.dp, if (on) C.Green else Color(0xFF7F8595), CircleShape),
    contentAlignment = Alignment.Center,
) { if (on) Icon(Icons.Check, "Dipilih", Modifier.size(15.dp), tint = Color.White) }

/** Hasil pemasangan langsung. */
@Composable
fun DirectResult(vm: MainViewModel) {
    val o = vm.directResult ?: return
    Dialog(onDismissRequest = { vm.directResult = null }) {
        Column(Modifier.cardLook(Tint.Plain, 30.dp).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Title(if (o.done.isNotEmpty()) "Sudah terpasang" else "Belum ada yang terpasang", size = 21)
            o.done.forEach { Item(it.label, lead = { Dot(Mood.Good) }) }
            o.failed.forEach { (item, why) -> Item(item.label, why, lead = { Dot(Mood.Bad) }) }
            if (o.needsPermission) {
                Soft("Untuk mengganti nada, Android meminta izin mengubah setelan sistem. Izinkan, lalu tekan Pasang langsung lagi.", Modifier.padding(vertical = 10.dp), size = 15)
                BigButton("Beri izin nada") { vm.askSoundPermission() }
            }
            Spacer(Modifier.height(12.dp))
            BigButton("Tutup", primary = false) { vm.directResult = null }
        }
    }
}

@Composable
private fun PartGrid(parts: List<ThemePart>, picked: Set<ThemePart>, onToggle: (ThemePart) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    parts.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { p ->
                val on = p in picked
                val (icon, tile) = p.look()
                val shape = RoundedCornerShape(24.dp)
                Box(
                    Modifier.weight(1f).clip(shape).background(if (on) Color(0xFF1D2925) else Color(0xFF1B1C22))
                        .border(1.5.dp, if (on) C.GreenText.copy(alpha = 0.5f) else C.Line, shape).clickable(role = Role.Checkbox, onClickLabel = if (on) "Lepas" else "Pilih") { onToggle(p) },
                ) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 108.dp).padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        IconTile(icon, tile, 42.dp)
                        Strong(p.label, size = 14, maxLines = 1)
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(7.dp).size(22.dp).clip(CircleShape).background(if (on) C.Green else Color.Transparent)
                            .border(2.dp, if (on) C.Green else Color(0xFF7F8595), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Icon(Icons.Check, "Dipilih", Modifier.size(14.dp), tint = Color.White) }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// ---------- 5. Memasang ----------
@Composable
fun InstallScreen(vm: MainViewModel) {
    val s = vm.install ?: return
    var askRevert by remember { mutableStateOf(false) }
    val opened = s.phase == Phase.OPENED || s.phase == Phase.DONE
    val clipboard = LocalClipboardManager.current
    Page(
        vm,
        header = { TopBar(vm, "Memasang ${s.theme.title}") },
        first = {
            Card(Tint.Blue) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    FileArt(".mtz")
                    Icon(Icons.Arrow, null, Modifier.size(32.dp), tint = C.Sub)
                    Phone(s.theme, 92.dp)
                }
            }
        },
        second = {
            Card(if (s.phase == Phase.FAILED) Tint.Red else Tint.Green, padding = listPadding) {
                Item("File disiapkan", "Disalin ke Download/MTZet", lead = { Step(if (s.prepared) 2 else 1) })
                Divider()
                Item("Buka aplikasi Tema", s.error ?: s.routeLabel?.let { "Cara: $it" }, lead = { if (s.phase == Phase.FAILED) Dot(Mood.Bad) else Step(if (opened) 2 else if (s.prepared) 1 else 0) })
                Divider()
                Item(
                    if (s.phase == Phase.DONE) "Tema terpasang" else "Tekan Terapkan, lalu kembali ke sini",
                    if (s.phase == Phase.DONE) "Xiaomi bisa mengembalikannya sewaktu-waktu. Pasang ulang dari menu Penjaga." else "Setelah itu lihat layar utama dan layar kunci",
                    lead = { Step(if (s.phase == Phase.DONE) 2 else if (opened) 1 else 0) },
                )
            }
            if (s.phase == Phase.OPENED || s.phase == Phase.FAILED) {
                Section("Kalau tidak berhasil", Orange)
                Card(padding = listPadding) {
                    Item("Pasang langsung", "Wallpaper dan nada, tanpa aplikasi Tema", onClick = { vm.show(s.theme) }, lead = { IconTile(Icons.Image, Tile.Pink) }) { Arrow() }
                    Divider()
                    Item("Buka aplikasi Tema", "Cari tema ini di koleksi kamu", onClick = { vm.openThemeApp() }, lead = { IconTile(Icons.Palette, Tile.Indigo) }) { Arrow() }
                    Divider()
                    Item("Salin laporan", "Tempel di chat supaya bisa diperbaiki", onClick = { vm.report { clipboard.setText(AnnotatedString(it)) } }, lead = { IconTile(Icons.Doc, Tile.Slate) }) { Arrow() }
                }
            }
        },
        action = {
            when (s.phase) {
                Phase.WORKING -> BigButton("Menyiapkan…", enabled = false) {}
                Phase.OPENED -> {
                    BigButton("Ya, tema sudah berubah", Icons.Check) { vm.confirmInstalled() }
                    if (s.hasNext) BigButton("Belum berubah, coba cara lain", primary = false) { vm.tryNextRoute() }
                    else BigButton("Belum berubah", primary = false) { vm.open(Screen.HELP) }
                }
                Phase.DONE -> BigButton("Selesai", Icons.Check) { vm.open(Screen.HOME) }
                Phase.FAILED -> {
                    when {
                        !vm.canInstall && vm.themeAppVersion != null -> BigButton("Buka kunci", Icons.Lock) { vm.showUnlock = true }
                        else -> BigButton("Coba lagi", Icons.Sync) { vm.retryInstall() }
                    }
                    if (vm.connected && vm.themeAppUpdated) BigButton("Hapus update aplikasi Tema", Icons.Undo, primary = false) { askRevert = true }
                }
            }
        },
    )
    if (askRevert) Confirm("Hapus update aplikasi Tema?", REVERT_TEXT, "Hapus update", { vm.revertThemeApp() }) { askRevert = false }
}

/** 0 = menunggu, 1 = berjalan, 2 = selesai. */
@Composable
private fun Step(state: Int) = when (state) {
    2 -> Dot(Mood.Good)
    1 -> CircularProgressIndicator(Modifier.size(30.dp), color = Color(0xFF7C93FF), strokeWidth = 3.dp)
    else -> Box(Modifier.size(30.dp).border(3.dp, Color(0xFF6B7180), CircleShape))
}

// ---------- 6. Penjaga ----------
@Composable
fun GuardScreen(vm: MainViewModel) {
    val t = vm.lastInstalled
    Page(
        vm, Color(0xFF133328),
        header = { Title("Penjaga") },
        first = {
            Hero(
                Tint.Teal, room = 150.dp, minHeight = 212.dp,
                art = {
                    Phone(t, 90.dp, 6f, artSpot(50.dp, 18.dp))
                    Badge(Icons.Shield, 78.dp, Modifier.align(Alignment.BottomEnd).padding(16.dp))
                },
                foot = { Tag(vm.active?.takeIf { !vm.direct }?.let { "Lewat ${it.label}" } ?: "Tanpa root", C.GreenText) },
            ) {
                Chip("Manual", Mood.Warn)
                Title(t?.title ?: "Belum ada tema", size = 22)
                Soft(if (t != null) "Dipasang ${ago(t.lastInstalledAt)}" else "Pasang satu tema dulu.", size = 15)
            }
            if (t != null) BigButton("Pasang ulang", Icons.Sync) { vm.startInstall(t) }
            Soft("Xiaomi bisa mengembalikan tema dari luar tokonya. Untuk sekarang, tekan Pasang ulang saat itu terjadi.", Modifier.padding(horizontal = 4.dp))
        },
        second = {
            Section("Otomatisasi", Violet)
            Card(padding = listPadding) {
                Item("Pasang ulang otomatis", "Saat tema kembali ke bawaan", lead = { IconTile(Icons.Sync, Tile.Indigo) }) { Chip("Segera", Mood.Info) }
                Divider()
                Item("Beri tahu jika terputus", "Misalnya HP dimulai ulang", lead = { IconTile(Icons.Bell, Tile.Orange) }) { Chip("Segera", Mood.Info) }
                Divider()
                Item("Cek saat layar menyala", "Bukan terus-menerus", lead = { IconTile(Icons.Sun, Tile.Sky) }) { Chip("Segera", Mood.Info) }
            }
            if (vm.history.isNotEmpty()) {
                Section("Riwayat", Leaf)
                Card(padding = listPadding) {
                    vm.history.forEachIndexed { i, line ->
                        if (i > 0) Divider()
                        val good = "  Berhasil: " in line
                        Item(line.substringAfter("  ").substringAfter(": ").take(90), line.substringBefore("  "), lead = { Dot(if (good) Mood.Good else Mood.Warn) })
                    }
                }
            }
        },
    )
}

// ---------- 7. Alat ----------
@Composable
fun ToolsScreen(vm: MainViewModel) {
    var ask by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var showLog by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val checker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::check) }
    Page(
        vm, Color(0xFF122A1F),
        header = { Title("Alat") },
        first = {
            Section("Alat cepat", Sky)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallTool(Icons.Search, Tile.Yellow, "Periksa file", "Cek isi, kerusakan, dan skrip", Tint.Amber, Modifier.weight(1f)) { checker.launch(arrayOf("*/*")) }
                SmallTool(Icons.Up, Tile.Pink, "Bagikan tema", "Kirim .mtz ke aplikasi lain", Tint.Pink, Modifier.weight(1f)) {
                    if (vm.themes.isEmpty()) vm.say("Belum ada tema di koleksi") else sharing = true
                }
            }
            Section("Olah tema", Violet)
            Hero(Tint.Violet, minHeight = 178.dp, onClick = { vm.open(Screen.MIX) }, art = { StackArt(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp)) }, foot = { Tag("Tanpa root") }) {
                Title("Gabung tema", size = 20)
                Soft("Campur ikon, font, dan wallpaper")
            }
            Hero(Tint.Red, minHeight = 178.dp, art = { BakArt(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp)) }, foot = { Tag("Segera", Color(0xFFFB923C)) }) {
                Title("Ubah .bak jadi .mtz", size = 20)
                Soft("Dari cadangan aplikasi Tema")
            }
        },
        second = {
            Hero(
                Tint.Teal, minHeight = 178.dp,
                art = {
                    Phone(null, 66.dp, -6f, artSpot(66.dp, 26.dp))
                    Badge(Icons.Down, 66.dp, Modifier.align(Alignment.BottomEnd).padding(18.dp))
                },
                foot = { Tag("Segera", C.GreenText) },
            ) {
                Title("Cadangkan tema", size = 20)
                Soft("Simpan tampilan sekarang sebagai .mtz")
            }
            Section("Perbaikan", Color(0xFFF87171))
            Card(padding = listPadding) {
                Item("Kembalikan tema bawaan", "Pilih tema Default di aplikasi Tema", onClick = { vm.openThemeApp() }, lead = { IconTile(Icons.Undo, Tile.Red) }) { Arrow() }
                Divider()
                Item(
                    "Hapus update aplikasi Tema",
                    when {
                        vm.themeAppVersion == null -> "Aplikasi Tema tidak ditemukan"
                        vm.themeAppUpdated -> "Versi ${vm.themeAppVersion}, bisa dikembalikan"
                        else -> "Sudah versi pabrik (${vm.themeAppVersion})"
                    },
                    onClick = {
                        when {
                            !vm.themeAppUpdated -> vm.say("Tidak ada update yang bisa dihapus")
                            vm.connected -> ask = true
                            else -> vm.showUnlock = true
                        }
                    },
                    lead = { IconTile(Icons.Palette, Tile.Indigo) },
                ) { Arrow() }
                Divider()
                Item("Catatan aktivitas", "Salin saat melaporkan masalah", onClick = { showLog = !showLog }, lead = { IconTile(Icons.Doc, Tile.Slate) }) { Icon(Icons.Go, null, Modifier.size(24.dp).rotate(if (showLog) 90f else 0f), tint = C.Sub) }
            }
            if (showLog) {
                Card {
                    BigButton("Salin laporan lengkap", Icons.Doc, primary = false) { vm.report { clipboard.setText(AnnotatedString(it)) } }
                    Spacer(Modifier.height(8.dp))
                    Soft("Laporan berisi tipe HP, versi sistem, info teknis aplikasi Tema, dan nama tema.")
                    Spacer(Modifier.height(14.dp))
                    Text(vm.logLines.takeLast(25).joinToString("\n").ifEmpty { "Belum ada aktivitas" }, color = C.Sub, fontSize = 12.sp, lineHeight = 18.sp, fontFamily = FontFamily.Monospace)
                }
            }
        },
    )
    if (ask) Confirm("Hapus update aplikasi Tema?", REVERT_TEXT, "Hapus update", { vm.revertThemeApp() }) { ask = false }
    if (sharing) {
        Dialog(onDismissRequest = { sharing = false }) {
            Column(Modifier.cardLook(Tint.Plain, 30.dp).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Title("Bagikan tema mana?", size = 21)
                vm.themes.forEach { t -> Item(t.title, size(t.sizeBytes), onClick = { sharing = false; vm.share(t) }, lead = { Phone(t, 34.dp) }) }
            }
        }
    }
    vm.checked?.let { (name, r) ->
        Dialog(onDismissRequest = { vm.checked = null }) {
            Column(Modifier.cardLook(Tint.Plain, 30.dp).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Title(name, size = 19)
                Item(if (r.broken == null) "File utuh" else "File rusak", r.broken ?: "${r.entries} isi terbaca", lead = { Dot(if (r.broken == null) Mood.Good else Mood.Bad) })
                Item(if (r.lockScript) "Layar kunci berisi skrip" else "Tidak ada skrip layar kunci", lead = { Dot(if (r.lockScript) Mood.Warn else Mood.Good) })
                Soft(if (r.parts.isEmpty()) "Tidak ada bagian tema di file ini." else "Isi: " + r.parts.sortedBy { it.ordinal }.joinToString(", ") { it.label })
                Spacer(Modifier.height(16.dp))
                BigButton("Tutup", primary = false) { vm.checked = null }
            }
        }
    }
}

@Composable
private fun SmallTool(icon: ImageVector, tile: Tile, title: String, detail: String, tint: Tint, modifier: Modifier, onClick: () -> Unit) = Card(tint, modifier.heightIn(min = 148.dp), PaddingValues(16.dp), onClick) {
    IconTile(icon, tile)
    Spacer(Modifier.height(12.dp))
    Strong(title, size = 17)
    Soft(detail)
}

// ---------- 8. Gabung ----------
@Composable
fun MixScreen(vm: MainViewModel, pick: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("Campuran") }
    val available = remember { mutableStateMapOf<String, Set<ThemePart>>() }
    val choice = remember { mutableStateMapOf<ThemePart, MtzTheme>() }
    LaunchedEffect(vm.themes) { vm.themes.forEach { t -> if (t.id !in available) available[t.id] = vm.partsOf(t) } }
    Page(
        vm, Color(0xFF2A2350),
        header = { Title("Gabung") },
        first = {
            Hero(
                Tint.Violet, minHeight = 178.dp,
                art = { Phone(choice[ThemePart.WALLPAPER] ?: choice[ThemePart.ICONS], 104.dp, 9f, artSpot(24.dp, 20.dp)) },
                foot = { Tag("Dari ${choice.values.map { it.id }.distinct().size} tema") },
            ) { Field(name, { name = it.take(40) }, "Nama tema baru") }
            if (vm.themes.isEmpty()) {
                Card { Strong("Belum ada tema"); Soft("Impor minimal satu file .mtz untuk mulai menggabung.") }
                BigButton("Pilih file .mtz", Icons.Folder, onClick = pick)
            }
        },
        second = {
            if (vm.themes.isNotEmpty()) {
                Section("Ambil dari tema mana?", Orange)
                Card(padding = listPadding) {
                    ThemePart.entries.forEachIndexed { i, p ->
                        if (i > 0) Divider()
                        val (icon, tile) = p.look()
                        Item(p.label, lead = { IconTile(icon, tile) }) {
                            Picker(choice[p]?.title ?: "Tidak ada", vm.themes.filter { p in available[it.id].orEmpty() }) { t -> if (t == null) choice.remove(p) else choice[p] = t }
                        }
                    }
                }
                BigButton("Pasang gabungan", Icons.Layers, enabled = choice.isNotEmpty()) { vm.merge(name.trim(), choice.toMap(), true) }
                BigButton("Simpan sebagai .mtz", Icons.Down, primary = false, enabled = choice.isNotEmpty()) { vm.merge(name.trim(), choice.toMap(), false) }
            }
        },
    )
}

@Composable
private fun Picker(label: String, options: List<MtzTheme>, onPick: (MtzTheme?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.width(138.dp).clip(RoundedCornerShape(16.dp)).background(C.Field).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                .clickable(role = Role.DropdownList) { open = true }.heightIn(min = 48.dp).padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Strong(label, Modifier.weight(1f), size = 14, maxLines = 1)
            Icon(Icons.Go, null, Modifier.size(20.dp).rotate(90f), tint = C.Sub)
        }
        DropdownMenu(open, { open = false }, containerColor = C.Surface) {
            DropdownMenuItem({ Text("Tidak ada", color = C.Sub) }, { open = false; onPick(null) })
            options.forEach { t -> DropdownMenuItem({ Text(t.title, color = C.Ink) }, { open = false; onPick(t) }) }
        }
    }
}

// ---------- 9. Bantuan ----------
@Composable
fun HelpScreen(vm: MainViewModel) = Page(
    vm,
    header = { TopBar(vm, "Bantuan") },
    first = {
        Section("Tema", Orange)
        Card(padding = listPadding) {
            Answer("Tema tidak berubah", "Tekan \"Belum berubah, coba cara lain\" di layar Memasang. Kalau semua cara gagal, buka Alat, hapus update aplikasi Tema, lalu pasang lagi.", true)
            Divider()
            Answer("Muncul downloadRight|413", "Server Xiaomi menolak memberi lisensi untuk tema itu. MTZet tidak bisa mengubah keputusan ini. Pakai Pasang langsung untuk wallpaper dan nadanya, atau cari tema yang sama di toko Tema.")
            Divider()
            Answer("Tema balik ke bawaan", "Xiaomi bisa mengembalikan tema dari luar tokonya. Buka Penjaga, lalu tekan Pasang ulang.")
            Divider()
            Answer("Tampilan rusak setelah pasang", "Buka Alat, pilih Kembalikan tema bawaan, lalu terapkan tema Default.")
        }
    },
    second = {
        Section("Koneksi dan keamanan", Sky)
        Card(padding = listPadding) {
            Answer("Apakah harus pakai Shizuku atau iAdb?", "Tidak. MTZet memasang langsung selama aplikasi Tema tidak menguncinya. Kalau terkunci, coba Buka kunci di Beranda dulu.")
            Divider()
            Answer("Shizuku atau iAdb mati sendiri", "Biasanya setelah HP dimulai ulang. Buka aplikasinya, nyalakan lagi, lalu kembali ke MTZet.")
            Divider()
            Answer("iAdb gagal memasangkan", "Pastikan Wi-Fi menyala, lalu matikan dan nyalakan lagi Proses debug nirkabel.")
            Divider()
            Answer("Apakah aman untuk HP?", "Pakai file dari sumber yang kamu percaya. Jangan pasang tema yang datang sebagai file .apk.")
        }
        Section("Tentang aplikasi", Leaf)
        Card(Tint.Blue, padding = listPadding) {
            Item("MTZet", "Versi ${BuildConfig.VERSION_NAME}", lead = { Logo(44.dp) })
            Divider()
            Item("Ikuti kami di Facebook", "Kabar versi baru dan tema", onClick = { vm.openUrl(MainViewModel.FACEBOOK) }, lead = { IconTile(Icons.People, Tile.Sky, 44.dp) }) { Arrow() }
        }
        BigButton("Atur koneksi", Icons.Wifi, primary = false) { vm.open(Screen.LINK) }
    },
)

@Composable
private fun Answer(q: String, a: String, start: Boolean = false) {
    var open by rememberSaveable { mutableStateOf(start) }
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }) {
        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Strong(q, Modifier.weight(1f))
            Icon(Icons.Go, if (open) "Tutup" else "Buka", Modifier.size(24.dp).rotate(if (open) 90f else 0f), tint = C.Sub)
        }
        if (open) Soft(a, Modifier.padding(bottom = 16.dp), size = 15)
    }
}
