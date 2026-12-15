package com.echoesofchoice.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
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
import com.echoesofchoice.app.ui.theme.DropdownChoice
import com.echoesofchoice.app.ui.theme.EchoesDropdownField
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import java.util.Locale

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
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)

  var selectedTab by remember { mutableIntStateOf(0) }
  var inboxFilter by remember { mutableStateOf("ALL") }
  var expandedCrashId by remember { mutableStateOf<Long?>(null) }

  var testerEmail by remember { mutableStateOf("") }
  var testerRole by remember { mutableStateOf("BETA") }
  var testerStatus by remember { mutableStateOf<String?>(null) }

  var cfgVersion by remember(data?.appConfig?.latestVersion) {
    mutableStateOf(data?.appConfig?.latestVersion ?: "7.3.5")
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
      val tabs = listOf(
        "Pulse",
        if (inboxCount > 0) "Inbox ($inboxCount)" else "Inbox",
        "Controls",
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.canvas),
      ) {
        tabs.forEachIndexed { idx, label ->
          val active = selectedTab == idx
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable { selectedTab = idx },
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = label,
              fontSize = 13.sp,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              color = if (active) palette.accent else palette.inkMuted,
              modifier = Modifier.padding(vertical = 12.dp),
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
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = palette.accent, strokeWidth = 2.dp)
      }
    } else if (errorMessage != null && data == null) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(text = errorMessage, fontSize = 14.sp, color = palette.accent)
        Spacer(Modifier.height(14.dp))
        Text(
          text = "Retry",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.ink,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, hairline, RoundedCornerShape(8.dp))
            .clickable(onClick = onRefresh)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        )
      }
    } else if (data != null) {
      when (selectedTab) {
        0 -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            // 1. Live Activity & Spend
            item {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("LIVE ACTIVITY & API BURN")
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  StatTile("Active Today", "${data.activeUsersToday}", "${data.activeUsers7d} in 7d", Modifier.weight(1f))
                  StatTile("Pages Today", "${data.turnsToday}", "${data.turns7d} in 7d", Modifier.weight(1f))
                  StatTile(
                    "Est. Spend",
                    String.format(Locale.US, "$%.2f", data.estimatedSpendTodayUsd),
                    String.format(Locale.US, "$%.2f in 7d", data.estimatedSpend7dUsd),
                    Modifier.weight(1f),
                  )
                }
              }
            }

            // 2. User Analytics
            item {
              val u13 = data.ageBreakdown["UNDER_13"] ?: 0
              val t13 = data.ageBreakdown["TEEN_13_17"] ?: 0
              val a18 = data.ageBreakdown["ADULT_18_PLUS"] ?: 0
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.card)
                  .border(1.dp, hairline, RoundedCornerShape(12.dp))
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                SectionLabel("USER ANALYTICS")
                KeyValueRow("Accounts", "${data.totalUsers} total · ${data.returningUsers7d} returning (7d)")
                HorizontalDivider(color = hairline)
                KeyValueRow("Tiers", "Free ${data.freeUsers} · Beta ${data.betaUsers} · Paid ${data.paidUsers}")
                HorizontalDivider(color = hairline)
                KeyValueRow("Ages", "18+ ($a18) · 13–17 ($t13) · <13 ($u13)")
              }
            }

            // 3. Story Funnel & Mode Split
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
                SectionLabel("STORY FUNNEL & MODES")
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  FunnelStat("Started", "${data.totalStories}")
                  FunnelStat("Ch. 2+", "${data.reachedCh2}")
                  FunnelStat("Finished", "${data.completedStories}")
                }
                HorizontalDivider(color = hairline)
                KeyValueRow(
                  "Modes",
                  "Featured ${data.featuredStoriesCount} · Custom ${data.customStoriesCount} · Wildcard ${data.wildcardStoriesCount}",
                )
                if (data.topBooks.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  KeyValueRow("Top Book", data.topBooks.take(2).joinToString(" · ") { "${it.title} (${it.count})" })
                }
                if (data.genreDemand.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  KeyValueRow("Reader Taste", data.genreDemand.take(4).joinToString(" · ") { "${it.genre} (${it.count})" })
                }
                if (data.customGenreDemand.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  KeyValueRow("Custom Genres", data.customGenreDemand.take(4).joinToString(" · ") { "${it.genre} (${it.count})" })
                }
              }
            }

            // 3b. Recent Players & Gameplay
            if (data.recentPlayers.isNotEmpty()) {
              item {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.card)
                    .border(1.dp, hairline, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  SectionLabel("RECENT PLAYERS (${data.recentPlayers.size})")
                  data.recentPlayers.forEachIndexed { idx, player ->
                    if (idx > 0) HorizontalDivider(color = hairline)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                          text = player.email,
                          fontSize = 13.sp,
                          fontWeight = FontWeight.SemiBold,
                          color = palette.ink,
                          modifier = Modifier.weight(1f),
                        )
                        val activityLabel = buildString {
                          append("${player.turns24h}p today")
                          if (player.turns7d > player.turns24h) append(" · ${player.turns7d}p 7d")
                        }
                        Text(
                          text = activityLabel,
                          fontSize = 11.5.sp,
                          color = palette.accent,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                      if (player.lastTitle.isNotBlank()) {
                        val modeLabel = if (player.lastMode.isNotBlank()) "${player.lastMode} · " else ""
                        val chLabel = if (player.lastChapter > 0) " · Ch. ${player.lastChapter}" else ""
                        Text(
                          text = "$modeLabel${player.lastTitle}$chLabel",
                          fontSize = 12.sp,
                          color = palette.inkMuted,
                        )
                      }
                      if (player.preferredGenres.isNotEmpty()) {
                        Text(
                          text = "Likes: ${player.preferredGenres.joinToString(", ")}",
                          fontSize = 11.5.sp,
                          color = palette.inkMuted.copy(alpha = 0.8f),
                        )
                      }
                    }
                  }
                }
              }
            }

            // 4. Engine Keys Grid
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
                    pair.forEach { k ->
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
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          modifier = Modifier.weight(1f),
                        ) {
                          Box(
                            modifier = Modifier
                              .size(7.dp)
                              .clip(CircleShape)
                              .background(if (k.isHealthy) Color(0xFF2D6A4F) else palette.accent),
                          )
                          Text(
                            text = "#${k.id} ${k.provider.take(4)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Text(
                          text = if (k.isHealthy) "${k.successes}✓/${k.failures}✗" else "REST",
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Medium,
                          color = if (k.isHealthy) palette.inkMuted else palette.accent,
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

        1 -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            item {
              EchoesSegmentedBar(
                options = listOf(
                  "ALL" to "All (${data.crashes.size + data.feedback.size})",
                  "CRASHES" to "Crashes (${data.crashes.size})",
                  "FEEDBACK" to "Feedback (${data.feedback.size})",
                ),
                selected = inboxFilter,
                onSelect = { inboxFilter = it },
              )
            }

            if (inboxFilter != "FEEDBACK") {
              if (data.crashes.isNotEmpty()) {
                item {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    SectionLabel("CRASHES & ERRORS (${data.crashes.size})")
                    Text(
                      text = "Clear All",
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.accent,
                      modifier = Modifier.clickable { onResolveCrash(null, true) },
                    )
                  }
                }
                items(data.crashes, key = { "crash_${it.id}" }) { c ->
                  val isExpanded = expandedCrashId == c.id
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(12.dp))
                      .clickable { expandedCrashId = if (isExpanded) null else c.id }
                      .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "${if (c.isFatal) "CRASH" else "ERROR"} · ${c.screenName.ifBlank { "?" }} · v${c.appVersion}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                      )
                      Text(
                        text = "Resolve",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        modifier = Modifier.clickable { onResolveCrash(c.id, false) },
                      )
                    }
                    Text(text = c.errorTitle, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
                    Text(
                      text = listOf(c.deviceModel, c.androidVersion, c.userEmail).filter { it.isNotBlank() }.joinToString(" · "),
                      fontSize = 11.5.sp,
                      color = palette.inkMuted,
                    )
                    if (isExpanded && c.stackTrace.isNotBlank()) {
                      HorizontalDivider(color = hairline, modifier = Modifier.padding(vertical = 4.dp))
                      Text(
                        text = c.stackTrace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = palette.inkMuted,
                      )
                    } else if (c.stackTrace.isNotBlank()) {
                      Text(
                        text = "Tap to view details",
                        fontSize = 11.sp,
                        color = palette.accent.copy(alpha = 0.8f),
                      )
                    }
                  }
                }
              } else if (inboxFilter == "CRASHES") {
                item { Text("No open crashes or errors.", fontSize = 13.5.sp, color = palette.inkMuted) }
              }
            }

            if (inboxFilter != "CRASHES") {
              if (data.feedback.isNotEmpty()) {
                item { SectionLabel("FEEDBACK & PAGE FLAGS (${data.feedback.size})") }
                items(data.feedback, key = { "fb_${it.id}" }) { fb ->
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(palette.card)
                      .border(1.dp, hairline, RoundedCornerShape(12.dp))
                      .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      val tag = if (fb.category == "PAGE_FLAG") {
                        "FLAG · ${fb.bookTitle.ifBlank { "Story" }}${fb.chapterNum?.let { " Ch.$it" } ?: ""}"
                      } else {
                        "FEEDBACK · v${fb.appVersion}"
                      }
                      Text(text = tag, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                      Text(
                        text = "Resolve",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        modifier = Modifier.clickable { onResolveFeedback(fb.id) },
                      )
                    }
                    Text(text = fb.message, fontSize = 13.5.sp, color = palette.ink)
                    Text(text = fb.userEmail, fontSize = 11.5.sp, color = palette.inkMuted)
                  }
                }
              } else if (inboxFilter == "FEEDBACK") {
                item { Text("No open feedback or flagged pages.", fontSize = 13.5.sp, color = palette.inkMuted) }
              }
            }

            if (inboxFilter == "ALL" && data.crashes.isEmpty() && data.feedback.isEmpty()) {
              item {
                Text("Inbox is clear. No open crashes or feedback.", fontSize = 13.5.sp, color = palette.inkMuted)
              }
            }
          }
        }

        else -> {
          LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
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
                SectionLabel("MANAGE TESTERS & TIERS")
                BasicTextField(
                  value = testerEmail,
                  onValueChange = { testerEmail = it },
                  singleLine = true,
                  textStyle = TextStyle(fontSize = 14.sp, color = palette.ink),
                  cursorBrush = SolidColor(palette.accent),
                  decorationBox = { inner ->
                    if (testerEmail.isEmpty()) {
                      Text("tester@gmail.com", fontSize = 14.sp, color = palette.inkMuted.copy(alpha = 0.6f))
                    }
                    inner()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.canvas)
                    .border(1.dp, hairline, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                )
                val roleOptions = listOf(
                  DropdownChoice("BETA", "Beta Tester (2x quota)"),
                  DropdownChoice("PAID", "Paid Tier"),
                  DropdownChoice("FREE", "Free Tier"),
                  DropdownChoice("REVOKE", "Remove Role"),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  EchoesDropdownField(
                    selectedLabel = roleOptions.first { it.value == testerRole }.label,
                    options = roleOptions,
                    onSelect = { testerRole = it },
                    modifier = Modifier.weight(1f),
                  )
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.accent)
                      .clickable {
                        onManageTester(testerEmail, testerRole) { ok, err ->
                          val lbl = roleOptions.first { it.value == testerRole }.label
                          testerStatus = if (ok) "Updated $testerEmail ($lbl)" else err
                          if (ok) testerEmail = ""
                        }
                      }
                      .padding(horizontal = 18.dp, vertical = 13.dp),
                  ) {
                    Text("Apply", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.onAccent)
                  }
                }
                testerStatus?.let {
                  Text(text = it, fontSize = 12.5.sp, color = palette.accent)
                }
                if (data.testers.isNotEmpty()) {
                  HorizontalDivider(color = hairline)
                  data.testers.forEach { t ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = t.email,
                          fontSize = 12.5.sp,
                          fontWeight = FontWeight.Medium,
                          color = palette.ink,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        val activity = if (t.turns24h > 0) "${t.turns24h} pages (24h)" else if (t.lastActiveAt != null) "Active ${t.lastActiveAt.take(10)}" else "Not seen yet"
                        Text(text = activity, fontSize = 11.sp, color = palette.inkMuted)
                      }
                      Text(
                        text = t.badgeLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                      )
                    }
                  }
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
                SectionLabel("UPDATE & NOTICE CONFIG")
                SmallConfigField("Latest Version", cfgVersion) { cfgVersion = it }
                SmallConfigField("APK Download URL", cfgUrl) { cfgUrl = it }
                SmallConfigField("Optional Notice", cfgNotice) { cfgNotice = it }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent)
                    .clickable {
                      onUpdateAppConfig(cfgVersion, cfgUrl, cfgNotice) { ok ->
                        cfgStatus = if (ok) "Saved update config." else "Failed to save config."
                      }
                    }
                    .padding(vertical = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text("Save Config", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.onAccent)
                }
                cfgStatus?.let {
                  Text(text = it, fontSize = 12.5.sp, color = palette.accent)
                }
              }
            }
          }
        }
      }
    }
  }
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
    Text(text = label, fontSize = 12.5.sp, color = palette.inkMuted)
    Spacer(Modifier.size(12.dp))
    Text(
      text = value,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.ink,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun FunnelStat(label: String, value: String) {
  val palette = LocalEchoesPalette.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text = value, style = EchoesType.titleSerif.copy(fontSize = 19.sp), color = palette.ink)
    Text(text = label, fontSize = 11.sp, color = palette.inkMuted)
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
    Text(text = value, style = EchoesType.titleSerif.copy(fontSize = 20.sp), color = palette.ink)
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
