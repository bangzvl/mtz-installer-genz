package com.mtzinstaller.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mtzinstaller.app.MainViewModel
import com.mtzinstaller.app.Screen

@Composable
fun PasangTemaApp(vm: MainViewModel) = MaterialTheme(darkColorScheme(primary = C.Blue, background = C.Bg, surface = C.Bg, onSurface = C.Ink)) {
    var splash by rememberSaveable { mutableStateOf(true) }
    val snackbar = remember { SnackbarHostState() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::importFile) }
    // .mtz tidak punya jenis MIME baku, jadi semua file ditampilkan lalu isinya diperiksa
    val pick: () -> Unit = { picker.launch(arrayOf("*/*")) }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }
    BackHandler(enabled = !splash && vm.stack.size > 1) { vm.back() }

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        key(vm.screen) {
            when (vm.screen) {
                Screen.HOME -> HomeScreen(vm, pick)
                Screen.THEMES -> ThemesScreen(vm, pick)
                Screen.MIX -> MixScreen(vm, pick)
                Screen.TOOLS -> ToolsScreen(vm)
                Screen.GUARD -> GuardScreen(vm)
                Screen.LINK -> LinkScreen(vm)
                Screen.DETAIL -> DetailScreen(vm)
                Screen.INSTALL -> InstallScreen(vm)
                Screen.HELP -> HelpScreen(vm)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 90.dp))
        vm.busy?.let { Busy(it) }
        AnimatedVisibility(splash, exit = fadeOut(tween(250))) { Splash { splash = false } }
    }
    if (vm.showUnlock) UnlockGuide(vm)
    DirectResult(vm)
    if (!splash && vm.showFollow && vm.busy == null && vm.screen == Screen.HOME) FollowPopup(vm)
}

@Composable
private fun Splash(onDone: () -> Unit) {
    val grow = remember { Animatable(0.8f) }
    val bar = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(500)) }
    LaunchedEffect(Unit) {
        bar.animateTo(1f, tween(1300))
        onDone()
    }
    Column(
        Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF34367A), Color(0xFF1A1B38), C.Bg))).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.scale(grow.value)) { Logo(136.dp) }
        Spacer(Modifier.height(26.dp))
        Title("MTZet", size = 34)
        Spacer(Modifier.height(6.dp))
        Soft("Tema MTZ untuk HyperOS dan MIUI", size = 16)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(132.dp, 5.dp).clip(CircleShape).background(Color(0xFF2B2D45))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(bar.value).background(Color(0xFF7C8CFF)))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FollowPopup(vm: MainViewModel) {
    var never by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { vm.closeFollow(never) }) {
        Box(Modifier.widthIn(max = 304.dp).clip(RoundedCornerShape(30.dp)).background(Brush.verticalGradient(listOf(Color(0xFF2A2D52), Color(0xFF1C1D26)))).border(1.dp, C.Line, RoundedCornerShape(30.dp))) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Logo(68.dp)
                Spacer(Modifier.height(14.dp))
                Title("Ikuti kami di Facebook", size = 20)
                Spacer(Modifier.height(6.dp))
                Text("Dapatkan kabar versi baru dan tema .mtz terbaru.", color = C.Sub, fontSize = 14.5.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                BigButton("Ikuti di Facebook", Icons.People) { vm.openUrl(MainViewModel.FACEBOOK); vm.closeFollow(true) }
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.closeFollow(never) },
                    contentAlignment = Alignment.Center,
                ) { Strong("Nanti saja", size = 15) }
                Row(
                    Modifier.clip(CircleShape).clickable(role = Role.Checkbox) { never = !never }.padding(end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(never, { never = it }, colors = CheckboxDefaults.colors(checkedColor = C.Green, checkmarkColor = Color.White))
                    Soft("Jangan tampilkan lagi")
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(48.dp).clip(CircleShape).clickable(role = Role.Button) { vm.closeFollow(never) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Close, "Tutup", Modifier.size(22.dp), tint = C.Sub)
            }
        }
    }
}

@Composable
private fun Busy(text: String) = Box(
    Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(remember { MutableInteractionSource() }, null) {},
    contentAlignment = Alignment.Center,
) {
    Column(Modifier.padding(32.dp).cardLook(Tint.Blue).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CircularProgressIndicator(color = Color(0xFF7C8CFF))
        Strong(text)
    }
}

private class Tab(val screen: Screen, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Screen.HOME, "Beranda", Icons.Home), Tab(Screen.THEMES, "Tema", Icons.Palette), Tab(Screen.MIX, "Gabung", Icons.Layers),
    Tab(Screen.TOOLS, "Alat", Icons.Wrench), Tab(Screen.GUARD, "Penjaga", Icons.Shield),
)

@Composable
private fun TabButton(vm: MainViewModel, tab: Tab, modifier: Modifier) {
    val on = vm.screen == tab.screen
    val color = if (on) Color.White else Color(0xFF9298A8)
    Column(
        modifier.clip(RoundedCornerShape(28.dp)).clickable(role = Role.Tab) { vm.open(tab.screen) }.semantics { selected = on }.padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(Modifier.clip(CircleShape).background(if (on) Color(0xFF35428F) else Color.Transparent).padding(horizontal = 14.dp, vertical = 3.dp)) {
                Icon(tab.icon, null, Modifier.size(26.dp), tint = color)
            }
            val fresh = if (tab.screen == Screen.THEMES) vm.themes.count { it.lastInstalledAt == null } else 0
            if (fresh > 0) {
                Box(Modifier.align(Alignment.TopEnd).heightIn(min = 18.dp).widthIn(min = 18.dp).clip(CircleShape).background(C.Blue).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                    Text("$fresh", color = Color.White, fontSize = 11.sp, lineHeight = 14.sp)
                }
            }
        }
        Text(tab.label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/**
 * Kerangka layar: satu kolom di HP dengan navbar kapsul di bawah, dua kolom dengan navbar samping di layar lebar.
 * [action] menempel di bawah untuk layar tanpa navbar.
 */
@Composable
fun Page(
    vm: MainViewModel,
    glow: Color = Color(0xFF25264F),
    header: @Composable () -> Unit,
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit = {},
    action: (@Composable ColumnScope.() -> Unit)? = null,
) = BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to glow, 0.35f to C.Bg)).safeDrawingPadding()) {
    val gap = Arrangement.spacedBy(16.dp)
    val isTab = tabs.any { it.screen == vm.screen }
    if (maxWidth >= 700.dp) {
        Row(Modifier.align(Alignment.TopCenter).widthIn(max = 1180.dp).padding(horizontal = 28.dp)) {
            Column(
                Modifier.padding(top = 24.dp).width(92.dp).clip(RoundedCornerShape(36.dp)).background(Color(0xFF090A0E)).border(1.dp, C.Line, RoundedCornerShape(36.dp)).padding(6.dp),
            ) { tabs.forEach { TabButton(vm, it, Modifier.fillMaxWidth()) } }
            Spacer(Modifier.width(28.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp), verticalArrangement = gap) {
                header()
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = gap, content = first)
                    Column(Modifier.weight(1f), verticalArrangement = gap) {
                        second()
                        action?.invoke(this)
                    }
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 16.dp, bottom = if (isTab) 112.dp else 24.dp + if (action != null) 150.dp else 0.dp),
            verticalArrangement = gap,
        ) {
            header()
            first()
            second()
        }
        if (isTab) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 10.dp).widthIn(max = 520.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(36.dp)).background(Color(0xFF090A0E)).border(1.dp, C.Line, RoundedCornerShape(36.dp)).padding(6.dp),
            ) { tabs.forEach { TabButton(vm, it, Modifier.weight(1f)) } }
        } else if (action != null) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(0f to Color.Transparent, 0.2f to C.Bg)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), content = action,
            )
        }
    }
}

@Composable
fun TopBar(vm: MainViewModel, title: String, detail: String? = null) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    RoundButton(Icons.Back, "Kembali") { vm.back() }
    Column(Modifier.weight(1f)) {
        Title(title, size = 24)
        if (detail != null) Soft(detail)
    }
}

/** Kotak konfirmasi sederhana. */
@Composable
fun Confirm(title: String, body: String, yes: String, onYes: () -> Unit, onClose: () -> Unit) = Dialog(onDismissRequest = onClose) {
    Column(Modifier.widthIn(max = 420.dp).cardLook(Tint.Plain, 30.dp).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Title(title, size = 21)
        Soft(body, size = 15)
        BigButton(yes) { onClose(); onYes() }
        BigButton("Batal", primary = false, onClick = onClose)
    }
}

/** Membuka kunci pemasangan tanpa aplikasi tambahan, dengan mengembalikan aplikasi Tema ke versi pabrik. */
@Composable
private fun UnlockGuide(vm: MainViewModel) = Dialog(onDismissRequest = { vm.showUnlock = false }) {
    Column(Modifier.widthIn(max = 420.dp).cardLook(Tint.Plain, 30.dp).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Title("Buka kunci pemasangan", size = 21)
        if (vm.themeAppUpdated) {
            Soft("Update aplikasi Tema menutup pemasangan dari luar. Kembalikan ke versi pabrik, cukup sekali:", size = 15)
            listOf("Buka info aplikasi Tema", "Tekan titik tiga di pojok kanan atas", "Pilih Copot pemasangan pembaruan", "Kembali ke MTZet").forEachIndexed { i, t ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(Mood.Info.bg), contentAlignment = Alignment.Center) { Strong("${i + 1}", size = 14) }
                    Strong(t, Modifier.weight(1f), size = 15)
                }
            }
            Soft("Tema yang sedang dipakai mungkin kembali ke bawaan. Matikan update otomatis di GetApps supaya tidak terkunci lagi. Cara ini tidak berhasil di semua HP.")
            BigButton("Buka info aplikasi Tema") { vm.openThemeAppInfo() }
        } else {
            Soft("Aplikasi Tema di HP ini sudah versi pabrik dan tetap mengunci pemasangan. Pilihan yang tersisa adalah Shizuku atau iAdb, atau impor manual jika menunya ada.", size = 15)
            BigButton("Impor manual di aplikasi Tema") { vm.showUnlock = false; vm.openThemeApp() }
        }
        BigButton("Pakai Shizuku atau iAdb", primary = false) { vm.showUnlock = false; vm.open(Screen.LINK) }
        BigButton("Tutup", primary = false) { vm.showUnlock = false }
    }
}
