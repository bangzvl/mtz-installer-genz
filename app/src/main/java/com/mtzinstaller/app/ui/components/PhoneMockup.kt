package com.mtzinstaller.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtzinstaller.app.ui.theme.MtzColors

/** Rasio layar HP modern (lebar : tinggi) termasuk bingkai. */
const val PHONE_RATIO = 0.485f

/**
 * Mockup HP realistis: bingkai gelap mengilap, tombol samping, kamera depan (punch-hole),
 * status bar, dan garis home. Gambar pratinjau tema mengisi layar seperti HP sungguhan.
 * Semua ukuran detail mengikuti lebar mockup, jadi bisa dipakai kecil (daftar) maupun besar (detail).
 */
@Composable
fun PhoneMockup(
    previewPath: String?,
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    showChrome: Boolean = true,
) {
    BoxWithConstraints(modifier.aspectRatio(PHONE_RATIO)) {
        val w = maxWidth
        val u = w.value / 100f                       // 1 unit = 1% lebar mockup
        fun d(v: Float): Dp = (v * u).dp
        val frameShape = RoundedCornerShape(percent = 17)
        val screenShape = RoundedCornerShape(percent = 14)

        // Tombol samping (di belakang bingkai)
        if (w > 60.dp) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = d(1.6f), y = d(42f)).width(d(3f)).height(d(18f)).clip(RoundedCornerShape(d(2f))).background(Color(0xFF2A2B33)))
            Box(Modifier.align(Alignment.TopEnd).offset(x = d(1.6f), y = d(66f)).width(d(3f)).height(d(30f)).clip(RoundedCornerShape(d(2f))).background(Color(0xFF2A2B33)))
        }
        // Bingkai
        Box(
            Modifier
                .fillMaxSize()
                .shadow(d(12f), frameShape, ambientColor = accent.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
                .clip(frameShape)
                .background(Brush.linearGradient(listOf(Color(0xFF3A3B45), Color(0xFF15161B), Color(0xFF2C2D36))))
                .border(d(0.8f).coerceAtLeast(0.5.dp), Color.White.copy(alpha = 0.18f), frameShape)
                .padding(d(3.6f)),
        ) {
            // Layar
            Box(Modifier.fillMaxSize().clip(screenShape).background(Color.Black)) {
                if (previewPath != null) {
                    ThemePreview(previewPath, title, accent, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                } else {
                    FakeLockScreen(accent, u)
                }
                if (showChrome) {
                    // Gradasi tipis atas agar status bar terbaca
                    Box(
                        Modifier.fillMaxWidth().height(d(16f)).background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent)),
                        ),
                    )
                    // Status bar
                    if (w > 70.dp) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = d(9f), vertical = d(4.2f)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("9:41", style = chromeText((5.4f * u).sp))
                            Spacer(Modifier.weight(1f))
                            // sinyal
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(d(0.8f))) {
                                listOf(1.6f, 2.4f, 3.2f, 4f).forEach { h ->
                                    Box(Modifier.width(d(1.2f)).height(d(h)).clip(RoundedCornerShape(d(0.4f))).background(Color.White))
                                }
                            }
                            Spacer(Modifier.width(d(2f)))
                            // baterai
                            Box(Modifier.width(d(8f)).height(d(4f)).clip(RoundedCornerShape(d(1.2f))).border(d(0.5f).coerceAtLeast(0.5.dp), Color.White, RoundedCornerShape(d(1.2f))).padding(d(0.7f))) {
                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(d(0.6f))).background(Color.White))
                            }
                        }
                    }
                    // Kamera depan (punch-hole)
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = d(3.6f)).size(d(5.2f)).clip(CircleShape)
                            .background(Color(0xFF07070A)).border(d(0.6f).coerceAtLeast(0.5.dp), Color(0xFF1E1F27), CircleShape),
                    )
                    // Garis home
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = d(2.8f)).width(d(32f)).height(d(1.3f).coerceAtLeast(1.dp))
                            .clip(CircleShape).background(Color.White.copy(alpha = 0.85f)),
                    )
                }
                // Kilau kaca
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(
                            0f to Color.White.copy(alpha = 0.16f),
                            0.35f to Color.Transparent,
                            1f to Color.Transparent,
                        ),
                    ),
                )
            }
        }
    }
}

private fun chromeText(size: androidx.compose.ui.unit.TextUnit) = TextStyle(
    color = Color.White,
    fontSize = size,
    fontWeight = FontWeight.SemiBold,
    shadow = Shadow(Color.Black.copy(alpha = 0.4f), blurRadius = 4f),
)

/** Layar kunci tiruan bila tema tidak punya gambar pratinjau. */
@Composable
private fun FakeLockScreen(accent: Color, u: Float) {
    fun d(v: Float): Dp = (v * u).dp
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(accent.copy(alpha = 0.75f), accent, MtzColors.BlueDeep)),
        ),
    ) {
        Box(Modifier.size(d(80f)).offset(x = d(40f), y = d(120f)).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)))
        Box(Modifier.size(d(46f)).offset(x = d(-10f), y = d(60f)).clip(CircleShape).background(MtzColors.Neon.copy(alpha = 0.25f)))
        Column(Modifier.fillMaxSize().padding(top = d(26f)), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Jum, 29 November", style = chromeText((5f * u).sp))
            Text("9:41", style = chromeText((24f * u).sp).copy(fontWeight = FontWeight.Bold))
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = d(12f), vertical = d(14f)), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(2) { Box(Modifier.size(d(12f)).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) }
            }
        }
    }
}
