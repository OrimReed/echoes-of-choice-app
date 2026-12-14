package com.echoesofchoice.app

import com.echoesofchoice.app.data.ExportFormat
import com.echoesofchoice.app.data.parseInlineItalicSegments
import com.echoesofchoice.app.data.sanitizePdfFileName
import com.echoesofchoice.app.data.shouldIncludePlayerInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryPdfExporterTest {

  @Test
  fun parseInlineItalicSegmentsConvertsSingleAsterisksAndStripsUnmatched() {
    val segments = parseInlineItalicSegments("He whispered, *Never look back*, before vanishing.")
    assertEquals(3, segments.size)
    assertEquals("He whispered, ", segments[0].text)
    assertFalse(segments[0].isItalic)
    assertEquals("Never look back", segments[1].text)
    assertTrue(segments[1].isItalic)
    assertEquals(", before vanishing.", segments[2].text)
    assertFalse(segments[2].isItalic)

    val stray = parseInlineItalicSegments("A stray *asterisk here")
    assertEquals("A stray asterisk here", stray.joinToString("") { it.text })
    assertTrue(stray.none { it.isItalic })
  }

  @Test
  fun shouldIncludePlayerInputFiltersInternalControlsAndFinishedBookMode() {
    assertFalse(shouldIncludePlayerInput("Begin Chapter 2", ExportFormat.PLAYTHROUGH_LOG))
    assertFalse(shouldIncludePlayerInput("Continue", ExportFormat.PLAYTHROUGH_LOG))
    assertFalse(shouldIncludePlayerInput("   ", ExportFormat.PLAYTHROUGH_LOG))
    assertFalse(shouldIncludePlayerInput("Negotiate the ceasefire", ExportFormat.FINISHED_BOOK))
    assertTrue(shouldIncludePlayerInput("Negotiate the ceasefire", ExportFormat.PLAYTHROUGH_LOG))
  }

  @Test
  fun sanitizePdfFileNamePreventsTraversalAndAddsFormatSuffix() {
    assertEquals(
      "Iron_Silver.pdf",
      sanitizePdfFileName("../../../Iron: /Silver?", ExportFormat.FINISHED_BOOK),
    )
    assertEquals(
      "Iron_and_Silver_Log.pdf",
      sanitizePdfFileName("Iron and Silver", ExportFormat.PLAYTHROUGH_LOG),
    )
    assertEquals(
      "Echoes_Story.pdf",
      sanitizePdfFileName("...", ExportFormat.FINISHED_BOOK),
    )
  }
}
