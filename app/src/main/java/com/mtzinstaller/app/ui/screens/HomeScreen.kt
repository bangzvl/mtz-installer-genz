package com.mtzinstaller.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import androidx.compose.ui.res.painterResource
import com.mtzinstaller.app.R
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.ui.components.CircleIconButton
import com.mtzinstaller.app.ui.components.NavTab
import com.mtzinstaller.app.ui.components.PillButton
import com.mtzinstaller.app.ui.components.SectionTitle
import com.mtzinstaller.app.ui.components.Sticker
import com.mtzinstaller.app.ui.components.PhoneMockup
import com.mtzinstaller.app.ui.components.ThemePreview
import com.mtzinstaller.app.ui.components.formatSize
import com.mtzinstaller.app.ui.components.Ticker
import com.mtzinstaller.app.ui.components.glass
import com.mtzinstaller.app.ui.components.neo
import com.mtzinstaller.app.ui.components.relativeTime
import com.mtzinstaller.app.ui.theme.MtzColors
import com.mtzinstaller.app.ui.theme.MtzType
import com.mtzinstaller.app.ui.theme.accentFor
import java.util.Calendar

@Composable
fun HomeScreen(
    themes: List<MtzTheme>,
    setupNeeded: Boolean,
    onSetup: () -> Unit,
    onImport: () -> Unit,
    onNavigate: (NavTab) -> Unit,
    onOpen: (MtzTheme) -> Unit,
    onInstall: (MtzTheme) -> Unit,
    onToggleFavorite: (MtzTheme) -> Unit,
) {
    val recentInstalled = themes.filter { it.lastInstalledAt != null }.sortedByDescending { it.lastInstalledAt }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 130.dp),
    ) {
        // Sapaan + logo
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painterResource(R.drawable.app_logo),
                    contentDescription = "Logo",
                    modifier = Modifier.size(46.dp).neo(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${greeting()} 👋", style = MtzType.Caption, color = MtzColors.Muted)
                    Text("MTZ Installer gen Z", style = MtzType.Heading, maxLines = 1)
                }
            }
        }

        // Kartu sorotan — bisa digeser (hingga 5 tema terbaru) + geser otomatis
        if (themes.isNotEmpty()) {
            item {
                val spots = themes.take(5)
                val pager = rememberPagerState { spots.size }
                LaunchedEffect(spots.size) {
                    while (spots.size > 1) {
                        delay(4500)
                        if (!pager.isScrollInProgress) {
                            pager.animateScrollToPage((pager.currentPage + 1) % spots.size)
                        }
                    }
                }
                Column(Modifier.padding(bottom = 16.dp)) {
                    HorizontalPager(
                        pager,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSpacing = 12.dp,
                        key = { spots[it].id },
                    ) { i ->
                        val spot = spots[i]
                        SpotlightCard(
                            spot,
                            onOpen = { onOpen(spot) },
                            onInstall = { onInstall(spot) },
                            onToggleFavorite = { onToggleFavorite(spot) },
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                    if (spots.size > 1) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            spots.indices.forEach { i ->
                                val w by animateDpAsState(if (i == pager.currentPage) 22.dp else 7.dp, label = "spotDot")
                                Box(
                                    Modifier.padding(horizontal = 3.dp).height(7.dp).width(w).clip(CircleShape)
                                        .background(if (i == pager.currentPage) MtzColors.Blue else MtzColors.BlueSoft.copy(alpha = 0.5f)),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (setupNeeded) {
            item {
                Row(
                    Modifier
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                        .fillMaxWidth()
                        .neo(RoundedCornerShape(22.dp), shadow = MtzColors.Sun)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFFF4D6), Color(0xFFFFE3A3))))
                        .clickable(onClick = onSetup)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🔒", fontSize = 24.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Setup sekali: buka kunci pemasangan", style = MtzType.Label)
                        Text(
                            "Aplikasi Tema versi ini mengunci pasang otomatis. Ketuk untuk panduan 1 menit.",
                            style = MtzType.Caption,
                            color = MtzColors.Ink.copy(alpha = 0.7f),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    PillButton("Mulai", onSetup, small = true)
                }
            }
        }

        item {
            Ticker("✦ tema baru tiap hari   ✦ pasang cuma 1 klik   ✦ no ribet club   ✦ glow up HP kamu   ")
        }

        item {
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle("Koleksi Terbaru")
                Spacer(Modifier.width(8.dp))
                Sticker("baru", color = MtzColors.Blue, content = Color.White, fontSize = 11)
                Spacer(Modifier.weight(1f))
                Text(
                    "Lihat semua",
                    style = MtzType.Label.copy(fontSize = 13.sp),
                    color = MtzColors.Blue,
                    modifier = Modifier.clip(CircleShape).clickable { onNavigate(NavTab.Collection) }.padding(6.dp),
                )
            }
        }

        item {
            if (themes.isEmpty()) {
                EmptyFeatureCard(onImport, Modifier.padding(horizontal = 20.dp))
            } else {
                LazyRow(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(themes.take(10), key = { it.id }) { theme ->
                        FeatureCard(theme, onOpen = { onOpen(theme) }, onToggleFavorite = { onToggleFavorite(theme) })
                    }
                }
            }
        }

        item { SectionTitle("Terakhir Dipasang", modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 10.dp)) }

        item {
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().glass(RoundedCornerShape(24.dp))) {
                if (recentInstalled.isEmpty()) {
                    Text(
                        "Belum ada tema yang dipasang. Pilih tema di atas lalu ketuk \"Pasang\".",
                        style = MtzType.Body,
                        color = MtzColors.Muted,
                        modifier = Modifier.padding(18.dp),
                    )
                } else {
                    recentInstalled.take(5).forEach { theme ->
                        RecentRow(theme, onOpen = { onOpen(theme) }, onInstall = { onInstall(theme) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightCard(
    theme: MtzTheme,
    onOpen: () -> Unit,
    onInstall: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(30.dp)
    val accent = accentFor(theme.id)
    Box(
        modifier
            .fillMaxWidth()
            .height(300.dp)
            .neo(shape, shadow = accent)
            .clip(shape)
            .background(Brush.linearGradient(listOf(lerp(accent, Color.White, 0.05f), lerp(accent, MtzColors.BlueDeep, 0.6f))))
            .clickable(onClick = onOpen),
    ) {
        // Ornamen lembut
        Box(Modifier.size(240.dp).offset(x = 150.dp, y = (-60).dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
        Box(Modifier.size(140.dp).offset(x = (-40).dp, y = 200.dp).clip(CircleShape).background(MtzColors.Neon.copy(alpha = 0.16f)))
        Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(CircleShape).background(MtzColors.Neon).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("✦ Sorotan", style = MtzType.Caption.copy(fontWeight = FontWeight.Bold), color = MtzColors.Ink)
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(if (theme.version == "-") "MTZ" else "v${theme.version}", style = MtzType.Caption, color = Color.White)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(theme.title, style = MtzType.Title.copy(fontSize = 25.sp, lineHeight = 28.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("oleh ${theme.author}", style = MtzType.Caption, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("📦 ${formatSize(theme.sizeBytes)}", "⚡ ${theme.installCount}x").forEach {
                        Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 9.dp, vertical = 4.dp)) {
                            Text(it, style = MtzType.Caption, color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.clip(CircleShape).background(Color.White).clickable(onClick = onInstall).padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pasang", style = MtzType.Label, color = MtzColors.Ink)
                        Spacer(Modifier.width(6.dp))
                        Text("⚡", fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(
                        if (theme.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        "Favorit", onToggleFavorite, container = Color.White.copy(alpha = 0.2f), tint = Color.White, size = 40.dp,
                    )
                }
            }
            // HP sungguhan berisi pratinjau tema
            PhoneMockup(
                theme.previewPath, theme.title, accent,
                Modifier.padding(top = 4.dp).width(118.dp).rotate(5f),
            )
        }
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

@Composable
private fun FeatureCard(theme: MtzTheme, onOpen: () -> Unit, onToggleFavorite: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    val accent = accentFor(theme.id)
    Column(
        Modifier
            .width(166.dp)
            .glass(shape)
            .clickable(onClick = onOpen)
            .padding(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(214.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.7f)))),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(120.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
            PhoneMockup(theme.previewPath, theme.title, accent, Modifier.width(88.dp))
            CircleIconButton(
                if (theme.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                "Favorit", onToggleFavorite,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                container = Color.White.copy(alpha = 0.9f), tint = MtzColors.Pink, size = 30.dp,
            )
            Box(
                Modifier.align(Alignment.TopStart).padding(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) { Text(if (theme.version == "-") "MTZ" else "v${theme.version}", style = MtzType.Caption.copy(fontSize = 10.sp), color = MtzColors.Ink) }
        }
        Spacer(Modifier.height(8.dp))
        Text(theme.title, style = MtzType.Label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
        Text("oleh ${theme.author}", style = MtzType.Caption, color = MtzColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
    }
}

@Composable
private fun EmptyFeatureCard(onImport: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .neo(shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(MtzColors.Sky, MtzColors.Blue)))
            .padding(22.dp),
    ) {
        Sticker("Mulai", color = Color.White.copy(alpha = 0.9f), content = MtzColors.Blue, fontSize = 12)
        Spacer(Modifier.height(14.dp))
        Text("Belum ada tema", style = MtzType.Title, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text(
            "Cari tema di tab Jelajah atau impor file .mtz dari HP untuk melihat pratinjau dan memasangnya.",
            style = MtzType.Body,
            color = Color.White.copy(alpha = 0.92f),
        )
        Spacer(Modifier.height(18.dp))
        PillButton("Impor .mtz", onImport, small = true, container = Color.White, content = MtzColors.Ink)
    }
}

@Composable
private fun RecentRow(theme: MtzTheme, onOpen: () -> Unit, onInstall: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhoneMockup(theme.previewPath, theme.title, accentFor(theme.id), Modifier.width(30.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(theme.title, style = MtzType.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(relativeTime(theme.lastInstalledAt ?: theme.addedAt), style = MtzType.Caption, color = MtzColors.Muted)
        }
        PillButton("Pasang lagi", onInstall, small = true, container = MtzColors.Lime, content = MtzColors.Blue)
    }
}
