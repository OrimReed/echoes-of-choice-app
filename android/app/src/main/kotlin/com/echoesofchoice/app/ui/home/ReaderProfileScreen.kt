package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ai.InkwellStatus
import com.echoesofchoice.app.data.MilestoneGroup
import com.echoesofchoice.app.data.ReaderMilestone
import com.echoesofchoice.app.data.ReaderStats
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun ReaderProfileScreen(
  signedInEmail: String?,
  inkwellStatus: InkwellStatus?,
  stats: ReaderStats,
  isDevUser: Boolean = false,
  onOpenDevDashboard: () -> Unit = {},
  onSignIn: () -> Unit,
  onSignOut: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  var selectedTab by remember { mutableIntStateOf(0) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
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
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Profile",
        style = EchoesType.titleSerif.copy(fontSize = 20.sp),
        color = palette.ink,
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
    ) {
      listOf("Overview", "Milestones").forEachIndexed { index, label ->
        val selected = selectedTab == index
        Column(
          modifier = Modifier
            .weight(1f)
            .clickable { selectedTab = index },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) palette.ink else palette.inkMuted,
            modifier = Modifier.padding(vertical = 10.dp),
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(if (selected) 2.dp else 1.dp)
              .background(if (selected) palette.accent else hairline),
          )
        }
      }
    }

    if (selectedTab == 0) {
      OverviewTab(
        signedInEmail = signedInEmail,
        inkwellStatus = inkwellStatus,
        stats = stats,
        isDevUser = isDevUser,
        onOpenDevDashboard = onOpenDevDashboard,
        onSignIn = onSignIn,
        onSignOut = onSignOut,
      )
    } else {
      MilestonesTab(stats = stats)
    }
  }
}

@Composable
private fun OverviewTab(
  signedInEmail: String?,
  inkwellStatus: InkwellStatus?,
  stats: ReaderStats,
  isDevUser: Boolean,
  onOpenDevDashboard: () -> Unit,
  onSignIn: () -> Unit,
  onSignOut: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)

  val badgeText = inkwellStatus?.badgeLabel?.takeIf { it.isNotBlank() } ?: "Reader"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .clipToBounds()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 22.dp),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = "ACCOUNT",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
        color = palette.inkMuted,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (signedInEmail != null) "Signed In" else "Not Signed In",
              fontSize = 16.sp,
              fontWeight = FontWeight.Medium,
              color = palette.ink,
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                  if (badgeText == "Reader") palette.cardMuted else palette.accent.copy(alpha = 0.14f),
                )
                .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
              Text(
                text = badgeText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (badgeText == "Reader") palette.inkMuted else palette.accent,
              )
            }
          }
          Text(
            text = signedInEmail ?: "Sign in to sync your stories across devices.",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
          )
        }

        Text(
          text = if (signedInEmail != null) "Sign Out" else "Sign In",
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
          color = palette.accent,
          modifier = Modifier
            .clickable { if (signedInEmail != null) onSignOut() else onSignIn() }
            .padding(vertical = 4.dp, horizontal = 4.dp),
        )
      }
      if (isDevUser) {
        HorizontalDivider(color = hairline)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDevDashboard)
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Dev Dashboard",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.ink,
          )
          Text(
            text = "Open ›",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = palette.accent,
          )
        }
      }
      HorizontalDivider(color = hairline)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = "INKWELL",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
        color = palette.inkMuted,
      )
      val pct = (inkwellStatus?.inkPercent ?: 100).coerceIn(0, 100)
      val statusWord = when {
        pct >= 75 -> "Full"
        pct >= 35 -> "Steady"
        pct > 0 -> "Running low"
        else -> "Resting"
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = statusWord,
          fontSize = 16.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
        )
        Text(
          text = "$pct%",
          fontSize = 13.5.sp,
          color = palette.inkMuted,
        )
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(palette.ink.copy(alpha = 0.12f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
            .clip(RoundedCornerShape(999.dp))
            .background(palette.accent),
        )
      }
      if (pct == 0 && (inkwellStatus?.retryAfterMinutes ?: 0) > 0) {
        Text(
          text = "Fresh ink returns in about ${inkwellStatus?.retryAfterMinutes} min.",
          fontSize = 13.sp,
          color = palette.inkMuted,
        )
      }
      HorizontalDivider(color = hairline)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "READING RECORD",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
        color = palette.inkMuted,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        RecordStatColumn(value = stats.storiesStarted.toString(), label = "Started", modifier = Modifier.weight(1f))
        RecordStatColumn(value = stats.storiesFinished.toString(), label = "Finished", modifier = Modifier.weight(1f))
        RecordStatColumn(value = stats.pagesRead.toString(), label = "Pages Read", modifier = Modifier.weight(1f))
      }
      HorizontalDivider(color = hairline)
    }
  }
}

@Composable
private fun RecordStatColumn(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalEchoesPalette.current
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = value,
      style = EchoesType.titleSerif.copy(fontSize = 24.sp),
      color = palette.ink,
    )
    Text(
      text = label,
      fontSize = 12.5.sp,
      color = palette.inkMuted,
    )
  }
}

@Composable
private fun MilestonesTab(stats: ReaderStats) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val grouped = remember(stats) {
    MilestoneGroup.entries.map { group ->
      group to stats.milestones.filter { it.group == group }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .clipToBounds(),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "${stats.unlockedCount} of ${stats.milestones.size} unlocked",
        fontSize = 13.5.sp,
        color = palette.inkMuted,
      )
    }

    grouped.forEach { (group, itemsInGroup) ->
      item(key = "header_${group.name}") {
        Spacer(Modifier.height(4.dp))
        Text(
          text = group.title,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 1.1.sp,
          color = palette.inkMuted,
        )
      }

      items(itemsInGroup, key = { it.id }) { milestone ->
        MilestoneRow(milestone = milestone)
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = hairline)
      }
    }
  }
}

@Composable
private fun MilestoneRow(milestone: ReaderMilestone) {
  val palette = LocalEchoesPalette.current
  val masked = milestone.isHidden && !milestone.unlocked
  val displayTitle = if (masked) "Hidden Echo" else milestone.title
  val displayDescription = if (masked) "Keep reading to uncover this milestone." else milestone.description

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .padding(top = 6.dp)
        .size(8.dp)
        .clip(CircleShape)
        .background(
          if (milestone.unlocked) palette.accent else palette.inkMuted.copy(alpha = 0.25f),
        ),
    )
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = displayTitle,
          fontSize = 15.5.sp,
          fontWeight = if (milestone.unlocked) FontWeight.SemiBold else FontWeight.Medium,
          color = if (milestone.unlocked) palette.ink else palette.inkMuted,
        )
        if (milestone.unlocked) {
          Text(
            text = "Unlocked",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.accent,
          )
        }
      }
      Text(
        text = displayDescription,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = palette.inkMuted,
      )
    }
  }
}
