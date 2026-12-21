package com.echoesofchoice.app.data

import android.content.Context
import com.echoesofchoice.app.domain.BeatType
import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.NpcEntity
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
  val coverImageUrl: String = "",
  val fontMood: String = "EDITORIAL",
  val coverPalette: String = "",
  val coverEmblem: String = "",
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
            coverImageUrl = obj.str("cover_image_url").trim().takeIf { it.startsWith("https://") }.orEmpty(),
            fontMood = obj.str("font_mood", "EDITORIAL").uppercase().ifBlank { "EDITORIAL" },
            coverPalette = obj.str("cover_palette").trim().lowercase(),
            coverEmblem = obj.str("cover_emblem").trim().lowercase(),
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
}
