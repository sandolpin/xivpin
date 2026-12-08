package com.sandolpin.xivpin.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/**
 * 中身(縦に長い一覧)を、ピンチ・ダブルタップで拡大できるようにする枠。
 *
 * 一覧の縦スクロールとぶつからないよう、次のように分けている:
 * - 指が1本で、拡大していないとき: 何もせず、一覧のスクロールに任せる
 * - 指が2本(ピンチ)のとき: こちらが受け取って拡大・縮小する
 * - 拡大しているとき: 指1本のドラッグで画面内を動かす。端まで動かしたぶんの縦のドラッグは、一覧のスクロールに回す
 * - ダブルタップ: 拡大(押した場所を中心に)⇔元の大きさ
 * - 1回タップ: [onTap](操作バーの表示切り替え)
 *
 * 拡大はビュー全体(画面に見えている範囲)を引き伸ばす方式なので、拡大中は元の解像度以上には精細にならない。
 */
@Composable
fun ZoomableContainer(
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    /** 縦の一覧を中に入れるときだけ渡す(端を越えた縦のドラッグを一覧に回す)。1枚だけ・横ページ送りのときは不要 */
    listState: LazyListState? = null,
    content: @Composable () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    // 画面の中心を原点として、拡大したときに中身が画面からはみ出す量の半分。これを超えて動かせない
    fun maxOffset(forScale: Float): Offset =
        Offset(size.width * (forScale - 1f) / 2f, size.height * (forScale - 1f) / 2f)

    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        if (scale > MIN_SCALE) {
                            scale = MIN_SCALE
                            offset = Offset.Zero
                        } else {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val max = maxOffset(DOUBLE_TAP_SCALE)
                            val target = (center - tap) * (DOUBLE_TAP_SCALE - 1f)
                            scale = DOUBLE_TAP_SCALE
                            offset = Offset(
                                target.x.coerceIn(-max.x, max.x),
                                target.y.coerceIn(-max.y, max.y),
                            )
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    // 子(一覧)より先にイベントを見て、拡大・縮小のときだけ横取りする
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2 || scale > MIN_SCALE) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)
                            if (zoom != 1f || pan != Offset.Zero) {
                                val newScale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                                val center = Offset(size.width / 2f, size.height / 2f)
                                // 指の下の点が動かないように拡大する
                                val fromCenter = centroid - center
                                var next = fromCenter - (fromCenter - offset) * (newScale / scale) + pan
                                val max = maxOffset(newScale)
                                val clampedY = next.y.coerceIn(-max.y, max.y)
                                // 端を越えた縦のドラッグは、一覧を動かす
                                val overflowY = next.y - clampedY
                                if (overflowY != 0f) {
                                    listState?.dispatchRawDelta(-overflowY / newScale)
                                }
                                next = Offset(next.x.coerceIn(-max.x, max.x), clampedY)
                                scale = newScale
                                offset = if (newScale <= MIN_SCALE + 0.01f) Offset.Zero else next
                                if (scale <= MIN_SCALE + 0.01f) scale = MIN_SCALE
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed && !it.changedToUpIgnoreConsumed() })
                }
            },
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        ) {
            content()
        }
    }
}
