package com.echoesofchoice.app

import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.domain.StoryLength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturedBookCatalogTest {

  @Test
  fun parseFeaturedBooksJsonDecodesSupabaseRowsAndDefaultStoryLengths() {
    val raw = """
      [
        {
          "id": "iron_and_silver",
          "title": "Iron and Silver",
          "genre_label": "Mercenary Chronicler",
          "hook": "Sixteen sellswords and half a treasury.",
          "world_overview": "Hold the Border Marches through autumn.",
          "possible_paths": ["Negotiate hazard pay", "Hold the pass"],
          "cta_label": "Take Command",
          "identity_prompt": "What name appears on the company ledger?",
          "skills": ["Leadership", "Tactics"],
          "skill_descriptions": {"Leadership": "Keep weary troops steady."},
          "recommended_skill_points": {"Leadership": 12, "Tactics": 10},
          "default_story_length": "EPIC"
        },
        {
          "id": "home_before_midnight",
          "title": "Home Before Midnight",
          "genre_label": "Christmas Slice of Life",
          "hook": "Twenty-four hours before Christmas Eve.",
          "default_story_length": "SHORT"
        }
      ]
    """.trimIndent()

    val parsed = FeaturedBookCatalog.parseFeaturedBooksJson(raw)
    assertEquals(2, parsed.size)
    val epicBook = parsed[0]
    assertEquals("iron_and_silver", epicBook.id)
    assertEquals("Take Command", epicBook.ctaLabel)
    assertEquals(StoryLength.EPIC, epicBook.defaultStoryLength)
    assertEquals(2, epicBook.skills.size)
    assertEquals(12, epicBook.recommendedSkillPoints["Leadership"])
    assertEquals("Keep weary troops steady.", epicBook.skillDescriptions["Leadership"])

    val shortBook = parsed[1]
    assertEquals("home_before_midnight", shortBook.id)
    assertEquals(StoryLength.SHORT, shortBook.defaultStoryLength)
  }

  @Test
  fun orimGuideAndDefaultSkillDescriptionsWorkOffline() {
    val (snap, opening) = FeaturedBookCatalog.createOrimGuideRun("Oscar")
    assertEquals("orim_guide", snap.run.id)
    assertEquals("Oscar", snap.character.name)
    assertEquals(3, opening.choices.size)

    val descs = FeaturedBookCatalog.defaultSkillDescriptions(listOf("Observation", "Leadership", "CustomSkill"))
    assertTrue(descs["Observation"]?.isNotBlank() == true)
    assertTrue(descs["Leadership"]?.isNotBlank() == true)
    assertTrue(descs["CustomSkill"]?.contains("CustomSkill") == true)
  }
}
