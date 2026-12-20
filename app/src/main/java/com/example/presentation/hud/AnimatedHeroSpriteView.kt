package com.example.presentation.hud

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Renders the genuine hand-painted 4-frame animated walk cycle sprite for the chosen HeroClass
 * (warrior / ranger / mage) directly from APK assets/sprites/hero_<class>_*.png.
 */
@Composable
fun AnimatedHeroSprite(
    heroClassId: String,
    animateWalk: Boolean = true,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val frames = remember(heroClassId) {
        val keys = if (animateWalk) {
            listOf("walk_0", "walk_1", "walk_2", "walk_3")
        } else {
            listOf("idle")
        }
        keys.mapNotNull { pose ->
            try {
                context.assets.open("sprites/hero_${heroClassId}_${pose}.png").use { stream ->
                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inScaled = false
                    })
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    var frameIdx by remember(heroClassId, animateWalk) { mutableIntStateOf(0) }
    LaunchedEffect(heroClassId, animateWalk, frames.size) {
        if (animateWalk && frames.size > 1) {
            while (true) {
                delay(185L)
                frameIdx = (frameIdx + 1) % frames.size
            }
        }
    }

    val bmp = frames.getOrNull(frameIdx % frames.size.coerceAtLeast(1))
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = heroClassId,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit
            )
        } else {
            PortraitMedallion(portraitId = "hero", contentDescription = heroClassId, size = size)
        }
    }
}

/**
 * Crisp class-specific weapon icon for the primary MOBA Attack button — replaces the generic lightning bolt!
 * - warrior -> Steel Broadsword
 * - ranger  -> Drawn Recurve Bow & Arrow
 * - mage    -> Glowing Crystal Arcane Staff
 */
@Composable
fun ClassAttackWeaponIcon(
    heroClassId: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        when (heroClassId) {
            "warrior" -> {
                // Broadsword blade from bottom-left to top-right
                val blade = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    lineTo(w * 0.80f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.20f)
                    lineTo(w * 0.34f, h * 0.78f)
                    close()
                }
                drawPath(blade, color = tint)
                drawLine(tint, Offset(w * 0.20f, h * 0.56f), Offset(w * 0.44f, h * 0.80f), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.30f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.14f, h * 0.86f))
            }
            "ranger" -> {
                // Curved bow arc
                val bow = Path().apply {
                    moveTo(w * 0.36f, h * 0.16f)
                    quadraticTo(w * 0.80f, h * 0.50f, w * 0.36f, h * 0.84f)
                }
                drawPath(bow, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Bowstring
                drawLine(tint.copy(alpha = 0.75f), Offset(w * 0.36f, h * 0.16f), Offset(w * 0.36f, h * 0.84f), strokeWidth = stroke * 0.48f)
                // Knocked arrow pointing right
                drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), strokeWidth = stroke * 0.75f, cap = StrokeCap.Round)
                val tip = Path().apply {
                    moveTo(w * 0.90f, h * 0.50f)
                    lineTo(w * 0.72f, h * 0.36f)
                    lineTo(w * 0.72f, h * 0.64f)
                    close()
                }
                drawPath(tip, color = tint)
            }
            else -> {
                // Carved staff diagonal + glowing diamond crystal orb at top
                drawLine(tint, Offset(w * 0.22f, h * 0.86f), Offset(w * 0.68f, h * 0.34f), strokeWidth = stroke, cap = StrokeCap.Round)
                val crystal = Path().apply {
                    moveTo(w * 0.74f, h * 0.10f)
                    lineTo(w * 0.88f, h * 0.24f)
                    lineTo(w * 0.70f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.24f)
                    close()
                }
                drawPath(crystal, color = tint)
                drawCircle(tint.copy(alpha = 0.42f), radius = w * 0.20f, center = Offset(w * 0.72f, h * 0.24f))
                // Tiny arcane sparkles
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.42f, h * 0.22f))
                drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.88f, h * 0.46f))
            }
        }
    }
}
