package com.sandolpin.xivpin.ui.components

import com.sandolpin.xivpin.core.datastore.DynamicPattern
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 動的アニメーション背景(閲覧画面)。
 * 作品の画像から代表色を取り(Palette)、その色のぼかした光の玉をいくつか、ゆっくり漂わせて背景にする。
 *
 * 仕組み:
 * - 色の取り出し: [rememberImagePalette]。小さく読み込んだ画像からPaletteで数色を選ぶ
 * - 描画: [DynamicBackdrop]。丸いグラデーションを重ねて描く。位置の動きは「描画のときだけ」読むので、
 *   動いている間も画面の組み立て直し(再コンポーズ)は起きない
 */

/** 光の玉1つ分の設定。位置は画面に対する割合(0〜1)。 */
private class Blob(
    val x: Float,
    val y: Float,
    /** 動く幅(画面に対する割合) */
    val driftX: Float,
    val driftY: Float,
    val radius: Float,
    /** 動きの周期(ミリ秒)。玉ごとにずらして、同じ動きの繰り返しに見えないようにする */
    val periodMillis: Int,
    val phase: Float,
)

private val Blobs = listOf(
    Blob(x = 0.15f, y = 0.30f, driftX = 0.22f, driftY = 0.10f, radius = 0.75f, periodMillis = 16_000, phase = 0f),
    Blob(x = 0.88f, y = 0.20f, driftX = 0.15f, driftY = 0.14f, radius = 0.70f, periodMillis = 21_000, phase = 1.7f),
    Blob(x = 0.80f, y = 0.85f, driftX = 0.18f, driftY = 0.12f, radius = 0.80f, periodMillis = 19_000, phase = 3.1f),
    Blob(x = 0.20f, y = 0.92f, driftX = 0.20f, driftY = 0.08f, radius = 0.65f, periodMillis = 24_000, phase = 4.6f),
)

private const val TWO_PI = (2 * PI).toFloat()

/**
 * 背景を描く。[colors] が空の間(色を取り出し中)は何も描かない。
 *
 * @param strength 強さ 5〜100(%)。色の濃さに効く
 */
@Composable
fun DynamicBackdrop(
    colors: List<Color>,
    strength: Int,
    modifier: Modifier = Modifier,
    speed: Int = 100,
    pattern: DynamicPattern = DynamicPattern.PATTERN1,
) {
    val speedRate = speed.coerceIn(20, 300) / 100f
    val intensity = strength.coerceIn(5, 100) / 100f

    // 色が取れたとき、ぱっと変わらず、ゆっくり馴染ませる
    val fade = tween<Color>(durationMillis = 900)
    val c0 by animateColorAsState(colors.pick(0), fade, label = "blob0")
    val c1 by animateColorAsState(colors.pick(1), fade, label = "blob1")
    val c2 by animateColorAsState(colors.pick(2), fade, label = "blob2")
    val c3 by animateColorAsState(colors.pick(3), fade, label = "blob3")

    val transition = rememberInfiniteTransition(label = "dynamicBackdrop")
    val phases = Blobs.map { blob ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween((blob.periodMillis / speedRate).toInt().coerceAtLeast(500), easing = LinearEasing), RepeatMode.Restart),
            label = "blobPhase",
        )
    }

    // パターン2: 1色だけを、左下の隅から照らすライトとして、ゆっくり揺らす
    val lightPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween((14_000 / speedRate).toInt().coerceAtLeast(500), easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "lightPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (pattern == DynamicPattern.PATTERN2) {
                    val a = c0.alpha * intensity
                    if (c0.alpha == 0f) return@drawBehind
                    val t = lightPhase * TWO_PI
                    // 丸い光が、画面のまわりを一定の速さで周回する(画面の縁に沿った楕円の軌道)
                    val center = Offset(
                        x = size.width * (0.5f + 0.55f * cos(t)),
                        y = size.height * (0.5f + 0.55f * sin(t)),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to c0.copy(alpha = a),
                            0.5f to c0.copy(alpha = a * 0.5f),
                            1f to Color.Transparent,
                            center = center,
                            radius = max(size.width, size.height) * 0.6f,
                        ),
                    )
                    return@drawBehind
                }
                val blobColors = listOf(c0, c1, c2, c3)
                val base = max(size.width, size.height)
                Blobs.forEachIndexed { i, blob ->
                    val color = blobColors[i]
                    if (color.alpha == 0f) return@forEachIndexed
                    // 値を読むのはここ(描画時)だけ
                    val t = phases[i].value * TWO_PI + blob.phase
                    val center = Offset(
                        x = size.width * (blob.x + blob.driftX * sin(t)),
                        // 周期の途中で切れ目(ジャンプ)が出ないよう、周期の整数倍の速さで動かす
                        y = size.height * (blob.y + blob.driftY * cos(t * 2f)),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(color.copy(alpha = color.alpha * intensity * 0.9f), Color.Transparent),
                            center = center,
                            radius = base * blob.radius,
                        ),
                    )
                }
            },
    )
}

/** 色が足りないときは、ある色を使い回す。1色も無いときは透明(何も描かない)。 */
private fun List<Color>.pick(index: Int): Color =
    if (isEmpty()) Color.Transparent else this[index % size]

/**
 * 画像から代表色を取り出す。取れるまでは空のリスト。失敗しても空のまま(背景が出ないだけ)。
 * 小さく読み込むので軽く、一覧で読み込み済みの画像ならキャッシュから出る。
 */
@Composable
fun rememberImagePalette(url: String?): List<Color> {
    val context = LocalContext.current
    var colors by remember(url) { mutableStateOf(emptyList<Color>()) }
    LaunchedEffect(url) {
        if (url != null) colors = extractPalette(context, url)
    }
    return colors
}

private suspend fun extractPalette(context: Context, url: String): List<Color> {
    return try {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(128)
            // Paletteは画素を読むので、ハードウェアビットマップだと使えない
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
            ?: return emptyList()
        val bitmap = result.image.toBitmap()
        withContext(Dispatchers.Default) {
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()
            listOfNotNull(
                palette.vibrantSwatch,
                palette.lightVibrantSwatch,
                palette.mutedSwatch,
                palette.lightMutedSwatch,
                palette.dominantSwatch,
            ).map { Color(it.rgb) }.distinct()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }
}

/**
 * 動的背景のとき、背景の上に置く文字の見た目。
 * @param textColor 自動調整した文字色。null なら、いつもの色のまま
 */
@Immutable
data class DynamicStyle(
    val enabled: Boolean,
    val textColor: Color?,
    val shadow: Boolean,
) {
    companion object {
        val Off = DynamicStyle(enabled = false, textColor = null, shadow = false)
    }
}

/**
 * 背景の明るさから、文字を白にするか黒にするか決める。
 * 実際に見える背景は「ベース(白/黒)に、色を強さの分だけ混ぜたもの」なので、それで明るさを測る。
 */
fun dynamicStyleFor(
    colors: List<Color>,
    strength: Int,
    base: Color,
    autoTextColor: Boolean,
    textShadow: Boolean,
): DynamicStyle {
    val textColor = if (autoTextColor && colors.isNotEmpty()) {
        val average = Color(
            red = colors.map { it.red }.average().toFloat(),
            green = colors.map { it.green }.average().toFloat(),
            blue = colors.map { it.blue }.average().toFloat(),
        )
        val visible = lerp(base, average, (strength.coerceIn(5, 100) / 100f * 0.8f))
        if (visible.luminance() > 0.5f) Color.Black else Color.White
    } else {
        null
    }
    return DynamicStyle(enabled = true, textColor = textColor, shadow = textShadow)
}

private val TextShadow = Shadow(color = Color.Black.copy(alpha = 0.35f), offset = Offset(0f, 2f), blurRadius = 6f)

/** 動的背景で影がオンなら、文字に影をつける。 */
fun TextStyle.withDynamic(style: DynamicStyle): TextStyle =
    if (style.enabled && style.shadow) copy(shadow = TextShadow) else this

