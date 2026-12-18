package com.echoesofchoice.app.domain

import kotlinx.serialization.Serializable

@Serializable
enum class StartMode { STORY_SHELF, CUSTOM_TALE, WILDCARD }

@Serializable
enum class PacingModel { EPISODIC, PLAYER_PACED, MILESTONE_BEATS }

@Serializable
enum class StakesMode { CASUAL, STANDARD, UNFORGIVING }

@Serializable
enum class StoryLength { SHORT, FULL, EPIC }

@Serializable
enum class EpilogueLens { CHRONICLE, SNAPSHOT, OBSERVER }

@Serializable
enum class RhythmPhase { OPENING, ESCALATION, RESPITE, READY_TO_LAND }

@Serializable
enum class StoryIntensity { MILD, STANDARD, MATURE }

@Serializable
enum class RunLifecycleState { ACTIVE, FINALE_PENDING, ENDING, COMPLETED }

@Serializable
enum class CombatPosition { UPPER_HAND, EVEN, CORNERED, DISARMED }

@Serializable
enum class PocketItemType { UNIQUE, CONSUMABLE, FAVOR }

@Serializable
enum class ThreadStatus { OPEN, RESOLVED, EXPIRED }

@Serializable
enum class BeatType { DIALOGUE_ACTION, INTERNAL_MONOLOGUE, CONTINUE_BEAT, SPATIAL_NAV, FLASHBACK }

@Serializable
enum class HubMode { NONE, CHAPTER, PERMANENT }

@Serializable
enum class HubActionType { MOVE, STOCK, PREP, WORK, REST, SCENE }

@Serializable
data class HubActionItem(
  val id: String,
  val type: HubActionType,
  val label: String,
  val subtitle: String = "",
  val targetNodeId: String = "",
  val itemId: String = "",
  val itemDescription: String = "",
  val itemType: PocketItemType = PocketItemType.UNIQUE,
  val usesRemaining: Int? = null,
  val price: Int = 0,
  val rewardCurrency: Int = 0,
  val statName: String = "",
  val statDelta: Int = 0,
  val healthDelta: Int = 0,
  val timeCost: Int = 0,
  val maxUses: Int? = null,
  val usedCount: Int = 0,
  val oneTime: Boolean = false,
  val done: Boolean = false,
  val roadEventChance: Float = 0f,
)

@Serializable
data class HubNode(
  val id: String,
  val parentId: String? = null,
  val tag: String = "",
  val title: String,
  val prose: String = "",
  val isHomeBase: Boolean = false,
  val actions: List<HubActionItem> = emptyList(),
)

@Serializable
data class HubMilestone(
  val id: String,
  val triggerAtTimeRemaining: Int,
  val title: String,
  val promptContext: String,
  val triggered: Boolean = false,
)

@Serializable
data class HubState(
  val hubId: String,
  val mode: HubMode = HubMode.CHAPTER,
  val title: String,
  val timeRemaining: Int = 0,
  val timeMax: Int = 0,
  val timeUnit: String = "Days",
  val currencyName: String = "",
  val workEarnedCount: Int = 0,
  val workCap: Int = 3,
  val periodicIntervalDays: Int = 0,
  val lastPeriodicTickTime: Int = 0,
  val periodicIncome: Int = 0,
  val periodicSummary: String = "",
  val currentNodeId: String,
  val pendingDestinationId: String? = null,
  val exitLabel: String = "Move On",
  val isPaused: Boolean = false,
  val pocketLimit: Int = 5,
  val visitedSummary: List<String> = emptyList(),
  val nodes: List<HubNode> = emptyList(),
  val milestones: List<HubMilestone> = emptyList(),
)

@Serializable
data class ConditionMeter(
  val id: String,
  val label: String,
  val current: Int = 4,
  val max: Int = 4,
)

@Serializable
data class Storylet(
  val id: String,
  val actMin: Int = 1,
  val triggerHint: String,
  val objective: String,
  val triggered: Boolean = false,
  val minSceneInAct: Int = 1,
  val minTurnInScene: Int = 0,
  val expiresAfterAct: Int? = null,
  val requiredNpcId: String? = null,
  val priority: Int = 1,
)

@Serializable
data class ChapterBeat(
  val chapter: Int,
  val label: String = "",
  val focus: String,
  val turningPoint: String,
)

@Serializable
data class PlaceSummary(
  val name: String,
  val travelEffort: String = "",
  val fixedLandmarks: String = "",
  val currentState: String = "",
)

@Serializable
data class ClockSummary(
  val id: String,
  val label: String,
  val remaining: Int = 0,
  val unit: String = "days",
)

@Serializable
data class DomainHeadline(
  val id: String,
  val name: String,
  val domainType: String = "",
  val currencyLabel: String = "Silver",
  val treasury: Int = 0,
  val forceLabel: String = "Members",
  val forceCount: Int = 0,
  val morale: Int = 55,
  val moraleLabel: String = "Steady",
  val suppliesDays: Int = 0,
  val alerts: List<String> = emptyList(),
)

@Serializable
data class CastFate(
  val name: String,
  val role: String = "",
  val fate: String = "",
)

@Serializable
data class StoryRun(
  val id: String,
  val title: String,
  val premise: String,
  val hook: String = "",
  val whatsAhead: List<String> = emptyList(),
  val chapterSpine: List<ChapterBeat> = emptyList(),
  val skillDescriptions: Map<String, String> = emptyMap(),
  val startMode: StartMode,
  val pacingModel: PacingModel,
  val stakesMode: StakesMode,
  val storyLength: StoryLength = StoryLength.FULL,
  val epilogueLens: EpilogueLens = EpilogueLens.CHRONICLE,
  val intensity: StoryIntensity = StoryIntensity.STANDARD,
  val notesLabel: String = "Notes", // "Notes", "Scrolls", or "" if hidden
  val primaryRelationLabel: String = "Warmth",
  val secondaryRelationLabel: String = "Trust",
  val currentAct: Int = 1,
  val chapterTitle: String = "",
  val rhythmPhase: RhythmPhase = RhythmPhase.OPENING,
  val chapterTension: Int = 4,
  val sceneCountInAct: Int = 1,
  val turnCountInScene: Int = 0,
  val lifecycleState: RunLifecycleState = RunLifecycleState.ACTIVE,
  val pendingChapterAdvance: Boolean = false,
  val timeLabel: String = "",
  val voiceCard: String = "",
  val presentNpcIds: List<String> = emptyList(),
  val pressureClocks: Map<String, Int> = emptyMap(),
  val worldCodex: Map<String, String> = emptyMap(),
  val storylets: List<Storylet> = emptyList(),
  val endingTitle: String = "",
  val echoesHighlights: List<String> = emptyList(),
  val chapterAnchor: String = "",
  val lastUpdatedAtMs: Long = 0L,
  val knownPlaces: List<PlaceSummary> = emptyList(),
  val activeClocks: List<ClockSummary> = emptyList(),
  val domains: List<DomainHeadline> = emptyList(),
  val epilogueProse: String = "",
  val endingOutcome: String = "",
  val protagonistFate: String = "",
  val castFates: List<CastFate> = emptyList(),
  val sagaBookNumber: Int = 1,
  val currentLocation: String = "",
  val activeHub: HubState? = null,
)

@Serializable
data class OpposedTrait(
  val left: String,
  val right: String,
  val value: Int = 50,
)

@Serializable
data class SkillEntry(
  val name: String,
  val value: Int = 22, // Hosted Games standard: 20-25% baseline
  val opposingSkill: String? = null,
)

@Serializable
data class CharacterState(
  val name: String,
  val pronouns: String = "",
  val bodyBoxes: Int = 4,
  val maxBodyBoxes: Int = 4,
  val nerveBoxes: Int = 4,
  val maxNerveBoxes: Int = 4,
  val conditionMeters: List<ConditionMeter> = emptyList(),
  val combatPosition: CombatPosition = CombatPosition.EVEN,
  val currencyName: String? = null,
  val currencyBalance: Int = 0,
  val conditions: List<String> = emptyList(),
  val scars: List<String> = emptyList(),
  val reputationTags: List<String> = emptyList(),
  val skills: List<SkillEntry> = emptyList(),
  val traits: List<OpposedTrait> = emptyList(),
  val selfImpressions: List<String> = emptyList(),
)

@Serializable
data class NpcEntity(
  val id: String,
  val name: String,
  val role: String,
  val voiceTag: String,
  val warmth: Int = 50,
  val trust: Int = 50,
  val personalGoal: String,
  val boundaries: List<String> = emptyList(),
  val needsSpaceUntilScene: Int = 0,
  val needsSpaceTurnsLeft: Int = 0,
  val promises: List<String> = emptyList(),
  val knowledgeFlags: Set<String> = emptySet(),
  val coreMemories: List<String> = emptyList(), // Pinned defining moments (never rotated out)
  val topMemories: List<String> = emptyList(), // Recent beats capped at 4
  val relationshipNote: String = "", // Internal Story Master note
  val isAlive: Boolean = true,
  val hasMet: Boolean = true,
)

@Serializable
data class PocketItem(
  val id: String,
  val name: String,
  val type: PocketItemType,
  val usesRemaining: Int? = null,
  val description: String = "",
)

@Serializable
data class OpenThread(
  val id: String,
  val description: String,
  val actCreated: Int,
  val status: ThreadStatus = ThreadStatus.OPEN,
)

@Serializable
data class ActSummary(
  val actNumber: Int,
  val summaryText: String,
)

@Serializable
data class TurnRecord(
  val id: String,
  val actNumber: Int,
  val sceneNumber: Int,
  val beatType: BeatType = BeatType.DIALOGUE_ACTION,
  val playerInput: String? = null,
  val proseText: String,
  val artifactTitle: String? = null,
  val artifactBody: String? = null,
  val choices: List<String> = emptyList(),
  val outcomeCue: String? = null,
  val allowCustomInput: Boolean = true,
  val createdAtMs: Long = 0L,
)

@Serializable
data class NotebookEntry(
  val id: String,
  val title: String,
  val content: String,
  val actNumber: Int,
)

@Serializable
data class FullSaveSnapshot(
  val run: StoryRun,
  val character: CharacterState,
  val npcs: List<NpcEntity>,
  val pocket: List<PocketItem>,
  val openThreads: List<OpenThread>,
  val actSummaries: List<ActSummary>,
  val notebook: List<NotebookEntry>,
  val archivedTurns: List<TurnRecord> = emptyList(),
)
