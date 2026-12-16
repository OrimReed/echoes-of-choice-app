package com.echoesofchoice.app.engine

import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.ConditionMeter
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.HubActionItem
import com.echoesofchoice.app.domain.HubActionType
import com.echoesofchoice.app.domain.HubMilestone
import com.echoesofchoice.app.domain.HubMode
import com.echoesofchoice.app.domain.HubNode
import com.echoesofchoice.app.domain.HubState
import com.echoesofchoice.app.domain.PacingModel
import com.echoesofchoice.app.domain.PocketItem
import com.echoesofchoice.app.domain.PocketItemType
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HubEngineTest {

  private fun sampleSnapshot(
    timeRemaining: Int = 20,
    silver: Int = 40,
    pocket: List<PocketItem> = emptyList(),
  ): FullSaveSnapshot {
    val hub = HubState(
      hubId = "tourney_prep",
      mode = HubMode.CHAPTER,
      title = "The Realm",
      timeRemaining = timeRemaining,
      timeMax = 20,
      timeUnit = "Days",
      currencyName = "Silver",
      workEarnedCount = 0,
      workCap = 2,
      periodicIntervalDays = 5,
      lastPeriodicTickTime = timeRemaining,
      periodicIncome = 15,
      periodicSummary = "Town taxes",
      currentNodeId = "keep",
      exitLabel = "Ride for Tournament",
      pocketLimit = 2,
      nodes = listOf(
        HubNode(
          id = "keep",
          parentId = null,
          tag = "HOME BASE",
          title = "Oakridge Keep",
          isHomeBase = true,
          actions = listOf(
            HubActionItem(
              id = "go_port",
              type = HubActionType.MOVE,
              label = "Ride to Port Brine",
              targetNodeId = "port",
              timeCost = 5,
              roadEventChance = 0.25f,
            ),
            HubActionItem(
              id = "work_patrol",
              type = HubActionType.WORK,
              label = "Escort merchant caravan",
              rewardCurrency = 10,
              timeCost = 1,
            ),
            HubActionItem(
              id = "rest_keep",
              type = HubActionType.REST,
              label = "Rest in your quarters",
              timeCost = 1,
              healthDelta = 2,
            ),
          ),
        ),
        HubNode(
          id = "port",
          parentId = "keep",
          tag = "PORT BRINE",
          title = "Port Brine",
          isHomeBase = false,
          actions = listOf(
            HubActionItem(
              id = "go_smithy",
              type = HubActionType.MOVE,
              label = "Ironwright's Smithy",
              targetNodeId = "smithy",
              timeCost = 0,
            ),
            HubActionItem(
              id = "go_home",
              type = HubActionType.MOVE,
              label = "Return to Oakridge Keep",
              targetNodeId = "keep",
              timeCost = 5,
            ),
          ),
        ),
        HubNode(
          id = "smithy",
          parentId = "port",
          tag = "SHOP",
          title = "Ironwright's Smithy",
          isHomeBase = false,
          actions = listOf(
            HubActionItem(
              id = "buy_sword",
              type = HubActionType.STOCK,
              label = "Tempered Longsword",
              price = 30,
            ),
            HubActionItem(
              id = "buy_shield",
              type = HubActionType.STOCK,
              label = "Kite Shield",
              price = 10,
            ),
          ),
        ),
      ),
      milestones = listOf(
        HubMilestone(
          id = "m1",
          triggerAtTimeRemaining = 15,
          title = "Herald Arrives",
          promptContext = "A herald announces the lists.",
        ),
      ),
    )

    return FullSaveSnapshot(
      run = StoryRun(
        id = "run_1",
        title = "The Squire's Oath",
        premise = "Medieval tourney",
        startMode = StartMode.STORY_SHELF,
        pacingModel = PacingModel.MILESTONE_BEATS,
        stakesMode = StakesMode.STANDARD,
        activeHub = hub,
      ),
      character = CharacterState(
        name = "Orim",
        pronouns = "He/Him",
        currencyName = "Silver",
        currencyBalance = silver,
        conditions = listOf("Bruised ribs"),
        conditionMeters = listOf(ConditionMeter(id = "health", label = "Health", current = 2, max = 4)),
      ),
      npcs = emptyList(),
      pocket = pocket,
      openThreads = emptyList(),
      actSummaries = emptyList(),
      notebook = emptyList(),
    )
  }

  @Test
  fun moveAndGoBackFollowsParentTreeAndTriggersTicks() {
    val start = sampleSnapshot(timeRemaining = 20, silver = 40)
    // Move to Port Brine with high roadRoll so no road encounter interrupts
    val moved = HubEngine.triggerAction(start, "go_port", roadRoll = 0.9f) as HubOutcome.Updated
    assertEquals("port", moved.snapshot.run.activeHub?.currentNodeId)
    assertEquals(15, moved.snapshot.run.activeHub?.timeRemaining)
    // 5 days elapsed -> periodic income (+15) AND milestone (15 remaining) triggered
    assertEquals(55, moved.snapshot.character.currencyBalance)
    assertTrue(moved.snapshot.run.activeHub?.milestones?.first()?.triggered == true)
    assertFalse(HubEngine.canExitHubHere(moved.snapshot.run.activeHub!!))

    // Enter smithy (0 days)
    val inSmithy = HubEngine.triggerAction(moved.snapshot, "go_smithy") as HubOutcome.Updated
    assertEquals("smithy", inSmithy.snapshot.run.activeHub?.currentNodeId)

    // Back from smithy -> port -> keep
    val backToPort = HubEngine.goBack(inSmithy.snapshot) as HubOutcome.Updated
    assertEquals("port", backToPort.snapshot.run.activeHub?.currentNodeId)
    val backToKeep = HubEngine.goBack(backToPort.snapshot) as HubOutcome.Updated
    assertEquals("keep", backToKeep.snapshot.run.activeHub?.currentNodeId)
    assertTrue(HubEngine.canExitHubHere(backToKeep.snapshot.run.activeHub!!))
  }

  @Test
  fun stockPurchaseMarksSoldOutAndRespectsPocketCap() {
    val start = sampleSnapshot(silver = 100)
    val inPort = HubEngine.triggerAction(start, "go_port", roadRoll = 0.9f) as HubOutcome.Updated
    val inSmithy = HubEngine.triggerAction(inPort.snapshot, "go_smithy") as HubOutcome.Updated

    val boughtSword = HubEngine.triggerAction(inSmithy.snapshot, "buy_sword") as HubOutcome.Updated
    assertEquals(1, boughtSword.snapshot.pocket.size)
    assertEquals(85, boughtSword.snapshot.character.currencyBalance) // 100 + 15 tax - 30 sword

    // Buying the same sword again is blocked (sold out)
    val repeatSword = HubEngine.triggerAction(boughtSword.snapshot, "buy_sword")
    assertTrue(repeatSword is HubOutcome.Blocked)

    // Fill pocket to cap (2)
    val boughtShield = HubEngine.triggerAction(boughtSword.snapshot, "buy_shield") as HubOutcome.Updated
    assertEquals(2, boughtShield.snapshot.pocket.size)

    // Adding a 3rd item while pocketLimit=2 is blocked
    val activeHub = boughtShield.snapshot.run.activeHub!!
    val fullSnap = boughtShield.snapshot.copy(
      run = boughtShield.snapshot.run.copy(
        activeHub = activeHub.copy(
          nodes = activeHub.nodes.map { n ->
            if (n.id == "smithy") {
              n.copy(
                actions = n.actions + HubActionItem(
                  id = "buy_helm",
                  type = HubActionType.STOCK,
                  label = "Steel Helm",
                  price = 5,
                ),
              )
            } else {
              n
            }
          },
        ),
      ),
    )
    val overCap = HubEngine.triggerAction(fullSnap, "buy_helm")
    assertTrue(overCap is HubOutcome.Blocked)
  }

  @Test
  fun workShiftsAreCappedAndRestRecoversHealth() {
    val start = sampleSnapshot(timeRemaining = 10, silver = 10)
    val w1 = HubEngine.triggerAction(start, "work_patrol") as HubOutcome.Updated
    val w2 = HubEngine.triggerAction(w1.snapshot, "work_patrol") as HubOutcome.Updated
    val w3 = HubEngine.triggerAction(w2.snapshot, "work_patrol")
    assertTrue(w3 is HubOutcome.Blocked)

    val rested = HubEngine.triggerAction(w2.snapshot, "rest_keep") as HubOutcome.Updated
    assertTrue(rested.snapshot.character.conditions.isEmpty())
    assertEquals(4, rested.snapshot.character.conditionMeters.first().current)
  }

  @Test
  fun strandedAwayFromHomeCanStillExitWhenNotEnoughDaysToReturn() {
    val start = sampleSnapshot(timeRemaining = 7)
    val inPort = HubEngine.triggerAction(start, "go_port", roadRoll = 0.9f) as HubOutcome.Updated
    // 2 days left in Port Brine, returning home costs 5 days -> exit unlocked to prevent soft-lock
    assertEquals(2, inPort.snapshot.run.activeHub?.timeRemaining)
    assertTrue(HubEngine.canExitHubHere(inPort.snapshot.run.activeHub!!))
  }
}
