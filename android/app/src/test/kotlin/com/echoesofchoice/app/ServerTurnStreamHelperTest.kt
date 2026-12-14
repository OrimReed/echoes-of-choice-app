package com.echoesofchoice.app

import com.echoesofchoice.app.ai.SupabaseAiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ServerTurnStreamHelperTest {

  @Test
  fun stripStreamingMarkersHidesAllControlTagsAndDividers() {
    val withChoices = "Rain drums on the glass.\n***\n[CHOICES]\n1. Open it."
    assertEquals("Rain drums on the glass.", SupabaseAiClient.stripStreamingMarkers(withChoices))

    val withEndChapter = "The harbor bell tolls once.\n\n[END_CHAPTER]"
    assertEquals("The harbor bell tolls once.", SupabaseAiClient.stripStreamingMarkers(withEndChapter))

    val withEndStory = "You board the dawn ferry.\n\n[END_STORY]"
    assertEquals("You board the dawn ferry.", SupabaseAiClient.stripStreamingMarkers(withEndStory))
    assertFalse(SupabaseAiClient.stripStreamingMarkers(withEndStory).contains("END_STORY"))
  }
}
