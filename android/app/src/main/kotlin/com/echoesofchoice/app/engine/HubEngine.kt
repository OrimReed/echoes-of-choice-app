package com.echoesofchoice.app.engine

import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.HubActionItem
import com.echoesofchoice.app.domain.HubActionType
import com.echoesofchoice.app.domain.HubMode
import com.echoesofchoice.app.domain.HubNode
import com.echoesofchoice.app.domain.HubState
import com.echoesofchoice.app.domain.PocketItem
import kotlin.random.Random

sealed class HubOutcome {
  data class Updated(
    val snapshot: FullSaveSnapshot,
    val feedback: String,
  ) : HubOutcome()

  data class TriggerScene(
    val snapshot: FullSaveSnapshot,
    val feedback: String,
    val promptText: String,
  ) : HubOutcome()

  data class Blocked(val reason: String) : HubOutcome()
}

/**
 * Deterministic engine for v8.0.0 Hub-and-Spoke exploration:
 * - Instant parent-aware navigation (no AI turn burned just to step back)
 * - Fixed pocket carry cap, sold-out stock tracking, capped work shifts
 * - Era-appropriate time clock, periodic Home Base income, and milestone events
 */
object HubEngine {

  fun currentNode(hub: HubState): HubNode? =
    hub.nodes.firstOrNull { it.id == hub.currentNodeId } ?: hub.nodes.firstOrNull()

  fun parentNode(hub: HubState): HubNode? {
    val cur = currentNode(hub) ?: return null
    val pid = cur.parentId ?: return null
    return hub.nodes.firstOrNull { it.id == pid }
  }

  fun canExitHubHere(hub: HubState): Boolean {
    val cur = currentNode(hub) ?: return true
    if (cur.isHomeBase) return true
    if (hub.timeRemaining <= 0) return true
    val hasHomeBase = hub.nodes.any { it.isHomeBase }
    if (!hasHomeBase && cur.parentId == null) return true
    // Prevent soft-lock: if player is away from home and has fewer days left than the cheapest return route
    val homeNode = hub.nodes.firstOrNull { it.isHomeBase }
    if (homeNode != null) {
      val returnCost = hub.nodes
        .flatMap { it.actions }
        .filter { it.type == HubActionType.MOVE && it.targetNodeId == homeNode.id }
        .minOfOrNull { it.timeCost } ?: 0
      if (hub.timeRemaining < returnCost) return true
    }
    return false
  }

  fun goBack(snapshot: FullSaveSnapshot): HubOutcome {
    val hub = snapshot.run.activeHub ?: return HubOutcome.Blocked("No active hub.")
    val parent = parentNode(hub) ?: return HubOutcome.Blocked("Already at the top hub.")
    val updated = snapshot.copy(
      run = snapshot.run.copy(
        activeHub = hub.copy(currentNodeId = parent.id),
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    return HubOutcome.Updated(updated, "")
  }

  fun triggerAction(
    snapshot: FullSaveSnapshot,
    actionId: String,
    roadRoll: Float = Random.nextFloat(),
  ): HubOutcome {
    val hub = snapshot.run.activeHub ?: return HubOutcome.Blocked("No active hub.")
    val node = currentNode(hub) ?: return HubOutcome.Blocked("Location unavailable.")
    val action = node.actions.firstOrNull { it.id == actionId }
      ?: return HubOutcome.Blocked("Action unavailable.")

    if (action.done) return HubOutcome.Blocked("${action.label} is already finished.")
    if (action.maxUses != null && action.usedCount >= action.maxUses) {
      return HubOutcome.Blocked("${action.label} has no uses left here.")
    }
    if (action.timeCost > 0 && hub.timeRemaining < action.timeCost) {
      return HubOutcome.Blocked("Not enough ${hub.timeUnit.lowercase()} left (${hub.timeRemaining} remaining).")
    }

    return when (action.type) {
      HubActionType.MOVE -> handleMove(snapshot, hub, action, roadRoll)
      HubActionType.STOCK -> handleStock(snapshot, hub, node, action)
      HubActionType.WORK -> handleWork(snapshot, hub, node, action)
      HubActionType.PREP -> handlePrep(snapshot, hub, node, action)
      HubActionType.REST -> handleRest(snapshot, hub, node, action)
      HubActionType.SCENE -> handleScene(snapshot, hub, node, action)
    }
  }

  private fun handleMove(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    action: HubActionItem,
    roadRoll: Float,
  ): HubOutcome {
    val target = hub.nodes.firstOrNull { it.id == action.targetNodeId }
      ?: return HubOutcome.Blocked("Destination not found.")

    val (afterTimeSnap, timeNotes) = advanceTimeAndTicks(snapshot, hub, action.timeCost)
    val nextHub = afterTimeSnap.run.activeHub ?: hub

    // Check if a random road encounter fires during multi-day travel
    if (action.roadEventChance > 0f && roadRoll < action.roadEventChance) {
      val pausedHub = nextHub.copy(
        pendingDestinationId = target.id,
        isPaused = true,
        visitedSummary = (nextHub.visitedSummary + "Road encounter en route to ${target.title}").distinct(),
      )
      val roadSnap = afterTimeSnap.copy(
        run = afterTimeSnap.run.copy(
          activeHub = pausedHub,
          lastUpdatedAtMs = System.currentTimeMillis(),
        ),
      )
      val notePrefix = timeNotes.joinToString(" · ")
      val prompt = "[HUB ROAD ENCOUNTER] Traveling toward ${target.title} (${action.timeCost} ${hub.timeUnit}). " +
        "Write a brief, vivid road encounter on the way."
      return HubOutcome.TriggerScene(roadSnap, notePrefix, prompt)
    }

    val movedHub = nextHub.copy(
      currentNodeId = target.id,
      visitedSummary = (nextHub.visitedSummary + "Visited ${target.title}").distinct(),
    )
    val finalSnap = afterTimeSnap.copy(
      run = afterTimeSnap.run.copy(
        activeHub = movedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    val feedback = timeNotes.joinToString(" · ")
    return HubOutcome.Updated(finalSnap, feedback)
  }

  private fun handleStock(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    node: HubNode,
    action: HubActionItem,
  ): HubOutcome {
    val balance = snapshot.character.currencyBalance
    if (action.price > 0 && balance < action.price) {
      val unit = snapshot.character.currencyName ?: hub.currencyName.ifBlank { "Coins" }
      return HubOutcome.Blocked("Need ${action.price} $unit (you have $balance).")
    }
    if (snapshot.pocket.size >= hub.pocketLimit) {
      return HubOutcome.Blocked("Your hands are full (max ${hub.pocketLimit} items). Use or drop something in Journal first.")
    }

    val newItem = PocketItem(
      id = action.itemId.ifBlank { "hub_${action.id}" },
      name = action.label,
      type = action.itemType,
      usesRemaining = action.usesRemaining,
      description = action.itemDescription.ifBlank { action.subtitle },
    )
    val updatedNode = markActionUsed(node, action.id, forceDone = true)
    val updatedHub = replaceNode(hub, updatedNode).copy(
      visitedSummary = (hub.visitedSummary + "Acquired ${action.label} at ${node.title}").distinct(),
    )
    val updatedSnap = snapshot.copy(
      character = snapshot.character.copy(
        currencyBalance = (balance - action.price).coerceAtLeast(0),
      ),
      pocket = snapshot.pocket + newItem,
      run = snapshot.run.copy(
        activeHub = updatedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    val unit = snapshot.character.currencyName ?: hub.currencyName
    val costText = if (action.price > 0) " for ${action.price} $unit" else ""
    return HubOutcome.Updated(updatedSnap, "Added ${action.label}$costText to Pocket.")
  }

  private fun handleWork(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    node: HubNode,
    action: HubActionItem,
  ): HubOutcome {
    if (hub.workEarnedCount >= hub.workCap) {
      return HubOutcome.Blocked("No more work shifts available here (${hub.workCap}/${hub.workCap} done).")
    }
    val (afterTimeSnap, timeNotes) = advanceTimeAndTicks(snapshot, hub, action.timeCost)
    val curHub = afterTimeSnap.run.activeHub ?: hub
    val updatedNode = markActionUsed(node, action.id, forceDone = action.oneTime)
    val updatedHub = replaceNode(curHub, updatedNode).copy(
      workEarnedCount = curHub.workEarnedCount + 1,
      visitedSummary = (curHub.visitedSummary + "Worked: ${action.label}").distinct(),
    )
    val unit = afterTimeSnap.character.currencyName ?: hub.currencyName.ifBlank { "Coins" }
    val updatedSnap = afterTimeSnap.copy(
      character = afterTimeSnap.character.copy(
        currencyBalance = afterTimeSnap.character.currencyBalance + action.rewardCurrency,
      ),
      run = afterTimeSnap.run.copy(
        activeHub = updatedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    val notes = listOf("+${action.rewardCurrency} $unit (${updatedHub.workEarnedCount}/${updatedHub.workCap} shifts)") + timeNotes
    return HubOutcome.Updated(updatedSnap, notes.joinToString(" · "))
  }

  private fun handlePrep(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    node: HubNode,
    action: HubActionItem,
  ): HubOutcome {
    val (afterTimeSnap, timeNotes) = advanceTimeAndTicks(snapshot, hub, action.timeCost)
    val curHub = afterTimeSnap.run.activeHub ?: hub
    val updatedNode = markActionUsed(node, action.id, forceDone = action.oneTime)
    val updatedHub = replaceNode(curHub, updatedNode).copy(
      visitedSummary = (curHub.visitedSummary + "Trained: ${action.label}").distinct(),
    )
    val updatedSkills = if (action.statName.isNotBlank() && action.statDelta != 0) {
      val existing = afterTimeSnap.character.skills.any { it.name.equals(action.statName, ignoreCase = true) }
      if (existing) {
        afterTimeSnap.character.skills.map { s ->
          if (s.name.equals(action.statName, ignoreCase = true)) {
            s.copy(value = Fairmath.applyDelta(s.value, action.statDelta))
          } else {
            s
          }
        }
      } else {
        afterTimeSnap.character.skills + com.echoesofchoice.app.domain.SkillEntry(
          name = action.statName,
          value = Fairmath.applyDelta(22, action.statDelta),
        )
      }
    } else {
      afterTimeSnap.character.skills
    }
    val updatedSnap = afterTimeSnap.copy(
      character = afterTimeSnap.character.copy(skills = updatedSkills),
      run = afterTimeSnap.run.copy(
        activeHub = updatedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    val newVal = updatedSkills.firstOrNull { it.name.equals(action.statName, ignoreCase = true) }?.value
    val statNote = if (action.statName.isNotBlank() && newVal != null) {
      "${action.statName} -> $newVal%"
    } else {
      action.label
    }
    return HubOutcome.Updated(updatedSnap, (listOf(statNote) + timeNotes).joinToString(" · "))
  }

  private fun handleRest(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    node: HubNode,
    action: HubActionItem,
  ): HubOutcome {
    val (afterTimeSnap, timeNotes) = advanceTimeAndTicks(snapshot, hub, action.timeCost)
    val curHub = afterTimeSnap.run.activeHub ?: hub
    val updatedNode = markActionUsed(node, action.id, forceDone = action.oneTime)
    val updatedHub = replaceNode(curHub, updatedNode).copy(
      visitedSummary = (curHub.visitedSummary + "Rested at ${node.title}").distinct(),
    )
    val updatedMeters = afterTimeSnap.character.conditionMeters.map { meter ->
      val recover = action.healthDelta.coerceAtLeast(1)
      meter.copy(current = (meter.current + recover).coerceAtMost(meter.max))
    }
    val updatedSnap = afterTimeSnap.copy(
      character = afterTimeSnap.character.copy(
        bodyBoxes = afterTimeSnap.character.maxBodyBoxes,
        nerveBoxes = afterTimeSnap.character.maxNerveBoxes,
        conditions = emptyList(),
        conditionMeters = updatedMeters,
      ),
      run = afterTimeSnap.run.copy(
        activeHub = updatedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    return HubOutcome.Updated(updatedSnap, (listOf("Rested & recovered") + timeNotes).joinToString(" · "))
  }

  private fun handleScene(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    node: HubNode,
    action: HubActionItem,
  ): HubOutcome {
    val (afterTimeSnap, timeNotes) = advanceTimeAndTicks(snapshot, hub, action.timeCost)
    val curHub = afterTimeSnap.run.activeHub ?: hub
    val updatedNode = markActionUsed(node, action.id, forceDone = action.oneTime)
    val updatedHub = replaceNode(curHub, updatedNode).copy(
      isPaused = true,
      visitedSummary = (curHub.visitedSummary + "${action.label} at ${node.title}").distinct(),
    )
    val updatedSnap = afterTimeSnap.copy(
      run = afterTimeSnap.run.copy(
        activeHub = updatedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    val prompt = "[HUB SCENE at ${node.title}]: ${action.label}. ${action.subtitle}".trim()
    return HubOutcome.TriggerScene(updatedSnap, timeNotes.joinToString(" · "), prompt)
  }

  fun resumePausedHubAfterScene(snapshot: FullSaveSnapshot): FullSaveSnapshot {
    val hub = snapshot.run.activeHub ?: return snapshot
    if (!hub.isPaused) return snapshot
    val dest = hub.pendingDestinationId
    val resumedHub = hub.copy(
      isPaused = false,
      pendingDestinationId = null,
      currentNodeId = dest ?: hub.currentNodeId,
    )
    return snapshot.copy(
      run = snapshot.run.copy(
        activeHub = resumedHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
  }

  fun buildExitActionText(snapshot: FullSaveSnapshot): String {
    val hub = snapshot.run.activeHub ?: return "Move on"
    val pocketList = if (snapshot.pocket.isEmpty()) "nothing new" else snapshot.pocket.joinToString(", ") { it.name }
    val summary = if (hub.visitedSummary.isEmpty()) "quiet preparation" else hub.visitedSummary.joinToString("; ")
    return "[HUB COMPLETE — ${hub.exitLabel}] Prep summary: $summary. " +
      "Carrying: $pocketList (${hub.timeRemaining} ${hub.timeUnit} unused). Continue the main story."
  }

  fun clearHubOnExit(snapshot: FullSaveSnapshot): FullSaveSnapshot {
    val hub = snapshot.run.activeHub ?: return snapshot
    val nextHub = if (hub.mode == HubMode.PERMANENT) {
      hub.copy(isPaused = true)
    } else {
      null
    }
    return snapshot.copy(
      run = snapshot.run.copy(
        activeHub = nextHub,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
  }

  private fun advanceTimeAndTicks(
    snapshot: FullSaveSnapshot,
    hub: HubState,
    cost: Int,
  ): Pair<FullSaveSnapshot, List<String>> {
    if (cost <= 0) return snapshot to emptyList()
    val newRemaining = (hub.timeRemaining - cost).coerceAtLeast(0)
    val notes = mutableListOf<String>()

    var updatedCurrency = snapshot.character.currencyBalance
    var lastTick = hub.lastPeriodicTickTime
    if (hub.periodicIntervalDays > 0 && hub.periodicIncome != 0) {
      while (lastTick - newRemaining >= hub.periodicIntervalDays) {
        lastTick -= hub.periodicIntervalDays
        updatedCurrency = (updatedCurrency + hub.periodicIncome).coerceAtLeast(0)
        val unit = snapshot.character.currencyName ?: hub.currencyName.ifBlank { "Coins" }
        val sign = if (hub.periodicIncome >= 0) "+" else ""
        val label = hub.periodicSummary.ifBlank { "Base income" }
        notes += "$label: $sign${hub.periodicIncome} $unit"
      }
    }

    val updatedMilestones = hub.milestones.map { m ->
      if (!m.triggered && newRemaining <= m.triggerAtTimeRemaining) {
        notes += "Event: ${m.title}"
        m.copy(triggered = true)
      } else {
        m
      }
    }

    val updatedHub = hub.copy(
      timeRemaining = newRemaining,
      lastPeriodicTickTime = lastTick,
      milestones = updatedMilestones,
    )
    val updatedSnap = snapshot.copy(
      character = snapshot.character.copy(currencyBalance = updatedCurrency),
      run = snapshot.run.copy(activeHub = updatedHub),
    )
    return updatedSnap to notes
  }

  private fun markActionUsed(node: HubNode, actionId: String, forceDone: Boolean): HubNode {
    return node.copy(
      actions = node.actions.map { a ->
        if (a.id == actionId) {
          val nextCount = a.usedCount + 1
          val isNowDone = forceDone || a.oneTime || (a.maxUses != null && nextCount >= a.maxUses)
          a.copy(usedCount = nextCount, done = isNowDone)
        } else {
          a
        }
      },
    )
  }

  private fun replaceNode(hub: HubState, updated: HubNode): HubState {
    return hub.copy(nodes = hub.nodes.map { if (it.id == updated.id) updated else it })
  }
}
