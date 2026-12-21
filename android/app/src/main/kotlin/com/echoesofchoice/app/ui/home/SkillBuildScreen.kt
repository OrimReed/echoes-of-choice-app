package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import kotlin.random.Random

private const val SKILL_FLOOR = 0
private const val SKILL_CAP = 30
private const val SKILL_POOL = 60
private const val SKILL_STEP = 5

@Composable
fun SkillBuildScreen(
  storyTitle: String,
  skillNames: List<String>,
  recommendedPoints: Map<String, Int>,
  skillDescriptions: Map<String, String> = emptyMap(),
  isSubmitting: Boolean = false,
  errorMessage: String? = null,
  onBeginStory: (Map<String, Int>) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(enabled = !isSubmitting, onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val skills = remember(skillNames) { skillNames.ifEmpty { listOf("Observation", "Persuasion", "Composure", "Grit") } }
  val descriptions = remember(skills, skillDescriptions) {
    val fallback = FeaturedBookCatalog.defaultSkillDescriptions(skills)
    skills.associateWith { name -> skillDescriptions[name]?.takeIf { it.isNotBlank() } ?: fallback[name].orEmpty() }
  }

  fun buildPreset(): Map<String, Int> {
    val map = skills.associateWith { SKILL_FLOOR }.toMutableMap()
    var left = SKILL_POOL
    for (name in skills) {
      val add = ((recommendedPoints[name] ?: 0) * 2).coerceAtMost(left).coerceAtMost(SKILL_CAP - SKILL_FLOOR)
      map[name] = SKILL_FLOOR + add
      left -= add
    }
    var idx = 0
    while (left >= SKILL_STEP && idx < skills.size * 8) {
      val s = skills[idx % skills.size]
      val cur = map[s] ?: SKILL_FLOOR
      if (cur + SKILL_STEP <= SKILL_CAP) {
        map[s] = cur + SKILL_STEP
        left -= SKILL_STEP
      }
      idx++
    }
    return map
  }

  var allocation by remember(storyTitle, skills) { mutableStateOf(skills.associateWith { SKILL_FLOOR }) }
  var expandedHelpSkill by remember { mutableStateOf<String?>(null) }
  var showUnspentWarning by remember { mutableStateOf(false) }

  val spent = allocation.values.sumOf { (it - SKILL_FLOOR).coerceAtLeast(0) }
  val remaining = (SKILL_POOL - spent).coerceAtLeast(0)

  fun randomizeBuild() {
    val map = skills.associateWith { SKILL_FLOOR }.toMutableMap()
    var left = SKILL_POOL
    while (left >= SKILL_STEP) {
      val candidates = skills.filter { (map[it] ?: SKILL_FLOOR) + SKILL_STEP <= SKILL_CAP }
      if (candidates.isEmpty()) break
      val pick = candidates[Random.nextInt(candidates.size)]
      map[pick] = (map[pick] ?: SKILL_FLOOR) + SKILL_STEP
      left -= SKILL_STEP
    }
    allocation = map
  }

  fun resetBuild() {
    allocation = skills.associateWith { SKILL_FLOOR }
  }

  fun tierLabel(value: Int): String = when {
    value <= 0 -> "Untrained"
    value < 20 -> "Learning"
    value < 35 -> "Trained"
    else -> "Sharp"
  }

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
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted.copy(alpha = if (isSubmitting) 0.4f else 1f),
        modifier = Modifier
          .clickable(enabled = !isSubmitting, onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "YOUR EDGE",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = palette.accent,
      )
    }

    HorizontalDivider(color = hairline)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Shape your strengths",
          style = EchoesType.titleSerif.copy(fontSize = 23.sp),
          color = palette.ink,
        )
        Text(
          text = "Every skill starts at 0%. Place $SKILL_POOL points across your strengths (up to $SKILL_CAP% to start), or tap Auto-Fill.",
          fontSize = 13.5.sp,
          lineHeight = 19.sp,
          color = palette.inkMuted,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (remaining > 0) "$remaining pts left" else "All points placed",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (remaining > 0) palette.accent else palette.inkMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = "Reset",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted,
            modifier = Modifier.clickable { resetBuild() },
          )
          Text(
            text = "Auto-Fill",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkMuted,
            modifier = Modifier.clickable { allocation = buildPreset() },
          )
          Text(
            text = "Randomize",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier.clickable { randomizeBuild() },
          )
        }
      }

      HorizontalDivider(color = hairline)

      skills.forEach { name ->
        val value = allocation[name] ?: SKILL_FLOOR
        val canMinus = value - SKILL_STEP >= SKILL_FLOOR
        val canPlus = remaining >= SKILL_STEP && value + SKILL_STEP <= SKILL_CAP
        val isHelpOpen = expandedHelpSkill == name

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = name,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.ink,
                )
                Box(
                  modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (isHelpOpen) palette.accent.copy(alpha = 0.2f) else palette.cardMuted)
                    .clickable { expandedHelpSkill = if (isHelpOpen) null else name },
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "?",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isHelpOpen) palette.accent else palette.inkMuted,
                  )
                }
              }
              Text(
                text = "$value% · ${tierLabel(value)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (value > 0) palette.accent else palette.inkMuted,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (canMinus) palette.cardMuted else palette.cardMuted.copy(alpha = 0.45f))
                  .clickable(enabled = canMinus) {
                    allocation = allocation.toMutableMap().apply { put(name, value - SKILL_STEP) }
                  },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "−",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (canMinus) palette.ink else palette.inkMuted.copy(alpha = 0.4f),
                )
              }
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (canPlus) palette.accent else palette.cardMuted.copy(alpha = 0.45f))
                  .clickable(enabled = canPlus) {
                    allocation = allocation.toMutableMap().apply { put(name, value + SKILL_STEP) }
                  },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "+",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (canPlus) palette.card else palette.inkMuted.copy(alpha = 0.4f),
                )
              }
            }
          }

          if (isHelpOpen) {
            Text(
              text = descriptions[name].orEmpty(),
              fontSize = 12.5.sp,
              lineHeight = 18.sp,
              color = palette.inkMuted,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }
        }
        HorizontalDivider(color = hairline)
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          fontSize = 13.5.sp,
          lineHeight = 19.sp,
          color = palette.accent,
        )
      }
      Button(
        onClick = {
          if (remaining > 0) showUnspentWarning = true else onBeginStory(allocation)
        },
        enabled = !isSubmitting,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = palette.card,
            strokeWidth = 2.dp,
          )
        } else {
          Text(
            text = "Step Inside",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.card,
          )
        }
      }
    }
  }

  if (showUnspentWarning) {
    AlertDialog(
      onDismissRequest = { showUnspentWarning = false },
      containerColor = palette.card,
      title = {
        Text("Unplaced skill points", style = EchoesType.titleSerif.copy(fontSize = 20.sp), color = palette.ink)
      },
      text = {
        Text(
          "You still have $remaining% left to place. Start the story without placing them?",
          fontSize = 14.5.sp,
          lineHeight = 21.sp,
          color = palette.inkMuted,
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showUnspentWarning = false
          onBeginStory(allocation)
        }) {
          Text("Start Anyway", color = palette.inkMuted, fontWeight = FontWeight.Medium)
        }
      },
      dismissButton = {
        TextButton(onClick = { showUnspentWarning = false }) {
          Text("Place Points", color = palette.accent, fontWeight = FontWeight.SemiBold)
        }
      },
    )
  }
}
