package com.echoesofchoice.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ai.DevDashboardData
import com.echoesofchoice.app.ai.DevPlayerDetail
import com.echoesofchoice.app.ui.theme.DropdownChoice
import com.echoesofchoice.app.ui.theme.EchoesDropdownField
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DevDashboardScreen(
  data: DevDashboardData?,
  isLoading: Boolean,
  errorMessage: String?,
  onRefresh: () -> Unit,
  onResolveCrash: (Long?, Boolean) -> Unit,
  onResolveFeedback: (Long) -> Unit,
  onResetKeyCooldowns: () -> Unit,
  onManageTester: (email: String, role: String, onDone: (Boolean, String?) -> Unit) -> Unit,
  onUpdateAppConfig: (latestVersion: String, apkUrl: String, notice: String, onDone: (Boolean) -> Unit) -> Unit,
  onResetPlayerQuota: (userId: String, onDone: (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
  onSetPlayerQuota: (userId: String, dailyCap: Int?, onDone: (Boolean, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, null) },
  onSendPlayerNotice: (userId: String, message: String, onDone: (Boolean, String?) -> Unit) -> Unit = { _, _, cb -> cb(false, null) },
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)

  var selectedTab by remember { mutableIntStateOf(0) }
  var inboxFilter by remember { mutableStateOf("ALL") }
  var expandedCrashId by remember { mutableStateOf<Long?>(null) }
  var playerSearch by remember { mutableStateOf("") }
  var selectedPlayerId by remember { mutableStateOf<String?>(null) }

  var testerEmail by remember { mutableStateOf("") }
  var testerRole by remember { mutableStateOf("BETA") }
  var testerStatus by remember { mutableStateOf<String?>(null) }

  var cfgVersion by remember(data?.appConfig?.latestVersion) {
    mutableStateOf(data?.appConfig?.latestVersion ?: "7.4.5")
  }
  var cfgUrl by remember(data?.appConfig?.apkUrl) {
    mutableStateOf(data?.appConfig?.apkUrl ?: "")
  }
  var cfgNotice by remember(data?.appConfig?.noticeMessage) {
    mutableStateOf(data?.appConfig?.noticeMessage ?: "")
  }
  var cfgStatus by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Back",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Dev Dashboard",
        style = EchoesType.titleSerif.copy(fontSize = 19.sp),
        color = palette.ink,
      )
      Text(
        text = if (isLoading) "..." else "Refresh",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accent,
        modifier = Modifier
          .clickable(enabled = !isLoading, onClick = onRefresh)
          .padding(vertical = 4.dp),
      )
    }

    HorizontalDivider(color = hairline)

    if (data != null) {
      val inboxCount = data.crashes.size + data.feedback.size
      val playersCount = data.players.size
      val tabs = listOf(
        "Pulse",
        if (playersCount > 0) "Players ($playersCount)" else "Players",
        if (inboxCount > 0) "Inbox ($inboxCount)" else "Inbox",
        "Controls",
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        tabs.forEachIndexed { idx, label ->
          val active = selectedTab == idx
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable { selectedTab = idx }
              .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = label,
              fontSize = 12.5.sp,
              fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
              color = if (active) palette.ink else palette.inkMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(bottom = 8.dp),
            )
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (active) palette.accent else Color.Transparent),
            )
          }
        }
      }
      HorizontalDivider(color = hairline)
    }

    if (isLoading && data == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.accent)
      }
    } else if (errorMessage != null && data == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(text = errorMessage, fontSize = 14.sp, color = palette.inkMuted)
          Text(
            text = "Tap to Retry",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier.clickable(onClick = onRefresh),
          )
        }
      }
    } else if (data != null) {
      when (selectedTab) {
        // TAB 0: PULSE (Open-canvas editorial layout — zero cramped truncation)
        0 -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
          ) {
            item {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("LIVE ACTIVITY & EST. BURN")
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  StatTile("Active Today", "${data.activeUsersToday}", "${data.activeUsers7d} in 7d", Modifier.weight(1f))
                  StatTile("Pages Today", "${data.turnsToday}", "${data.turns7d} in 7d", Modifier.weight(1f))
                  StatTile(
                    "Est. Spend",
                    "$" + String.format(Locale.US, "%.2f", data.estimatedSpendTodayUsd),
                    "$" + String.format(Locale.US, "%.2f", data.estimatedSpend7dUsd) + " in 7d",
                    Modifier.weight(1f),
                  )
                }
              }
            }

            item {
              val u13 = data.ageBreakdown["UNDER_13"] ?: 0
              val t13 = data.ageBreakdown["TEEN_13_17"] ?: 0
              val a18 = data.ageBreakdown["ADULT_18_PLUS"] ?: 0
              val unsetAge = data.ageBreakdown["UNSET"] ?: 0
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("ACCOUNTS & DEMOGRAPHICS")
                KeyValueRow("Accounts", "${data.totalUsers} total · ${data.returningUsers7d} returning (7d)")
                HorizontalDivider(color = hairline)
                KeyValueRow("Tiers", "Free ${data.freeUsers} · Beta ${data.betaUsers} · Paid ${data.paidUsers}")
                HorizontalDivider(color = hairline)
                KeyValueRow("Ages", "18+ ($a18) · 13–17 ($t13) · <13 ($u13) · Unset ($unsetAge)")
              }
            }

            item {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel("STORY FUNNEL & TASTE")
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .padding(vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  FunnelStat("Started", "${data.totalStories}")
                  FunnelStat("Ch. 2+", "${data.reachedCh2}")
                  FunnelStat("Finished", "${data.completedStories}")
                }
                KeyValueRow(
                  "Modes",
                  "Featured ${data.featuredStoriesCount} · Custom ${data.customStoriesCount} · Wildcard ${data.wildcardStoriesCount}",
                )
                if (data.topBooks.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  WrappedMetricRow(
                    label = "Top Books",
                    value = data.topBooks.take(4).joinToString(" · ") { "${it.title} (${it.count})" },
                  )
                }
                if (data.genreDemand.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  WrappedMetricRow(
                    label = "Reader Taste",
                    value = data.genreDemand.take(6).joinToString(" · ") { "${it.genre} (${it.count})" },
                  )
                }
                if (data.customGenreDemand.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  WrappedMetricRow(
                    label = "Custom Genres",
                    value = data.customGenreDemand.take(6).joinToString(" · ") { "${it.genre} (${it.count})" },
                  )
                }
              }
            }

            item {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  SectionLabel("ENGINE KEYS · ${data.healthyKeys}/${data.totalKeys} HEALTHY")
                  Text(
                    text = "Reset Cooldowns",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    modifier = Modifier.clickable(onClick = onResetKeyCooldowns),
                  )
                }
                data.keys.chunked(2).forEach { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    pair.forEach { key ->
                      val dotColor = if (key.isHealthy) Color(0xFF2E7D32) else Color(0xFFC62828)
                      Row(
                        modifier = Modifier
                          .weight(1f)
                          .clip(RoundedCornerShape(10.dp))
                          .background(palette.card)
                          .border(1.dp, hairline, RoundedCornerShape(10.dp))
                          .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Box(
                            modifier = Modifier
                              .size(7.dp)
                              .clip(CircleShape)
                              .background(dotColor),
                          )
                          Text(
                            text = "#${key.id} ${key.provider.take(4)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                          )
                        }
                        Text(
                          text = "${key.successes}✓/${key.failures}✗",
                          fontSize = 11.5.sp,
                          color = palette.inkMuted,
                        )
                      }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        // TAB 1: PLAYERS (All signups + tap to inspect, reset/cut quota, message)
        1 -> {
          val filteredPlayers = remember(data.players, playerSearch) {
            val q = playerSearch.trim().lowercase()
            if (q.isBlank()) data.players
            else data.players.filter {
              it.email.lowercase().contains(q) ||
                it.tier.lowercase().contains(q) ||
                it.stories.any { s -> s.title.lowercase().contains(q) }
            }
          }
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              BasicTextField(
                value = playerSearch,
                onValueChange = { playerSearch = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = palette.ink),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { inner ->
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(10.dp))
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                  ) {
                    if (playerSearch.isEmpty()) {
                      Text("Search email, tier, or book...", fontSize = 13.5.sp, color = palette.inkMuted)
                    }
                    inner()
                  }
                },
              )
            }
            if (filteredPlayers.isEmpty()) {
              item {
                Text(
                  text = "No matching players.",
                  fontSize = 14.sp,
                  color = palette.inkMuted,
                  modifier = Modifier.padding(vertical = 20.dp),
                )
              }
            } else {
              items(filteredPlayers, key = { it.userId.ifBlank { it.email } }) { player ->
                val activeStory = player.stories.firstOrNull()
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.card)
                    .border(1.dp, hairline, RoundedCornerShape(12.dp))
                    .clickable { selectedPlayerId = player.userId }
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = player.email,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.ink,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                      text = player.tier,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (player.tier == "FREE") palette.inkMuted else palette.accent,
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = buildString {
                        append("${player.turns24h}p today")
                        if (player.turns7d > player.turns24h) append(" · ${player.turns7d}p 7d")
                        append(" · ${player.stories.size} ${if (player.stories.size == 1) "book" else "books"}")
                        if (player.dailyCap == 0) append(" · PAUSED")
                        else if (player.dailyCap != null) append(" · Cap ${player.dailyCap}/d")
                      },
                      fontSize = 12.sp,
                      color = palette.inkMuted,
                    )
                    Text(
                      text = formatRelativeIso(player.lastActiveAt ?: player.createdAt),
                      fontSize = 11.5.sp,
                      color = palette.inkMuted,
                    )
                  }
                  if (activeStory != null) {
                    Text(
                      text = "${activeStory.mode} · ${activeStory.title} · Ch. ${activeStory.chapter}",
                      fontSize = 12.5.sp,
                      color = palette.ink.copy(alpha = 0.85f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  } else {
                    Text(
                      text = "Signed up · No stories started yet",
                      fontSize = 12.sp,
                      color = palette.inkMuted.copy(alpha = 0.75f),
                    )
                  }
                }
              }
            }
          }
        }

        // TAB 2: INBOX (Errors, Activity [New Signups & Completed], Feedback — all with timestamps)
        2 -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              EchoesSegmentedBar(
                options = listOf(
                  "ALL" to "All",
                  "CRASHES" to "Errors (${data.crashes.size})",
                  "ACTIVITY" to "Activity (${data.activityEvents.size})",
                  "FEEDBACK" to "Feedback (${data.feedback.size})",
                ),
                selected = inboxFilter,
                onSelect = { inboxFilter = it },
              )
            }

            if (inboxFilter == "ALL" || inboxFilter == "CRASHES") {
              if (data.crashes.isNotEmpty()) {
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    SectionLabel("ERRORS (${data.crashes.size})")
                    Text(
                      text = "Clear All",
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.accent,
                      modifier = Modifier.clickable { onResolveCrash(null, true) },
                    )
                  }
                }
                items(data.crashes, key = { "crash_${it.id}" }) { crash ->
                  val expanded = expandedCrashId == crash.id
                  val versionLabel = if (crash.appVersion.equals("server", ignoreCase = true)) {
                    "Server"
                  } else {
                    "v${crash.appVersion}"
                  }
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(12.dp))
                      .clickable { expandedCrashId = if (expanded) null else crash.id }
                      .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${if (crash.isFatal) "CRASH" else "ERROR"} · ${crash.screenName.ifBlank { "App" }} · $versionLabel",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (crash.isFatal) Color(0xFFC62828) else palette.accent,
                      )
                      Text(
                        text = "Resolve",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        modifier = Modifier.clickable { onResolveCrash(crash.id, false) },
                      )
                    }
                    Text(
                      text = crash.errorTitle,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.ink,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "${crash.deviceModel.ifBlank { "Device" }} · ${crash.userEmail.ifBlank { "Guest" }}",
                        fontSize = 11.5.sp,
                        color = palette.inkMuted,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Spacer(Modifier.size(8.dp))
                      Text(
                        text = formatRelativeIso(crash.createdAt),
                        fontSize = 11.5.sp,
                        color = palette.inkMuted,
                      )
                    }
                    if (expanded && crash.stackTrace.isNotBlank()) {
                      HorizontalDivider(color = hairline)
                      Text(
                        text = crash.stackTrace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = palette.inkMuted,
                      )
                    } else if (!expanded) {
                      Text(
                        text = "Tap to view details",
                        fontSize = 11.5.sp,
                        color = palette.accent,
                      )
                    }
                  }
                }
              }
            }

            if (inboxFilter == "ALL" || inboxFilter == "ACTIVITY") {
              if (data.activityEvents.isNotEmpty()) {
                item { SectionLabel("ACTIVITY (${data.activityEvents.size})") }
                items(data.activityEvents, key = { it.id }) { ev ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(12.dp))
                      .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Text(
                        text = ev.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                      )
                      Text(
                        text = ev.detail,
                        fontSize = 12.sp,
                        color = palette.inkMuted,
                      )
                    }
                    Spacer(Modifier.size(10.dp))
                    Text(
                      text = formatRelativeIso(ev.createdAt),
                      fontSize = 11.5.sp,
                      color = palette.inkMuted,
                    )
                  }
                }
              }
            }

            if (inboxFilter == "ALL" || inboxFilter == "FEEDBACK") {
              if (data.feedback.isNotEmpty()) {
                item { SectionLabel("FEEDBACK (${data.feedback.size})") }
                items(data.feedback, key = { "fb_${it.id}" }) { fb ->
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(12.dp))
                      .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      val ctx = if (fb.category == "PAGE_FLAG" && fb.bookTitle.isNotBlank()) {
                        "FLAG · ${fb.bookTitle}${fb.chapterNum?.let { " Ch.$it" } ?: ""}"
                      } else {
                        "FEEDBACK · v${fb.appVersion}"
                      }
                      Text(text = ctx, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                      Text(
                        text = "Resolve",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        modifier = Modifier.clickable { onResolveFeedback(fb.id) },
                      )
                    }
                    Text(text = fb.message, fontSize = 13.5.sp, lineHeight = 19.sp, color = palette.ink)
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = fb.userEmail.ifBlank { "Reader" },
                        fontSize = 11.5.sp,
                        color = palette.inkMuted,
                      )
                      Text(
                        text = formatRelativeIso(fb.createdAt),
                        fontSize = 11.5.sp,
                        color = palette.inkMuted,
                      )
                    }
                  }
                }
              }
            }

            if (data.crashes.isEmpty() && data.feedback.isEmpty() && data.activityEvents.isEmpty()) {
              item {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "Inbox clear — no crashes or pending notes.",
                    fontSize = 14.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }
        }

        // TAB 3: CONTROLS (Global Announcement + Version + Testers)
        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            item {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.card)
                  .border(1.dp, hairline, RoundedCornerShape(12.dp))
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                SectionLabel("GLOBAL ANNOUNCEMENT & UPDATE")
                SmallConfigField("Global Announcement (slides down on Home; blank to clear)", cfgNotice) { cfgNotice = it }
                SmallConfigField("Latest Version (e.g. 7.4.5)", cfgVersion) { cfgVersion = it }
                SmallConfigField("APK Download URL", cfgUrl) { cfgUrl = it }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent)
                    .clickable {
                      cfgStatus = "Saving..."
                      onUpdateAppConfig(cfgVersion, cfgUrl, cfgNotice) { ok ->
                        cfgStatus = if (ok) "Saved announcement & config." else "Failed to save config."
                      }
                    }
                    .padding(vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("Publish / Save", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.onAccent)
                }
                cfgStatus?.let {
                  Text(text = it, fontSize = 12.5.sp, color = palette.accent)
                }
              }
            }

            item {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.card)
                  .border(1.dp, hairline, RoundedCornerShape(12.dp))
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                SectionLabel("ADD / UPDATE TESTER")
                BasicTextField(
                  value = testerEmail,
                  onValueChange = { testerEmail = it },
                  singleLine = true,
                  textStyle = TextStyle(fontSize = 14.sp, color = palette.ink),
                  cursorBrush = SolidColor(palette.accent),
                  decorationBox = { inner ->
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.canvas)
                        .border(1.dp, hairline, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    ) {
                      if (testerEmail.isEmpty()) {
                        Text("tester@email.com", fontSize = 13.5.sp, color = palette.inkMuted)
                      }
                      inner()
                    }
                  },
                )
                EchoesDropdownField(
                  label = "Role",
                  selectedLabel = when (testerRole) {
                    "BETA" -> "Beta Tester (2x Inkwell)"
                    "PAID" -> "Paid Tier (Unlimited-feel)"
                    "FREE" -> "Free Tier"
                    else -> "Revoke Beta"
                  },
                  options = listOf(
                    DropdownChoice("BETA", "Beta Tester (2x Inkwell)"),
                    DropdownChoice("PAID", "Paid Tier (Unlimited-feel)"),
                    DropdownChoice("FREE", "Free Tier"),
                    DropdownChoice("REVOKE", "Revoke Beta"),
                  ),
                  onSelect = { testerRole = it },
                )
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent)
                    .clickable {
                      testerStatus = "Applying..."
                      onManageTester(testerEmail, testerRole) { ok, err ->
                        testerStatus = if (ok) "Updated $testerEmail." else (err ?: "Failed.")
                        if (ok) testerEmail = ""
                      }
                    }
                    .padding(vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("Apply", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.onAccent)
                }
                testerStatus?.let {
                  Text(text = it, fontSize = 12.5.sp, color = palette.accent)
                }
              }
            }
          }
        }
      }
    }
  }

  // Player Detail Sheet (inspect stories, reset/cut quota, switch tier, send private pop-up)
  val inspectedPlayer = remember(data?.players, selectedPlayerId) {
    data?.players?.firstOrNull { it.userId == selectedPlayerId }
  }
  if (inspectedPlayer != null) {
    PlayerDetailSheet(
      player = inspectedPlayer,
      onDismiss = { selectedPlayerId = null },
      onResetQuota = { cb -> onResetPlayerQuota(inspectedPlayer.userId, cb) },
      onSetQuota = { cap, cb -> onSetPlayerQuota(inspectedPlayer.userId, cap, cb) },
      onChangeTier = { role, cb -> onManageTester(inspectedPlayer.email, role, cb) },
      onSendNotice = { msg, cb -> onSendPlayerNotice(inspectedPlayer.userId, msg, cb) },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlayerDetailSheet(
  player: DevPlayerDetail,
  onDismiss: () -> Unit,
  onResetQuota: ((Boolean, String?) -> Unit) -> Unit,
  onSetQuota: (Int?, (Boolean, String?) -> Unit) -> Unit,
  onChangeTier: (String, (Boolean, String?) -> Unit) -> Unit,
  onSendNotice: (String, (Boolean, String?) -> Unit) -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var statusMsg by remember(player.userId) { mutableStateOf<String?>(null) }
  var privateMsg by remember(player.userId) { mutableStateOf("") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = palette.card,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = player.email,
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
        Text(
          text = "${player.tier} · Age: ${player.ageTier} · Joined ${formatRelativeIso(player.createdAt)}",
          fontSize = 12.5.sp,
          color = palette.inkMuted,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatTile("Today", "${player.turns24h}p", "7d: ${player.turns7d}p", Modifier.weight(1f))
        StatTile("Books", "${player.stories.size}", "${player.stories.count { it.state == "COMPLETED" }} finished", Modifier.weight(1f))
        StatTile(
          "Daily Cap",
          when (player.dailyCap) {
            null -> "Auto"
            0 -> "Paused"
            else -> "${player.dailyCap}p"
          },
          "Active ${formatRelativeIso(player.lastActiveAt)}",
          Modifier.weight(1f),
        )
      }

      if (player.preferredGenres.isNotEmpty() || player.customGenres.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          SectionLabel("TASTE & GENRES")
          if (player.preferredGenres.isNotEmpty()) {
            Text(
              text = "Preferred: ${player.preferredGenres.joinToString(", ")}",
              fontSize = 13.sp,
              color = palette.ink,
            )
          }
          if (player.customGenres.isNotEmpty()) {
            Text(
              text = "Spawned in Custom: ${player.customGenres.joinToString(", ")}",
              fontSize = 13.sp,
              color = palette.inkMuted,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("BOOKSHELF (${player.stories.size})")
        if (player.stories.isEmpty()) {
          Text("No stories started yet.", fontSize = 13.sp, color = palette.inkMuted)
        } else {
          player.stories.forEach { story ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.canvas)
                .border(1.dp, hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = story.title,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.ink,
                )
                Text(
                  text = "${story.mode} · Ch. ${story.chapter} · ${if (story.state == "COMPLETED") "Finished" else "Active"}",
                  fontSize = 12.sp,
                  color = palette.inkMuted,
                )
              }
              Text(
                text = formatRelativeIso(story.updatedAt),
                fontSize = 11.5.sp,
                color = palette.inkMuted,
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("INKWELL & TIER CONTROLS")
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ActionChip("Reset Today's Ink") {
            statusMsg = "Resetting..."
            onResetQuota { ok, err -> statusMsg = if (ok) "Today's Inkwell reset." else (err ?: "Failed.") }
          }
          if (player.dailyCap == 0) {
            ActionChip("Restore Default Cap") {
              statusMsg = "Restoring..."
              onSetQuota(null) { ok, err -> statusMsg = if (ok) "Default quota restored." else (err ?: "Failed.") }
            }
          } else {
            ActionChip("Cut / Pause Ink (0/day)") {
              statusMsg = "Pausing..."
              onSetQuota(0) { ok, err -> statusMsg = if (ok) "Player quota paused (0/day)." else (err ?: "Failed.") }
            }
          }
          if (player.tier != "BETA" && player.tier != "DEV") {
            ActionChip("Make Beta") {
              onChangeTier("BETA") { ok, err -> statusMsg = if (ok) "Upgraded to Beta." else (err ?: "Failed.") }
            }
          }
          if (player.tier != "PAID" && player.tier != "DEV") {
            ActionChip("Make Paid") {
              onChangeTier("PAID") { ok, err -> statusMsg = if (ok) "Upgraded to Paid." else (err ?: "Failed.") }
            }
          }
          if (player.tier == "BETA" || player.tier == "PAID") {
            ActionChip("Set Free") {
              val actionRole = if (player.tier == "BETA") "REVOKE" else "FREE"
              onChangeTier(actionRole) { ok, err -> statusMsg = if (ok) "Updated to Free." else (err ?: "Failed.") }
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("SEND PRIVATE POP-UP MESSAGE")
        if (player.pendingNotice.isNotBlank()) {
          Text(
            text = "Queued: “${player.pendingNotice}”",
            fontSize = 12.sp,
            color = palette.accent,
          )
        }
        BasicTextField(
          value = privateMsg,
          onValueChange = { privateMsg = it.take(400) },
          textStyle = TextStyle(fontSize = 13.5.sp, color = palette.ink),
          cursorBrush = SolidColor(palette.accent),
          decorationBox = { inner ->
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(palette.canvas)
                .border(1.dp, hairline, RoundedCornerShape(8.dp))
                .padding(12.dp),
            ) {
              if (privateMsg.isEmpty()) {
                Text("Write a one-time pop-up note for ${player.email}...", fontSize = 13.sp, color = palette.inkMuted)
              }
              inner()
            }
          },
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.accent)
            .clickable {
              if (privateMsg.trim().length >= 2) {
                statusMsg = "Sending..."
                onSendNotice(privateMsg.trim()) { ok, err ->
                  statusMsg = if (ok) "Pop-up message queued for next open." else (err ?: "Failed.")
                  if (ok) privateMsg = ""
                }
              }
            }
            .padding(vertical = 11.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Send Pop-Up", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.onAccent)
        }
      }

      statusMsg?.let {
        Text(text = it, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.accent)
      }
    }
  }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit) {
  val palette = LocalEchoesPalette.current
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(palette.canvas)
      .border(1.dp, palette.ink.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Text(text = label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
  }
}

private fun formatRelativeIso(iso: String?): String {
  if (iso.isNullOrBlank()) return "Never"
  return runCatching {
    val then = Instant.parse(iso)
    val diffMins = ((System.currentTimeMillis() - then.toEpochMilli()) / 60_000L).coerceAtLeast(0L)
    when {
      diffMins < 1L -> "Just now"
      diffMins < 60L -> "${diffMins}m ago"
      diffMins < 24 * 60L -> "${diffMins / 60L}h ago"
      diffMins < 7 * 24 * 60L -> "${diffMins / (24 * 60L)}d ago"
      else -> DateTimeFormatter.ofPattern("MMM d", Locale.US)
        .withZone(ZoneId.systemDefault())
        .format(then)
    }
  }.getOrDefault(iso.take(10))
}

@Composable
private fun SectionLabel(text: String) {
  val palette = LocalEchoesPalette.current
  Text(
    text = text,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.9.sp,
    color = palette.inkMuted,
  )
}

@Composable
private fun KeyValueRow(label: String, value: String) {
  val palette = LocalEchoesPalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, fontSize = 13.sp, color = palette.inkMuted)
    Spacer(Modifier.size(12.dp))
    Text(
      text = value,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.ink,
    )
  }
}

@Composable
private fun WrappedMetricRow(label: String, value: String) {
  val palette = LocalEchoesPalette.current
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(text = label, fontSize = 12.sp, color = palette.inkMuted)
    Text(
      text = value,
      fontSize = 13.5.sp,
      lineHeight = 19.sp,
      fontWeight = FontWeight.Medium,
      color = palette.ink,
    )
  }
}

@Composable
private fun FunnelStat(label: String, value: String) {
  val palette = LocalEchoesPalette.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text = value, style = EchoesType.titleSerif.copy(fontSize = 20.sp), color = palette.ink)
    Text(text = label, fontSize = 11.5.sp, color = palette.inkMuted)
  }
}

@Composable
private fun StatTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
  val palette = LocalEchoesPalette.current
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(palette.card)
      .border(1.dp, palette.ink.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
      .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(text = label, fontSize = 11.sp, color = palette.inkMuted)
    Text(text = value, style = EchoesType.titleSerif.copy(fontSize = 19.sp), color = palette.ink)
    Text(text = sub, fontSize = 10.5.sp, color = palette.inkMuted)
  }
}

@Composable
private fun SmallConfigField(label: String, value: String, onValueChange: (String) -> Unit) {
  val palette = LocalEchoesPalette.current
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(text = label, fontSize = 12.sp, color = palette.inkMuted)
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = TextStyle(fontSize = 13.5.sp, color = palette.ink),
      cursorBrush = SolidColor(palette.accent),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(palette.canvas)
        .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
        .padding(10.dp),
    )
  }
}
