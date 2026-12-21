package com.echoesofchoice.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.echoesofchoice.app.R
import com.echoesofchoice.app.ui.home.coverGradientForGenre
import com.echoesofchoice.app.ui.theme.EchoesType

/**
 * Static resource map so R8 resource shrinking never strips bundled Featured Book covers.
 * NEVER replace this with resources.getIdentifier().
 */
internal fun bundledCoverResForBookId(bookId: String?): Int? = when (bookId?.trim()?.lowercase()) {
  "the_second_invitation" -> R.drawable.cover_the_second_invitation
  "no_crown_bastard" -> R.drawable.cover_no_crown_bastard
  "iron_and_silver" -> R.drawable.cover_iron_and_silver
  "home_before_midnight" -> R.drawable.cover_home_before_midnight
  "last_train_vienna" -> R.drawable.cover_last_train_vienna
  "the_sixth_man" -> R.drawable.cover_the_sixth_man
  "final_year" -> R.drawable.cover_final_year
  else -> null
}

internal fun clothBrushForPalette(paletteName: String?, fallbackKey: String): Brush {
  val colors = when (paletteName?.trim()?.lowercase()) {
    "oxblood" -> listOf(Color(0xFF5D2330), Color(0xFF2D1017))
    "bronze" -> listOf(Color(0xFF6F4523), Color(0xFF341E0D))
    "slate" -> listOf(Color(0xFF3A4958), Color(0xFF1A222B))
    "evergreen" -> listOf(Color(0xFF27503E), Color(0xFF12271E))
    "sepia" -> listOf(Color(0xFF5D3C2B), Color(0xFF2B1A12))
    "navy" -> listOf(Color(0xFF243659), Color(0xFF111A2C))
    "terracotta" -> listOf(Color(0xFF723828), Color(0xFF341810))
    "plum" -> listOf(Color(0xFF543651), Color(0xFF271726))
    "teal" -> listOf(Color(0xFF214A4F), Color(0xFF102427))
    "charcoal" -> listOf(Color(0xFF36383D), Color(0xFF18191C))
    else -> return coverGradientForGenre(fallbackKey)
  }
  return Brush.verticalGradient(colors)
}

internal fun isValidHttpsCoverUrl(url: String?): Boolean {
  val clean = url?.trim().orEmpty()
  return clean.startsWith("https://") && !clean.contains(" ") && !clean.contains("\n")
}

private val FoilGold = Color(0xFFE3C07E)
private val CoverCream = Color(0xFFFAF6EE)
private val CoverMutedCream = Color(0xFFE9DFD3)

@Composable
fun BookCoverCard(
  title: String,
  modifier: Modifier = Modifier,
  bookId: String? = null,
  coverImageUrl: String? = null,
  fontMood: String? = null,
  coverPalette: String? = null,
  coverEmblem: String? = null,
  fallbackColorKey: String = title,
  topLabel: String = "",
  subtitle: String = "",
  bottomLabel: String = "",
  titleFontSize: TextUnit = 20.sp,
  titleMaxLines: Int = 3,
  cornerRadius: Dp = 14.dp,
  showSpine: Boolean = true,
  contentPadding: Dp = 16.dp,
  isArtworkOnly: Boolean = false,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val bundledRes = bundledCoverResForBookId(bookId)
  val validRemoteUrl = if (isValidHttpsCoverUrl(coverImageUrl)) coverImageUrl!!.trim() else null
  val hasArtwork = bundledRes != null || validRemoteUrl != null
  val clothBrush = clothBrushForPalette(coverPalette, fallbackColorKey)

  Box(
    modifier = modifier
      .clip(shape)
      .background(clothBrush)
      .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
  ) {
    // Layer 1: Base cover visual (Remote HTTPS -> Bundled WebP/JPG -> Cloth + Foil Emblem)
    if (bundledRes != null) {
      Image(
        painter = painterResource(id = bundledRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else if (!hasArtwork) {
      // Subtle linen cloth weave texture + understated gold foil emblem
      ClothWeaveAndEmblem(
        emblem = coverEmblem,
        showEmblem = !isArtworkOnly && title.isNotBlank(),
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Remote live cover overlay (for new Featured Books published from Supabase)
    if (validRemoteUrl != null) {
      AsyncImage(
        model = validRemoteUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    // Layer 2: Scrim for effortless typography contrast over painted artwork
    if (!isArtworkOnly && hasArtwork) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.56f),
              0.38f to Color.Black.copy(alpha = 0.14f),
              0.68f to Color.Black.copy(alpha = 0.20f),
              1.0f to Color.Black.copy(alpha = 0.68f),
            ),
          ),
      )
    }

    // Layer 3: Subtle physical hardcover left-edge spine shadow & crease
    if (showSpine) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(12.dp)
          .background(
            Brush.horizontalGradient(
              0.0f to Color.Black.copy(alpha = 0.34f),
              0.32f to Color.Black.copy(alpha = 0.10f),
              0.42f to Color.White.copy(alpha = 0.14f),
              0.55f to Color.Transparent,
              1.0f to Color.Transparent,
            ),
          ),
      )
    }

    // Layer 4: Live crisp typography
    if (!isArtworkOnly) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(
            start = if (showSpine) contentPadding + 6.dp else contentPadding,
            end = contentPadding,
            top = contentPadding,
            bottom = contentPadding,
          ),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (topLabel.isNotBlank()) {
            Text(
              text = topLabel.uppercase(),
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 1.1.sp,
              color = FoilGold.copy(alpha = 0.92f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (title.isNotBlank()) {
            Text(
              text = title,
              style = EchoesType.displayTitle(fontMood).copy(
                fontSize = titleFontSize,
                lineHeight = titleFontSize * 1.18f,
              ),
              color = CoverCream,
              maxLines = titleMaxLines,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              fontSize = 12.sp,
              lineHeight = 16.sp,
              fontStyle = FontStyle.Italic,
              color = CoverMutedCream.copy(alpha = 0.88f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (bottomLabel.isNotBlank()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
              modifier = Modifier
                .width(24.dp)
                .height(1.dp)
                .background(FoilGold.copy(alpha = 0.55f)),
            )
            Text(
              text = bottomLabel,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Medium,
              color = CoverMutedCream.copy(alpha = 0.92f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        } else {
          Spacer(Modifier.height(1.dp))
        }
      }
    }
  }
}

@Composable
private fun ClothWeaveAndEmblem(
  emblem: String?,
  showEmblem: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    // Subtle cross-hatch linen cloth grain (very low alpha so it stays calm and tactile)
    val weaveColor = Color.White.copy(alpha = 0.025f)
    val step = 6.dp.toPx()
    var y = 0f
    while (y < size.height) {
      drawLine(weaveColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
      y += step
    }
    var x = 0f
    while (x < size.width) {
      drawLine(Color.Black.copy(alpha = 0.03f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
      x += step
    }

    if (showEmblem) {
      val foil = FoilGold.copy(alpha = 0.42f)
      val r = (size.minDimension * 0.14f).coerceIn(18.dp.toPx(), 34.dp.toPx())
      val cx = size.width * 0.52f
      val cy = size.height * 0.67f
      drawFoilEmblem(emblem?.trim()?.lowercase().orEmpty(), Offset(cx, cy), r, foil)
    }
  }
}

private fun DrawScope.drawFoilEmblem(emblem: String, center: Offset, r: Float, color: Color) {
  val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
  when (emblem) {
    "compass" -> {
      drawCircle(color = color, radius = r, center = center, style = stroke)
      val star = Path().apply {
        moveTo(center.x, center.y - r * 0.92f)
        lineTo(center.x + r * 0.2f, center.y - r * 0.2f)
        lineTo(center.x + r * 0.92f, center.y)
        lineTo(center.x + r * 0.2f, center.y + r * 0.2f)
        lineTo(center.x, center.y + r * 0.92f)
        lineTo(center.x - r * 0.2f, center.y + r * 0.2f)
        lineTo(center.x - r * 0.92f, center.y)
        lineTo(center.x - r * 0.2f, center.y - r * 0.2f)
        close()
      }
      drawPath(star, color = color, style = stroke)
    }
    "crown" -> {
      val crown = Path().apply {
        moveTo(center.x - r * 0.85f, center.y + r * 0.48f)
        lineTo(center.x - r * 0.95f, center.y - r * 0.25f)
        lineTo(center.x - r * 0.38f, center.y + r * 0.08f)
        lineTo(center.x, center.y - r * 0.55f)
        lineTo(center.x + r * 0.38f, center.y + r * 0.08f)
        lineTo(center.x + r * 0.95f, center.y - r * 0.25f)
        lineTo(center.x + r * 0.85f, center.y + r * 0.48f)
        close()
      }
      drawPath(crown, color = color, style = stroke)
      drawLine(color, Offset(center.x - r * 0.82f, center.y + r * 0.68f), Offset(center.x + r * 0.82f, center.y + r * 0.68f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    }
    "keyhole" -> {
      drawCircle(color = color, radius = r * 0.36f, center = Offset(center.x, center.y - r * 0.28f), style = stroke)
      val body = Path().apply {
        moveTo(center.x - r * 0.16f, center.y + r * 0.04f)
        lineTo(center.x - r * 0.36f, center.y + r * 0.8f)
        lineTo(center.x + r * 0.36f, center.y + r * 0.8f)
        lineTo(center.x + r * 0.16f, center.y + r * 0.04f)
      }
      drawPath(body, color = color, style = stroke)
    }
    "flame" -> {
      val flame = Path().apply {
        moveTo(center.x, center.y - r * 0.88f)
        cubicTo(center.x + r * 0.72f, center.y - r * 0.15f, center.x + r * 0.72f, center.y + r * 0.65f, center.x, center.y + r * 0.78f)
        cubicTo(center.x - r * 0.72f, center.y + r * 0.65f, center.x - r * 0.72f, center.y - r * 0.15f, center.x, center.y - r * 0.88f)
      }
      drawPath(flame, color = color, style = stroke)
    }
    "star" -> {
      val p = Path().apply {
        moveTo(center.x, center.y - r * 0.92f)
        quadraticTo(center.x, center.y, center.x + r * 0.92f, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r * 0.92f)
        quadraticTo(center.x, center.y, center.x - r * 0.92f, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r * 0.92f)
      }
      drawPath(p, color = color, style = stroke)
    }
    "crescent" -> {
      drawArc(
        color = color,
        startAngle = 40f,
        sweepAngle = 280f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.8f, center.y - r * 0.8f),
        size = Size(r * 1.6f, r * 1.6f),
        style = stroke,
      )
    }
    else -> {
      // Default refined quill emblem
      val quill = Path().apply {
        moveTo(center.x - r * 0.68f, center.y + r * 0.78f)
        cubicTo(center.x - r * 0.35f, center.y - r * 0.15f, center.x + r * 0.15f, center.y - r * 0.78f, center.x + r * 0.72f, center.y - r * 0.72f)
        cubicTo(center.x + r * 0.52f, center.y - r * 0.05f, center.x + r * 0.05f, center.y + r * 0.35f, center.x - r * 0.52f, center.y + r * 0.45f)
      }
      drawPath(quill, color = color, style = stroke)
      drawLine(color, Offset(center.x - r * 0.68f, center.y + r * 0.78f), Offset(center.x + r * 0.58f, center.y - r * 0.58f), strokeWidth = stroke.width * 0.85f, cap = StrokeCap.Round)
    }
  }
}
