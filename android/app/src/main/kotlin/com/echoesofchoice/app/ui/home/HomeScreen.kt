package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.EchoesViewModel
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

private const val MAX_ACTIVE_RUNS = EchoesViewModel.MAX_ACTIVE_RUNS

internal fun coverGradientForGenre(idOrGenre: String): Brush {
  val key = idOrGenre.lowercase()
  val colors = when {
    key.contains("christmas") || key.contains("home_before") ->
      listOf(Color(0xFF2D5643), Color(0xFF152B21))
    key.contains("invitation") || key.contains("romance") || key.contains("flight") ->
      listOf(Color(0xFF7A313D), Color(0xFF421720))
    key.contains("bastard") || key.contains("medieval") || key.contains("succession") ->
      listOf(Color(0xFF734925), Color(0xFF3B220F))
    key.contains("iron") || key.contains("silver") || key.contains("mercenary") ->
      listOf(Color(0xFF3E4E5E), Color(0xFF1F2833))
    key.contains("vienna") || key.contains("train") || key.contains("historical") ->
      listOf(Color(0xFF664331), Color(0xFF331F15))
    key.contains("sixth") || key.contains("heist") || key.contains("crime") ->
      listOf(Color(0xFF2E4166), Color(0xFF152036))
    key.contains("final_year") || key.contains("coming") || key.contains("campus") ->
      listOf(Color(0xFF733B2A), Color(0xFF3B1B11))
    key.contains("zero") || key.contains("wilderness") ->
      listOf(Color(0xFF274D54), Color(0xFF13262A))
    key.contains("oxygen") || key.contains("sci") || key.contains("space") ->
      listOf(Color(0xFF2B4166), Color(0xFF142033))
    key.contains("phone") || key.contains("thriller") || key.contains("mystery") ->
      listOf(Color(0xFF244D52), Color(0xFF12282B))
    key.contains("bakery") || key.contains("slice") || key.contains("cozy") ->
      listOf(Color(0xFF5D3E5B), Color(0xFF2E1E2D))
    else ->
      listOf(Color(0xFF57473A), Color(0xFF2B221B))
  }
  return Brush.verticalGradient(colors)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  savedRuns: List<FullSaveSnapshot>,
  featuredBooks: List<FeaturedBookSummary>,
  featuredBooksLoading: Boolean = false,
  onRetryFeaturedBooks: () -> Unit = {},
  onResumeRun: (FullSaveSnapshot) -> Unit,
  onOpenBookReader: (FullSaveSnapshot) -> Unit,
  onOpenFinishedShelf: () -> Unit,
  onOpenFeaturedCatalog: () -> Unit = {},
  isPreferredMatch: (FeaturedBookSummary) -> Boolean = { false },
  defaultPlayerName: String = "",
  profileLabel: String = "",
  onOpenStoryCover: (FeaturedBookSummary) -> Unit,
  onOpenCustomTale: () -> Unit,
  onStartWildcard: (String, StoryLength) -> Unit,
  onStartOrimGuide: () -> Unit,
  onDeleteRun: (String) -> Unit,
  onOpenProfile: () -> Unit,
  onOpenSettings: () -> Unit,
  onExportStory: (FullSaveSnapshot) -> Unit,
  updateAvailableVersion: String? = null,
  onOpenUpdateRelease: () -> Unit = {},
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  val activeRuns = savedRuns.filter { it.run.id != "orim_guide" && it.run.lifecycleState != RunLifecycleState.COMPLETED }
  val finishedRuns = savedRuns.filter { it.run.id != "orim_guide" && it.run.lifecycleState == RunLifecycleState.COMPLETED }

  var wildcardExpanded by remember { mutableStateOf(false) }
  var wildcardName by remember(defaultPlayerName) { mutableStateOf(defaultPlayerName) }
  var wildcardLength by remember { mutableStateOf(StoryLength.FULL) }
  var showActiveSheet by remember { mutableStateOf(false) }
  var capNotice by remember { mutableStateOf(false) }
  var pendingDeleteRun by remember { mutableStateOf<FullSaveSnapshot?>(null) }
  var previewIndex by remember { mutableIntStateOf(0) }
  val enterProgress = remember { Animatable(0f) }

  BackHandler(enabled = wildcardExpanded) {
    wildcardExpanded = false
  }

  LaunchedEffect(Unit) {
    enterProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
    )
  }

  fun guardNewStory(proceed: () -> Unit) {
    if (activeRuns.size >= MAX_ACTIVE_RUNS) {
      capNotice = true
      showActiveSheet = true
    } else {
      proceed()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas),
  ) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .graphicsLayer {
        alpha = enterProgress.value
        translationY = (1f - enterProgress.value) * 14f
      }
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Minimal Editorial Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Echoes of Choice",
        style = EchoesType.titleSerif.copy(fontSize = 22.sp),
        color = palette.ink,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val initialChar = profileLabel.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString()
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(palette.accent.copy(alpha = 0.14f))
            .clickable(onClick = onOpenProfile),
          contentAlignment = Alignment.Center,
        ) {
          if (initialChar != null) {
            Text(
              text = initialChar,
              style = EchoesType.titleSerif.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
              color = palette.accent,
            )
          } else {
            Canvas(modifier = Modifier.size(16.dp)) {
              val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.7.dp.toPx())
              drawCircle(
                color = palette.accent,
                radius = size.minDimension * 0.22f,
                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.32f),
                style = stroke,
              )
              drawArc(
                color = palette.accent,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.16f, size.height * 0.58f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.68f, size.height * 0.56f),
                style = stroke,
              )
            }
          }
        }
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onOpenSettings),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(19.dp)) {
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
              width = 1.7.dp.toPx(),
              cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawCircle(color = palette.inkMuted, radius = size.minDimension * 0.19f, style = stroke)
            drawCircle(color = palette.inkMuted, radius = size.minDimension * 0.36f, style = stroke)
            for (i in 0 until 8) {
              val angle = i * (Math.PI / 4.0)
              val r1 = size.minDimension * 0.36f
              val r2 = size.minDimension * 0.48f
              drawLine(
                color = palette.inkMuted,
                start = androidx.compose.ui.geometry.Offset(
                  cx + (r1 * kotlin.math.cos(angle)).toFloat(),
                  cy + (r1 * kotlin.math.sin(angle)).toFloat(),
                ),
                end = androidx.compose.ui.geometry.Offset(
                  cx + (r2 * kotlin.math.cos(angle)).toFloat(),
                  cy + (r2 * kotlin.math.sin(angle)).toFloat(),
                ),
                strokeWidth = 1.8.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
              )
            }
          }
          if (!updateAvailableVersion.isNullOrBlank()) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(palette.accent),
            )
          }
        }
      }
    }

    if (!updateAvailableVersion.isNullOrBlank()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.accent.copy(alpha = 0.12f))
          .clickable(onClick = onOpenUpdateRelease)
          .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Update $updateAvailableVersion is available",
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
        )
        Text(
          text = "Download",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
        )
      }
    }

    HorizontalDivider(color = hairline)

    // Main Canvas
    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      // 0. Way 2 NOW READING Minimalist Split Banner (Top)
      item {
        val current = if (activeRuns.isNotEmpty()) activeRuns[previewIndex % activeRuns.size] else null
        val nextBook = if (activeRuns.size >= 2) activeRuns[(previewIndex + 1) % activeRuns.size] else null

        Column(
          modifier = Modifier.padding(horizontal = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(palette.glassSurface)
              .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom)),
                shape = RoundedCornerShape(16.dp),
              ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (current != null) "NOW READING" else "YOUR LIBRARY",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.9.sp,
                  color = palette.accent,
                )
                if (current != null) {
                  Text(
                    text = "Manage",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.inkMuted,
                    modifier = Modifier
                      .clickable {
                        capNotice = false
                        showActiveSheet = true
                      }
                      .padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
                  )
                }
              }

              if (current != null) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .clickable { onResumeRun(current) },
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = current.run.title,
                      style = EchoesType.titleSerif.copy(fontSize = 18.sp, lineHeight = 22.sp),
                      color = palette.ink,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val chLabel = current.run.chapterTitle.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                    Text(
                      text = "As ${current.character.name} · Ch. ${current.run.currentAct}$chLabel",
                      fontSize = 12.5.sp,
                      color = palette.inkMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(12.dp))
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.accent)
                      .clickable { onResumeRun(current) }
                      .padding(horizontal = 16.dp, vertical = 10.dp),
                  ) {
                    Text(
                      text = "Resume",
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                      color = palette.onAccent,
                    )
                  }
                }
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = "Ready for a new story",
                    style = EchoesType.titleSerif.copy(fontSize = 18.sp),
                    color = palette.ink,
                  )
                  Text(
                    text = "Pick a featured book below, or create your own.",
                    fontSize = 12.5.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }

          if (current != null && nextBook != null) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "2nd: ${nextBook.run.title}",
                fontSize = 12.sp,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .weight(1f)
                  .clickable { previewIndex += 1 },
              )
              Spacer(Modifier.width(12.dp))
              Row(
                modifier = Modifier.clickable { previewIndex += 1 },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                ReshuffleIcon(color = palette.accent)
                Text(
                  text = "Switch",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.accent,
                )
              }
            }
          }
        }
      }

      // 1. Featured Stories (Tall Cinema Poster Carousel)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "FEATURED STORIES",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp,
              color = palette.inkMuted,
            )
            if (featuredBooks.isNotEmpty()) {
              Text(
                text = "Browse All (${featuredBooks.size}) ›",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                modifier = Modifier.clickable(onClick = onOpenFeaturedCatalog),
              )
            }
          }

          if (featuredBooks.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(14.dp))
                .clickable(enabled = !featuredBooksLoading, onClick = onRetryFeaturedBooks)
                .padding(horizontal = 18.dp, vertical = 22.dp),
            ) {
              Text(
                text = if (featuredBooksLoading) {
                  "Loading Featured Stories..."
                } else {
                  "Connect to the internet to load Featured Stories · Tap to Retry"
                },
                fontSize = 14.sp,
                color = palette.inkMuted,
              )
            }
          } else {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            items(featuredBooks, key = { it.id }) { story ->
              val isReadingThis = activeRuns.any { it.run.title.equals(story.title, ignoreCase = true) }
              Box(
                modifier = Modifier
                  .width(184.dp)
                  .height(232.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(coverGradientForGenre(story.id))
                  .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                  .clickable { guardNewStory { onOpenStoryCover(story) } },
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(Color.White.copy(alpha = 0.14f)),
                )
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = story.genreLabel.substringBefore("·").trim().uppercase(),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 0.9.sp,
                      color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isReadingThis || isPreferredMatch(story)) {
                      Spacer(Modifier.width(8.dp))
                      Text(
                        text = if (isReadingThis) "Reading" else "For you",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isReadingThis) Color(0xFFFBF8F3).copy(alpha = 0.78f) else com.echoesofchoice.app.ui.theme.CoverPillTint,
                      )
                    }
                  }
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = story.title,
                      style = EchoesType.titleSerif.copy(fontSize = 18.sp, lineHeight = 22.sp),
                      color = Color(0xFFFBF8F3),
                      maxLines = 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                      modifier = Modifier
                        .width(28.dp)
                        .height(1.dp)
                        .background(Color(0xFFFBF8F3).copy(alpha = 0.28f)),
                    )
                    Text(
                      text = story.hook,
                      fontSize = 12.sp,
                      lineHeight = 16.5.sp,
                      color = Color(0xFFEFECE6).copy(alpha = 0.86f),
                      maxLines = 4,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Text(
                    text = "Open cover ›",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFBF8F3).copy(alpha = 0.76f),
                  )
                }
              }
            }
          }
          }
        }
      }

      // 2. Start Fresh (2-Column Book Cover Pair)
      item {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "START FRESH",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = palette.inkMuted,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Custom Story — Unwritten Parchment Cover
            Box(
              modifier = Modifier
                .weight(1f)
                .height(216.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.cardMuted)
                .drawBehind {
                  drawRoundRect(
                    color = palette.accent.copy(alpha = 0.45f),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                      width = 1.5.dp.toPx(),
                      pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    ),
                  )
                }
                .clickable { guardNewStory(onOpenCustomTale) },
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .width(5.dp)
                  .background(palette.accent.copy(alpha = 0.22f)),
              )
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "CUSTOM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = palette.accent,
                  )
                  Text(
                    text = "✎",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                  )
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                  Text(
                    text = "Custom Story",
                    style = EchoesType.titleSerif.copy(fontSize = 17.sp, lineHeight = 21.sp),
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Box(
                    modifier = Modifier
                      .width(24.dp)
                      .height(1.dp)
                      .background(palette.ink.copy(alpha = 0.20f)),
                  )
                  Text(
                    text = "Pitch your own world, cast, and twist.",
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    color = palette.inkMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Text(
                  text = "Write cover ›",
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.accent,
                )
              }
            }

            // Surprise Me — Dark Mystery Edition Cover
            Box(
              modifier = Modifier
                .weight(1f)
                .height(216.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFF2C2638), Color(0xFF191622)),
                  ),
                )
                .border(
                  width = if (wildcardExpanded) 1.5.dp else 1.dp,
                  color = if (wildcardExpanded) palette.accent else Color.White.copy(alpha = 0.12f),
                  shape = RoundedCornerShape(16.dp),
                )
                .clickable { guardNewStory { wildcardExpanded = !wildcardExpanded } },
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .width(5.dp)
                  .background(Color.White.copy(alpha = 0.16f)),
              )
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "WILDCARD",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                  )
                  Text(
                    text = "?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                  )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "?",
                      style = EchoesType.titleSerif.copy(fontSize = 28.sp, lineHeight = 30.sp),
                      color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                    )
                  }
                  Text(
                    text = "Surprise Me",
                    style = EchoesType.titleSerif.copy(fontSize = 17.sp, lineHeight = 21.sp),
                    color = Color(0xFFFBF8F3),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Box(
                    modifier = Modifier
                      .width(24.dp)
                      .height(1.dp)
                      .background(Color(0xFFFBF8F3).copy(alpha = 0.28f)),
                  )
                  Text(
                    text = "One name. Random era & stakes.",
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    color = Color(0xFFEFECE6).copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Text(
                  text = if (wildcardExpanded) "Close" else "Spin fate ›",
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                )
              }
            }
          }

          if (wildcardExpanded) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(14.dp))
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                BasicTextField(
                  value = wildcardName,
                  onValueChange = { wildcardName = it },
                  singleLine = true,
                  textStyle = TextStyle(fontSize = 15.sp, color = palette.ink),
                  cursorBrush = SolidColor(palette.accent),
                  decorationBox = { inner ->
                    if (wildcardName.isEmpty()) {
                      Text(
                        text = "Your name (or leave blank)",
                        fontSize = 15.sp,
                        color = palette.inkMuted.copy(alpha = 0.6f),
                      )
                    }
                    inner()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                )
                HorizontalDivider(color = palette.accent.copy(alpha = 0.5f))
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  listOf(
                    StoryLength.SHORT to "3 Ch.",
                    StoryLength.FULL to "5 Ch.",
                    StoryLength.EPIC to "8 Ch.",
                  ).forEach { (len, label) ->
                    val sel = wildcardLength == len
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) palette.accent else palette.cardMuted)
                        .clickable { wildcardLength = len }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    ) {
                      Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sel) palette.onAccent else palette.ink,
                      )
                    }
                  }
                }
                Text(
                  text = "Begin",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accent,
                  modifier = Modifier
                    .clickable {
                      onStartWildcard(wildcardName.trim().ifBlank { "Rowan" }, wildcardLength)
                      wildcardExpanded = false
                    }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                )
              }
            }
          }
        }
      }

      // 3. Finished Books (Tucked cleanly into Finished Shelf)
      if (finishedRuns.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(onClick = onOpenFinishedShelf)
              .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "FINISHED BOOKS",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp,
              color = palette.inkMuted,
            )
            Text(
              text = "Finished Shelf (${finishedRuns.size}) ›",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accent,
            )
          }
        }
      }
    }
  }

  // Active Stories Switcher Sheet (Max 2 in progress)
  if (showActiveSheet) {
    ModalBottomSheet(
      onDismissRequest = { showActiveSheet = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "In Progress (${activeRuns.size}/$MAX_ACTIVE_RUNS)",
          style = EchoesType.titleSerif.copy(fontSize = 20.sp),
          color = palette.ink,
        )
        if (capNotice) {
          Text(
            text = "You have ${activeRuns.size} books open. Open one or delete one to start a new story.",
            fontSize = 13.sp,
            color = palette.accent,
          )
        }
        activeRuns.forEach { runSnap ->
          HorizontalDivider(color = hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = runSnap.run.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink,
              )
              Text(
                text = "As ${runSnap.character.name}",
                fontSize = 12.5.sp,
                color = palette.inkMuted,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              Text(
                text = "Delete",
                fontSize = 13.5.sp,
                color = palette.inkMuted,
                modifier = Modifier.clickable { pendingDeleteRun = runSnap },
              )
              Text(
                text = "Open",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
                modifier = Modifier.clickable {
                  showActiveSheet = false
                  onResumeRun(runSnap)
                },
              )
            }
          }
        }
      }
    }
  }

  pendingDeleteRun?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDeleteRun = null },
      containerColor = palette.card,
      title = {
        Text(
          text = "Delete \"${target.run.title}\"?",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
      },
      text = {
        Text(
          text = "This story and all its pages will be permanently removed.",
          fontSize = 14.sp,
          color = palette.inkMuted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteRun(target.run.id)
            pendingDeleteRun = null
            if (activeRuns.size <= 1) showActiveSheet = false
          },
        ) {
          Text("Delete", color = palette.accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteRun = null }) {
          Text("Cancel", color = palette.inkMuted)
        }
      },
    )
  }
  }
}

@Composable
private fun ReshuffleIcon(color: Color) {
  Canvas(modifier = Modifier.size(14.dp)) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Top right arrow
    drawLine(color, Offset(w * 0.15f, h * 0.34f), Offset(w * 0.85f, h * 0.34f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    val topTip = Path().apply {
      moveTo(w * 0.65f, h * 0.16f)
      lineTo(w * 0.85f, h * 0.34f)
      lineTo(w * 0.65f, h * 0.52f)
    }
    drawPath(topTip, color = color, style = stroke)
    // Bottom left arrow
    drawLine(color, Offset(w * 0.85f, h * 0.68f), Offset(w * 0.15f, h * 0.68f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    val botTip = Path().apply {
      moveTo(w * 0.35f, h * 0.50f)
      lineTo(w * 0.15f, h * 0.68f)
      lineTo(w * 0.35f, h * 0.86f)
    }
    drawPath(botTip, color = color, style = stroke)
  }
}
