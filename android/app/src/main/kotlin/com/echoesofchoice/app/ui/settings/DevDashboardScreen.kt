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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ai.DevDashboardData
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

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

  var testerEmail by remember { mutableStateOf("") }
  var testerStatus by remember { mutableStateOf<String?>(null) }

  var cfgVersion by remember(data?.appConfig?.latestVersion) {
    mutableStateOf(data?.appConfig?.latestVersion ?: "7.2.0")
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
      }
    } else if (data != null) {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        // 1. Live Pulse
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("ACTIVITY & FUNNEL")
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StatTile("Active Today", "${data.activeUsersToday}", "${data.activeUsers7d} in 7d", Modifier.weight(1f))
              StatTile("Pages Today", "${data.turnsToday}", "${data.turns7d} in 7d", Modifier.weight(1f))
              StatTile("Accounts", "${data.totalUsers}", "${data.customToday} custom today", Modifier.weight(1f))
            }
            Text(
              text = "Stories: ${data.totalStories} started · ${data.reachedCh2} reached Ch. 2 · ${data.completedStories} finished",
              fontSize = 13.sp,
              color = palette.inkMuted,
            )
            if (data.topBooks.isNotEmpty()) {
              Text(
                text = "Popular: ${data.topBooks.joinToString(" · ") { "${it.title} (${it.count})" }}",
                fontSize = 12.5.sp,
                color = palette.inkMuted,
              )
            }
            if (data.genreDemand.isNotEmpty()) {
              Text(
                text = "Genre Demand: ${data.genreDemand.joinToString(" · ") { "${it.genre} (${it.count})" }}",
                fontSize = 12.5.sp,
                color = palette.inkMuted,
              )
            }
            if (data.ageBreakdown.isNotEmpty()) {
              val u13 = data.ageBreakdown["UNDER_13"] ?: 0
              val t13 = data.ageBreakdown["TEEN_13_17"] ?: 0
              val a18 = data.ageBreakdown["ADULT_18_PLUS"] ?: 0
              Text(
                text = "Reader Ages: 18+ ($a18) · 13–17 ($t13) · <13 ($u13)",
                fontSize = 12.5.sp,
                color = palette.inkMuted,
              )
            }
          }
        }

        item { HorizontalDivider(color = hairline) }

        // 2. Gemini Key Health
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Text(
              text = data.keys.joinToString("  |  ") { k ->
                "#${k.id} ${if (k.isHealthy) "OK" else "REST"} (${k.successes}✓/${k.failures}✗)"
              },
              fontSize = 12.sp,
              lineHeight = 18.sp,
              color = palette.inkMuted,
            )
          }
        }

        item { HorizontalDivider(color = hairline) }

        // 3. Crashes & Non-Fatal Errors
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SectionLabel("CRASHES & ERRORS (${data.crashes.size})")
            if (data.crashes.isNotEmpty()) {
              Text(
                text = "Clear All",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                modifier = Modifier.clickable { onResolveCrash(null, true) },
              )
            }
          }
        }

        if (data.crashes.isEmpty()) {
          item {
            Text("No open crashes or errors.", fontSize = 13.5.sp, color = palette.inkMuted)
          }
        } else {
          items(data.crashes, key = { "crash_${it.id}" }) { c ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(10.dp))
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
            }
          }
        }

        item { HorizontalDivider(color = hairline) }

        // 4. Tester Feedback & Page Flags
        item {
          SectionLabel("FEEDBACK & PAGE FLAGS (${data.feedback.size})")
        }

        if (data.feedback.isEmpty()) {
          item {
            Text("No open feedback or flagged pages.", fontSize = 13.5.sp, color = palette.inkMuted)
          }
        } else {
          items(data.feedback, key = { "fb_${it.id}" }) { fb ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(10.dp))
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
        }

        item { HorizontalDivider(color = hairline) }

        // 5. Manage Beta / Paid Testers
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("MANAGE TESTERS & TIERS")
            BasicTextField(
              value = testerEmail,
              onValueChange = { testerEmail = it },
              singleLine = true,
              textStyle = TextStyle(fontSize = 14.5.sp, color = palette.ink),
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
                .background(palette.card)
                .border(1.dp, hairline, RoundedCornerShape(10.dp))
                .padding(12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("BETA" to "Beta", "PAID" to "Paid", "FREE" to "Free", "REVOKE" to "Remove").forEach { (role, label) ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.cardMuted)
                    .clickable {
                      onManageTester(testerEmail, role) { ok, err ->
                        testerStatus = if (ok) "Updated $testerEmail ($label)" else err
                        if (ok) testerEmail = ""
                      }
                    }
                    .padding(vertical = 9.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.ink)
                }
              }
            }
            testerStatus?.let {
              Text(text = it, fontSize = 12.5.sp, color = palette.accent)
            }
            if (data.testers.isNotEmpty()) {
              Text(
                text = data.testers.joinToString("\n") { "${it.email} — ${it.badgeLabel}" },
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = palette.inkMuted,
              )
            }
          }
        }

        item { HorizontalDivider(color = hairline) }

        // 6. Live Update & Notice Config
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Spacer(Modifier.height(12.dp))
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
    fontSize = 11.5.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.9.sp,
    color = palette.inkMuted,
  )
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
        .background(palette.card)
        .border(1.dp, palette.ink.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
        .padding(10.dp),
    )
  }
}
