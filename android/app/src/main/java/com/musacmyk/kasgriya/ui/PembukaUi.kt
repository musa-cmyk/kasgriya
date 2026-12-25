package com.musacmyk.kasgriya.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.musacmyk.kasgriya.BYLINE
import kotlin.math.PI
import kotlin.math.sin

const val LAMA_PEMBUKA = 2_200

private val Biru = Color(0xFF14213D)
private val Hijau = Color(0xFFC6F432)
/** Bentuk yang sama dengan ikon aplikasi, dalam kotak 108×108. */
private const val RUMAH = "M54,29L79,50L75,55L73,53.3V75a3,3 0,0 1,-3 3H38a3,3 0,0 1,-3 -3V53.3L33,55L29,50Z"

/** Kemajuan 0..1 untuk satu bagian adegan yang berlangsung dari [a] sampai [b]. */
internal fun bagian(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun halus(x: Float) = x * x * (3 - 2 * x)

/**
 * Layar pembuka: rumah tergambar, dua koin (suami dan istri) masuk dari dua sisi, lalu menyatu jadi satu kas.
 * Data tetap dimuat di belakangnya, dan ketukan di mana saja langsung melewatinya.
 */
@Composable
fun LayarPembuka(onSelesai: () -> Unit) {
    val t = remember { Animatable(0f) }
    val pudar = remember { Animatable(1f) }
    var lewati by remember { mutableStateOf(false) }
    val selesai by rememberUpdatedState(onSelesai)
    LaunchedEffect(lewati) {
        if (!lewati) t.animateTo(1f, tween(LAMA_PEMBUKA, easing = LinearEasing))
        pudar.animateTo(0f, tween(220))
        selesai()
    }
    Box(Modifier.fillMaxSize().alpha(pudar.value).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Lewati") { lewati = true }) { AdeganPembuka(t.value) }
}

@Composable
fun AdeganPembuka(t: Float) = Box(Modifier.fillMaxSize().background(Biru), Alignment.Center) {
    Column(Modifier.clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        Rumah(t, Color.White, Biru, 260.dp)
        val nama = halus(bagian(t, .72f, .9f))
        Text("Kasgriya", Modifier.offset(y = (14 * (1 - nama)).dp).alpha(nama), color = Color.White, style = MaterialTheme.typography.headlineLarge)
        Text("Dua catatan, satu kas", Modifier.alpha(halus(bagian(t, .8f, .95f))), color = Color(0xFFB9C3DA), style = MaterialTheme.typography.bodyLarge)
    }
    Text(BYLINE, Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp).alpha(halus(bagian(t, .8f, .95f))).clearAndSetSemantics { }, color = Color(0xFF8E9ABA), style = MaterialTheme.typography.labelMedium)
}

/** Dipakai saat data belum siap: koin terus masuk ke rumah, jadi jelas aplikasinya bekerja. */
@Composable
fun RumahMemuat() {
    val ulang = rememberInfiniteTransition(label = "memuat")
    val t by ulang.animateFloat(.38f, .8f, infiniteRepeatable(tween(1_500, easing = LinearEasing), RepeatMode.Restart), label = "koin")
    Rumah(t, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.background, 150.dp)
}

@Composable
private fun Rumah(t: Float, warna: Color, latar: Color, ukuran: Dp) {
    val rumah = remember { PathParser().parsePathString(RUMAH).toPath() }
    val ukur = remember { PathMeasure().apply { setPath(rumah, false) } }
    Canvas(Modifier.size(ukuran)) {
        val s = size.minDimension / 108f
        withTransform({ scale(s, s, Offset.Zero) }) {
            // Koin digambar dulu supaya menghilang di balik atap.
            koin(bagian(t, .38f, .56f), -1, latar); koin(bagian(t, .48f, .66f), 1, latar)
            // Rumah sedikit memantul setiap kali koin masuk.
            val pantul = listOf(bagian(t, .55f, .64f), bagian(t, .65f, .76f)).sumOf { sin(it * PI) * (1 - it) }.toFloat() * .07f
            scale(1 + pantul, 1 - pantul, Offset(54f, 78f)) {
                val garis = halus(bagian(t, 0f, .3f))
                if (garis < 1f) { val potong = Path(); ukur.getSegment(0f, ukur.length * garis, potong); drawPath(potong, warna, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                drawPath(rumah, warna, alpha = halus(bagian(t, .24f, .38f)))
                val kas = bagian(t, .62f, .78f)
                if (kas > 0f) {
                    val besar = halus(kas) * (1 + .25f * sin(kas * PI).toFloat())
                    drawCircle(Hijau, 9f * besar, Offset(54f, 63f))
                    scale(besar, besar, Offset(54f, 63f)) { drawRect(Biru, Offset(52.5f, 58f), Size(3f, 10f)) }
                }
            }
        }
    }
}

/** Satu koin melengkung dari samping ke puncak atap sambil berputar. [sisi] -1 kiri, 1 kanan. */
private fun DrawScope.koin(k: Float, sisi: Int, garis: Color) {
    if (k <= 0f || k >= 1f) return
    val pusat = Offset(54f + sisi * 40f * (1 - k), 30f - 60f * k * (1 - k) + 14f * k * k)
    rotate(sisi * 200f * (1 - k), pusat) {
        drawCircle(Hijau, 6f, pusat, alpha = minOf(1f, k * 6))
        drawRect(garis, pusat - Offset(1f, 3.3f), Size(2f, 6.6f), alpha = minOf(1f, k * 6))
    }
}
