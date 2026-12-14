package com.echoesofchoice.app.data

import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.domain.TurnRecord
import java.util.Calendar

enum class MilestoneGroup(val title: String) {
  JOURNEY("JOURNEY & CRAFT"),
  CHARACTER("CHARACTER & STAKES"),
  HIDDEN("HIDDEN ECHOES"),
}

data class ReaderMilestone(
  val id: String,
  val group: MilestoneGroup,
  val title: String,
  val description: String,
  val unlocked: Boolean,
  val isHidden: Boolean = false,
)

data class ReaderStats(
  val storiesStarted: Int,
  val storiesFinished: Int,
  val pagesRead: Int,
  val milestones: List<ReaderMilestone>,
) {
  val unlockedCount: Int get() = milestones.count { it.unlocked }
}

object ReaderStatsCalculator {
  fun compute(
    runs: List<FullSaveSnapshot>,
    turnsByRunId: Map<String, List<TurnRecord>>,
  ): ReaderStats {
    val nonGuideRuns = runs.filterNot { it.run.id == "orim_guide" }
    val finishedCount = nonGuideRuns.count { it.run.lifecycleState == RunLifecycleState.COMPLETED }
    var totalPages = 0
    var customActionCount = 0
    var hasNightTurn = false

    for (snap in nonGuideRuns) {
      val turns = turnsByRunId[snap.run.id].orEmpty().ifEmpty { snap.archivedTurns }
      totalPages += turns.size
      for (i in turns.indices) {
        val turn = turns[i]
        val input = turn.playerInput?.trim().orEmpty()
        if (i > 0 && input.isNotBlank() && !input.equals("Continue", ignoreCase = true)) {
          val prevChoices = turns[i - 1].choices
          if (prevChoices.isNotEmpty() && input !in prevChoices) {
            customActionCount++
          }
        }
        if (!hasNightTurn && turn.createdAtMs > 0L) {
          val hour = Calendar.getInstance().apply { timeInMillis = turn.createdAtMs }.get(Calendar.HOUR_OF_DAY)
          if (hour in 0..3) {
            hasNightTurn = true
          }
        }
      }
    }

    val totalNpcsMet = nonGuideRuns.sumOf { snap -> snap.npcs.count { it.hasMet } }

    val milestones = listOf(
      // Journey & Craft (6)
      ReaderMilestone(
        id = "first_ink",
        group = MilestoneGroup.JOURNEY,
        title = "First Ink",
        description = "Begin your very first story.",
        unlocked = nonGuideRuns.isNotEmpty(),
      ),
      ReaderMilestone(
        id = "page_turner",
        group = MilestoneGroup.JOURNEY,
        title = "Page Turner",
        description = "Read 25 pages across your stories.",
        unlocked = totalPages >= 25,
      ),
      ReaderMilestone(
        id = "chapter_closer",
        group = MilestoneGroup.JOURNEY,
        title = "Chapter Closer",
        description = "Reach Chapter 2 in any story.",
        unlocked = nonGuideRuns.any { it.run.currentAct >= 2 },
      ),
      ReaderMilestone(
        id = "the_last_page",
        group = MilestoneGroup.JOURNEY,
        title = "The Last Page",
        description = "Complete a story from start to epilogue.",
        unlocked = finishedCount >= 1,
      ),
      ReaderMilestone(
        id = "own_spark",
        group = MilestoneGroup.JOURNEY,
        title = "Own Spark",
        description = "Begin a Custom Story from your own pitch.",
        unlocked = nonGuideRuns.any { it.run.startMode == StartMode.CUSTOM_TALE },
      ),
      ReaderMilestone(
        id = "fates_spinner",
        group = MilestoneGroup.JOURNEY,
        title = "Fate's Spinner",
        description = "Let Surprise Me choose a world for you.",
        unlocked = nonGuideRuns.any { it.run.startMode == StartMode.WILDCARD },
      ),

      // Character & Stakes (6)
      ReaderMilestone(
        id = "off_script",
        group = MilestoneGroup.CHARACTER,
        title = "Off-Script",
        description = "Write 5 custom actions of your own.",
        unlocked = customActionCount >= 5,
      ),
      ReaderMilestone(
        id = "bold_hand",
        group = MilestoneGroup.CHARACTER,
        title = "Bold Hand",
        description = "Write 15 custom actions of your own.",
        unlocked = customActionCount >= 15,
      ),
      ReaderMilestone(
        id = "unforgiving_ink",
        group = MilestoneGroup.CHARACTER,
        title = "Unforgiving Ink",
        description = "Play a story on Hardcore stakes.",
        unlocked = nonGuideRuns.any { it.run.stakesMode == StakesMode.UNFORGIVING },
      ),
      ReaderMilestone(
        id = "epic_chronicler",
        group = MilestoneGroup.CHARACTER,
        title = "Epic Chronicler",
        description = "Embark on an 8-Chapter Epic Saga.",
        unlocked = nonGuideRuns.any { it.run.storyLength == StoryLength.EPIC },
      ),
      ReaderMilestone(
        id = "circle_of_trust",
        group = MilestoneGroup.CHARACTER,
        title = "Circle of Trust",
        description = "Meet 6 or more characters across your stories.",
        unlocked = totalNpcsMet >= 6,
      ),
      ReaderMilestone(
        id = "collector",
        group = MilestoneGroup.CHARACTER,
        title = "Collector",
        description = "Carry 3 or more items in your pocket at once.",
        unlocked = nonGuideRuns.any { it.pocket.size >= 3 },
      ),

      // Hidden Echoes (4)
      ReaderMilestone(
        id = "midnight_reader",
        group = MilestoneGroup.HIDDEN,
        title = "Midnight Reader",
        description = "Turn a page between midnight and 4 AM.",
        unlocked = hasNightTurn,
        isHidden = true,
      ),
      ReaderMilestone(
        id = "against_the_grain",
        group = MilestoneGroup.HIDDEN,
        title = "Against the Grain",
        description = "Carry a scar into a story's next scene.",
        unlocked = nonGuideRuns.any { it.character.scars.isNotEmpty() },
        isHidden = true,
      ),
      ReaderMilestone(
        id = "three_worlds",
        group = MilestoneGroup.HIDDEN,
        title = "Three Worlds",
        description = "Step into 3 different stories.",
        unlocked = nonGuideRuns.size >= 3,
        isHidden = true,
      ),
      ReaderMilestone(
        id = "a_hundred_pages",
        group = MilestoneGroup.HIDDEN,
        title = "A Hundred Pages",
        description = "Read 100 pages across all your stories.",
        unlocked = totalPages >= 100,
        isHidden = true,
      ),
    )

    return ReaderStats(
      storiesStarted = nonGuideRuns.size,
      storiesFinished = finishedCount,
      pagesRead = totalPages,
      milestones = milestones,
    )
  }
}
