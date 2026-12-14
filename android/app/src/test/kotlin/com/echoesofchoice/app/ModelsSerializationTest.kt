package com.echoesofchoice.app

import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.ClockSummary
import com.echoesofchoice.app.domain.DomainHeadline
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.OpposedTrait
import com.echoesofchoice.app.domain.PacingModel
import com.echoesofchoice.app.domain.PlaceSummary
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.SkillEntry
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.domain.StoryRun
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsSerializationTest {
  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  @Test
  fun snapshotRoundTripPreservesFairmathDefaultsAndV7WorldFields() {
    val snapshot = FullSaveSnapshot(
      run = StoryRun(
        id = "run_1",
        title = "Iron and Silver",
        premise = "Mercenary chronicle in the Border Marches.",
        startMode = StartMode.STORY_SHELF,
        pacingModel = PacingModel.EPISODIC,
        stakesMode = com.echoesofchoice.app.domain.StakesMode.STANDARD,
        storyLength = StoryLength.EPIC,
        knownPlaces = listOf(
          PlaceSummary(name = "Korsen Ridge", travelEffort = "1 day", fixedLandmarks = "Stone garrison at the fork", currentState = "Held"),
        ),
        activeClocks = listOf(
          ClockSummary(id = "winter_pass", label = "Snow closes the pass", remaining = 4, unit = "days"),
        ),
        domains = listOf(
          DomainHeadline(
            id = "mercenary_company",
            name = "Silverfang Company",
            currencyLabel = "Silver",
            treasury = 420,
            forceLabel = "Swords",
            forceCount = 18,
            morale = 68,
            moraleLabel = "Steady",
          ),
        ),
        epilogueProse = "Years later, the ridge banners still bear the Silverfang mark.",
        sagaBookNumber = 2,
      ),
      character = CharacterState(
        name = "Oscar",
        skills = listOf(SkillEntry("Leadership"), SkillEntry("Tactics")),
        traits = listOf(OpposedTrait("Merciful", "Ruthless", 68)),
        selfImpressions = listOf("You keep your cool when knives come out."),
      ),
      npcs = emptyList(),
      pocket = emptyList(),
      openThreads = emptyList(),
      actSummaries = emptyList(),
      notebook = emptyList(),
    )

    val encoded = json.encodeToString(snapshot)
    val decoded = json.decodeFromString<FullSaveSnapshot>(encoded)

    assertEquals("Oscar", decoded.character.name)
    assertEquals(4, decoded.character.bodyBoxes)
    assertEquals(4, decoded.character.nerveBoxes)
    assertEquals(StoryLength.EPIC, decoded.run.storyLength)
    assertEquals(1, decoded.run.knownPlaces.size)
    assertEquals("Korsen Ridge", decoded.run.knownPlaces.first().name)
    assertEquals(4, decoded.run.activeClocks.first().remaining)
    assertEquals("Silverfang Company", decoded.run.domains.first().name)
    assertEquals(420, decoded.run.domains.first().treasury)
    assertEquals(2, decoded.run.sagaBookNumber)
    assertTrue(decoded.character.skills.all { it.value == 22 })
    assertEquals(1, decoded.character.traits.size)
    assertEquals("Ruthless", decoded.character.traits.first().right)
    assertEquals(68, decoded.character.traits.first().value)
    assertEquals(listOf("You keep your cool when knives come out."), decoded.character.selfImpressions)
  }

  @Test
  fun finalePendingAndLegacySnapshotDefaultsDeserializeCleanly() {
    val snap = FullSaveSnapshot(
      run = StoryRun(
        id = "run_2",
        title = "Legacy Run",
        premise = "Premise",
        startMode = StartMode.CUSTOM_TALE,
        pacingModel = PacingModel.PLAYER_PACED,
        stakesMode = com.echoesofchoice.app.domain.StakesMode.STANDARD,
        lifecycleState = RunLifecycleState.FINALE_PENDING,
      ),
      character = CharacterState(name = "Oscar"),
      npcs = emptyList(),
      pocket = emptyList(),
      openThreads = emptyList(),
      actSummaries = emptyList(),
      notebook = emptyList(),
    )
    val encoded = json.encodeToString(snap)
    val decoded = json.decodeFromString<FullSaveSnapshot>(encoded)
    assertEquals(RunLifecycleState.FINALE_PENDING, decoded.run.lifecycleState)
    assertFalse(decoded.run.pendingChapterAdvance)

    val withoutNewField = encoded
      .replace(",\"pendingChapterAdvance\":false", "")
      .replace(",\"sagaBookNumber\":1", "")
      .replace(",\"epilogueProse\":\"\"", "")
      .replace(",\"traits\":[]", "")
      .replace(",\"selfImpressions\":[]", "")
    val legacyDecoded = json.decodeFromString<FullSaveSnapshot>(withoutNewField)
    assertFalse(legacyDecoded.run.pendingChapterAdvance)
    assertEquals(1, legacyDecoded.run.sagaBookNumber)
    assertEquals("", legacyDecoded.run.epilogueProse)
    assertTrue(legacyDecoded.character.traits.isEmpty())
    assertTrue(legacyDecoded.character.selfImpressions.isEmpty())
  }
}
