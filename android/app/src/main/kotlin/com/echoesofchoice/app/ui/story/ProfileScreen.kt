package com.echoesofchoice.app.ui.story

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.OpposedTrait
import com.echoesofchoice.app.domain.PocketItem
import com.echoesofchoice.app.ui.NumberVisibility
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import kotlin.math.abs

@Composable
fun ProfileScreen(
  snapshot: FullSaveSnapshot,
  numberVisibility: NumberVisibility,
  onUseItem: (PocketItem) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  val character = snapshot.character
  val hideNumbers = numberVisibility == NumberVisibility.KEEP_HIDDEN
  val metNpcs = snapshot.npcs.filter { it.hasMet }
  val hasCurrency = !character.currencyName.isNullOrBlank() && character.currencyBalance > 0
  val coreSkills = character.skills.filter { it.opposingSkill.isNullOrBlank() }
  val skillDescs = remember(snapshot.run.skillDescriptions, coreSkills) {
    val fallback = FeaturedBookCatalog.defaultSkillDescriptions(coreSkills.map { it.name })
    coreSkills.associate { s ->
      s.name to (snapshot.run.skillDescriptions[s.name]?.takeIf { it.isNotBlank() } ?: fallback[s.name].orEmpty())
    }
  }

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = You, 1 = World
  var expandedHelpSkill by remember { mutableStateOf<String?>(null) }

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
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Journal",
        style = EchoesType.titleSerif.copy(fontSize = 18.sp),
        color = palette.ink,
      )
    }

    // Minimal 2-Tab Strip: You | World
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp),
    ) {
      listOf("You", "World").forEachIndexed { idx, label ->
        val active = selectedTab == idx
        Column(
          modifier = Modifier
            .weight(1f)
            .clickable { selectedTab = idx }
            .padding(top = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) palette.ink else palette.inkMuted,
            modifier = Modifier.padding(bottom = 10.dp),
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(2.dp)
              .background(if (active) palette.accent else hairline),
          )
        }
      }
    }

    if (selectedTab == 0) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        // 1. Identity & Self-Impressions
        item {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = character.name,
              style = EchoesType.titleSerif.copy(fontSize = 24.sp),
              color = palette.ink,
            )
            if (character.pronouns.isNotBlank()) {
              Text(
                text = character.pronouns,
                fontSize = 13.5.sp,
                color = palette.inkMuted,
              )
            }
            if (character.reputationTags.isNotEmpty()) {
              Text(
                text = character.reputationTags.joinToString(" · "),
                fontSize = 13.sp,
                color = palette.accent,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
            if (character.selfImpressions.isNotEmpty()) {
              Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 6.dp),
              ) {
                character.selfImpressions.forEach { impression ->
                  Text(
                    text = impression,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    fontStyle = FontStyle.Italic,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }
        }

        // 2. Your Nature (always visible when story defines traits)
        if (character.traits.isNotEmpty()) {
          item {
            HorizontalDivider(color = hairline)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              SectionLabel("YOUR NATURE")
              character.traits.forEach { trait ->
                OpposedTraitRow(trait = trait, hideNumbers = hideNumbers)
              }
            }
          }
        }

        // 3. Condition Meters, Strains & Scars
        if (character.conditionMeters.isNotEmpty() || character.conditions.isNotEmpty() || character.scars.isNotEmpty()) {
          item {
            HorizontalDivider(color = hairline)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionLabel("CONDITION")
              character.conditionMeters.forEach { meter ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val displayLabel = if (meter.label.equals("Condition", ignoreCase = true)) {
                    "Health"
                  } else {
                    meter.label
                  }
                  Text(displayLabel, fontSize = 14.5.sp, color = palette.ink)
                  val statusLabel = if (hideNumbers) {
                    when {
                      meter.current <= 0 -> "Critical"
                      meter.current * 2 <= meter.max -> "Strained"
                      else -> "Steady"
                    }
                  } else {
                    "${meter.current} / ${meter.max}"
                  }
                  Text(
                    text = statusLabel,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (meter.current <= 1) palette.accent else palette.inkMuted,
                  )
                }
              }
              if (character.conditions.isNotEmpty()) {
                Text(
                  text = "Strains: ${character.conditions.joinToString(" · ")}",
                  fontSize = 13.5.sp,
                  color = palette.accent,
                )
              }
              if (character.scars.isNotEmpty()) {
                Text(
                  text = "Scars: ${character.scars.joinToString(" · ")}",
                  fontSize = 13.sp,
                  color = palette.inkMuted,
                )
              }
            }
          }
        }

        // 4. Core Strengths (with inline ? help)
        if (coreSkills.isNotEmpty()) {
          item {
            HorizontalDivider(color = hairline)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionLabel("STRENGTHS")
              coreSkills.forEach { skill ->
                val fraction = (skill.value.coerceIn(0, 100)) / 100f
                val tier = when {
                  skill.value >= 75 -> "Sharp"
                  skill.value >= 55 -> "Steady"
                  skill.value >= 30 -> "Capable"
                  skill.value > 0 -> "Learning"
                  else -> "Untested"
                }
                val isHelpOpen = expandedHelpSkill == skill.name
                val desc = skillDescs[skill.name].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = skill.name,
                        fontSize = 14.5.sp,
                        color = palette.ink,
                      )
                      if (desc.isNotBlank()) {
                        Box(
                          modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (isHelpOpen) palette.accent.copy(alpha = 0.2f) else palette.cardMuted)
                            .clickable { expandedHelpSkill = if (isHelpOpen) null else skill.name },
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = "?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isHelpOpen) palette.accent else palette.inkMuted,
                          )
                        }
                      }
                    }
                    Text(
                      text = if (hideNumbers) tier else "${skill.value}%",
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.accent,
                    )
                  }
                  if (!hideNumbers) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.ink.copy(alpha = 0.10f)),
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth(fraction)
                          .fillMaxHeight()
                          .clip(RoundedCornerShape(99.dp))
                          .background(palette.accent),
                      )
                    }
                  }
                  if (isHelpOpen && desc.isNotBlank()) {
                    Text(
                      text = desc,
                      fontSize = 12.5.sp,
                      lineHeight = 18.sp,
                      color = palette.inkMuted,
                    )
                  }
                }
              }
            }
          }
        }

        // 5. Carrying
        if (snapshot.pocket.isNotEmpty() || hasCurrency) {
          item {
            HorizontalDivider(color = hairline)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionLabel("CARRYING")
              if (hasCurrency) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(character.currencyName.orEmpty(), fontSize = 14.5.sp, color = palette.inkMuted)
                  Text(
                    "${character.currencyBalance}",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                  )
                }
              }
              snapshot.pocket.forEach { item ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val usesSuffix = item.usesRemaining?.let { " ($it left)" } ?: ""
                    Text(
                      text = "${item.name}$usesSuffix",
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Medium,
                      color = palette.ink,
                    )
                    if (item.description.isNotBlank()) {
                      Text(
                        text = item.description,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = palette.inkMuted,
                      )
                    }
                  }
                  Text(
                    text = "Use",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    modifier = Modifier
                      .clickable {
                        onUseItem(item)
                      }
                      .padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
                  )
                }
              }
            }
          }
        }

        item { Spacer(Modifier.height(16.dp)) }
      }
    } else {
      val hasNotes = snapshot.run.notesLabel.isNotBlank() && snapshot.notebook.isNotEmpty()
      val hasAnyWorldInfo = metNpcs.isNotEmpty() ||
        snapshot.run.activeClocks.isNotEmpty() ||
        snapshot.run.domains.isNotEmpty() ||
        snapshot.run.knownPlaces.isNotEmpty() ||
        hasNotes

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        if (!hasAnyWorldInfo) {
          item {
            Text(
              text = "Nothing logged out here yet — step into the story and see who and what you cross paths with.",
              fontSize = 14.5.sp,
              lineHeight = 22.sp,
              color = palette.inkMuted,
            )
          }
        }

        // 1. People You've Met (surface read only; zero warmth/trust integers or secrets)
        if (metNpcs.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              SectionLabel("PEOPLE YOU'VE MET")
              metNpcs.forEach { npc ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = npc.name,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.ink,
                      modifier = Modifier.weight(1f),
                    )
                    if (!npc.isAlive) {
                      Text(
                        text = "Gone",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkMuted,
                      )
                    }
                  }
                  if (npc.role.isNotBlank()) {
                    Text(
                      text = npc.role,
                      fontSize = 13.sp,
                      lineHeight = 18.sp,
                      color = palette.inkMuted,
                    )
                  }
                  if (npc.relationshipNote.isNotBlank()) {
                    val formattedNote = npc.relationshipNote.trim().replaceFirstChar { ch ->
                      if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                    }
                    Text(
                      text = formattedNote,
                      fontSize = 13.sp,
                      lineHeight = 18.sp,
                      fontStyle = FontStyle.Italic,
                      color = palette.ink.copy(alpha = 0.80f),
                    )
                  }
                }
              }
            }
          }
        }

        // 2. Upcoming Clocks
        if (snapshot.run.activeClocks.isNotEmpty()) {
          item {
            if (metNpcs.isNotEmpty()) {
              HorizontalDivider(color = hairline)
              Spacer(Modifier.height(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionLabel("UPCOMING CLOCKS")
              snapshot.run.activeClocks.forEach { clock ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = clock.label,
                    fontSize = 14.5.sp,
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                  )
                  val unitWord = if (clock.remaining == 1) clock.unit.removeSuffix("s") else clock.unit
                  val remainingText = if (clock.remaining <= 0) "Due now" else "${clock.remaining} $unitWord left"
                  Text(
                    text = remainingText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (clock.remaining <= 2) palette.accent else palette.inkMuted,
                  )
                }
              }
            }
          }
        }

        // 3. Holdings & Command
        if (snapshot.run.domains.isNotEmpty()) {
          item {
            if (metNpcs.isNotEmpty() || snapshot.run.activeClocks.isNotEmpty()) {
              HorizontalDivider(color = hairline)
              Spacer(Modifier.height(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionLabel("HOLDINGS & COMMAND")
              snapshot.run.domains.forEach { domain ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = domain.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                  )
                  val parts = buildList {
                    if (domain.forceCount > 0) add("${domain.forceCount} ${domain.forceLabel}")
                    add("${domain.treasury} ${domain.currencyLabel}")
                    if (domain.moraleLabel.isNotBlank()) add(domain.moraleLabel)
                  }
                  Text(
                    text = parts.joinToString(" · "),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.inkMuted,
                  )
                  if (domain.alerts.isNotEmpty()) {
                    Text(
                      text = domain.alerts.joinToString(" · "),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Medium,
                      color = palette.accent,
                    )
                  }
                }
              }
            }
          }
        }

        // 4. Non-clickable Places You Know
        if (snapshot.run.knownPlaces.isNotEmpty()) {
          item {
            if (metNpcs.isNotEmpty() || snapshot.run.activeClocks.isNotEmpty() || snapshot.run.domains.isNotEmpty()) {
              HorizontalDivider(color = hairline)
              Spacer(Modifier.height(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionLabel("PLACES YOU KNOW")
              val primaryLoc = snapshot.run.currentLocation
                .substringBefore("—")
                .substringBefore("-")
                .trim()
                .lowercase()
              snapshot.run.knownPlaces.forEachIndexed { index, place ->
                if (index > 0) {
                  HorizontalDivider(color = hairline.copy(alpha = 0.6f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  val pName = place.name.trim().lowercase()
                  val isCurrentLocation = if (primaryLoc.isNotBlank()) {
                    pName == primaryLoc || primaryLoc.startsWith(pName) || pName.startsWith(primaryLoc)
                  } else {
                    place.travelEffort.equals("Here now", ignoreCase = true)
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = place.name,
                      fontSize = 14.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.ink,
                      modifier = Modifier.weight(1f),
                    )
                    if (isCurrentLocation) {
                      Text(
                        text = "Here now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                      )
                    }
                  }
                  if (place.travelEffort.isNotBlank() && !isCurrentLocation && !place.travelEffort.equals("Here now", ignoreCase = true)) {
                    Text(
                      text = place.travelEffort,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Medium,
                      color = palette.inkMuted,
                    )
                  }
                  val summaryLine = listOf(place.fixedLandmarks, place.currentState)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                  if (summaryLine.isNotBlank()) {
                    Text(
                      text = summaryLine,
                      fontSize = 13.sp,
                      lineHeight = 18.sp,
                      color = palette.inkMuted,
                    )
                  }
                }
              }
            }
          }
        }

        // 5. Era-adapted Notes
        if (hasNotes) {
          item {
            if (metNpcs.isNotEmpty() ||
              snapshot.run.activeClocks.isNotEmpty() ||
              snapshot.run.domains.isNotEmpty() ||
              snapshot.run.knownPlaces.isNotEmpty()
            ) {
              HorizontalDivider(color = hairline)
              Spacer(Modifier.height(18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              SectionLabel(snapshot.run.notesLabel.uppercase())
              snapshot.notebook.forEach { entry ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = entry.title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink,
                  )
                  Text(
                    text = entry.content,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }
        }

        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun OpposedTraitRow(
  trait: OpposedTrait,
  hideNumbers: Boolean,
) {
  val palette = LocalEchoesPalette.current
  val rightVal = trait.value.coerceIn(0, 100)
  val leftVal = 100 - rightVal
  val isBalanced = rightVal == 50
  val isRight = rightVal > 50
  val dominantSide = if (isRight) trait.right else trait.left
  val dominantPct = if (isRight) rightVal else leftVal
  val qualifier = if (dominantPct >= 70) "Strongly" else "Leaning"
  val centerLabel = when {
    isBalanced -> "Balanced"
    hideNumbers -> "$qualifier $dominantSide"
    else -> "$dominantPct% $dominantSide"
  }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = trait.left,
        fontSize = 13.5.sp,
        fontWeight = if (!isBalanced && !isRight) FontWeight.SemiBold else FontWeight.Normal,
        color = if (!isBalanced && !isRight) palette.ink else palette.inkMuted,
      )
      Text(
        text = centerLabel,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (isBalanced) palette.inkMuted else palette.accent,
      )
      Text(
        text = trait.right,
        fontSize = 13.5.sp,
        fontWeight = if (!isBalanced && isRight) FontWeight.SemiBold else FontWeight.Normal,
        color = if (!isBalanced && isRight) palette.ink else palette.inkMuted,
      )
    }
    if (!hideNumbers) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
          .clip(RoundedCornerShape(99.dp))
          .background(palette.ink.copy(alpha = 0.10f)),
      ) {
        if (leftVal > 0) {
          Box(
            modifier = Modifier
              .weight(leftVal.toFloat())
              .fillMaxHeight()
              .background(if (!isBalanced && !isRight) palette.accent else palette.ink.copy(alpha = 0.14f)),
          )
        }
        if (rightVal > 0) {
          Box(
            modifier = Modifier
              .weight(rightVal.toFloat())
              .fillMaxHeight()
              .background(if (!isBalanced && isRight) palette.accent else palette.ink.copy(alpha = 0.14f)),
          )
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
    letterSpacing = 0.8.sp,
    color = palette.inkMuted,
  )
}
