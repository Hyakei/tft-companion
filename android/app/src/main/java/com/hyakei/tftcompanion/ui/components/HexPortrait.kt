package com.hyakei.tftcompanion.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hyakei.tftcompanion.data.model.Item
import com.hyakei.tftcompanion.data.model.CompUnit
import com.hyakei.tftcompanion.ui.theme.TftColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Pointy-top hexagon clip shape, width = sqrt(3)/2 of height. */
object HexagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.height / 2f
        for (corner in 0 until 6) {
            val angle = (PI / 180.0) * (60.0 * corner - 90.0)
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (corner == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Hex width for a given hex height. */
fun hexWidth(height: Dp): Dp = height * (sqrt(3f) / 2f)

/**
 * Champion portrait clipped into a pointy-top hexagon with a cost-colored
 * hex border. Optional star row above, BiS item icons overlapping the
 * bottom point, name below, and corner badges (trend/tier top-start,
 * trait bottom-end).
 */
@Composable
fun HexPortrait(
    unit: CompUnit,
    itemsById: Map<String, Item>,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp,
    showName: Boolean = false,
    showStars: Boolean = false,
    showItems: Boolean = false,
    topBadge: String? = null,
    topBadgeColor: Color = TftColors.Gold,
    bottomBadge: String? = null
) {
    val width = hexWidth(height)
    Column(
        modifier = modifier.width(width),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showStars) {
            Text(
                text = "★".repeat(unit.star.coerceIn(1, 3)),
                color = TftColors.Star,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .size(width = width, height = height)
                    .clip(HexagonShape)
                    .background(TftColors.Surface)
            ) {
                TftImage(
                    image = unit.image,
                    contentDescription = unit.name,
                    modifier = Modifier.size(width = width, height = height)
                )
            }
            // Cost border drawn as a hex outline over the clipped portrait.
            Canvas(modifier = Modifier.size(width = width, height = height)) {
                val r = size.height / 2f - 2f
                val path = Path()
                for (corner in 0 until 6) {
                    val angle = (PI / 180.0) * (60.0 * corner - 90.0)
                    val x = size.width / 2f + r * cos(angle).toFloat()
                    val y = size.height / 2f + r * sin(angle).toFloat()
                    if (corner == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path = path,
                    color = TftColors.cost(unit.cost),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
                )
            }
            if (topBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-4).dp, y = 2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(topBadgeColor)
                        .border(2.dp, TftColors.Background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = topBadge,
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (bottomBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = (-6).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(TftColors.Surface)
                        .border(1.dp, TftColors.Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bottomBadge,
                        color = TftColors.Gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            if (showItems && unit.items.isNotEmpty()) {
                Row(modifier = Modifier.offset(y = 8.dp)) {
                    unit.items.take(3).forEach { ref ->
                        val item = itemsById[ref.itemId]
                        if (item != null) {
                            TftImage(
                                image = item.image,
                                contentDescription = item.name,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .border(1.dp, TftColors.Border, RoundedCornerShape(3.dp))
                                    .background(TftColors.Background)
                            )
                        }
                    }
                }
            }
        }
        if (showName) {
            Text(
                text = unit.name,
                color = TftColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = if (showItems) 10.dp else 4.dp)
            )
        }
    }
}

/**
 * Bundled asset paths ("units/DA_Ahri19.webp") decode from APK assets;
 * absolute URLs go through Coil.
 */
@Composable
fun TftImage(
    image: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    if (image.startsWith("http://") || image.startsWith("https://")) {
        AsyncImage(
            model = image,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
        return
    }
    val context = LocalContext.current
    val bitmap = remember(image) {
        runCatching {
            context.assets.open(image).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier.background(TftColors.Surface))
    }
}
