package com.example.presentation.hud

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrassRivet
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.BurnishedGoldDim
import com.example.ui.theme.InkDark
import com.example.ui.theme.ParchmentAged
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.WaxCrimson
import com.example.ui.theme.WaxCrimsonBright
import com.example.ui.theme.WoodDeep
import com.example.ui.theme.WoodEdgeHighlight
import com.example.ui.theme.WoodOak
import com.example.ui.theme.WoodWalnut

private object PaintedIconCache {
    private val cache = HashMap<String, ImageBitmap?>()

    fun get(context: android.content.Context, iconFile: String): ImageBitmap? {
        return cache.getOrPut(iconFile) {
            runCatching {
                context.assets.open("icons/$iconFile").use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
}

fun itemIconAssetFor(templateId: String): String? = when (templateId) {
    "timber", "dry_wood", "aether_wood" -> "icon_timber.png"
    "iron_ore", "copper_ore", "iron_stone", "sandstone", "obsidian" -> "icon_iron_ore.png"
    "essence_shard", "frost_crystal", "golem_core" -> "icon_essence_shard.png"
    "wild_berry", "raw_meat", "cooked_ration", "medicinal_herb", "lumin_herb" -> "icon_wild_berry.png"
    "healing_tonic" -> "icon_healing_tonic.png"
    "essence_elixir", "spring_water" -> "icon_essence_elixir.png"
    "stone_blade", "iron_spear" -> "icon_iron_blade.png"
    "obsidian_edge" -> "icon_obsidian_edge.png"
    "arcane_staff" -> "icon_arcane_staff.png"
    "traveler_cloak", "frost_mantle", "royal_charter" -> "icon_royal_crown.png"
    else -> null
}

fun portraitDrawableFor(portraitId: String): Int = when (portraitId) {
    "king" -> R.drawable.portrait_king
    "blacksmith" -> R.drawable.portrait_blacksmith
    "merchant" -> R.drawable.portrait_merchant
    "apothecary" -> R.drawable.portrait_apothecary
    "innkeeper" -> R.drawable.portrait_innkeeper
    "guard" -> R.drawable.portrait_guard
    "boss" -> R.drawable.portrait_boss_warden
    else -> R.drawable.portrait_hero
}

/**
 * Hand-crafted carved walnut wood frame with double burnished gold bevel & brass corner rivets.
 */
@Composable
fun WoodGoldFrame(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 2.dp,
    showRivets: Boolean = true,
    showTexture: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(WoodOak, WoodWalnut, WoodDeep))
            )
            .border(
                borderWidth,
                Brush.linearGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldDim)),
                shape
            )
    ) {
        if (showTexture) {
            Image(
                painter = painterResource(id = R.drawable.tex_wood_clean),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.matchParentSize()
            )
        }
        // Subtle inner bevel hairline
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(3.dp)
                .border(0.75.dp, WoodEdgeHighlight.copy(alpha = 0.55f), RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(4.dp)))
        )
        content()
        if (showRivets) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = 2.6.dp.toPx()
                val off = 7.dp.toPx()
                listOf(
                    Offset(off, off),
                    Offset(size.width - off, off),
                    Offset(off, size.height - off),
                    Offset(size.width - off, size.height - off)
                ).forEach { pt ->
                    drawCircle(color = WoodDeep.copy(alpha = 0.7f), radius = r + 1.2f, center = Offset(pt.x + 0.8f, pt.y + 0.8f))
                    drawCircle(color = BrassRivet, radius = r, center = pt)
                    drawCircle(color = BurnishedGoldBright, radius = r * 0.45f, center = Offset(pt.x - r * 0.28f, pt.y - r * 0.28f))
                }
            }
        }
    }
}

/**
 * Warm aged parchment scroll sheet backed by real painted parchment texture.
 */
@Composable
fun ParchmentPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    borderColor: Color = ParchmentBorder,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(ParchmentLight, ParchmentCream, ParchmentAged)))
            .border(1.2.dp, borderColor, shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.tex_parchment_clean),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.58f,
            modifier = Modifier.matchParentSize()
        )
        content()
    }
}

/**
 * Crimson royal wax seal badge for quests, titles, and important notices.
 */
@Composable
fun WaxSealBadge(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(WaxCrimsonBright, WaxCrimson, Color(0xFF5A111A))))
            .border(1.5.dp, BurnishedGold.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentLight,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Ornate gold-rimmed RPG portrait frame backed by oil-painted character busts.
 */
@Composable
fun PortraitMedallion(
    portraitId: String,
    contentDescription: String,
    size: Dp = 56.dp,
    borderColor: Color = BurnishedGoldBright,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(WoodDeep)
            .border(2.dp, Brush.linearGradient(listOf(borderColor, BurnishedGoldDim)), RoundedCornerShape(12.dp))
    ) {
        Image(
            painter = painterResource(id = portraitDrawableFor(portraitId)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().padding(2.dp).clip(RoundedCornerShape(10.dp))
        )
    }
}

/**
 * Crisp hand-painted item icon loaded from assets/icons/, with graceful category badge fallback.
 */
@Composable
fun PaintedItemIcon(
    templateId: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iconFile = itemIconAssetFor(templateId)
    val bmp = remember(iconFile) { iconFile?.let { PaintedIconCache.get(context, it) } }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(WoodWalnut.copy(alpha = 0.9f))
            .border(1.dp, BurnishedGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = templateId,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(3.dp)
            )
        } else {
            Text(
                text = templateId.take(2).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = BurnishedGoldBright,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Ornate glass vial vital gauge framed in antique brass & walnut.
 */
@Composable
fun OrnateVitalBar(
    label: String,
    ratio: Float,
    color: Color,
    valueText: String,
    modifier: Modifier = Modifier
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentCream, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = BurnishedGoldBright, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(WoodDeep)
                .border(0.9.dp, BurnishedGoldDim, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(color.copy(alpha = 1f), color.copy(alpha = 0.72f))
                        )
                    )
            )
            // Glass specular sheen along upper third
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(2.dp)
                    .padding(horizontal = 1.dp)
                    .background(Color.White.copy(alpha = 0.34f))
            )
        }
    }
}

/**
 * Embossed antique gold CTA button styled for parchment & wood dialogs.
 */
@Composable
fun RoyalGoldButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    crimson: Boolean = false
) {
    val bg = if (!enabled) {
        Brush.verticalGradient(listOf(Color(0xFF5A5147), Color(0xFF3E3831)))
    } else if (crimson) {
        Brush.verticalGradient(listOf(WaxCrimsonBright, WaxCrimson))
    } else {
        Brush.verticalGradient(listOf(BurnishedGoldBright, BurnishedGold, BurnishedGoldDim))
    }
    val textCol = if (!enabled) ParchmentMutedSafe else if (crimson) ParchmentLight else InkDark
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, if (enabled) BurnishedGoldBright else Color(0xFF6B6053))
    ) {
        Box(modifier = Modifier.fillMaxSize().background(bg).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = textCol, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

private val ParchmentMutedSafe = Color(0xFFA99D8C)

@Composable
fun ParchmentSectionHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.width(12.dp).height(2.dp).background(WaxCrimson))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = InkDark, fontWeight = FontWeight.Bold, maxLines = 1)
            Box(modifier = Modifier.weight(1f).height(1.dp).background(ParchmentBorder.copy(alpha = 0.6f)))
        }
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = com.example.ui.theme.InkMuted)
        }
    }
}
