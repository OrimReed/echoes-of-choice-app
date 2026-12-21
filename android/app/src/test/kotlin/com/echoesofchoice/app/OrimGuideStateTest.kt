package com.echoesofchoice.app

import com.echoesofchoice.app.ui.home.OrimArrival
import com.echoesofchoice.app.ui.home.OrimGuideState
import com.echoesofchoice.app.ui.home.OrimStage
import com.echoesofchoice.app.ui.home.OrimTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrimGuideStateTest {

  @Test
  fun nonRepeatingTopicsDisappearOnceAskedAndNeverLoop() {
    var state = OrimGuideState()
    assertEquals(OrimStage.ARRIVAL, state.stage)
    assertNull(state.stepBack())

    state = state.chooseArrival(OrimArrival.STAND, "Stay standing.")
    assertEquals(OrimStage.REACTION, state.stage)
    assertEquals(3, state.remainingTopics.size)

    state = state.chooseTopic(OrimTopic.NAME, "Who are you?")
    assertEquals(OrimStage.TOPIC, state.stage)
    assertEquals(listOf(OrimTopic.NOTEBOOK, OrimTopic.DOOR), state.remainingTopics)
    assertFalse(OrimTopic.NAME in state.remainingTopics)

    state = state.chooseTopic(OrimTopic.NOTEBOOK, "What's in the notebook?")
    assertEquals(listOf(OrimTopic.DOOR), state.remainingTopics)

    state = state.chooseTopic(OrimTopic.DOOR, "What's behind the door?")
    assertTrue(state.remainingTopics.isEmpty())

    state = state.proceedToThreshold()
    assertEquals(OrimStage.THRESHOLD, state.stage)
  }

  @Test
  fun freshStateResetsCleanlyOnReplay() {
    val fresh = OrimGuideState()
    assertTrue(fresh.askedTopics.isEmpty())
    assertEquals(3, fresh.remainingTopics.size)
    assertEquals(OrimStage.ARRIVAL, fresh.stage)
  }
}
