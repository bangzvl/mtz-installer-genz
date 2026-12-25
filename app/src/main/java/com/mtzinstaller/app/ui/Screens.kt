package com.mtzinstaller.app.ui

import android.os.Build
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtzinstaller.app.BuildConfig
import com.mtzinstaller.app.MainViewModel
import com.mtzinstaller.app.Phase
import com.mtzinstaller.app.R
import com.mtzinstaller.app.Screen
import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.data.ThemeInstaller
import com.mtzinstaller.app.data.ThemePart
import com.mtzinstaller.app.shell.LinkState
import com.mtzinstaller.app.shell.Method
import com.mtzinstaller.app.shell.ShellBridge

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
    val direct = vm.tester == ThemeInstaller.TesterState.USABLE
    val ready = vm.themeAppVersion != null && (direct || vm.connected)
    val via = if (vm.method == Method.ROOT) "Root" else "Shizuku"
    Page(
        vm,
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    Title("Pasang Tema")
                    Soft("Versi ${BuildConfig.VERSION_NAME}")
                }
                val c = if (vm.connected) C.GreenText else C.RedText
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(Color(0xFF1B1C24)).border(1.dp, c.copy(alpha = 0.4f), CircleShape)
                        .clickable(role = Role.Button) { vm.open(Screen.LINK) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                    Text(if (vm.connected) via else "Terputus", color = c, fontSize = 15.sp)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.open(Screen.HELP) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Help, "Bantuan", Modifier.size(28.dp), tint = C.Ink)
                }
            }
        },
        first = {
            Card(Tint.Violet, onClick = { vm.open(Screen.LINK) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Strong(deviceName(), size = 19)
                        Soft("${Build.VERSION.INCREMENTAL}, Android ${Build.VERSION.RELEASE}")
                    }
                    Arrow()
                }
            }
            Card(if (ready) Tint.Green else Tint.Red) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(if (ready) C.Green else Color(0xFFDC2626)), contentAlignment = Alignment.Center) {
                        Icon(if (ready) Icons.Check else Icons.Warn, null, Modifier.size(30.dp), tint = Color.White)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Title(
                            when {
                                vm.themeAppVersion == null -> "Aplikasi Tema tidak ada"
                                ready -> "Siap memasang tema"
                                else -> "Hubungkan Shizuku dulu"
                            },
                            size = 20,
                        )
                        Soft(
                            when {
                                vm.themeAppVersion == null -> "Aplikasi ini hanya untuk HP Xiaomi, Redmi, dan POCO."
                                ready -> "Pilih file, lalu tekan Terapkan di aplikasi Tema."
                                else -> "Aplikasi Tema di HP ini menutup pemasangan dari luar."
                            },
                        )
                    }
                }
            }
            if (ready || vm.themeAppVersion == null) BigButton("Pilih file .mtz", Icons.Folder, onClick = pick)
            else BigButton("Hubungkan Shizuku", Icons.Sync) { vm.open(Screen.LINK) }
        },
        second = {
            vm.lastInstalled?.let { t ->
                Section("Terakhir dipasang", Sky)
                Card(Tint.Blue, padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp), onClick = { vm.show(t) }) {
                    Item(t.title, ago(t.lastInstalledAt), lead = { Phone(t, 38.dp) }) { Arrow() }
                }
            }
            Section("Syarat pemasangan", Leaf)
            Card(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                Item("Izin $via", if (vm.connected) "Sudah diberikan" else "Belum terhubung", lead = { Dot(if (vm.connected) Mood.Good else Mood.Bad) }) {
                    Chip(if (vm.connected) "Aktif" else "Mati", if (vm.connected) Mood.Good else Mood.Bad)
                }
                Divider()
                Item("Aplikasi Tema", vm.themeAppVersion?.let { "Versi $it" } ?: "Tidak ditemukan", lead = { Dot(if (vm.themeAppVersion != null) Mood.Good else Mood.Bad) })
                Divider()
                Item(
                    "Pintu pemasangan",
                    when (vm.tester) {
                        ThemeInstaller.TesterState.USABLE -> "Terbuka untuk aplikasi lain"
                        ThemeInstaller.TesterState.LOCKED -> "Dikunci, dicoba lewat $via"
                        ThemeInstaller.TesterState.MISSING -> "Tidak ada di versi ini"
                    },
                    lead = { Dot(if (direct) Mood.Good else Mood.Warn) },
                ) { Chip(if (direct) "Terbuka" else if (vm.tester == ThemeInstaller.TesterState.LOCKED) "Terkunci" else "Tidak ada", if (direct) Mood.Good else Mood.Warn) }
            }
        },
    )
}

private fun deviceName(): String = Build.MODEL.let { if (it.startsWith(Build.MANUFACTURER, true)) it else "${Build.MANUFACTURER} $it" }

private val listPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 4.dp)

// ---------- 2. Koneksi ----------
@Composable
fun LinkScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(if (vm.method == Method.ROOT) 2 else 0) }
    val dev = "Buka Opsi pengembang" to "Tekan versi OS tujuh kali di menu Tentang ponsel."
    val wifi = "Nyalakan Proses debug nirkabel" to "Setelan, Setelan tambahan, Opsi pengembang. Wi-Fi harus menyala."
    val steps = when (tab) {
        0 -> listOf(dev, wifi, "Pasangkan dengan kode" to "Masukkan kode dari menu itu ke notifikasi Shizuku.", "Tekan Mulai, lalu izinkan" to "Izinkan Pasang Tema saat Shizuku bertanya.")
        1 -> listOf(dev, wifi, "Masukkan kode ke iAdb" to "Kode ada di menu Proses debug nirkabel.")
        else -> listOf("Buka pengelola root" to "Pastikan root sudah aktif.", "Izinkan Pasang Tema" to "Setujui permintaan akses root yang muncul.")
    }
    Page(
        vm,
        header = { TopBar(vm, "Koneksi") },
        first = {
            Pills(listOf("Shizuku", "iAdb", "Root"), tab, fill = true) { tab = it }
            when (tab) {
                0 -> Hero(Tint.Violet, { AppLogo(R.drawable.logo_shizuku, "Shizuku", false) }) {
                    Title("Shizuku", size = 21)
                    Soft("Pilihan utama untuk kebanyakan HP.", size = 15)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tag("Tanpa root"); Tag("Tanpa PC") }
                }
                1 -> Hero(Tint.Violet, { AppLogo(R.drawable.logo_iadb, "iAdb", true) }) {
                    Title("iAdb", size = 21)
                    Soft("Belum bisa dipakai di versi uji ini. Gunakan Shizuku dulu.", size = 15)
                    Chip("Menyusul", Mood.Warn)
                }
                else -> Hero(Tint.Violet, { IconTile(Icons.Key, Tile.Indigo, 92.dp) }) {
                    Title("Root", size = 21)
                    Soft("Untuk HP yang sudah di-root.", size = 15)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Tag("Magisk"); Tag("KernelSU") }
                }
            }
        },
        second = {
            Section("Cara menyalakan", Violet)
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
        },
        action = {
            val state = if (tab == 2) vm.root else vm.shizuku
            val (mood, note) = when {
                tab == 1 -> Mood.Warn to "Dukungan iAdb menyusul."
                state == LinkState.READY -> Mood.Good to "Terhubung. Izin sudah diberikan."
                tab == 2 -> Mood.Warn to "Root membuka akses penuh. Pahami dulu risikonya."
                state == LinkState.NOT_INSTALLED -> Mood.Bad to "Shizuku belum terpasang."
                state == LinkState.NO_PERMISSION -> Mood.Warn to "Shizuku menyala, tinggal memberi izin."
                else -> Mood.Warn to "Shizuku belum menyala. Nyalakan lagi setiap HP dimulai ulang."
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Dot(mood); Soft(note, color = mood.fg, size = 15) }
            when {
                tab == 1 -> BigButton("Lihat iAdb", primary = false) { vm.openApp(ShellBridge.IADB_PACKAGE) }
                state == LinkState.READY -> BigButton("Lanjut", Icons.Check) { if (tab == 0) vm.connectShizuku(); vm.open(Screen.HOME) }
                tab == 2 -> BigButton("Minta izin root", Icons.Key) { vm.connectRoot() }
                else -> BigButton(
                    when (state) {
                        LinkState.NOT_INSTALLED -> "Pasang Shizuku"
                        LinkState.NO_PERMISSION -> "Beri izin"
                        else -> "Buka Shizuku"
                    },
                    Icons.Sync,
                ) { vm.connectShizuku() }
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
                Hero(Tint.Blue, { Phone(t, 84.dp, 8f) }, onClick = { vm.show(t) }) {
                    Title(t.title, size = 21)
                    Soft("${size(t.sizeBytes)}, ${t.author}", size = 15)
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
                        Item(t.title, "${size(t.sizeBytes)}, ${t.author}", onClick = { vm.show(t) }, lead = { Phone(t, 38.dp) }) { Arrow() }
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
            Hero(Tint.Violet, { Phone(t, 96.dp, 7f) }) {
                Title("Oleh ${t.author}", size = 18)
                if (t.description.isNotBlank()) Soft(t.description, size = 15, maxLines = 4)
                if (r != null) Tag("${r.parts.size} bagian")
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
            if (r != null && r.parts.isNotEmpty()) {
                Section("Bagian yang dipasang", Orange)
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
            BigButton(
                when {
                    r == null -> "Memeriksa file"
                    r.broken != null -> "File tidak bisa dipasang"
                    n == 0 -> "Pilih minimal satu bagian"
                    n == r.parts.size -> "Pasang semua"
                    else -> "Pasang $n bagian"
                },
                Icons.Palette, enabled = r != null && r.broken == null && n > 0,
            ) { vm.startInstall(t, vm.picked) }
        },
    )
    if (askDelete) Confirm("Hapus ${t.title}?", "File di koleksi aplikasi ini dihapus. Tema yang sudah terpasang di HP tidak berubah.", "Hapus", { vm.delete(t) }) { askDelete = false }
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
    Page(
        vm,
        header = { TopBar(vm, "Memasang ${s.theme.title}") },
        first = {
            Card(Tint.Blue) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    FileArt(".mtz")
                    Icon(Icons.Go, null, Modifier.size(32.dp), tint = C.Sub)
                    Phone(s.theme, 88.dp)
                }
            }
        },
        second = {
            Card(if (s.phase == Phase.FAILED) Tint.Red else Tint.Green, padding = listPadding) {
                Item("File disiapkan", "Disalin ke Download/PasangTema", lead = { Step(if (s.prepared) 2 else 1) })
                Divider()
                Item("Buka aplikasi Tema", s.error ?: s.routeLabel?.let { "Cara: $it" }, lead = { if (s.phase == Phase.FAILED) Dot(Mood.Bad) else Step(if (opened) 2 else if (s.prepared) 1 else 0) })
                Divider()
                Item(
                    if (s.phase == Phase.DONE) "Tema terpasang" else "Tekan Terapkan, lalu kembali ke sini",
                    if (s.phase == Phase.DONE) "Xiaomi bisa mengembalikannya sewaktu-waktu. Pasang ulang dari menu Penjaga." else "Setelah itu lihat layar utama dan layar kunci",
                    lead = { Step(if (s.phase == Phase.DONE) 2 else if (opened) 1 else 0) },
                )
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
                        !vm.connected -> BigButton("Hubungkan Shizuku", Icons.Sync) { vm.open(Screen.LINK) }
                        else -> BigButton("Coba lagi", Icons.Sync) { vm.retryInstall() }
                    }
                    if (vm.connected && vm.themeAppUpdated) BigButton("Hapus update aplikasi Tema", Icons.Undo, primary = false) { askRevert = true }
                    BigButton("Impor manual di aplikasi Tema", primary = false) { vm.openThemeApp() }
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
            Hero(Tint.Teal, { if (t != null) Phone(t, 84.dp, 6f) else IconTile(Icons.Shield, Tile.Green, 88.dp) }) {
                Chip("Manual", Mood.Warn)
                Title(t?.title ?: "Belum ada tema terpasang", size = 21)
                Soft(if (t != null) "Terakhir dipasang ${ago(t.lastInstalledAt)}" else "Pasang satu tema dulu dari menu Tema.", size = 15)
            }
            if (t != null) BigButton("Pasang ulang ${t.title}", Icons.Sync) { vm.startInstall(t) }
        },
        second = {
            Section("Kenapa masih manual?", Violet)
            Card { Soft("Xiaomi bisa mengembalikan tema dari luar tokonya. Pasang ulang otomatis dibuat setelah kita tahu cara pemasangan yang berhasil di HP kamu.", size = 15) }
        },
    )
}

// ---------- 7. Alat ----------
@Composable
fun ToolsScreen(vm: MainViewModel) {
    var ask by remember { mutableStateOf<String?>(null) }
    var showLog by rememberSaveable { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    Page(
        vm, Color(0xFF122A1F),
        header = { Title("Alat") },
        first = {
            Section("Olah tema", Violet)
            Hero(Tint.Violet, { StackArt() }, onClick = { vm.open(Screen.MIX) }) {
                Title("Gabung tema", size = 20)
                Soft("Campur ikon, font, dan wallpaper dari beberapa tema")
                Tag("Tanpa root")
            }
        },
        second = {
            Section("Perbaikan", Color(0xFFF87171))
            Card(padding = listPadding) {
                Item("Kembalikan tema bawaan", "Buka aplikasi Tema, lalu pilih tema Default", onClick = { vm.openThemeApp() }, lead = { IconTile(Icons.Undo, Tile.Red) }) { Arrow() }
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
                            vm.connected -> ask = "revert"
                            else -> vm.openThemeAppInfo()
                        }
                    },
                    lead = { IconTile(Icons.Palette, Tile.Indigo) },
                ) { Arrow() }
                Divider()
                Item("Catatan aktivitas", "Salin saat melaporkan masalah", onClick = { showLog = !showLog }, lead = { IconTile(Icons.Doc, Tile.Slate) }) { Icon(Icons.Go, null, Modifier.size(24.dp).rotate(if (showLog) 90f else 0f), tint = C.Sub) }
            }
            if (showLog) {
                Card {
                    Text(vm.logLines.takeLast(25).joinToString("\n").ifEmpty { "Belum ada aktivitas" }, color = C.Sub, fontSize = 12.sp, lineHeight = 18.sp, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(14.dp))
                    BigButton("Salin laporan lengkap", Icons.Doc, primary = false) { clipboard.setText(AnnotatedString(vm.fullReport())); vm.say("Laporan disalin") }
                    Spacer(Modifier.height(8.dp))
                    Soft("Laporan berisi tipe HP, versi sistem, versi aplikasi Tema, dan nama tema.")
                }
            }
        },
    )
    if (ask == "revert") Confirm("Hapus update aplikasi Tema?", REVERT_TEXT, "Hapus update", { vm.revertThemeApp() }) { ask = null }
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
            Hero(Tint.Violet, { StackArt() }) {
                Field(name, { name = it.take(40) }, "Nama tema baru")
                Tag("Dari ${choice.values.map { it.id }.distinct().size} tema")
            }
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
            Answer("Tema balik ke bawaan", "Xiaomi bisa mengembalikan tema dari luar tokonya. Buka Penjaga, lalu tekan Pasang ulang.")
            Divider()
            Answer("Tampilan rusak setelah pasang", "Buka Alat, pilih Kembalikan tema bawaan, lalu terapkan tema Default.")
        }
    },
    second = {
        Section("Koneksi dan keamanan", Sky)
        Card(padding = listPadding) {
            Answer("Shizuku mati sendiri", "Biasanya setelah HP dimulai ulang. Buka Shizuku, lalu tekan Mulai.")
            Divider()
            Answer("Apakah aman untuk HP?", "Pakai file dari sumber yang kamu percaya. Jangan pasang tema yang datang sebagai file .apk.")
        }
        Section("Tentang aplikasi", Leaf)
        Card(Tint.Blue, padding = listPadding) {
            Item("Pasang Tema", "Versi ${BuildConfig.VERSION_NAME}", lead = { Logo(44.dp) })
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
