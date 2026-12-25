package com.mtzinstaller.app.ui

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtzinstaller.app.data.MtzTheme
import com.mtzinstaller.app.data.ThemePart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object C {
    val Bg = Color(0xFF0D0E13)
    val Ink = Color(0xFFF5F6FA)
    val Sub = Color(0xFFA6ABB8)
    val Line = Color.White.copy(alpha = 0.12f)
    val Field = Color(0xFF131419)
    val Surface = Color(0xFF22232B)
    val Blue = Color(0xFF4766EE)
    val Green = Color(0xFF16A34A)
    val GreenText = Color(0xFF4ADE80)
    val OrangeText = Color(0xFFFDBA74)
    val RedText = Color(0xFFFCA5A5)
}

/** Nuansa kartu sesuai desain. */
enum class Tint(a: Color, b: Color, c: Color = b) {
    Plain(Color(0xFF25262E), Color(0xFF1B1C22)),
    Green(Color(0xFF1C2E27), Color(0xFF222329), Color(0xFF1B2F27)),
    Violet(Color(0xFF23242C), Color(0xFF3A3260)),
    Red(Color(0xFF29221F), Color(0xFF54271F)),
    Teal(Color(0xFF1D2725), Color(0xFF174536)),
    Blue(Color(0xFF22242D), Color(0xFF2C3166)),
    Amber(Color(0xFF25262A), Color(0xFF3B3420)),
    Pink(Color(0xFF27252B), Color(0xFF402B3D));

    val colors = listOf(a, b, c).distinct()
}

enum class Tile(val a: Color, val b: Color) {
    Orange(Color(0xFFFB923C), Color(0xFFEA580C)), Pink(Color(0xFFF472B6), Color(0xFFDB2777)),
    Violet(Color(0xFFA78BFA), Color(0xFF7C3AED)), Sky(Color(0xFF38BDF8), Color(0xFF0284C7)),
    Green(Color(0xFF4ADE80), Color(0xFF16A34A)), Red(Color(0xFFF87171), Color(0xFFDC2626)),
    Yellow(Color(0xFFFBBF24), Color(0xFFD97706)), Slate(Color(0xFF94A3B8), Color(0xFF64748B)),
    Indigo(Color(0xFF818CF8), Color(0xFF4F46E5));

    val brush get() = Brush.linearGradient(listOf(a, b))
}

fun ThemePart.look(): Pair<ImageVector, Tile> = when (this) {
    ThemePart.ICONS -> Icons.Apps to Tile.Orange
    ThemePart.WALLPAPER -> Icons.Image to Tile.Pink
    ThemePart.LOCK -> Icons.Lock to Tile.Violet
    ThemePart.FONT -> Icons.Font to Tile.Sky
    ThemePart.STATUS_BAR -> Icons.Wifi to Tile.Green
    ThemePart.SOUND -> Icons.Music to Tile.Red
    ThemePart.OTHER -> Icons.Layers to Tile.Slate
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier, size: Int = 30) = Text(
    text, modifier.semantics { heading() }, color = C.Ink, fontSize = size.sp, lineHeight = (size * 1.2f).sp,
    fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp,
)

@Composable
fun Strong(text: String, modifier: Modifier = Modifier, size: Int = 16, maxLines: Int = Int.MAX_VALUE) = Text(
    text, modifier, color = C.Ink, fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.Medium,
    maxLines = maxLines, overflow = TextOverflow.Ellipsis,
)

@Composable
fun Soft(text: String, modifier: Modifier = Modifier, size: Int = 14, color: Color = C.Sub, maxLines: Int = Int.MAX_VALUE) = Text(
    text, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.45f).sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
)

@Composable
fun Section(text: String, color: Color = Color(0xFF7C5CF6)) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(4.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(color))
    Spacer(Modifier.width(12.dp))
    Text(text, Modifier.semantics { heading() }, color = C.Sub, fontSize = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.7.sp)
}

fun Modifier.cardLook(tint: Tint, radius: Dp = 26.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(Brush.linearGradient(tint.colors)).border(1.dp, C.Line, shape)
}

@Composable
fun Card(
    tint: Tint = Tint.Plain,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier.fillMaxWidth().cardLook(tint)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .padding(padding),
    content = content,
)

/** Kartu besar: teks di kiri, gambar menonjol di kanan dan terpotong tepi kartu seperti di prototipe. */
@Composable
fun Hero(
    tint: Tint,
    room: Dp = 138.dp,
    minHeight: Dp = 204.dp,
    onClick: (() -> Unit)? = null,
    art: @Composable BoxScope.() -> Unit,
    foot: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Box(
    Modifier.fillMaxWidth().cardLook(tint, 28.dp)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
) {
    Box(Modifier.matchParentSize(), content = art)
    Column(Modifier.fillMaxWidth().heightIn(min = minHeight).padding(20.dp).padding(end = room), verticalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { foot() }
    }
}

/** Menempatkan gambar yang lebih tinggi dari kartunya di kanan atas. */
fun BoxScope.artSpot(end: Dp, top: Dp): Modifier =
    Modifier.align(Alignment.TopEnd).padding(end = end, top = top).wrapContentHeight(Alignment.Top, unbounded = true)

/** Tiga langkah seperti di kartu status prototipe. [done] = jumlah langkah yang sudah selesai. */
@Composable
fun Timeline(steps: List<Pair<String, String>>, done: Int) = Box(Modifier.fillMaxWidth().padding(top = 20.dp)) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.weight(4f).height(2.dp).background(Color(0xFF2F5A45)))
        Spacer(Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth()) {
        steps.forEachIndexed { i, (title, detail) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val (fill, line) = when {
                    i < done -> C.Green to C.Green
                    i == done -> Color(0xFF17382A) to Color(0xFF22C55E)
                    else -> Color(0xFF2B2D36) to Color(0xFF6B7180)
                }
                Box(Modifier.size(26.dp).clip(CircleShape).background(fill).border(2.dp, line, CircleShape), contentAlignment = Alignment.Center) {
                    if (i < done) Icon(Icons.Check, null, Modifier.size(15.dp), tint = Color.White)
                }
                Spacer(Modifier.height(8.dp))
                Strong(title, size = 14, maxLines = 1)
                Soft(detail, size = 13, maxLines = 1)
            }
        }
    }
}

@Composable
fun Item(
    title: String,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    lead: @Composable () -> Unit = {},
    trail: @Composable RowScope.() -> Unit = {},
) = Row(
    Modifier.fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .heightIn(min = 60.dp).padding(vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
) {
    lead()
    Column(Modifier.weight(1f)) {
        Strong(title)
        if (!detail.isNullOrBlank()) Soft(detail)
    }
    trail()
}

@Composable
fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

@Composable
fun Arrow() = Icon(Icons.Go, null, Modifier.size(24.dp), tint = C.Sub)

@Composable
fun IconTile(icon: ImageVector, tile: Tile, size: Dp = 40.dp) = Box(
    Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(tile.brush), contentAlignment = Alignment.Center,
) { Icon(icon, null, Modifier.size(size * 0.6f), tint = Color.White) }

enum class Mood(val bg: Color, val fg: Color) {
    Good(Color(0xFF17382A), C.GreenText), Warn(Color(0xFF40301C), C.OrangeText),
    Bad(Color(0xFF472423), C.RedText), Info(Color(0xFF28305C), Color(0xFFB4C0FF)),
}

@Composable
fun Dot(mood: Mood, size: Dp = 32.dp) = Box(Modifier.size(size).clip(CircleShape).background(mood.bg), contentAlignment = Alignment.Center) {
    Icon(if (mood == Mood.Good) Icons.Check else Icons.Warn, null, Modifier.size(size * 0.58f), tint = mood.fg)
}

@Composable
fun Chip(text: String, mood: Mood = Mood.Good) = Text(
    text, Modifier.clip(RoundedCornerShape(14.dp)).background(mood.bg).padding(horizontal = 12.dp, vertical = 6.dp),
    color = mood.fg, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
)

@Composable
fun Tag(text: String, color: Color = Color(0xFFA78BFA)) = Text(
    text,
    Modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.1f)).border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp),
    color = Color(0xFFC9CDD8), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
)

@Composable
fun BigButton(text: String, icon: ImageVector? = null, primary: Boolean = true, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val look = when {
        !enabled -> Modifier.background(Color(0xFF2B2D36))
        primary -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFF5270F5), Color(0xFF3F5DE6))))
        else -> Modifier.background(C.Surface).border(1.dp, C.Line, shape)
    }
    Row(
        modifier.fillMaxWidth().clip(shape).then(look).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (enabled) Color.White else Color(0xFFB4B9C6)
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = fg)
        Text(text, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).clip(CircleShape).background(C.Surface).border(1.dp, C.Line, CircleShape)
        .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(icon, label, Modifier.size(26.dp), tint = C.Ink) }

@Composable
fun Pills(options: List<String>, selected: Int, fill: Boolean = false, onSelect: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.then(if (fill) Modifier.weight(1f) else Modifier).height(46.dp).clip(CircleShape)
                    .background(if (on) Brush.horizontalGradient(listOf(Color(0xFF5F62EC), Color(0xFF4F46E5))) else Brush.horizontalGradient(listOf(Color(0xFF1B1C22), Color(0xFF1B1C22))))
                    .border(1.dp, C.Line, CircleShape).clickable(role = Role.Tab) { onSelect(i) }.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) Color.White else C.Sub, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
        }
    }

/** Logo: rol cat berbentuk huruf T. */
@Composable
fun Logo(size: Dp) = Canvas(Modifier.size(size).clip(RoundedCornerShape(size * 0.27f))) {
    val u = this.size.width / 96f
    drawRect(Brush.linearGradient(listOf(Color(0xFF7A6BFF), Color(0xFF4B3BE0), Color(0xFF2A1C96))))
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFFC24B), Color(0xFFFF7A59), Color(0xFFFF4F8B)), 17 * u, 79 * u),
        Offset(17 * u, 36 * u), Size(62 * u, 17 * u), CornerRadius(8 * u),
    )
    drawRoundRect(Color.White, Offset(13 * u, 20 * u), Size(70 * u, 24 * u), CornerRadius(9 * u))
    drawRoundRect(Color.White, Offset(41 * u, 50 * u), Size(14 * u, 31 * u), CornerRadius(7 * u))
}

@Composable
fun rememberPicture(path: String?): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
    }
    return bmp
}

/** Ponsel berisi pratinjau asli dari file .mtz, atau gambar bawaan seperti di prototipe jika tidak ada. */
@Composable
fun Phone(theme: MtzTheme?, width: Dp, tilt: Float = 0f, modifier: Modifier = Modifier, fade: Float = 1f) {
    val picture = rememberPicture(theme?.previewPath)
    val small = width < 50.dp
    val shape = RoundedCornerShape(width * (if (small) 0.22f else 0.18f))
    Box(
        modifier.rotate(tilt).alpha(fade).size(width, width * (if (small) 1.65f else 2.08f))
            .then(if (small) Modifier else Modifier.shadow(16.dp, shape)).clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2B2A5E), Color(0xFF8F3F66))))
            .border(if (small) 2.dp else 3.dp, Color(0xFFE8EAF4), shape),
    ) {
        if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PhoneArt(small)
        if (!small) Box(Modifier.align(Alignment.TopCenter).padding(top = width * 0.08f).size(width * 0.24f, width * 0.055f).clip(CircleShape).background(Color(0xFF08090D)))
    }
}

private val iconColors = listOf(Color(0xFFFFD6A8), Color(0xFFFF6B5E), Color(0xFF8D86E8))

@Composable
private fun PhoneArt(small: Boolean) = Canvas(Modifier.fillMaxSize()) {
    val w = size.width
    val sun = Color(0xFFFF9B54)
    if (small) {
        drawCircle(sun, w * 0.24f, Offset(w / 2, w * 0.48f))
        repeat(3) { i -> drawRoundRect(iconColors[i], Offset(w * (0.18f + 0.235f * i), size.height - w * 0.36f), Size(w * 0.17f, w * 0.17f), CornerRadius(w * 0.05f)) }
        return@Canvas
    }
    val center = Offset(w / 2, w * 0.47f)
    drawCircle(Brush.radialGradient(listOf(sun.copy(alpha = 0.55f), Color.Transparent), center, w * 0.42f), w * 0.42f, center)
    drawCircle(sun, w * 0.2f, center)
    val s = w * 0.135f
    val step = w * 0.21f
    fun icon(i: Int, x: Float, y: Float) = drawRoundRect(iconColors[(i + i / 4) % 3], Offset(x, y), Size(s, s), CornerRadius(s * 0.32f))
    repeat(8) { i -> icon(i, w * 0.117f + (i % 4) * step, w * 0.84f + (i / 4) * step) }
    val dock = Size(3 * s + 4 * w * 0.035f, s + 2 * w * 0.035f)
    val at = Offset((w - dock.width) / 2, size.height - dock.height - w * 0.1f)
    drawRoundRect(Color.White.copy(alpha = 0.2f), at, dock, CornerRadius(s * 0.55f))
    repeat(3) { i -> icon(i + 1, at.x + w * 0.035f + i * (s + w * 0.035f), at.y + w * 0.035f) }
}

/** Lingkaran berikon di atas ponsel (Penjaga, Cadangkan). */
@Composable
fun Badge(icon: ImageVector, size: Dp, modifier: Modifier = Modifier) = Box(
    modifier.size(size).clip(CircleShape).background(Tile.Green.brush).border(3.dp, Color.White, CircleShape), contentAlignment = Alignment.Center,
) { Icon(icon, null, Modifier.size(size * 0.54f), tint = Color.White) }

@Composable
fun BakArt(modifier: Modifier = Modifier) = Box(modifier.size(124.dp, 104.dp)) {
    Column(Modifier.size(56.dp, 66.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF5B4A45)), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(Icons.Doc, null, Modifier.size(28.dp), tint = Color.White)
        Text(".bak", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
    Column(
        Modifier.align(Alignment.BottomEnd).size(70.dp, 82.dp).clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(Color(0xFFC2410C), Color(0xFF9A3412))))
            .border(2.dp, Color.White, RoundedCornerShape(17.dp)),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Doc, null, Modifier.size(36.dp), tint = Color.White)
        Text(".mtz", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AppLogo(@DrawableRes id: Int, name: String, white: Boolean, modifier: Modifier = Modifier) = Image(
    painterResource(id), "Logo $name",
    modifier.size(96.dp).clip(RoundedCornerShape(26.dp)).background(if (white) Color.White else Color(0xFF4555B7)),
)

@Composable
fun FileArt(label: String) = Column(
    Modifier.size(84.dp, 104.dp).clip(RoundedCornerShape(20.dp)).background(Tile.Indigo.brush),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
) {
    Icon(Icons.Doc, null, Modifier.size(40.dp), tint = Color.White)
    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun StackArt(modifier: Modifier = Modifier) = Box(modifier.size(118.dp, 116.dp)) {
    listOf(Triple(Tile.Violet, Icons.Font, 0), Triple(Tile.Pink, Icons.Image, 1), Triple(Tile.Indigo, Icons.Apps, 2)).forEach { (tile, icon, i) ->
        val shape = RoundedCornerShape(15.dp)
        Box(
            Modifier.offset((26 * i).dp, (14 - 7 * i).dp).size(64.dp, 100.dp).clip(shape).background(tile.brush).border(2.dp, Color(0xFFE6E3FF), shape).padding(9.dp),
        ) { Icon(icon, null, Modifier.size(24.dp), tint = Color.White) }
    }
}
