package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.EchoesViewModel
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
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
  onDismissUpdateBanner: () -> Unit = {},
  globalNotice: String? = null,
  onDismissGlobalNotice: () -> Unit = {},
  personalNotice: String? = null,
  onDismissPersonalNotice: () -> Unit = {},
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
  var selectedTab by remember(activeRuns.isEmpty()) { mutableIntStateOf(if (activeRuns.isNotEmpty()) 0 else 1) }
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
          .padding(horizontal = 20.dp, vertical = 4.dp)
          .shadow(2.dp, RoundedCornerShape(14.dp))
          .clip(RoundedCornerShape(14.dp))
          .background(palette.card)
          .border(1.dp, hairline, RoundedCornerShape(14.dp))
          .clickable(onClick = onOpenUpdateRelease)
          .padding(start = 16.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Echoes $updateAvailableVersion is ready",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          modifier = Modifier.weight(1f),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Update",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenUpdateRelease)
              .padding(horizontal = 6.dp, vertical = 4.dp),
          )
          Text(
            text = "×",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted,
            modifier = Modifier
              .clip(CircleShape)
              .clickable(onClick = onDismissUpdateBanner)
              .padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }

    // Global Dev Announcement (slides down cleanly from top, dismissible)
    AnimatedVisibility(
      visible = !globalNotice.isNullOrBlank(),
      enter = expandVertically(tween(260)) + fadeIn(tween(220)),
      exit = shrinkVertically(tween(220)) + fadeOut(tween(180)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.accent.copy(alpha = 0.10f))
          .padding(start = 24.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = globalNotice.orEmpty(),
          fontSize = 13.sp,
          lineHeight = 18.sp,
          color = palette.ink,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "×",
          fontSize = 18.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.inkMuted,
          modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onDismissGlobalNotice)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
    }

    // Main Canvas: 2-Tab Desk & Explore
    if (selectedTab == 0) {
      // Tab 0: Desk (Active Reading Space)
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        if (activeRuns.isNotEmpty()) {
          val showAddSlot = activeRuns.size < MAX_ACTIVE_RUNS
          val totalPages = activeRuns.size + if (showAddSlot) 1 else 0
          val pagerState = rememberPagerState(pageCount = { totalPages })
          val isAddPage = showAddSlot && pagerState.currentPage == activeRuns.size
          val current = if (!isAddPage) activeRuns[pagerState.currentPage.coerceIn(0, activeRuns.lastIndex)] else null

          HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 76.dp),
            pageSpacing = 18.dp,
            modifier = Modifier.fillMaxWidth(),
          ) { page ->
            if (showAddSlot && page == activeRuns.size) {
              // Ghost "+" New Story card when below MAX_ACTIVE_RUNS
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(272.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(palette.card)
                  .border(1.5.dp, palette.ink.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                  .clickable { selectedTab = 1 },
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.padding(20.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(46.dp)
                      .clip(CircleShape)
                      .background(palette.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "+",
                      fontSize = 26.sp,
                      fontWeight = FontWeight.Medium,
                      color = palette.accent,
                    )
                  }
                  Text(
                    text = "New Story",
                    style = EchoesType.titleSerif.copy(fontSize = 18.sp),
                    color = palette.ink,
                  )
                  Text(
                    text = "${activeRuns.size} of $MAX_ACTIVE_RUNS active",
                    fontSize = 12.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            } else {
            val run = activeRuns[page]
            val modeLabel = when (run.run.startMode) {
              com.echoesofchoice.app.domain.StartMode.STORY_SHELF -> "Featured Story"
              com.echoesofchoice.app.domain.StartMode.CUSTOM_TALE -> "Custom Story"
              com.echoesofchoice.app.domain.StartMode.WILDCARD -> "Surprise Me"
            }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(272.dp)
                .shadow(10.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(coverGradientForGenre("${run.run.id} ${run.run.title} ${run.run.premise}"))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .clickable { onResumeRun(run) },
            ) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .width(6.dp)
                  .background(Color.White.copy(alpha = 0.14f)),
              )
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = modeLabel.uppercase(),
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp,
                  color = com.echoesofchoice.app.ui.theme.CoverPillTint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = run.run.title,
                    style = EchoesType.titleSerif.copy(fontSize = 22.sp, lineHeight = 27.sp),
                    color = Color(0xFFFBF8F3),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Box(
                    modifier = Modifier
                      .width(30.dp)
                      .height(1.dp)
                      .background(Color(0xFFFBF8F3).copy(alpha = 0.28f)),
                  )
                }
                Text(
                  text = "Chapter ${run.run.currentAct}",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                  color = Color(0xFFEFECE6).copy(alpha = 0.78f),
                )
              }
            }
            }
          }

          if (totalPages > 1) {
            Spacer(Modifier.height(16.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(7.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              repeat(totalPages) { idx ->
                val isSelected = pagerState.currentPage == idx
                Box(
                  modifier = Modifier
                    .size(if (isSelected) 7.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) palette.accent else palette.ink.copy(alpha = 0.20f)),
                )
              }
            }
          }

          Spacer(Modifier.height(18.dp))

          if (current != null) {
            Text(
              text = current.run.title,
              style = EchoesType.titleSerif.copy(fontSize = 22.sp, lineHeight = 27.sp),
              color = palette.ink,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(5.dp))
            val chLabel = current.run.chapterTitle.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
            Text(
              text = "As ${current.character.name} · Ch. ${current.run.currentAct}$chLabel",
              fontSize = 13.5.sp,
              color = palette.inkMuted,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 32.dp),
            )

            Spacer(Modifier.height(22.dp))

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(palette.accent)
                .clickable { onResumeRun(current) }
                .padding(horizontal = 44.dp, vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Continue",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent,
              )
            }
          } else {
            Text(
              text = "Pick your next tale",
              style = EchoesType.titleSerif.copy(fontSize = 22.sp, lineHeight = 27.sp),
              color = palette.ink,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(5.dp))
            Text(
              text = "Browse Featured books or start a custom world",
              fontSize = 13.5.sp,
              color = palette.inkMuted,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 32.dp),
            )

            Spacer(Modifier.height(22.dp))

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(palette.accent)
                .clickable { selectedTab = 1 }
                .padding(horizontal = 40.dp, vertical = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Browse Explore",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent,
              )
            }
          }

          Spacer(Modifier.height(14.dp))

          Text(
            text = when {
              activeRuns.size >= MAX_ACTIVE_RUNS -> "Manage active stories (${activeRuns.size}/$MAX_ACTIVE_RUNS max)"
              activeRuns.size > 1 -> "Manage ${activeRuns.size} active stories"
              else -> "Manage story"
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable {
                capNotice = false
                showActiveSheet = true
              }
              .padding(horizontal = 12.dp, vertical = 6.dp),
          )
        } else {
          // Empty Desk fallback
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Your desk is clear",
              style = EchoesType.titleSerif.copy(fontSize = 24.sp),
              color = palette.ink,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Pick a featured book or create your own world in Explore.",
              fontSize = 14.sp,
              lineHeight = 20.sp,
              color = palette.inkMuted,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(palette.accent)
                .clickable { selectedTab = 1 }
                .padding(horizontal = 32.dp, vertical = 13.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Browse Explore",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent,
              )
            }
            Text(
              text = "Read Orim's Guide",
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = palette.inkMuted,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onStartOrimGuide)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }
    } else {
      // Tab 1: Explore (Discover & Create)
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
      ) {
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
              text = "Featured",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            if (featuredBooks.isNotEmpty()) {
              Text(
                text = "Browse All (${featuredBooks.size}) ›",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink,
                modifier = Modifier
                  .clickable(onClick = onOpenFeaturedCatalog)
                  .padding(vertical = 2.dp),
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
                  .width(168.dp)
                  .height(210.dp)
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
                  verticalArrangement = Arrangement.Top,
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
                    if (isReadingThis) {
                      Spacer(Modifier.width(8.dp))
                      Text(
                        text = "Reading",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFBF8F3).copy(alpha = 0.78f),
                      )
                    }
                  }
                  Spacer(Modifier.height(14.dp))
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
                      maxLines = 5,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
          }
        }
      }

      // 2. Create Your Own (Custom Story & Surprise Me with clear icons & hierarchy)
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "Create Your Own",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkMuted,
          )
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(14.dp))
                .clickable { guardNewStory(onOpenCustomTale) }
                .padding(horizontal = 16.dp, vertical = 15.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Canvas(modifier = Modifier.size(18.dp)) {
                val s = size.minDimension
                drawLine(
                  color = palette.accent,
                  start = Offset(s * 0.15f, s * 0.85f),
                  end = Offset(s * 0.82f, s * 0.18f),
                  strokeWidth = 2.dp.toPx(),
                  cap = StrokeCap.Round,
                )
                drawLine(
                  color = palette.accent,
                  start = Offset(s * 0.15f, s * 0.85f),
                  end = Offset(s * 0.40f, s * 0.82f),
                  strokeWidth = 1.8.dp.toPx(),
                  cap = StrokeCap.Round,
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "Custom Story",
                  style = EchoesType.titleSerif.copy(fontSize = 16.5.sp),
                  color = palette.ink,
                )
                Text(
                  text = "Pitch your own world, role, and stakes",
                  fontSize = 12.5.sp,
                  color = palette.inkMuted,
                )
              }
              Text(
                text = "›",
                fontSize = 18.sp,
                color = palette.inkMuted,
              )
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.cardMuted)
                .border(1.dp, hairline, RoundedCornerShape(14.dp))
                .clickable { guardNewStory { wildcardExpanded = true } }
                .padding(horizontal = 16.dp, vertical = 15.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Canvas(modifier = Modifier.size(18.dp)) {
                val c = size.minDimension / 2f
                val r = size.minDimension * 0.44f
                drawLine(palette.accent, Offset(c, c - r), Offset(c, c + r), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(palette.accent, Offset(c - r, c), Offset(c + r, c), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(palette.accent, Offset(c - r * 0.6f, c - r * 0.6f), Offset(c + r * 0.6f, c + r * 0.6f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(palette.accent, Offset(c + r * 0.6f, c - r * 0.6f), Offset(c - r * 0.6f, c + r * 0.6f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "Surprise Me",
                  style = EchoesType.titleSerif.copy(fontSize = 16.5.sp),
                  color = palette.ink,
                )
                Text(
                  text = "Random era, genre & opening dilemma",
                  fontSize = 12.5.sp,
                  color = palette.inkMuted,
                )
              }
              Text(
                text = "›",
                fontSize = 18.sp,
                color = palette.inkMuted,
              )
            }
          }
        }
      }

      // 3. Finished Shelf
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
              text = "Finished Shelf",
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
              color = palette.ink,
            )
            Text(
              text = "${finishedRuns.size} ›",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.ink,
            )
          }
        }
      }
      }
    }

    // Bottom Navigation Bar (Desk | Explore)
    HorizontalDivider(color = hairline)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(palette.canvas)
        .padding(bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val tabs = listOf("Desk", "Explore")
      tabs.forEachIndexed { idx, label ->
        val selected = selectedTab == idx
        val tint = if (selected) palette.accent else palette.inkMuted
        Column(
          modifier = Modifier
            .weight(1f)
            .clickable { selectedTab = idx }
            .padding(bottom = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier = Modifier
              .width(28.dp)
              .height(2.5.dp)
              .clip(CircleShape)
              .background(if (selected) palette.accent else Color.Transparent),
          )
          Spacer(Modifier.height(2.dp))
          Canvas(modifier = Modifier.size(18.dp)) {
            val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val s = size.minDimension
            if (idx == 0) {
              // Open book / Desk icon
              drawRoundRect(
                color = tint,
                topLeft = Offset(s * 0.14f, s * 0.16f),
                size = androidx.compose.ui.geometry.Size(s * 0.72f, s * 0.68f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = stroke,
              )
              drawLine(
                color = tint,
                start = Offset(s * 0.34f, s * 0.16f),
                end = Offset(s * 0.34f, s * 0.84f),
                strokeWidth = 1.4.dp.toPx(),
              )
            } else {
              // Compass / Sparkle Explore icon
              drawCircle(
                color = tint,
                radius = s * 0.38f,
                style = stroke,
              )
              val path = Path().apply {
                moveTo(s * 0.64f, s * 0.36f)
                lineTo(s * 0.44f, s * 0.44f)
                lineTo(s * 0.36f, s * 0.64f)
                lineTo(s * 0.56f, s * 0.56f)
                close()
              }
              drawPath(path = path, color = tint, style = stroke)
            }
          }
          Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
          )
        }
      }
    }
  }

  // Wildcard Surprise Me Sheet
  if (wildcardExpanded) {
    ModalBottomSheet(
      onDismissRequest = { wildcardExpanded = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "WILDCARD",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = palette.accent,
          )
          Text(
            text = "Surprise Me",
            style = EchoesType.titleSerif.copy(fontSize = 21.sp),
            color = palette.ink,
          )
          Text(
            text = "Drop into an unexpected era, cast, and opening dilemma.",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
          )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
          BasicTextField(
            value = wildcardName,
            onValueChange = { wildcardName = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 15.5.sp, color = palette.ink),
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
          HorizontalDivider(color = hairline)
        }
        EchoesSegmentedBar(
          options = listOf(
            StoryLength.SHORT to "3 Chapters",
            StoryLength.FULL to "5 Chapters",
            StoryLength.EPIC to "8 Chapters",
          ),
          selected = wildcardLength,
          onSelect = { wildcardLength = it },
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent)
            .clickable {
              onStartWildcard(wildcardName.trim().ifBlank { "Rowan" }, wildcardLength)
              wildcardExpanded = false
            }
            .padding(vertical = 13.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Spin Fate",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onAccent,
          )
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

  if (!personalNotice.isNullOrBlank()) {
    AlertDialog(
      onDismissRequest = onDismissPersonalNotice,
      containerColor = palette.card,
      title = {
        Text(
          text = "A Note for You",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
      },
      text = {
        Text(
          text = personalNotice,
          fontSize = 14.5.sp,
          lineHeight = 21.sp,
          color = palette.ink,
        )
      },
      confirmButton = {
        TextButton(onClick = onDismissPersonalNotice) {
          Text("Got it", color = palette.accent, fontWeight = FontWeight.SemiBold)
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
