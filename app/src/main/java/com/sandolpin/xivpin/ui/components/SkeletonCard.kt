package com.sandolpin.xivpin.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.sandolpin.xivpin.ui.theme.Xivpin

/** 初回読み込み中に出す、カード形の薄く点滅する枠。 */
@Composable
fun SkeletonCard(aspectRatio: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(WorkCardCorner))
            .background(Xivpin.colors.placeholder.copy(alpha = alpha)),
    )
}

/** スケルトンの高さがすべて同じだと不自然なので、順番に変える。帯の分だけ縦に長めにしてある。 */
val SkeletonRatios = listOf(0.85f, 0.65f, 1.1f, 0.7f, 0.9f, 0.6f, 0.85f, 1.0f)
