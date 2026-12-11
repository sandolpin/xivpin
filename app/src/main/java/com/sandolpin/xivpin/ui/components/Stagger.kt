package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import com.sandolpin.xivpin.core.datastore.StaggerFrom
import com.sandolpin.xivpin.core.datastore.StaggerType
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.CompositingStrategy
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.sandolpin.xivpin.ui.navigation.LocalScreenId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 入場アニメーションを再生し終えた一覧の印(一覧の名前 → そのときの世代)。
 * 作品を開いて戻ってきたときに、もう一度は流さないために覚えておく。
 */
private val playedLists = HashMap<String, Int>()

/**
 * 「世代」。下のナビゲーションバーで画面を切り替えたときに進める。
 * 世代が変わると、どの一覧も「まだ流していない」扱いになり、開いた画面でもう一度順番に出る。
 * (作品から戻る操作では進めないので、戻ったときは流れない)
 */
object StaggerReplay {
    @Volatile
    internal var generation = 0

    fun bump() {
        generation++
    }
}

/** 1行ごとの遅れ(ミリ秒)と、遅れの上限(行数)。 */
private const val STEP_MILLIS = 60L
private const val MAX_ORDER = 8

/** 一覧を開いてから、この時間が経つまでに現れた項目だけが動く(=最初に見えている領域のみ)。 */
private const val INTRO_WINDOW_MILLIS = 700L

/** 1つのカードが出てくるまでの時間(0.6秒)。 */
internal const val DURATION_MILLIS = 600

/** 出てくる前の、下へのずれ。 */
private val SLIDE_DISTANCE = 32.dp

/**
 * 終わり際に少しだけ行き過ぎて戻るイージング(ease-out-back の控えめ版)。
 * 係数を小さくするほど行き過ぎが減る(0.8 で、ずれの約3%)。
 */
internal val GentleOvershoot = Easing { t ->
    val s = 0.8f
    val x = t - 1f
    1f + (s + 1f) * x * x * x + s * x * x
}

/**
 * 一覧の入場アニメーション(下からフェードしながら、控えめに行き過ぎて戻る)の状態。
 *
 * - 一覧を開いた直後、最初に見えている項目だけが、行ごとに少しずつ遅れて動く
 * - スクロールを始めたあとや、画面に戻ってきたときに出てくる項目は動かさない
 * - [continuous] が true のとき(検索候補のように、中身が入れ替わる一覧)は、新しく出た項目がいつでも動く
 */
class StaggerState internal constructor(
    private val key: String,
    private val continuous: Boolean,
    private val scope: CoroutineScope,
) {
    private var frozen = !continuous && playedLists[key] == StaggerReplay.generation
    private var timerStarted = false

    /** 引っ張って更新で、もう一度流すたびに増える。項目はこれが変わると、動きを最初からやり直す */
    internal var epoch by mutableIntStateOf(0)
        private set

    /** false のあいだ(更新の読み込み中)、項目は見えない状態で待つ */
    internal var ready by mutableStateOf(true)
        private set

    /** いま現れた項目が動くべきか。最初の1つで、動いてよい時間の計測を始める。 */
    internal fun claim(): Boolean {
        if (frozen) return false
        if (ready) startTimer()
        return true
    }

    private fun startTimer() {
        if (!continuous && !timerStarted) {
            timerStarted = true
            scope.launch {
                delay(INTRO_WINDOW_MILLIS)
                freeze()
            }
        }
    }

    /** 引っ張って更新を始めたとき: 見えている項目をいったん隠し、新しい内容が来るのを待つ。 */
    fun beginReplay() {
        if (continuous) return
        frozen = false
        timerStarted = false
        ready = false
        epoch++
    }

    /** 更新が終わったとき: 隠していた項目を、順番に出す。 */
    fun endReplay() {
        if (ready) return
        ready = true
        startTimer()
    }

    /** これ以降に現れる項目は動かさない(スクロールを始めたときなど)。 */
    fun freeze() {
        if (continuous) return
        frozen = true
        playedLists[key] = StaggerReplay.generation
    }
}

/**
 * @param name 一覧の名前(同じ画面に複数の一覧があるときに区別する)
 */
@Composable
fun rememberStagger(name: String, continuous: Boolean = false, enabled: Boolean = true): StaggerState {
    val screenId = LocalScreenId.current
    val scope = rememberCoroutineScope()
    return remember(screenId, name, continuous, enabled) {
        StaggerState(
            key = "$screenId/$name",
            continuous = continuous,
            scope = scope,
        ).also { if (!enabled) it.freeze() }
    }
}

/** 順番(行番号)に応じて遅れて、下からフェードしながら出てくる。 */
@Composable
fun Modifier.staggerIn(stagger: StaggerState, order: Int): Modifier {
    val settings = LocalAppSettings.current
    val epoch = stagger.epoch
    // 設定でオフなら、動かさずに最初から出す
    val animate = remember(epoch, settings.staggerEnabled) { settings.staggerEnabled && stagger.claim() }
    val overshoot = settings.staggerType == StaggerType.OVERSHOOT
    val direction = if (settings.staggerFrom == StaggerFrom.TOP) -1f else 1f
    val alpha = remember(epoch) { Animatable(if (animate) 0f else 1f) }
    val slide = remember(epoch) { Animatable(if (animate) 1f else 0f) }
    if (animate) {
        LaunchedEffect(epoch) {
            // 引っ張って更新の読み込み中は、見えないまま待つ
            snapshotFlow { stagger.ready }.first { it }
            delay(order.coerceIn(0, MAX_ORDER) * STEP_MILLIS)
            launch { alpha.animateTo(1f, tween(durationMillis = DURATION_MILLIS)) }
            // 動きは0.6秒。終わり際に目的の位置をほんの少しだけ通り過ぎて戻る(控えめなオーバーシュート)
            slide.animateTo(
                0f,
                tween(durationMillis = DURATION_MILLIS, easing = if (overshoot) GentleOvershoot else FastOutSlowInEasing),
            )
        }
    }
    return graphicsLayer {
        // 透明度を、項目ごとに別の面へ描き直さず、そのまま掛ける(影が切れて、動き終わってから出てくるのを防ぐ)
        compositingStrategy = CompositingStrategy.ModulateAlpha
        this.alpha = alpha.value
        translationY = direction * slide.value * SLIDE_DISTANCE.toPx()
    }
}

/** [staggerIn] を付けた箱。lazy リストの項目の中身を包んで使う。 */
@Composable
fun Staggered(stagger: StaggerState, order: Int, content: @Composable () -> Unit) {
    Box(modifier = Modifier.staggerIn(stagger, order)) { content() }
}
