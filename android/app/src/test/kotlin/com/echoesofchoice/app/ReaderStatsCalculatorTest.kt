package com.echoesofchoice.app

import com.echoesofchoice.app.data.ReaderStatsCalculator
import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.NpcEntity
import com.echoesofchoice.app.domain.PacingModel
import com.echoesofchoice.app.domain.PocketItem
import com.echoesofchoice.app.domain.PocketItemType
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.domain.StoryRun
import com.echoesofchoice.app.domain.TurnRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReaderStatsCalculatorTest {
  private fun makeSnap(
    id: String,
    startMode: StartMode = StartMode.STORY_SHELF,
    stakesMode: StakesMode = StakesMode.STANDARD,
    storyLength: StoryLength = StoryLength.FULL,
    lifecycleState: RunLifecycleState = RunLifecycleState.ACTIVE,
    currentAct: Int = 1,
    scars: List<String> = emptyList(),
    pocketCount: Int = 0,
    npcCount: Int = 0,
  ): FullSaveSnapshot = FullSaveSnapshot(
    run = StoryRun(
      id = id,
      title = "Story $id",
      premise = "Premise",
      startMode = startMode,
      pacingModel = PacingModel.MILESTONE_BEATS,
      stakesMode = stakesMode,
      storyLength = storyLength,
      currentAct = currentAct,
      lifecycleState = lifecycleState,
    ),
    character = CharacterState(name = "Orim", scars = scars),
    npcs = (1..npcCount).map { idx ->
      NpcEntity(
        id = "npc_$idx",
        name = "NPC $idx",
        role = "Friend",
        voiceTag = "Warm",
        personalGoal = "Goal",
        hasMet = true,
      )
    },
    pocket = (1..pocketCount).map { idx ->
      PocketItem(id = "item_$idx", name = "Item $idx", type = PocketItemType.UNIQUE)
    },
    openThreads = emptyList(),
    actSummaries = emptyList(),
    notebook = emptyList(),
  )

  @Test
  fun excludesOrimGuideAndHas16Milestones() {
    val guideOnly = listOf(makeSnap("orim_guide"))
    val stats = ReaderStatsCalculator.compute(guideOnly, emptyMap())
    assertEquals(0, stats.storiesStarted)
    assertEquals(0, stats.storiesFinished)
    assertEquals(0, stats.pagesRead)
    assertEquals(16, stats.milestones.size)
    assertEquals(0, stats.unlockedCount)
    assertEquals(4, stats.milestones.count { it.isHidden })
  }

  @Test
  fun unlocksCustomActionsNightReaderAndCompletedMilestones() {
    val cal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 2)
      set(Calendar.MINUTE, 15)
    }
    val turns = mutableListOf(
      TurnRecord(
        id = "t0",
        actNumber = 1,
        sceneNumber = 1,
        proseText = "Opening",
        choices = listOf("Preset A", "Preset B"),
        createdAtMs = cal.timeInMillis,
      ),
    )
    for (i in 1..6) {
      turns += TurnRecord(
        id = "t$i",
        actNumber = 1,
        sceneNumber = 1,
        playerInput = "Custom action $i",
        proseText = "Response $i",
        choices = listOf("Preset A", "Preset B"),
      )
    }
    val snap = makeSnap(
      id = "run_1",
      startMode = StartMode.CUSTOM_TALE,
      stakesMode = StakesMode.UNFORGIVING,
      storyLength = StoryLength.EPIC,
      lifecycleState = RunLifecycleState.COMPLETED,
      currentAct = 2,
      scars = listOf("Chipped pride"),
      pocketCount = 3,
      npcCount = 6,
    )
    val stats = ReaderStatsCalculator.compute(listOf(snap), mapOf("run_1" to turns))
    assertEquals(1, stats.storiesStarted)
    assertEquals(1, stats.storiesFinished)
    assertEquals(7, stats.pagesRead)

    val byId = stats.milestones.associateBy { it.id }
    assertTrue(byId.getValue("first_ink").unlocked)
    assertTrue(byId.getValue("chapter_closer").unlocked)
    assertTrue(byId.getValue("the_last_page").unlocked)
    assertTrue(byId.getValue("own_spark").unlocked)
    assertTrue(byId.getValue("off_script").unlocked)
    assertTrue(byId.getValue("unforgiving_ink").unlocked)
    assertTrue(byId.getValue("epic_chronicler").unlocked)
    assertTrue(byId.getValue("circle_of_trust").unlocked)
    assertTrue(byId.getValue("collector").unlocked)
    assertTrue(byId.getValue("midnight_reader").unlocked)
    assertTrue(byId.getValue("against_the_grain").unlocked)
    assertFalse(byId.getValue("three_worlds").unlocked)
  }
}
