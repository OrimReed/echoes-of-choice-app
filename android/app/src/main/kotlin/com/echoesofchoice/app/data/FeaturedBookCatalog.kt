package com.echoesofchoice.app.data

import android.content.Context
import com.echoesofchoice.app.domain.BeatType
import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.NpcEntity
import com.echoesofchoice.app.domain.PacingModel
import com.echoesofchoice.app.domain.SkillEntry
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.domain.StoryRun
import com.echoesofchoice.app.domain.TurnRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray

@Serializable
data class FeaturedBookSummary(
  val id: String,
  val title: String,
  val genreLabel: String,
  val hook: String,
  val worldOverview: String,
  val possiblePaths: List<String> = emptyList(),
  val ctaLabel: String = "Begin Story",
  val identityPrompt: String = "What name do people know you by?",
  val skills: List<String> = emptyList(),
  val skillDescriptions: Map<String, String> = emptyMap(),
  val recommendedSkillPoints: Map<String, Int> = emptyMap(),
  val defaultStoryLength: StoryLength = StoryLength.FULL,
  val ageRating: String = "TEEN",
)

object FeaturedBookCatalog {
  private const val PREFS_NAME = "echoes_featured_cache"
  private const val KEY_BOOKS_JSON = "featured_books_v1"
  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  fun loadCachedBooks(context: Context): List<FeaturedBookSummary> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_BOOKS_JSON, null) ?: return emptyList()
    return runCatching { json.decodeFromString<List<FeaturedBookSummary>>(raw) }.getOrDefault(emptyList())
  }

  fun saveCachedBooks(context: Context, books: List<FeaturedBookSummary>) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(KEY_BOOKS_JSON, json.encodeToString(books)).apply()
  }

  fun parseFeaturedBooksJson(rawJsonArray: String): List<FeaturedBookSummary> {
    val arr = runCatching { json.parseToJsonElement(rawJsonArray).jsonArray }.getOrNull() ?: return emptyList()
    fun JsonObject.str(key: String, default: String = ""): String {
      val prim = this[key] as? JsonPrimitive ?: return default
      if (prim is JsonNull) return default
      return prim.contentOrNull ?: default
    }
    return buildList {
      for (el in arr) {
        val obj = el as? JsonObject ?: continue
        val id = obj.str("id").trim()
        val title = obj.str("title").trim()
        if (id.isBlank() || title.isBlank()) continue

        val possiblePaths = (obj["possible_paths"] as? JsonArray)?.mapNotNull { item ->
          (item as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        } ?: emptyList()

        val skills = (obj["skills"] as? JsonArray)?.mapNotNull { item ->
          (item as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        } ?: emptyList()

        val skillDescriptions = (obj["skill_descriptions"] as? JsonObject)?.let { descObj ->
          buildMap {
            descObj.forEach { (k, vEl) ->
              val v = (vEl as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
              if (k.isNotBlank() && v.isNotBlank()) put(k, v)
            }
          }
        } ?: emptyMap()

        val recommendedSkillPoints = (obj["recommended_skill_points"] as? JsonObject)?.let { recObj ->
          buildMap {
            recObj.forEach { (k, vEl) ->
              val v = (vEl as? JsonPrimitive)?.intOrNull
              if (k.isNotBlank() && v != null) put(k, v)
            }
          }
        } ?: emptyMap()

        add(
          FeaturedBookSummary(
            id = id,
            title = title,
            genreLabel = obj.str("genre_label", "Fiction"),
            hook = obj.str("hook"),
            worldOverview = obj.str("world_overview"),
            possiblePaths = possiblePaths,
            ctaLabel = obj.str("cta_label", "Begin Story").ifBlank { "Begin Story" },
            identityPrompt = obj.str("identity_prompt", "What name do people know you by?")
              .ifBlank { "What name do people know you by?" },
            skills = skills,
            skillDescriptions = skillDescriptions,
            recommendedSkillPoints = recommendedSkillPoints,
            defaultStoryLength = when (obj.str("default_story_length", "FULL").uppercase()) {
              "SHORT" -> StoryLength.SHORT
              "EPIC" -> StoryLength.EPIC
              else -> StoryLength.FULL
            },
            ageRating = obj.str("age_rating", "TEEN").uppercase().ifBlank { "TEEN" },
          ),
        )
      }
    }
  }

  fun defaultSkillDescriptions(skills: List<String>): Map<String, String> = skills.associateWith { skill ->
    when (skill.lowercase()) {
      "empathy", "warmth" -> "Reading what people feel beneath their words and making them feel heard."
      "investigation", "observation" -> "Noticing small details, reading rooms, and catching what others try to hide."
      "persuasion" -> "Winning people over, cutting deals, and talking your way out of tight spots."
      "negotiation" -> "Winning terms, squeezing better pay, and cutting sharp bargains."
      "leadership" -> "Keeping weary allies steady, disciplined, and willing to stand behind you."
      "academics" -> "Sharp focus, quick recall, study, and thinking clearly under pressure."
      "charisma" -> "Commanding a room, winning friends, and speaking with real presence."
      "composure" -> "Keeping a steady voice and clear head when pressure or emotion spikes."
      "humor" -> "Defusing tension, disarming guarded people, and keeping things human."
      "stealth" -> "Moving quietly, staying out of sight, and leaving no trace behind."
      "tactics", "street smarts" -> "Thinking two moves ahead, reading threats, and picking the smart angle."
      "swordsmanship", "close combat", "combat" -> "Close-quarters fighting, blade work, and handling yourself in a real brawl."
      "deception" -> "Bluffing cleanly, selling a cover story, and hiding your true intentions."
      "mechanics", "engineering" -> "Working with locks, wiring, ship systems, and jury-rigged repairs."
      "fieldcraft" -> "Building shelter, tracking, starting fires, and reading the wild."
      "endurance", "zero-g agility" -> "Physical stamina, balance, speed, and pushing through harsh strain."
      "medicine" -> "Treating wounds, splinting injuries, and keeping people alive."
      "baking", "craft" -> "Working cleanly with your hands, ovens, tools, and practical know-how."
      else -> "Helps whenever a risky moment depends on $skill."
    }
  }

  fun createOrimGuideRun(playerName: String): Pair<FullSaveSnapshot, TurnRecord> {
    val run = StoryRun(
      id = "orim_guide",
      title = "Orim's Guide",
      premise = "A 2-minute playable introduction in the study.",
      hook = "A two-minute conversation in a sunlit study before you step into your first world.",
      whatsAhead = listOf(
        "See how choices and freeform actions shape the story",
        "Try a quick exchange with Orim Reed",
        "Step straight into the Library when you are ready",
      ),
      startMode = StartMode.STORY_SHELF,
      pacingModel = PacingModel.EPISODIC,
      stakesMode = StakesMode.STANDARD,
      notesLabel = "",
      voiceCard = "",
      lastUpdatedAtMs = System.currentTimeMillis(),
    )
    val char = CharacterState(
      name = playerName.ifBlank { "Traveler" },
      skills = listOf(SkillEntry("Observation", 35), SkillEntry("Persuasion", 30)),
    )
    val orim = NpcEntity(
      id = "orim",
      name = "Orim Reed",
      role = "Guide",
      voiceTag = "",
      warmth = 65,
      trust = 60,
      personalGoal = "",
      relationshipNote = "",
    )
    val opening = TurnRecord(
      id = "orim_t1",
      actNumber = 1,
      sceneNumber = 1,
      beatType = BeatType.DIALOGUE_ACTION,
      proseText = "You push open a heavy oak door and step into a quiet, sunlit study. Sunlight falls across a cedar table, two chairs, and a worn notebook sitting near the edge.\n\nA young man leans against the far side of the table, watching you with a calm, careful smile. \"I'm Orim Reed,\" he says, catching your glance. \"An uncommon name, I know—Orim means light in Hebrew, and every story in Echoes starts with a small spark.\"\n\nHe nods toward the empty chair across from him. \"Take a seat, if you'd like.\"",
      choices = listOf(
        "Pull out the chair and sit down.",
        "Stay standing by the table.",
        "Walk slowly around the study first.",
      ),
      allowCustomInput = false,
    )
    return FullSaveSnapshot(
      run = run,
      character = char,
      npcs = listOf(orim),
      pocket = emptyList(),
      openThreads = emptyList(),
      actSummaries = emptyList(),
      notebook = emptyList(),
    ) to opening
  }
}
