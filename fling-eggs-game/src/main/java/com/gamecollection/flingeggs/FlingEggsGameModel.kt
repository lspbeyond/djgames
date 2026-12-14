package com.gamecollection.flingeggs

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/** Production defaults shared by the Android hint and all three robot seats. */
internal object GuanDanPolicyDefaults {
    const val HAND_COUNT_WEIGHT = 100
    const val BOMB_PRESERVATION_SCALE = 3.0
    const val BOMB_FINISH_BONUS = 110
    const val WILD_SUBSTITUTION_COST = 18
    const val CONTROL_CARD_COST_SCALE = 1.0
    const val PARTNER_SHAPE_LEAD_BONUS = 9
    const val THREAT_WEIGHT = 3
    const val UNKNOWN_HAND_SAMPLES = 48
    const val FINAL_PASS_CONTROL_PENALTY = 35
    const val NEAR_OUT_LOW_CARD_PENALTY = 70
    const val NEAR_OUT_HIGH_CARD_PENALTY = 12
}

enum class Suit(val label: String, val symbol: String) {
    SPADE("黑桃", "♠"),
    HEART("红桃", "♥"),
    CLUB("梅花", "♣"),
    DIAMOND("方块", "♦"),
    JOKER("王", "")
}

enum class Rank(val label: String, val baseValue: Int) {
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("J", 11),
    QUEEN("Q", 12),
    KING("K", 13),
    ACE("A", 14),
    SMALL_JOKER("小王", 16),
    BIG_JOKER("大王", 17)
}

data class GuanDanCard(
    val id: Int,
    val rank: Rank,
    val suit: Suit,
    val deck: Int
) {
    fun isJoker(): Boolean = suit == Suit.JOKER
    fun isWild(levelRank: Rank): Boolean = rank == levelRank && suit == Suit.HEART
    fun shortName(levelRank: Rank): String {
        val wildMark = if (isWild(levelRank)) "*" else ""
        return if (isJoker()) rank.label else "${suit.symbol}${rank.label}$wildMark"
    }
}

enum class PlayCategory(val label: String) {
    PASS("不出"),
    SINGLE("单张"),
    PAIR("对子"),
    TRIPLE("三张"),
    TRIPLE_WITH_PAIR("三带二"),
    STRAIGHT("顺子"),
    PAIR_STRAIGHT("连对"),
    TRIPLE_STRAIGHT("钢板"),
    BOMB("炸弹"),
    STRAIGHT_FLUSH("同花顺"),
    JOKER_BOMB("四王炸")
}

data class EvaluatedPlay(
    val category: PlayCategory,
    val cards: List<GuanDanCard>,
    val primaryValue: Int,
    val length: Int = cards.size,
    val description: String = category.label
) {
    val isPass: Boolean = category == PlayCategory.PASS
    val isBombLike: Boolean = category == PlayCategory.BOMB ||
        category == PlayCategory.STRAIGHT_FLUSH ||
        category == PlayCategory.JOKER_BOMB
}

data class PlayerState(
    val name: String,
    val team: Int,
    val isHuman: Boolean,
    val hand: List<GuanDanCard> = emptyList(),
    val finishedOrder: Int? = null,
    val lastAction: String = "等待"
)

enum class BotDifficulty(val label: String) {
    LOW("低"),
    MEDIUM("中"),
    HIGH("高")
}

enum class HandArrangementMode(val label: String) {
    SMART("智能组牌"),
    POWER_ORDER("顺序组牌")
}

data class HintResult(
    val analysis: String,
    val suggestedCards: List<GuanDanCard>,
    val play: EvaluatedPlay?,
    val references: List<HintReference> = emptyList(),
    val playerInsights: List<PlayerHintInsight> = emptyList()
)

data class HintReference(
    val technique: String,
    val articleTitle: String,
    val url: String
)

data class PlayerHintInsight(
    val seatLabel: String,
    val remainingCards: Int,
    val likedTypes: String,
    val dislikedTypes: String,
    val estimatedHand: String
)

internal enum class PatternTendency {
    OFTEN_CHOSEN,
    OFTEN_PASSED,
    UNCLEAR
}

internal data class PatternBehaviorEvidence(
    val positiveWeight: Double,
    val negativeWeight: Double,
    val positiveEvents: Int,
    val qualifiedPassEvents: Int
)

internal fun patternPlayChoiceWeight(isLeading: Boolean, cardsAfterPlay: Int): Double {
    if (!isLeading) return 0.0
    val urgencyScale = when {
        cardsAfterPlay <= 0 -> 0.1
        cardsAfterPlay <= 3 -> 0.35
        cardsAfterPlay <= 5 -> 0.65
        else -> 1.0
    }
    return 0.8 * urgencyScale
}

internal fun patternPassEvidenceWeight(isOpponentLead: Boolean, sampledCanBeatProbability: Double): Double {
    if (!isOpponentLead || sampledCanBeatProbability < 0.35) return 0.0
    return sampledCanBeatProbability.coerceIn(0.0, 1.0)
}

internal fun classifyPatternTendency(evidence: PatternBehaviorEvidence): PatternTendency {
    val net = evidence.positiveWeight - evidence.negativeWeight
    return when {
        evidence.positiveEvents >= 2 && evidence.positiveWeight >= 1.5 && net >= 0.75 ->
            PatternTendency.OFTEN_CHOSEN
        evidence.qualifiedPassEvents >= 2 && evidence.negativeWeight >= 1.5 && net <= -0.75 ->
            PatternTendency.OFTEN_PASSED
        else -> PatternTendency.UNCLEAR
    }
}

internal data class PolicyHandEstimateObservation(
    val estimate: Int,
    val visitedStates: Int,
    val greedyFallbackStates: Int
)

data class GameSnapshot(
    val players: List<PlayerState>,
    val currentPlayer: Int,
    val levelRank: Rank,
    val currentLevelTeam: Int,
    val teamLevels: List<Rank>,
    val currentTrick: EvaluatedPlay?,
    val trickLeader: Int?,
    val passCount: Int,
    val selectedCardIds: Set<Int>,
    val message: String,
    val difficulty: BotDifficulty,
    val handArrangementMode: HandArrangementMode,
    val hint: HintResult?,
    val hintPopupVisible: Boolean,
    val autoHintEnabled: Boolean,
    val finishedOrder: List<Int>,
    val gameOver: Boolean,
    val matchWinnerTeam: Int?,
    val roundSummary: GameRoundSummary?,
    val roundSummaryVisible: Boolean
)

data class GameRoundSummary(
    val winnerTeam: Int,
    val previousLevel: Rank,
    val upgradedLevel: Rank,
    val levelStep: Int,
    val placements: List<Int>,
    val matchWon: Boolean
)

class GuanDanGameEngine(
    private val random: Random = Random.Default,
    private val simulationFirstLeader: Int? = null,
    private val simulationInitialLevelRank: Rank? = null,
    private val simulationThreatWeightsByTeam: Map<Int, Int> = emptyMap(),
    private val simulationThreatSamplesByTeam: Map<Int, Int> = emptyMap(),
    private val simulationPassEvidenceByTeam: Map<Int, Double> = emptyMap(),
    private val simulationControlValueScaleByTeam: Map<Int, Double> = emptyMap(),
    private val simulationBombPreservationScaleByTeam: Map<Int, Double> = emptyMap(),
    private val simulationBombFinishBonusByTeam: Map<Int, Int> = emptyMap(),
    private val simulationHandCountWeightByTeam: Map<Int, Int> = emptyMap(),
    private val simulationWildCardCostByTeam: Map<Int, Int> = emptyMap(),
    private val simulationPartnerShapeLeadBonusByTeam: Map<Int, Int> = emptyMap(),
    private val simulationChargePrintedWildSinglesByTeam: Set<Int> = emptySet(),
    private val simulationNearOutBlockPenaltiesByTeam: Map<Int, Pair<Int, Int>> = emptyMap(),
    private val simulationNearOutFinishProbabilityTeams: Set<Int> = emptySet(),
    private val simulationFinalPassControlPenaltyByTeam: Map<Int, Int> = emptyMap(),
    private val simulationLegacyTributeEstimatorTeams: Set<Int> = emptySet(),
    private val simulationPreviousFinishedOrder: List<Int>? = null,
    private val tacticalTeams: Set<Int> = setOf(0, 1)
) {
    private data class ThreatCandidate(val play: EvaluatedPlay, val cardIds: Set<Int>)
    private data class SampledOpponentHand(val cards: List<GuanDanCard>, val cardIds: Set<Int>, val evidenceWeight: Double = 1.0)
    private data class PassObservation(
        val play: EvaluatedPlay,
        val leaderIndex: Int,
        val handSizeAtPass: Int,
        val unknownCardsAtPass: List<GuanDanCard>,
        var estimatedCanBeatProbability: Double? = null
    )

    private class MutablePatternEvidence {
        var positiveWeight: Double = 0.0
        var positiveEvents: Int = 0

        fun snapshot() = PatternBehaviorEvidence(
            positiveWeight = positiveWeight,
            negativeWeight = 0.0,
            positiveEvents = positiveEvents,
            qualifiedPassEvents = 0
        )
    }

    private data class GroupingCandidate(val play: EvaluatedPlay, val mask: Long)
    private data class GroupingPlan(
        val groups: List<EvaluatedPlay>,
        val preservedBombCards: Int,
        val wildCardsUsed: Int,
        val singleCount: Int,
        val retainedControl: Int
    )

    private val rankCycle = listOf(
        Rank.TWO, Rank.THREE, Rank.FOUR, Rank.FIVE, Rank.SIX, Rank.SEVEN,
        Rank.EIGHT, Rank.NINE, Rank.TEN, Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE
    )
    private val normalRanks = rankCycle

    private var players: List<PlayerState> = initialPlayers()
    private var currentPlayer: Int = 0
    private var levelRank: Rank = Rank.TWO
    private var currentLevelTeam: Int = 0
    private val teamLevels = mutableListOf(Rank.TWO, Rank.TWO)
    private var currentTrick: EvaluatedPlay? = null
    private var trickLeader: Int? = null
    private var passCount: Int = 0
    private var selectedCardIds: Set<Int> = emptySet()
    private var message: String = "欢迎来到掼蛋"
    private var difficulty: BotDifficulty = BotDifficulty.MEDIUM
    private var handArrangementMode: HandArrangementMode = HandArrangementMode.SMART
    private var hint: HintResult? = null
    private var hintPopupVisible: Boolean = false
    private var autoHintEnabled: Boolean = true
    private var finishedOrder: MutableList<Int> = mutableListOf()
    private var gameOver: Boolean = false
    private var matchWinnerTeam: Int? = null
    private var roundSummary: GameRoundSummary? = null
    private var roundSummaryVisible: Boolean = false
    private var lastFinishedOrder: List<Int> = emptyList()
    /** Cards already played face-up this round, used for conservative threat counting. */
    private val playedCards = mutableListOf<GuanDanCard>()
    private val lastPlayByPlayer = mutableMapOf<Int, EvaluatedPlay>()
    private val bombPlaysByPlayer = mutableMapOf<Int, Int>()
    private val passedCategoriesByPlayer = Array(4) { mutableMapOf<PlayCategory, Int>() }
    private val passedTricksByPlayer = Array(4) { mutableListOf<PassObservation>() }
    private val playedCategoriesByPlayer = Array(4) { mutableMapOf<PlayCategory, Int>() }
    private val patternEvidenceByPlayer = Array(4) { mutableMapOf<PlayCategory, MutablePatternEvidence>() }
    private val reportedPlayers = mutableSetOf<Int>()

    fun snapshot(): GameSnapshot = GameSnapshot(
        players = players,
        currentPlayer = currentPlayer,
        levelRank = levelRank,
        currentLevelTeam = currentLevelTeam,
        teamLevels = teamLevels.toList(),
        currentTrick = currentTrick,
        trickLeader = trickLeader,
        passCount = passCount,
        selectedCardIds = selectedCardIds,
        message = message,
        difficulty = difficulty,
        handArrangementMode = handArrangementMode,
        hint = hint,
        hintPopupVisible = hintPopupVisible,
        autoHintEnabled = autoHintEnabled,
        finishedOrder = finishedOrder.toList(),
        gameOver = gameOver,
        matchWinnerTeam = matchWinnerTeam,
        roundSummary = roundSummary,
        roundSummaryVisible = roundSummaryVisible
    )

    fun setDifficulty(newDifficulty: BotDifficulty) {
        difficulty = newDifficulty
        hint = null
        hintPopupVisible = false
        message = "难度已切换为${newDifficulty.label}级"
    }

    fun setAutoHintEnabled(enabled: Boolean) {
        autoHintEnabled = enabled
        if (enabled && currentPlayer == 0 && !gameOver) {
            requestHint()
        } else if (!enabled) {
            hintPopupVisible = false
        }
    }

    fun dismissHintPopup() {
        hintPopupVisible = false
    }

    fun dismissRoundSummary() {
        roundSummaryVisible = false
    }

    fun startNewGame(keepDifficulty: Boolean = true) {
        val savedDifficulty = difficulty
        val savedLevel = levelRank
        val previousWinnerTeam = roundSummary?.winnerTeam
        val startingNewMatch = matchWinnerTeam != null || !keepDifficulty
        val previousOrder = if (startingNewMatch) emptyList() else {
            simulationPreviousFinishedOrder ?: lastFinishedOrder.ifEmpty { finishedOrder.toList() }
        }
        currentTrick = null
        trickLeader = null
        passCount = 0
        selectedCardIds = emptySet()
        hint = null
        hintPopupVisible = false
        playedCards.clear()
        lastPlayByPlayer.clear()
        bombPlaysByPlayer.clear()
        passedCategoriesByPlayer.forEach { it.clear() }
        passedTricksByPlayer.forEach { it.clear() }
        playedCategoriesByPlayer.forEach { it.clear() }
        patternEvidenceByPlayer.forEach { it.clear() }
        reportedPlayers.clear()
        finishedOrder = mutableListOf()
        gameOver = false
        roundSummary = null
        roundSummaryVisible = false
        if (keepDifficulty) difficulty = savedDifficulty
        if (startingNewMatch) {
            val startingRank = simulationInitialLevelRank ?: Rank.TWO
            teamLevels[0] = startingRank
            teamLevels[1] = startingRank
            levelRank = startingRank
            lastFinishedOrder = emptyList()
            matchWinnerTeam = null
        } else if (keepDifficulty) {
            levelRank = savedLevel
        }

        val deck = createDeck().shuffled(random)
        players = initialPlayers().mapIndexed { index, player ->
            val hand = deck.drop(index * 27).take(27).sortedForHand()
            player.copy(hand = hand, finishedOrder = null, lastAction = "已发牌")
        }
        players = players.mapIndexed { index, player ->
            if (index == 0) player.copy(hand = arrangeHand(player.hand, handArrangementMode)) else player
        }
        currentPlayer = previousOrder.lastOrNull()
            ?: simulationFirstLeader?.mod(players.size)
            ?: random.nextInt(players.size)
        val tributeMessage = applyTributeIfNeeded(previousOrder)
        currentLevelTeam = if (!startingNewMatch && previousWinnerTeam != null) {
            previousWinnerTeam
        } else {
            players[currentPlayer].team
        }
        message = tributeMessage ?: "新局开始，当前级牌 ${levelRank.label}。${players[currentPlayer].name}先出牌。"
    }

    fun toggleCard(cardId: Int) {
        if (gameOver || currentPlayer != 0) return
        val humanHasCard = players[0].hand.any { it.id == cardId }
        if (!humanHasCard) return
        selectedCardIds = if (cardId in selectedCardIds) {
            selectedCardIds - cardId
        } else {
            selectedCardIds + cardId
        }
        hint = null
        hintPopupVisible = false
    }

    fun clearSelection() {
        selectedCardIds = emptySet()
    }

    fun setHandArrangementMode(mode: HandArrangementMode) {
        handArrangementMode = mode
        if (!gameOver) arrangeHumanHand()
    }

    fun arrangeHumanHand() {
        if (gameOver) return
        val mode = handArrangementMode
        val hand = arrangeHand(players[0].hand, mode)
        players = players.mapIndexed { index, player ->
            if (index == 0) player.copy(
                hand = hand,
                lastAction = if (mode == HandArrangementMode.SMART) "已智能组牌" else "已顺序组牌"
            ) else player
        }
        selectedCardIds = emptySet()
        hint = null
        hintPopupVisible = false
        message = if (mode == HandArrangementMode.SMART) {
            "已按整手手数、现有炸弹、连续牌型和逢人配用途智能整理手牌。"
        } else {
            "已按牌面从大到小顺序整理手牌。"
        }
    }

    fun sortHumanHandByPower() {
        setHandArrangementMode(HandArrangementMode.POWER_ORDER)
    }

    fun groupHumanHand() = setHandArrangementMode(HandArrangementMode.SMART)

    private fun arrangeHand(hand: List<GuanDanCard>, mode: HandArrangementMode): List<GuanDanCard> = when (mode) {
        HandArrangementMode.SMART -> smartArrangeHand(hand)
        HandArrangementMode.POWER_ORDER -> hand.sortedForHand()
    }

    /**
     * Find a complete, non-overlapping partition of the hand. The objective first reduces
     * the number of hands, then preserves natural bombs, saves wild cards and keeps controls.
     * A bounded exact search falls back to the same documented grouping priorities on large
     * candidate sets so arranging never blocks the game for an unbounded amount of time.
     */
    private fun smartArrangeHand(hand: List<GuanDanCard>): List<GuanDanCard> {
        if (hand.size < 2) return hand
        val indexById = hand.mapIndexed { index, card -> card.id to index }.toMap()
        val candidates = (generateCandidatePlays(hand) + hand.map { card ->
            EvaluatedPlay(PlayCategory.SINGLE, listOf(card), cardValue(card))
        })
            .filter {
                it.cards.isNotEmpty() &&
                    it.cards.all { card -> card.id in indexById } &&
                    isPermittedWildUse(it, hand, playerIndex = 0)
            }
            .distinctBy { playKey(it) }
            .map { play ->
                val mask = play.cards.fold(0L) { value, card -> value or (1L shl indexById.getValue(card.id)) }
                GroupingCandidate(play, mask)
            }
        val candidatesByCard = Array(hand.size) { mutableListOf<GroupingCandidate>() }
        candidates.forEach { candidate ->
            hand.indices.forEach { index ->
                if (candidate.mask and (1L shl index) != 0L) candidatesByCard[index] += candidate
            }
        }
        val candidateOrder = compareByDescending<GroupingCandidate> { it.play.cards.size }
            .thenByDescending { groupPriority(it.play.category) }
            .thenByDescending { it.play.primaryValue }
        candidatesByCard.forEach { it.sortWith(candidateOrder) }

        fun score(play: EvaluatedPlay): GroupingPlan = GroupingPlan(
            groups = listOf(play),
            preservedBombCards = if (play.isBombLike && play.cards.none { it.isWild(levelRank) }) play.cards.size else 0,
            wildCardsUsed = play.cards.count { it.isWild(levelRank) },
            singleCount = if (play.category == PlayCategory.SINGLE) 1 else 0,
            retainedControl = if (play.category == PlayCategory.SINGLE) controlValue(play.cards.single()) else 0
        )

        fun combine(first: GroupingPlan, rest: GroupingPlan) = GroupingPlan(
            groups = listOf(first.groups.single()) + rest.groups,
            preservedBombCards = first.preservedBombCards + rest.preservedBombCards,
            wildCardsUsed = first.wildCardsUsed + rest.wildCardsUsed,
            singleCount = first.singleCount + rest.singleCount,
            retainedControl = first.retainedControl + rest.retainedControl
        )

        fun isBetter(candidate: GroupingPlan, current: GroupingPlan?): Boolean {
            if (current == null) return true
            if (candidate.groups.size != current.groups.size) return candidate.groups.size < current.groups.size
            if (candidate.preservedBombCards != current.preservedBombCards) return candidate.preservedBombCards > current.preservedBombCards
            if (candidate.wildCardsUsed != current.wildCardsUsed) return candidate.wildCardsUsed < current.wildCardsUsed
            if (candidate.singleCount != current.singleCount) return candidate.singleCount < current.singleCount
            if (candidate.retainedControl != current.retainedControl) return candidate.retainedControl > current.retainedControl
            return candidate.groups.sumOf { groupPriority(it.category) } > current.groups.sumOf { groupPriority(it.category) }
        }

        val memo = HashMap<Long, GroupingPlan>()
        var searchLimitReached = false
        val stateLimit = 24_000
        val fullMask = (1L shl hand.size) - 1L

        fun greedyPlan(initialMask: Long): GroupingPlan {
            var remaining = initialMask
            val selected = mutableListOf<EvaluatedPlay>()
            while (remaining != 0L) {
                val next = candidates.asSequence()
                    .filter { it.mask and remaining == it.mask }
                    .sortedWith(candidateOrder)
                    .firstOrNull()
                    ?: break
                selected += next.play
                remaining = remaining xor next.mask
            }
            hand.indices.filter { remaining and (1L shl it) != 0L }.forEach { index ->
                selected += EvaluatedPlay(PlayCategory.SINGLE, listOf(hand[index]), cardValue(hand[index]))
            }
            return selected.map(::score).fold(
                GroupingPlan(emptyList(), 0, 0, 0, 0)
            ) { aggregate, item ->
                GroupingPlan(
                    aggregate.groups + item.groups,
                    aggregate.preservedBombCards + item.preservedBombCards,
                    aggregate.wildCardsUsed + item.wildCardsUsed,
                    aggregate.singleCount + item.singleCount,
                    aggregate.retainedControl + item.retainedControl
                )
            }
        }

        lateinit var solve: (Long) -> GroupingPlan
        solve = { remaining ->
            if (remaining == 0L) {
                GroupingPlan(emptyList(), 0, 0, 0, 0)
            } else {
                memo[remaining] ?: run {
                    if (memo.size >= stateLimit) {
                        searchLimitReached = true
                        greedyPlan(remaining)
                    } else {
                        var chosenOptions: List<GroupingCandidate>? = null
                        var fewestOptions = Int.MAX_VALUE
                        hand.indices.forEach { index ->
                            if (remaining and (1L shl index) != 0L) {
                                val options = candidatesByCard[index].filter { it.mask and remaining == it.mask }
                                if (options.size < fewestOptions) {
                                    chosenOptions = options
                                    fewestOptions = options.size
                                }
                            }
                        }
                        var best: GroupingPlan? = null
                        for (candidate in chosenOptions.orEmpty()) {
                            val subPlan = solve(remaining xor candidate.mask)
                            val combined = combine(score(candidate.play), subPlan)
                            if (isBetter(combined, best)) best = combined
                            if (searchLimitReached) break
                        }
                        (best ?: greedyPlan(remaining)).also { if (!searchLimitReached) memo[remaining] = it }
                    }
                }
            }
        }

        val result = if (hand.size <= 63) solve(fullMask) else greedyPlan(fullMask)
        val groups = (if (searchLimitReached) greedyPlan(fullMask) else result).groups
            .sortedWith(
                compareByDescending<EvaluatedPlay> { groupPriority(it.category) }
                    .thenByDescending { it.cards.size }
                    .thenByDescending { it.primaryValue }
            )
        val arranged = groups.flatMap { it.cards }
        return if (arranged.size == hand.size && arranged.map { it.id }.toSet() == hand.map { it.id }.toSet()) {
            arranged
        } else {
            hand.sortedForHand()
        }
    }

    fun moveHumanCard(draggedCardId: Int, targetCardId: Int) {
        if (gameOver || draggedCardId == targetCardId) return
        val hand = players[0].hand.toMutableList()
        val fromIndex = hand.indexOfFirst { it.id == draggedCardId }
        val targetIndex = hand.indexOfFirst { it.id == targetCardId }
        if (fromIndex < 0 || targetIndex < 0) return

        val card = hand.removeAt(fromIndex)
        val insertIndex = if (fromIndex < targetIndex) targetIndex - 1 else targetIndex
        hand.add(insertIndex.coerceIn(0, hand.size), card)
        players = players.mapIndexed { index, player ->
            if (index == 0) player.copy(hand = hand, lastAction = "已调整手牌顺序") else player
        }
        hint = null
        hintPopupVisible = false
        message = "已调整手牌顺序。"
    }

    fun humanPlaySelected(): Boolean {
        if (gameOver || currentPlayer != 0) return false
        val selectedCards = players[0].hand.filter { it.id in selectedCardIds }
        val selectedIds = selectedCards.map { it.id }.toSet()
        val play = hint?.play?.takeIf { hinted -> hinted.cards.map { it.id }.toSet() == selectedIds }
            ?: evaluateBest(selectedCards)
        if (play == null) {
            message = "这组牌暂不符合掼蛋牌型，请重新选择。"
            return false
        }
        if (!canBeat(play, currentTrick)) {
            message = "需要出同牌型更大的牌，或用炸弹/同花顺压制。"
            return false
        }
        applyPlay(0, play)
        return true
    }

    fun humanPass(): Boolean {
        if (gameOver || currentPlayer != 0) return false
        if (currentTrick == null) {
            message = "您是本轮先手，不能不出。"
            return false
        }
        applyPass(0)
        return true
    }

    fun requestHint(): HintResult {
        val result = buildHintForHuman()
        hint = result
        hintPopupVisible = true
        selectedCardIds = result.suggestedCards.map { it.id }.toSet()
        message = "已给出当前牌局分析和建议。"
        return result
    }

    fun isBotTurn(): Boolean = !gameOver && currentPlayer != 0

    fun playCurrentBotTurn(): Boolean {
        if (!isBotTurn()) return false
        val botIndex = currentPlayer
        val play = chooseBotPlay(botIndex)
        if (play == null) {
            applyPass(botIndex)
        } else {
            applyPlay(botIndex, play)
        }
        return true
    }

    /** A single observable-information policy is shared by every bot and the human hint. */
    private fun chooseBotPlay(playerIndex: Int): EvaluatedPlay? = chooseStrategicPlay(playerIndex)

    private fun legalPolicyPlays(
        playerIndex: Int,
        hand: List<GuanDanCard>,
        target: EvaluatedPlay?
    ): List<EvaluatedPlay> = legalPlays(hand, target).filter { isPermittedWildUse(it, hand, playerIndex) }

    /** Keep逢人配 usage within the four situations documented in guandan-techniques.md. */
    internal fun isPermittedWildUse(
        play: EvaluatedPlay,
        hand: List<GuanDanCard>,
        playerIndex: Int,
        target: EvaluatedPlay? = currentTrick,
        leaderIndex: Int? = trickLeader
    ): Boolean {
        val wildCount = play.cards.count { it.isWild(levelRank) }
        if (wildCount == 0) return true
        return when (play.category) {
            // A single red-heart level card is played as its printed rank, not as a substitute.
            PlayCategory.SINGLE -> true
            PlayCategory.BOMB -> hand.size <= 10 || isUrgentOpponentBombResponse(play, playerIndex, target, leaderIndex)
            PlayCategory.STRAIGHT_FLUSH -> canUseWildStraightFlush(play, playerIndex, target, leaderIndex)
            PlayCategory.STRAIGHT -> completesFourScatteredSingles(play, hand)
            PlayCategory.PAIR_STRAIGHT -> completesTwoPairsAndOneCard(play, hand)
            PlayCategory.TRIPLE_STRAIGHT -> completesTwoTriplesMissingOne(play, hand)
            else -> false
        }
    }

    private fun isUrgentOpponentBombResponse(
        play: EvaluatedPlay,
        playerIndex: Int,
        target: EvaluatedPlay?,
        leaderIndex: Int?
    ): Boolean {
        target ?: return false
        val leader = leaderIndex ?: return false
        if (players[leader].team == players[playerIndex].team || !canBeat(play, target)) return false
        val opponentCardsLeft = players.indices
            .filter { players[it].team != players[playerIndex].team && players[it].finishedOrder == null }
            .minOfOrNull { players[it].hand.size } ?: return false
        return opponentCardsLeft <= 5
    }

    private fun canUseWildStraightFlush(
        play: EvaluatedPlay,
        playerIndex: Int,
        target: EvaluatedPlay?,
        leaderIndex: Int?
    ): Boolean {
        target ?: return false
        val leader = leaderIndex ?: return false
        if (players[leader].team == players[playerIndex].team || !target.isBombLike || !canBeat(play, target)) return false
        if (target.category == PlayCategory.BOMB && target.length == 5) return true
        val opponentsHaveShownMultipleBombs = players.indices
            .filter { players[it].team != players[playerIndex].team }
            .sumOf { bombPlaysByPlayer[it] ?: 0 } >= 2
        return opponentsHaveShownMultipleBombs
    }

    private fun completesFourScatteredSingles(play: EvaluatedPlay, hand: List<GuanDanCard>): Boolean {
        if (play.cards.size != 5 || play.cards.count { it.isWild(levelRank) } != 1) return false
        val natural = play.cards.filterNot { it.isWild(levelRank) }
        val values = natural.map { sequenceValue(it.rank) }
        if (values.distinct().size != 4) return false
        if (natural.any { card -> hand.count { !it.isWild(levelRank) && it.rank == card.rank } != 1 }) return false
        return sequenceWindows(5).any { window -> values.all { it in window } }
    }

    private fun completesTwoPairsAndOneCard(play: EvaluatedPlay, hand: List<GuanDanCard>): Boolean {
        if (play.cards.size != 6 || play.cards.count { it.isWild(levelRank) } != 1) return false
        val naturalCounts = play.cards.filterNot { it.isWild(levelRank) }.groupingBy { sequenceValue(it.rank) }.eachCount()
        if (naturalCounts.size != 3 || naturalCounts.values.sorted() != listOf(1, 2, 2)) return false
        val handCounts = hand.filterNot { it.isWild(levelRank) }.groupingBy { sequenceValue(it.rank) }.eachCount()
        if (naturalCounts.any { (rank, count) -> handCounts[rank] != count }) return false
        return sequenceWindows(3).any { window -> naturalCounts.keys.all { it in window } }
    }

    private fun completesTwoTriplesMissingOne(play: EvaluatedPlay, hand: List<GuanDanCard>): Boolean {
        if (play.cards.size != 6 || play.cards.count { it.isWild(levelRank) } != 1) return false
        val naturalCounts = play.cards.filterNot { it.isWild(levelRank) }.groupingBy { sequenceValue(it.rank) }.eachCount()
        if (naturalCounts.size != 2 || naturalCounts.values.sorted() != listOf(2, 3)) return false
        val handCounts = hand.filterNot { it.isWild(levelRank) }.groupingBy { sequenceValue(it.rank) }.eachCount()
        if (naturalCounts.any { (rank, count) -> handCounts[rank] != count }) return false
        return sequenceWindows(2).any { window -> naturalCounts.keys.all { it in window } }
    }

    private fun chooseStrategicPlay(playerIndex: Int): EvaluatedPlay? {
        val hand = players[playerIndex].hand
        val legal = legalPolicyPlays(playerIndex, hand, currentTrick)
        if (legal.isEmpty()) return null

        if (players[playerIndex].team in tacticalTeams) {
            legal.filter { it.cards.size == hand.size }
                .maxWithOrNull(compareBy<EvaluatedPlay> { bombPower(it) ?: 0 }.thenBy { it.primaryValue })
                ?.let { return it }
        }
        val partnerIndex = partnerOf(playerIndex)
        if (currentTrick != null && trickLeader == partnerIndex) {
            // Keep the partner's lead unless this play finishes our hand and secures a place.
            val finishingPlays = legal.filter { it.cards.size == hand.size }
            if (finishingPlays.isEmpty()) return null
            return rankStrategicOptions(playerIndex, hand, finishingPlays).first
        }
        val (bestPlay, bestCost) = rankStrategicOptions(playerIndex, hand, legal)
        if (currentTrick == null) return bestPlay

        val passCost = passStrategicCost(playerIndex, hand)
        return if (bestCost >= passCost) null else bestPlay
    }

    private fun passStrategicCost(playerIndex: Int, hand: List<GuanDanCard>): Int {
        var score = estimatePolicyHandCount(hand, playerIndex) * handCountWeight(playerIndex) + 18
        val leader = trickLeader ?: return score
        if (players[leader].team == players[playerIndex].team) return Int.MIN_VALUE
        if (players[leader].finishedOrder != null && players[partnerOf(leader)].hand.size <= 10) score += 180
        if (players[leader].hand.size <= 3) score += 45
        val activeCount = players.count { it.finishedOrder == null }
        val passesNeeded = if (players[leader].finishedOrder != null) activeCount else max(1, activeCount - 1)
        if (passCount + 1 >= passesNeeded) {
            score += simulationFinalPassControlPenaltyByTeam[players[playerIndex].team]
                ?: GuanDanPolicyDefaults.FINAL_PASS_CONTROL_PENALTY
        }
        return score
    }

    private fun rankStrategicOptions(
        playerIndex: Int,
        hand: List<GuanDanCard>,
        options: List<EvaluatedPlay>
    ): Pair<EvaluatedPlay, Int> {
        val allOwnCandidates = generateCandidatePlays(hand)
        val candidateRemainders = options.map { play ->
            val usedIds = play.cards.mapTo(HashSet()) { it.id }
            hand.filterNot { it.id in usedIds }
        }
        val estimateRemainingHands = handCountEstimator(
            hand,
            allOwnCandidates,
            playerIndex,
            candidateRemainders
        )
        val unseen = cardsOutsideHandAndPlayed(hand)
        val threatCandidates = generateCandidatePlays(unseen)
            .map { candidate -> ThreatCandidate(candidate, candidate.cards.map { it.id }.toSet()) }
        val nextActor = nextActivePlayerIndex(playerIndex)
        val sampledNextHands = if (players[nextActor].team != players[playerIndex].team) {
            samplePossibleOpponentHands(
                unseen,
                players[nextActor].hand.size,
                playerIndex,
                sampleCount = simulationThreatSamplesByTeam[players[playerIndex].team]
                    ?: GuanDanPolicyDefaults.UNKNOWN_HAND_SAMPLES
            )
        } else emptyList()
        val passEvidenceStrength = simulationPassEvidenceByTeam[players[playerIndex].team]
            ?: 0.0
        val weightedNextHands = applyPassEvidenceWeights(
            sampledNextHands, threatCandidates, nextActor, passEvidenceStrength
        )
        val nearOutSamplesByOpponent = if (players[playerIndex].team in simulationNearOutFinishProbabilityTeams) {
            players.indices.filter { opponentIndex ->
                players[opponentIndex].team != players[playerIndex].team &&
                    players[opponentIndex].finishedOrder == null &&
                    players[opponentIndex].hand.size in 1..3
            }.associateWith { opponentIndex ->
                samplePossibleOpponentHands(
                    unseen,
                    players[opponentIndex].hand.size,
                    opponentIndex,
                    sampleCount = simulationThreatSamplesByTeam[players[playerIndex].team]
                        ?: GuanDanPolicyDefaults.UNKNOWN_HAND_SAMPLES
                )
            }
        } else emptyMap()
        val threatCache = mutableMapOf<String, Double>()
        val best = options.minWithOrNull(
            compareBy<EvaluatedPlay> { play ->
                strategicPlayCost(playerIndex, hand, play, estimateRemainingHands, threatCandidates, weightedNextHands, nearOutSamplesByOpponent, nextActor, threatCache)
            }.thenBy { it.primaryValue }.thenBy { it.cards.size }
        )!!
        return best to strategicPlayCost(playerIndex, hand, best, estimateRemainingHands, threatCandidates, weightedNextHands, nearOutSamplesByOpponent, nextActor, threatCache)
    }

    /**
     * Compares the whole remainder first, then prices scarce control cards. The outside-card
     * pool is built from the two-deck inventory minus our hand and exposed plays, so it never
     * reads another player's private hand.
     */
    private fun strategicPlayCost(
        playerIndex: Int,
        hand: List<GuanDanCard>,
        play: EvaluatedPlay,
        estimateRemainingHands: (List<GuanDanCard>) -> Int,
        threatCandidates: List<ThreatCandidate>,
        sampledNextHands: List<SampledOpponentHand>,
        nearOutSamplesByOpponent: Map<Int, List<SampledOpponentHand>>,
        nextActor: Int,
        threatCache: MutableMap<String, Double>
    ): Int {
        val usedIds = play.cards.map { it.id }.toSet()
        val remaining = hand.filterNot { it.id in usedIds }
        val moves = estimateRemainingHands(remaining)
        var score = moves * handCountWeight(playerIndex)

        // Keep bombs and wilds for a real contest. Playing the whole hand always takes priority.
        if (play.isBombLike) {
            val bombCost = when (play.category) {
                PlayCategory.STRAIGHT_FLUSH -> 24
                PlayCategory.JOKER_BOMB -> 40
                else -> 28 + max(0, play.length - 4) * 5
            }
            // Paired JVM tests found a scale of three beats both the previous 2x and old 1x cost.
            val preservationScale = simulationBombPreservationScaleByTeam[players[playerIndex].team]
                ?: GuanDanPolicyDefaults.BOMB_PRESERVATION_SCALE
            score += (bombCost * preservationScale).roundToInt()
        }
        val wildCardCost = simulationWildCardCostByTeam[players[playerIndex].team]
            ?: GuanDanPolicyDefaults.WILD_SUBSTITUTION_COST
        val wildSubstitutions = if (players[playerIndex].team in simulationChargePrintedWildSinglesByTeam) {
            play.cards.count { it.isWild(levelRank) }
        } else wildSubstitutionCount(play)
        score += wildSubstitutions * wildCardCost
        val controlValueScale = simulationControlValueScaleByTeam[players[playerIndex].team]
            ?: GuanDanPolicyDefaults.CONTROL_CARD_COST_SCALE
        score += (play.cards.sumOf { controlValue(it) } * controlValueScale).roundToInt()

        val partner = players[partnerOf(playerIndex)]
        val partnerCards = partner.hand.size
        if (currentTrick == null && partnerCards in 1..10) {
            val partnerType = lastPlayByPlayer[partnerOf(playerIndex)]?.category
            if (partnerType != null && play.category == partnerType) {
                score -= simulationPartnerShapeLeadBonusByTeam[players[playerIndex].team]
                    ?: GuanDanPolicyDefaults.PARTNER_SHAPE_LEAD_BONUS
            }
            if (partnerCards == 1 && play.category == PlayCategory.SINGLE) score -= 7
        }

        if (currentTrick == null && !play.isBombLike) {
            val opponents = players.indices.filter { players[it].team != players[playerIndex].team }
            val passed = opponents.sumOf { passedCategoriesByPlayer[it][play.category] ?: 0 }
            score -= minOf(12, passed * 3)
        }

        val leader = trickLeader
        val leaderFinished = leader?.let { players[it].finishedOrder != null } == true
        val enemyLeaderFinished = leaderFinished && leader?.let { players[it].team != players[playerIndex].team } == true
        val enemyPartnerNearOut = leader?.let { players[partnerOf(it)].hand.size <= 10 } == true
        if (currentTrick != null && enemyLeaderFinished && enemyPartnerNearOut) {
            // Blocking the borrow after an opponent goes out can prevent a double-down.
            score -= 80
        }

        if (sampledNextHands.isNotEmpty()) {
            val threatProbability = probabilityNextPlayerCanBeat(
                play, threatCandidates, sampledNextHands, nextActor, playerIndex, threatCache
            )
            val threatWeight = simulationThreatWeightsByTeam[players[playerIndex].team]
                ?: GuanDanPolicyDefaults.THREAT_WEIGHT
            score += (threatWeight * threatProbability).roundToInt()
        }
        if (players[playerIndex].team in tacticalTeams) {
            val opponents = players.filter { it.team != players[playerIndex].team && it.finishedOrder == null }
            val danger = opponents.minOfOrNull { it.hand.size } ?: 27
            if (moves == 1) {
                // A control followed by a complete final combination is worth spending now.
                if (play.isBombLike) score -= simulationBombFinishBonusByTeam[players[playerIndex].team]
                    ?: GuanDanPolicyDefaults.BOMB_FINISH_BONUS
                if (play.category == PlayCategory.SINGLE) score -= 3 * controlValue(play.cards.single())
            }
            if (!play.isBombLike) {
                val nearOutOpponents = players.indices.filter { opponentIndex ->
                    players[opponentIndex].team != players[playerIndex].team &&
                        players[opponentIndex].finishedOrder == null &&
                        players[opponentIndex].hand.size == play.cards.size &&
                        players[opponentIndex].hand.size <= 3
                }
                if (nearOutOpponents.isNotEmpty()) {
                    val (lowCardPenalty, highCardPenalty) =
                        simulationNearOutBlockPenaltiesByTeam[players[playerIndex].team]
                            ?: (GuanDanPolicyDefaults.NEAR_OUT_LOW_CARD_PENALTY to GuanDanPolicyDefaults.NEAR_OUT_HIGH_CARD_PENALTY)
                    val penalty = if (play.primaryValue < 14) lowCardPenalty else highCardPenalty
                    if (players[playerIndex].team in simulationNearOutFinishProbabilityTeams) {
                        val probabilityNoOpponentFinishes = nearOutOpponents.fold(1.0) { noFinishProbability, opponentIndex ->
                            val probability = probabilityOpponentFinishesByBeating(
                                play,
                                opponentIndex,
                                playerIndex,
                                threatCandidates,
                                nearOutSamplesByOpponent[opponentIndex].orEmpty(),
                                threatCache
                            )
                            noFinishProbability * (1.0 - probability)
                        }
                        score += (penalty * (1.0 - probabilityNoOpponentFinishes)).roundToInt()
                    } else score += penalty
                }
                if (currentTrick == null) {
                    score -= play.cards.size * 4
                    if (partnerCards in 1..2 && partnerCards == play.cards.size && danger > 2 && play.primaryValue < 11) score -= 45
                }
                if (moves > 1 && danger > 3 && play.cards.any { c -> hand.count { it.rank == c.rank && !it.isWild(levelRank) } >= 4 }) score += 75
            } else if (moves > 1 && danger > 5) {
                score += if (currentTrick == null) 90 else 60
            }
        }
        return score
    }

    private fun handCountWeight(playerIndex: Int): Int =
        simulationHandCountWeightByTeam[players[playerIndex].team] ?: GuanDanPolicyDefaults.HAND_COUNT_WEIGHT

    internal fun wildSubstitutionCount(play: EvaluatedPlay): Int =
        (play.cards.count { it.isWild(levelRank) } - if (play.category == PlayCategory.SINGLE) 1 else 0)
            .coerceAtLeast(0)

    private fun controlValue(card: GuanDanCard): Int {
        val value = cardValue(card)
        return when {
            card.rank == Rank.BIG_JOKER -> 13
            card.rank == Rank.SMALL_JOKER -> 10
            card.rank == levelRank -> 9
            value >= rankValue(Rank.ACE) -> 7
            value >= rankValue(Rank.KING) -> 5
            value >= rankValue(Rank.QUEEN) -> 3
            else -> 0
        }
    }

    private fun nextActivePlayerIndex(playerIndex: Int): Int {
        var next = (playerIndex + 1) % players.size
        while (players[next].finishedOrder != null && next != playerIndex) next = (next + 1) % players.size
        return next
    }

    private fun probabilityNextPlayerCanBeat(
        play: EvaluatedPlay,
        threatCandidates: List<ThreatCandidate>,
        sampledHands: List<SampledOpponentHand>,
        nextActor: Int,
        leaderIndex: Int,
        cache: MutableMap<String, Double>
    ): Double {
        val key = "${play.category}:${play.length}:${play.primaryValue}"
        return cache.getOrPut(key) {
            val possibleBeaters = threatCandidates.filter { canBeat(it.play, play) }
            if (possibleBeaters.isEmpty()) return@getOrPut 0.0
            var totalWeight = 0.0
            var threatenedWeight = 0.0
            sampledHands.forEach { hand ->
                val weight = hand.evidenceWeight
                totalWeight += weight
                if (possibleBeaters.any { candidate ->
                    candidate.cardIds.all { it in hand.cardIds } &&
                        isPermittedWildUse(candidate.play, hand.cards, nextActor, target = play, leaderIndex = leaderIndex)
                }) threatenedWeight += weight
            }
            if (totalWeight == 0.0) {
                // Avoid claiming zero threat when every sample conflicts with observed behavior.
                sampledHands.count { hand ->
                    possibleBeaters.any { candidate ->
                        candidate.cardIds.all { it in hand.cardIds } &&
                            isPermittedWildUse(candidate.play, hand.cards, nextActor, target = play, leaderIndex = leaderIndex)
                    }
                }
                    .toDouble() / sampledHands.size
            } else threatenedWeight / totalWeight
        }
    }

    /** Reweights unseen-card samples once per decision using public passes over enemy leads. */
    private fun applyPassEvidenceWeights(
        sampledHands: List<SampledOpponentHand>,
        threatCandidates: List<ThreatCandidate>,
        nextActor: Int,
        strength: Double
    ): List<SampledOpponentHand> {
        if (sampledHands.isEmpty() || strength <= 0.0) return sampledHands
        val informativePasses = passedTricksByPlayer[nextActor].filter { observation ->
            players[observation.leaderIndex].team != players[nextActor].team
        }
        if (informativePasses.isEmpty()) return sampledHands
        val disagreementWeight = strength.coerceIn(0.0, 1.0)
        return sampledHands.map { hand ->
            var weight = 1.0
            informativePasses.forEach { observation ->
                val couldBeatPastLead = threatCandidates.any { candidate ->
                    candidate.play.cards.none { it.isWild(levelRank) } &&
                        canBeat(candidate.play, observation.play) &&
                        candidate.cardIds.all { it in hand.cardIds }
                }
                if (couldBeatPastLead) weight *= disagreementWeight
            }
            hand.copy(evidenceWeight = weight)
        }
    }

    private fun probabilityOpponentFinishesByBeating(
        play: EvaluatedPlay,
        opponentIndex: Int,
        leaderIndex: Int,
        threatCandidates: List<ThreatCandidate>,
        sampledHands: List<SampledOpponentHand>,
        cache: MutableMap<String, Double>
    ): Double {
        if (sampledHands.isEmpty()) return 0.0
        val key = "finish:$opponentIndex:${play.category}:${play.length}:${play.primaryValue}"
        return cache.getOrPut(key) {
            val handSize = players[opponentIndex].hand.size
            val finishers = threatCandidates.filter { candidate ->
                candidate.play.cards.size == handSize && canBeat(candidate.play, play)
            }
            if (finishers.isEmpty()) return@getOrPut 0.0
            var totalWeight = 0.0
            var finishingWeight = 0.0
            sampledHands.forEach { sample ->
                val weight = sample.evidenceWeight
                totalWeight += weight
                if (finishers.any { candidate ->
                        candidate.cardIds.all { it in sample.cardIds } &&
                            isPermittedWildUse(
                                candidate.play,
                                sample.cards,
                                opponentIndex,
                                target = play,
                                leaderIndex = leaderIndex
                            )
                    }) finishingWeight += weight
            }
            if (totalWeight == 0.0) 0.0 else finishingWeight / totalWeight
        }
    }

    /** Sample only the known next actor's hand size from the unseen pool, never from hidden state. */
    private fun samplePossibleOpponentHands(
        unseen: List<GuanDanCard>,
        handSize: Int,
        actorIndex: Int,
        sampleCount: Int = 48
    ): List<SampledOpponentHand> {
        if (unseen.isEmpty() || handSize <= 0) return emptyList()
        val stableSeed = unseen.sortedBy { it.id }.fold(31 * levelRank.ordinal + actorIndex) { seed, card ->
            31 * seed + card.id
        }
        val random = Random(stableSeed)
        val sampleSize = handSize.coerceAtMost(unseen.size)
        return List(sampleCount) {
            // Partial Fisher-Yates draws a uniformly random subset without shuffling the
            // unused tail of the unseen-card pool on every sample.
            val swaps = HashMap<Int, Int>(sampleSize * 2)
            val cards = ArrayList<GuanDanCard>(sampleSize)
            repeat(sampleSize) { index ->
                val selectedIndex = random.nextInt(index, unseen.size)
                val selectedCardIndex = swaps[selectedIndex] ?: selectedIndex
                val displacedCardIndex = swaps[index] ?: index
                swaps[selectedIndex] = displacedCardIndex
                swaps[index] = selectedCardIndex
                cards += unseen[selectedCardIndex]
            }
            SampledOpponentHand(cards, cards.mapTo(mutableSetOf()) { it.id })
        }
    }

    private fun cardsOutsideHandAndPlayed(hand: List<GuanDanCard>): List<GuanDanCard> {
        val unavailable = (hand.asSequence() + playedCards.asSequence()).map { it.id }.toHashSet()
        return createDeck().filterNot { it.id in unavailable }
    }

    /**
     * Build a reusable bounded exact-cover estimator for all candidate remainders of one hand.
     * Each physical card is assigned to exactly one legal group. This avoids letting a greedy
     * grouping order dominate the primary strategic score. If the memoized search reaches its
     * state budget, a deterministic multi-order greedy estimate supplies a bounded fallback.
     */
    private fun handCountEstimator(
        hand: List<GuanDanCard>,
        candidates: List<EvaluatedPlay>,
        policyPlayerIndex: Int? = null,
        queryRemainders: List<List<GuanDanCard>>? = null
    ): (List<GuanDanCard>) -> Int {
        if (hand.isEmpty()) return { 0 }
        val indexById = hand.mapIndexed { index, card -> card.id to index }.toMap()
        val groups = candidates.asSequence()
            .filter { candidate ->
                candidate.category != PlayCategory.SINGLE && candidate.category != PlayCategory.PASS &&
                    candidate.cards.size <= hand.size && candidate.cards.all { it.id in indexById }
            }
            .distinctBy(::playKey)
            .map { candidate ->
                candidate to candidate.cards.fold(0L) { mask, card -> mask or (1L shl indexById.getValue(card.id)) }
            }
            .toList()
        val orders = listOf(
            compareByDescending<Pair<EvaluatedPlay, Long>> { it.first.cards.size }
                .thenByDescending { groupPriority(it.first.category) }
                .thenBy { it.first.primaryValue },
            compareByDescending<Pair<EvaluatedPlay, Long>> { groupPriority(it.first.category) }
                .thenByDescending { it.first.cards.size }
                .thenBy { it.first.primaryValue },
            compareByDescending<Pair<EvaluatedPlay, Long>> { it.first.cards.size }
                .thenBy { roughCost(it.first) }
        )
        val orderedGroups = orders.map { order -> groups.sortedWith(order) }
        val groupsByCard = Array(hand.size) { index ->
            groups.filter { (_, mask) -> mask and (1L shl index) != 0L }
                .sortedWith(compareByDescending<Pair<EvaluatedPlay, Long>> { it.first.cards.size }
                    .thenByDescending { groupPriority(it.first.category) }
                    .thenBy { it.first.primaryValue })
        }
        val singleMasks = LongArray(hand.size) { 1L shl it }
        val exactMemo = HashMap<Long, Int>()
        var visitedStates = 0
        var greedyFallbackStates = 0
        val stateLimit = if (policyPlayerIndex == null) 24_000 else 6_000

        fun cardsInMask(mask: Long): List<GuanDanCard> = hand.filterIndexed { index, _ ->
            mask and (1L shl index) != 0L
        }

        val stateLegalityCache = HashMap<Long, MutableMap<String, Boolean>>()
        fun canGroupInState(play: EvaluatedPlay, mask: Long): Boolean {
            if (policyPlayerIndex == null || play.cards.none { it.isWild(levelRank) }) return true
            val cache = stateLegalityCache.getOrPut(mask) { HashMap() }
            return cache.getOrPut(playKey(play)) {
                isPermittedWildUse(
                    play,
                    cardsInMask(mask),
                    policyPlayerIndex,
                    target = null,
                    leaderIndex = null
                )
            }
        }

        fun greedyEstimate(mask: Long): Int = orderedGroups.minOf { ordered ->
            var remaining = mask
            var count = 0
            for ((play, groupMask) in ordered) {
                if (groupMask and remaining == groupMask && canGroupInState(play, remaining)) {
                    remaining = remaining xor groupMask
                    count++
                }
            }
            count + java.lang.Long.bitCount(remaining)
        }

        lateinit var solve: (Long) -> Int
        solve = { remaining ->
            if (remaining == 0L) 0
            else exactMemo[remaining] ?: run {
                if (visitedStates >= stateLimit) {
                    greedyFallbackStates++
                    greedyEstimate(remaining)
                } else {
                    visitedStates++
                    var fewestOptions = Int.MAX_VALUE
                    var chosenIndex = -1
                    var chosenOptions: List<Long> = emptyList()
                    var bits = remaining
                    while (bits != 0L) {
                        val bit = java.lang.Long.lowestOneBit(bits)
                        val index = java.lang.Long.numberOfTrailingZeros(bit)
                        val possibleGroups = groupsByCard[index].filter { (_, groupMask) ->
                            groupMask and remaining == groupMask
                        }
                        val available = possibleGroups.asSequence()
                            .filter { (play, _) -> canGroupInState(play, remaining) }
                            .map { it.second }
                            .toMutableList()
                        available += singleMasks[index]
                        val optionCount = possibleGroups.size + 1
                        if (optionCount < fewestOptions) {
                            fewestOptions = optionCount
                            chosenIndex = index
                            chosenOptions = available.distinct()
                        }
                        bits = bits xor bit
                        if (fewestOptions == 1) break
                    }
                    if (chosenIndex < 0) java.lang.Long.bitCount(remaining)
                    else chosenOptions.minOf { groupMask -> 1 + solve(remaining xor groupMask) }
                        .also { exactMemo[remaining] = it }
                }
            }
        }

        fun maskFor(subset: List<GuanDanCard>): Long = subset.fold(0L) { current, card ->
                val index = indexById[card.id]
                if (index == null) current else current or (1L shl index)
            }

        // Resolve a known set of candidate remainders in a canonical order before any
        // scores are requested. Otherwise the first candidates queried can consume the
        // shared state budget and receive more exact search than later candidates.
        val precomputed = HashMap<Long, Int>()
        if (policyPlayerIndex != null) {
            queryRemainders.orEmpty().map(::maskFor).distinct().sorted().forEach { mask ->
                precomputed[mask] = solve(mask)
            }
        }

        return { subset ->
            val mask = maskFor(subset)
            (precomputed[mask] ?: solve(mask)).also {
                if (policyPlayerIndex != null) {
                    lastPolicyEstimateObservation = PolicyHandEstimateObservation(
                        it, visitedStates, greedyFallbackStates
                    )
                }
            }
        }
    }

    private var lastPolicyEstimateObservation = PolicyHandEstimateObservation(0, 0, 0)

    internal fun estimateHandCount(hand: List<GuanDanCard>, candidates: List<EvaluatedPlay>): Int =
        handCountEstimator(hand, candidates)(hand)

    internal fun estimatePolicyHandCount(hand: List<GuanDanCard>, playerIndex: Int): Int =
        handCountEstimator(hand, generateCandidatePlays(hand), playerIndex, listOf(hand))(hand)

    internal fun estimatePolicyHandCountsInQueryOrder(
        hand: List<GuanDanCard>,
        subsets: List<List<GuanDanCard>>,
        playerIndex: Int
    ): List<PolicyHandEstimateObservation> {
        val estimator = handCountEstimator(hand, generateCandidatePlays(hand), playerIndex, subsets)
        return subsets.map { subset ->
            estimator(subset)
            lastPolicyEstimateObservation
        }
    }

    private fun applyPlay(playerIndex: Int, play: EvaluatedPlay) {
        recordPatternPlayChoice(playerIndex, play)
        val ids = play.cards.map { it.id }.toSet()
        players = players.mapIndexed { index, player ->
            if (index == playerIndex) {
                val remaining = player.hand.filterNot { it.id in ids }
                val arrangedRemaining = if (player.isHuman) arrangeHand(remaining, handArrangementMode) else remaining.sortedForHand()
                player.copy(
                    hand = arrangedRemaining,
                    lastAction = "${play.description} ${play.cards.joinToString(" ") { it.shortName(levelRank) }}"
                )
            } else player
        }
        currentTrick = play
        trickLeader = playerIndex
        playedCards.addAll(play.cards)
        lastPlayByPlayer[playerIndex] = play
        val playedCounts = playedCategoriesByPlayer[playerIndex]
        playedCounts[play.category] = (playedCounts[play.category] ?: 0) + 1
        if (play.isBombLike) bombPlaysByPlayer[playerIndex] = (bombPlaysByPlayer[playerIndex] ?: 0) + 1
        passCount = 0
        selectedCardIds = emptySet()
        hint = null
        hintPopupVisible = false
        message = "${players[playerIndex].name}出了${play.description}"
        handlePlayerMaybeFinished(playerIndex)
        appendReportIfNeeded(playerIndex)
        if (!gameOver) advanceTurn()
    }

    private fun recordPatternPlayChoice(playerIndex: Int, play: EvaluatedPlay) {
        val cardsAfterPlay = players[playerIndex].hand.size - play.cards.size
        val weight = patternPlayChoiceWeight(currentTrick == null, cardsAfterPlay)
        if (weight < 0.5) return
        val evidence = patternEvidenceByPlayer[playerIndex].getOrPut(play.category) { MutablePatternEvidence() }
        evidence.positiveWeight += weight
        evidence.positiveEvents++
    }

    private fun applyPass(playerIndex: Int) {
        currentTrick?.let { trick ->
            val counts = passedCategoriesByPlayer[playerIndex]
            counts[trick.category] = (counts[trick.category] ?: 0) + 1
            trickLeader?.let { leader ->
                passedTricksByPlayer[playerIndex].add(
                    PassObservation(
                        play = trick,
                        leaderIndex = leader,
                        handSizeAtPass = players[playerIndex].hand.size,
                        unknownCardsAtPass = cardsOutsideHandAndPlayed(players[0].hand)
                    )
                )
            }
        }
        players = players.mapIndexed { index, player ->
            if (index == playerIndex) player.copy(lastAction = "不出") else player
        }
        selectedCardIds = emptySet()
        hint = null
        hintPopupVisible = false
        passCount++
        message = "${players[playerIndex].name}选择不出"

        val activeCount = players.count { it.finishedOrder == null }
        val leader = trickLeader
        val leaderHasFinished = leader?.let { players[it].finishedOrder != null } == true
        val passesNeeded = if (leaderHasFinished) activeCount else max(1, activeCount - 1)
        if (passCount >= passesNeeded) {
            val resolvedLeader = leader ?: nextActiveFrom(playerIndex)
            currentTrick = null
            trickLeader = null
            passCount = 0
            currentPlayer = if (players[resolvedLeader].finishedOrder == null) {
                resolvedLeader
            } else {
                val teammate = partnerOf(resolvedLeader)
                if (players[teammate].finishedOrder == null) teammate else nextActiveFrom(resolvedLeader)
            }
            message = "${players[currentPlayer].name}接风，重新领出。"
            return
        }
        advanceTurn()
    }

    private fun handlePlayerMaybeFinished(playerIndex: Int) {
        if (players[playerIndex].hand.isNotEmpty()) return
        val order = finishedOrder.size + 1
        finishedOrder.add(playerIndex)
        players = players.mapIndexed { index, player ->
            if (index == playerIndex) player.copy(finishedOrder = order, lastAction = "第${order}名走完") else player
        }

        if (finishedOrder.size == 2 && players[finishedOrder[0]].team == players[finishedOrder[1]].team) {
            completeRemainingOrderFrom(playerIndex)
            finishRound(levelStep = 3)
            return
        }

        if (players.count { it.finishedOrder == null } == 1) {
            completeRemainingOrderFrom(playerIndex)
            val teammateOrder = finishedOrder.indexOf(partnerOf(finishedOrder.first())) + 1
            finishRound(levelStep = levelStepForPartnerPlacement(teammateOrder))
            return
        }
    }

    private fun completeRemainingOrderFrom(startIndex: Int) {
        var cursor = startIndex
        while (finishedOrder.size < 4) {
            cursor = (cursor + 1) % 4
            if (cursor !in finishedOrder) {
                val order = finishedOrder.size + 1
                finishedOrder.add(cursor)
                players = players.mapIndexed { index, player ->
                    if (index == cursor) player.copy(finishedOrder = order, lastAction = "第${order}名") else player
                }
            }
        }
    }

    private fun finishRound(levelStep: Int) {
        val firstTeam = players[finishedOrder.first()].team
        lastFinishedOrder = finishedOrder.toList()
        val passedAce = levelRank == Rank.ACE && teamLevels[firstTeam] == Rank.ACE && levelStep >= 2
        val previousLevel = teamLevels[firstTeam]
        teamLevels[firstTeam] = advanceLevel(teamLevels[firstTeam], levelStep)
        levelRank = teamLevels[firstTeam]
        currentLevelTeam = firstTeam
        if (passedAce) matchWinnerTeam = firstTeam
        roundSummary = GameRoundSummary(
            winnerTeam = firstTeam,
            previousLevel = previousLevel,
            upgradedLevel = levelRank,
            levelStep = levelStep,
            placements = finishedOrder.toList(),
            matchWon = passedAce
        )
        roundSummaryVisible = true
        gameOver = true
        message = if (passedAce) {
            "打A成功，${teamName(firstTeam)}赢得本局！"
        } else {
            "本副结束，${teamName(firstTeam)}获胜，升${levelStep}级。下副级牌 ${levelRank.label}。"
        }
    }

    private fun advanceTurn() {
        if (gameOver) return
        currentPlayer = nextActiveFrom(currentPlayer)
    }

    private fun nextActiveFrom(index: Int): Int {
        var next = (index + 1) % 4
        while (players[next].finishedOrder != null) {
            next = (next + 1) % 4
        }
        return next
    }

    internal fun levelStepForPartnerPlacement(partnerPlacement: Int): Int = when (partnerPlacement) {
        2 -> 3
        3 -> 2
        else -> 1
    }

    private fun initialPlayers(): List<PlayerState> = listOf(
        PlayerState("您", team = 0, isHuman = true),
        PlayerState("下家机器人", team = 1, isHuman = false),
        PlayerState("对家机器人", team = 0, isHuman = false),
        PlayerState("上家机器人", team = 1, isHuman = false)
    )

    private fun partnerOf(index: Int): Int = (index + 2) % 4

    private fun teamName(team: Int): String = if (team == 0) "您方" else "对方"

    private fun advanceLevel(rank: Rank, step: Int): Rank {
        val current = rankCycle.indexOf(rank).coerceAtLeast(0)
        return rankCycle[(current + step).coerceAtMost(rankCycle.lastIndex)]
    }

    private fun applyTributeIfNeeded(previousOrder: List<Int>): String? {
        if (previousOrder.size < 4) return null
        val first = previousOrder[0]
        val second = previousOrder[1]
        val firstTeam = players[first].team
        val doubleDown = players[second].team == firstTeam

        if (doubleDown) {
            val givers = previousOrder.filter { players[it].team != firstTeam }
            if (givers.flatMap { players[it].hand }.count { it.rank == Rank.BIG_JOKER } >= 2) {
                currentPlayer = first
                return "双下方双大王抗贡。新局级牌 ${levelRank.label}，${players[currentPlayer].name}先出牌。"
            }
            val doubleTribute = transferDoubleTributes(givers, listOf(first, second)) ?: return null
            currentPlayer = doubleTribute.first
            return "双下进贡：${doubleTribute.second}。${players[currentPlayer].name}先出牌。"
        }

        val giver = previousOrder[3]
        if (players[giver].hand.count { it.rank == Rank.BIG_JOKER } >= 2) {
            currentPlayer = first
            return "${players[giver].name}双大王抗贡。新局级牌 ${levelRank.label}，${players[currentPlayer].name}先出牌。"
        }
        val detail = transferTribute(giver, first) ?: return null
        currentPlayer = giver
        return "末游进贡：$detail。${players[currentPlayer].name}先出牌。"
    }

    /** Both tribute cards are revealed and ranked before they are assigned to the two receivers. */
    private fun transferDoubleTributes(givers: List<Int>, receivers: List<Int>): Pair<Int, String>? {
        if (givers.size != 2 || receivers.size != 2) return null
        val contributions = givers.map { giver ->
            val card = players[giver].hand.filterNot { it.isWild(levelRank) }
                .maxWithOrNull(compareBy<GuanDanCard> { cardValue(it) }.thenBy { it.id })
                ?: return null
            Triple(giver, card, cardValue(card))
        }.sortedWith(compareByDescending<Triple<Int, GuanDanCard, Int>> { it.third }.thenBy { it.first })

        val mutableHands = players.map { it.hand.toMutableList() }
        contributions.forEach { (giver, card, _) -> mutableHands[giver].removeAll { it.id == card.id } }
        val details = mutableListOf<String>()
        contributions.forEachIndexed { index, (giver, tribute, _) ->
            val receiver = receivers[index]
            val receiverHand = mutableHands[receiver]
            receiverHand.add(tribute)
            val returned = chooseReturnCard(receiverHand, tribute.id, receiver) ?: return null
            receiverHand.removeAll { it.id == returned.id }
            mutableHands[giver].add(returned)
            details += "${players[giver].name}进${tribute.shortName(levelRank)}给${players[receiver].name}，还${returned.shortName(levelRank)}"
        }
        players = players.mapIndexed { index, player ->
            val action = contributions.firstOrNull { it.first == index }?.let { "进贡 ${it.second.shortName(levelRank)}" }
                ?: "已发牌"
            player.copy(hand = mutableHands[index].sortedForHand(), lastAction = action)
        }
        // The contributor of the larger tribute leads. Equal cards follow the documented
        // positional tie-break: the upper player's next seat leads.
        val sameTribute = contributions[0].third == contributions[1].third
        val firstContributor = if (sameTribute) (receivers[0] + 1) % players.size else contributions[0].first
        return firstContributor to details.joinToString("；")
    }

    private fun transferTribute(giver: Int, receiver: Int): String? {
        val tribute = players[giver].hand
            .filterNot { it.isWild(levelRank) }
            .maxWithOrNull(compareBy<GuanDanCard> { cardValue(it) }.thenBy { it.id })
            ?: return null

        var giverHand = players[giver].hand.filterNot { it.id == tribute.id }.toMutableList()
        var receiverHand = (players[receiver].hand + tribute).toMutableList()
        val returnCard = chooseReturnCard(receiverHand, tribute.id, receiver) ?: return null
        receiverHand = receiverHand.filterNot { it.id == returnCard.id }.toMutableList()
        giverHand.add(returnCard)

        players = players.mapIndexed { index, player ->
            when (index) {
                giver -> player.copy(
                    hand = giverHand.sortedForHand(),
                    lastAction = "进贡 ${tribute.shortName(levelRank)}"
                )
                receiver -> player.copy(
                    hand = receiverHand.sortedForHand(),
                    lastAction = "收贡 ${tribute.shortName(levelRank)}，还 ${returnCard.shortName(levelRank)}"
                )
                else -> player
            }
        }
        return "${players[giver].name}进${tribute.shortName(levelRank)}给${players[receiver].name}，还${returnCard.shortName(levelRank)}"
    }

    private fun chooseReturnCard(hand: List<GuanDanCard>, tributeId: Int, playerIndex: Int): GuanDanCard? {
        val candidates = hand.filter { it.id != tributeId }
        val eligible = candidates.filter { !it.isJoker() && !it.isWild(levelRank) && it.rank.baseValue <= 10 }
        if (eligible.isEmpty()) {
            return candidates.filterNot { it.isWild(levelRank) }
                .minWithOrNull(compareBy<GuanDanCard> { cardValue(it) }.thenBy { it.id })
                ?: candidates.minWithOrNull(compareBy<GuanDanCard> { cardValue(it) }.thenBy { it.id })
        }
        val pool = eligible
        if (pool.isEmpty()) return null

        val returnRemainders = pool.map { card -> hand.filterNot { it.id == card.id } }
        val estimateRemainingHands = if (players[playerIndex].team in simulationLegacyTributeEstimatorTeams) {
            val fixedPlans = generateCandidatePlays(hand).filter { isPermittedWildUse(it, hand, playerIndex) }
            handCountEstimator(hand, fixedPlans)
        } else {
            tributeReturnHandEstimator(hand, playerIndex, returnRemainders)
        }
        val unseen = cardsOutsideHandAndPlayed(hand)
        val unseenWilds = unseen.count { it.isWild(levelRank) }
        return pool.minWithOrNull(
            compareBy<GuanDanCard> { card ->
                val remaining = hand.filterNot { it.id == card.id }
                var score = estimateRemainingHands(remaining) * 100
                val sameRankOutside = unseen.count { !it.isWild(levelRank) && it.rank == card.rank }
                if (sameRankOutside + unseenWilds >= 3) score += 5
                if (card.rank.baseValue in 5..10) score += 4
                score + controlValue(card)
            }.thenBy { cardValue(it) }.thenBy { it.id }
        )
    }

    private fun tributeReturnHandEstimator(
        hand: List<GuanDanCard>,
        playerIndex: Int,
        queryRemainders: List<List<GuanDanCard>>
    ): (List<GuanDanCard>) -> Int = handCountEstimator(
        hand,
        generateCandidatePlays(hand),
        playerIndex,
        queryRemainders
    )

    internal fun estimateTributeReturnRemainder(
        hand: List<GuanDanCard>,
        removedCardId: Int,
        playerIndex: Int
    ): Int {
        val remainder = hand.filterNot { it.id == removedCardId }
        return tributeReturnHandEstimator(hand, playerIndex, listOf(remainder))(remainder)
    }

    private fun appendReportIfNeeded(playerIndex: Int) {
        if (gameOver) return
        val remaining = players[playerIndex].hand.size
        if (remaining > 10 || !reportedPlayers.add(playerIndex)) return
        players = players.mapIndexed { index, player ->
            if (index == playerIndex) player.copy(lastAction = "${player.lastAction}，报${remaining}张") else player
        }
        message = "$message，${players[playerIndex].name}报${remaining}张"
    }

    private fun createDeck(): List<GuanDanCard> {
        var id = 0
        val cards = mutableListOf<GuanDanCard>()
        repeat(2) { deck ->
            for (rank in normalRanks) {
                for (suit in listOf(Suit.SPADE, Suit.HEART, Suit.CLUB, Suit.DIAMOND)) {
                    cards.add(GuanDanCard(id++, rank, suit, deck))
                }
            }
            cards.add(GuanDanCard(id++, Rank.SMALL_JOKER, Suit.JOKER, deck))
            cards.add(GuanDanCard(id++, Rank.BIG_JOKER, Suit.JOKER, deck))
        }
        return cards
    }

    private fun buildHintForHuman(): HintResult {
        val hand = players[0].hand
        val best = chooseStrategicPlay(0)
        val opponentMin = players.filter { it.team != players[0].team && it.finishedOrder == null }
            .minOfOrNull { it.hand.size } ?: 0
        val partnerCards = players[2].hand.size
        if (best == null) {
            val analysis = when {
                currentTrick != null && trickLeader == partnerOf(0) ->
                    "队友仍在领出，这里优先让队友继续。建议不压牌，保留自己的组合。"
                legalPolicyPlays(0, hand, currentTrick).isEmpty() ->
                    "当前没有能压过桌面牌的组合。保留控制牌，等待队友或下一轮接风。"
                else -> "当前有牌可管，但拆牌或消耗控制牌的代价较高。建议先过，保留整手结构。"
            }
            return HintResult(
                analysis = analysis,
                suggestedCards = emptyList(),
                play = null,
                references = when {
                    currentTrick != null && trickLeader == partnerOf(0) -> listOf(
                        HintReference("对家领出时的跟牌配合", "对家出的牌，接还是不接？一张表分4种", "https://mp.weixin.qq.com/s/6logDzovEqwjDYrefIO_rQ"),
                        HintReference("按座次判断是否跟牌", "对手出的牌，管还是不管？看你坐在哪", "https://mp.weixin.qq.com/s/o7xLwd8U-1oRqHXo0EGfsg")
                    )
                    legalPolicyPlays(0, hand, currentTrick).isEmpty() -> listOf(
                        HintReference("牌型大小与压牌条件", "掼蛋牌型大小排序", "https://mp.weixin.qq.com/s/xAwfdLJN1iPlFKXYOKD6cA"),
                        HintReference("按座次判断是否跟牌", "对手出的牌，管还是不管？看你坐在哪", "https://mp.weixin.qq.com/s/o7xLwd8U-1oRqHXo0EGfsg")
                    )
                    else -> listOf(
                        HintReference("对家与对手的跟牌取舍", "对手出的牌，管还是不管？看你坐在哪", "https://mp.weixin.qq.com/s/o7xLwd8U-1oRqHXo0EGfsg"),
                        HintReference("先比较整手剩牌与控制力", "掼蛋口诀实战：4句口诀配4手牌，什么时候不灵", "https://mp.weixin.qq.com/s/qm9taX3OqscjJOYvLrsOvw")
                    )
                },
                playerInsights = buildPlayerHintInsights()
            )
        }
        val trickText = currentTrick?.let { "桌面是${it.description}，主值${displayValue(it.primaryValue)}。" } ?: "您是先手，可以主动组织牌型。"
        val riskText = when {
            opponentMin <= 2 -> "对手只剩${opponentMin}张，局势紧张，可以适度动用强牌拦截。"
            partnerCards <= 10 -> "队友还剩${partnerCards}张，结合其先前牌型送牌，尽量避免挡路。"
            else -> "先比较出牌后的整手手数，再保留炸弹、逢人配和大牌控制力。"
        }
        val suggestion = "建议出${best.description}：${best.cards.joinToString(" ") { it.shortName(levelRank) }}。"
        val references = mutableListOf(
            HintReference("比较组合手数与剩牌结构", "掼蛋理牌技巧：两副真牌，三步理完", "https://mp.weixin.qq.com/s/XVdBsa-O3DF96UE-umnagQ")
        )
        if (best.category == PlayCategory.TRIPLE_WITH_PAIR) {
            references += HintReference("三带二时选择合适的对子", "掼蛋三带二技巧：带哪一对？什么时候不带", "https://mp.weixin.qq.com/s/0RCe4dCSVbM7Aa9vbFPMNQ")
        }
        if (best.cards.any { it.isWild(levelRank) } || best.isBombLike) {
            references += HintReference("逢人配和炸弹的取舍", "掼蛋逢人配怎么用：配炸弹、配同花顺还是补顺子", "https://mp.weixin.qq.com/s/TyI0pluIeygyiYiNUufm6w")
        }
        if (currentTrick != null && trickLeader == partnerOf(0)) {
            references += HintReference("对家领出时判断是否接牌", "掼蛋配合技巧：对家出的牌，接还是不接？一张表分4种", "https://mp.weixin.qq.com/s/6logDzovEqwjDYrefIO_rQ")
        } else if (opponentMin <= 2) {
            references += HintReference("头游后的冲挡与名次控制", "掼蛋二游算赢还是输？头游走后冲还是挡", "https://mp.weixin.qq.com/s/AtZM00BoyUknlXxMpjgVuw")
        } else if (partnerCards <= 10) {
            references += HintReference("对家报牌后的送牌配合", "掼蛋配合技巧：对家报牌后，你送什么", "https://mp.weixin.qq.com/s/yXS_tLa9frqKfHfbYztiJA")
        } else {
            references += HintReference("出牌前预留回手路线", "掼蛋口诀实战：4句口诀配4手牌，什么时候不灵", "https://mp.weixin.qq.com/s/qm9taX3OqscjJOYvLrsOvw")
        }
        return HintResult(
            analysis = "$trickText $riskText $suggestion",
            suggestedCards = best.cards,
            play = best,
            references = references.distinctBy { it.url }.take(2),
            playerInsights = buildPlayerHintInsights()
        )
    }

    /** Uses only shown plays, passes, and the public hand counts. Opponent cards stay hidden. */
    private fun buildPlayerHintInsights(): List<PlayerHintInsight> = listOf(
        1 to "下家机器人",
        2 to "对家机器人",
        3 to "上家机器人"
    ).map { (playerIndex, seatLabel) ->
        val handCount = players[playerIndex].hand.size
        val recentEnemyPasses = passedTricksByPlayer[playerIndex]
            .filter { observation ->
                players[observation.leaderIndex].team != players[playerIndex].team
            }
            .takeLast(8)
        val enemyPassesByCategory = recentEnemyPasses
            .groupBy { it.play.category }
        val combinedEvidence = PlayCategory.entries
            .filter { it != PlayCategory.PASS }
            .associateWith { category ->
                val recorded = patternEvidenceByPlayer[playerIndex][category]?.snapshot()
                    ?: PatternBehaviorEvidence(0.0, 0.0, 0, 0)
                var negativeWeight = recorded.negativeWeight
                var qualifiedPasses = recorded.qualifiedPassEvents
                val repeatedPassOpportunities = enemyPassesByCategory[category].orEmpty()
                if (repeatedPassOpportunities.size >= 2) {
                    repeatedPassOpportunities.forEach { observation ->
                        val probability = estimatePassCanBeatProbability(playerIndex, observation)
                        val passWeight = patternPassEvidenceWeight(
                            isOpponentLead = true,
                            sampledCanBeatProbability = probability
                        )
                        if (passWeight > 0.0) {
                            negativeWeight += passWeight
                            qualifiedPasses++
                        }
                    }
                }
                PatternBehaviorEvidence(
                    positiveWeight = recorded.positiveWeight,
                    negativeWeight = negativeWeight,
                    positiveEvents = recorded.positiveEvents,
                    qualifiedPassEvents = qualifiedPasses
                )
            }
        val classified = combinedEvidence.mapNotNull { (category, evidence) ->
            when (classifyPatternTendency(evidence)) {
                PatternTendency.OFTEN_CHOSEN -> Triple(category, evidence, PatternTendency.OFTEN_CHOSEN)
                PatternTendency.OFTEN_PASSED -> Triple(category, evidence, PatternTendency.OFTEN_PASSED)
                PatternTendency.UNCLEAR -> null
            }
        }
        val liked = classified
            .filter { it.third == PatternTendency.OFTEN_CHOSEN }
            .sortedWith(compareByDescending<Triple<PlayCategory, PatternBehaviorEvidence, PatternTendency>> {
                it.second.positiveWeight - it.second.negativeWeight
            }.thenBy { it.first.ordinal })
            .take(2)
            .map { "${it.first.label}（多次主动领出）" }
        val disliked = classified
            .filter { it.third == PatternTendency.OFTEN_PASSED }
            .sortedWith(compareByDescending<Triple<PlayCategory, PatternBehaviorEvidence, PatternTendency>> {
                it.second.negativeWeight - it.second.positiveWeight
            }.thenBy { it.first.ordinal })
            .take(2)
            .map { "${it.first.label}（多次抽样显示有同型可压时仍放过）" }
        val latestPlay = lastPlayByPlayer[playerIndex]
        val estimated = when {
            latestPlay != null -> buildString {
                append("最近公开打出${latestPlay.description}（${latestPlay.cards.size}张），目前余${handCount}张。")
                if (liked.isNotEmpty()) append("主动领出记录支持${liked.joinToString("、")}倾向，可作为出牌参考，具体组合尚不能确认。")
                else append("仅凭这一手无法确认剩余牌型，需结合后续出牌观察。")
            }
            disliked.isNotEmpty() -> "曾多次放过${disliked.joinToString("、")}，可能缺少该型或选择让牌，余${handCount}张，组合待观察。"
            else -> "目前只有公开余牌数${handCount}张，出牌记录不足，暂无法可靠推断组合。"
        }
        PlayerHintInsight(
            seatLabel = seatLabel,
            remainingCards = handCount,
            likedTypes = liked.takeIf { it.isNotEmpty() }?.joinToString("、") ?: "证据不足",
            dislikedTypes = disliked.takeIf { it.isNotEmpty() }?.joinToString("、") ?: "证据不足",
            estimatedHand = estimated
        )
    }

    private fun estimatePassCanBeatProbability(playerIndex: Int, observation: PassObservation): Double {
        observation.estimatedCanBeatProbability?.let { return it }
        val result = if (players[observation.leaderIndex].team == players[playerIndex].team) {
            0.0
        } else {
            val samples = samplePossibleOpponentHands(
                observation.unknownCardsAtPass,
                observation.handSizeAtPass,
                playerIndex,
                sampleCount = 8
            )
            if (samples.isEmpty()) 0.0 else {
                val sameShapeOpportunities = samples.count { sample ->
                    generateCandidatePlays(sample.cards).any { candidate ->
                        candidate.category == observation.play.category &&
                            candidate.length == observation.play.length &&
                            (candidate.category == PlayCategory.SINGLE || candidate.cards.none { it.isWild(levelRank) }) &&
                            canBeat(candidate, observation.play)
                    }
                }
                sameShapeOpportunities.toDouble() / samples.size
            }
        }
        observation.estimatedCanBeatProbability = result
        return result
    }

    private fun roughCost(play: EvaluatedPlay): Int {
        val categoryCost = when (play.category) {
            PlayCategory.SINGLE -> 5
            PlayCategory.PAIR -> 8
            PlayCategory.TRIPLE -> 14
            PlayCategory.TRIPLE_WITH_PAIR -> 20
            PlayCategory.STRAIGHT -> 18
            PlayCategory.PAIR_STRAIGHT -> 22
            PlayCategory.TRIPLE_STRAIGHT -> 26
            PlayCategory.STRAIGHT_FLUSH -> 58
            PlayCategory.BOMB -> 60 + play.length * 8
            PlayCategory.JOKER_BOMB -> 140
            PlayCategory.PASS -> 0
        }
        return categoryCost + play.primaryValue + play.cards.count { it.isWild(levelRank) } * 12
    }

    private fun groupPriority(category: PlayCategory): Int = when (category) {
        PlayCategory.STRAIGHT_FLUSH -> 100
        PlayCategory.JOKER_BOMB,
        PlayCategory.BOMB -> 90
        PlayCategory.PAIR_STRAIGHT -> 80
        PlayCategory.TRIPLE_STRAIGHT -> 70
        PlayCategory.STRAIGHT -> 60
        PlayCategory.TRIPLE_WITH_PAIR -> 55
        PlayCategory.TRIPLE -> 50
        PlayCategory.PAIR -> 40
        PlayCategory.SINGLE,
        PlayCategory.PASS -> 0
    }

    fun legalPlays(hand: List<GuanDanCard>, target: EvaluatedPlay?): List<EvaluatedPlay> {
        val all = generateCandidatePlays(hand)
        return all.filter { canBeat(it, target) }.distinctBy { playKey(it) }
    }

    fun canBeat(play: EvaluatedPlay, target: EvaluatedPlay?): Boolean {
        if (play.isPass) return false
        if (target == null || target.isPass) return true
        if (play.category == PlayCategory.JOKER_BOMB) return target.category != PlayCategory.JOKER_BOMB
        if (target.category == PlayCategory.JOKER_BOMB) return false

        val playPower = bombPower(play)
        val targetPower = bombPower(target)
        if (playPower != null || targetPower != null) {
            if (playPower == null) return false
            if (targetPower == null) return true
            return playPower > targetPower || (playPower == targetPower && play.primaryValue > target.primaryValue)
        }

        return play.category == target.category &&
            play.length == target.length &&
            play.primaryValue > target.primaryValue
    }

    private fun bombPower(play: EvaluatedPlay): Int? = when (play.category) {
        PlayCategory.BOMB -> when (play.length) {
            4 -> 40
            5 -> 50
            6 -> 60
            7 -> 70
            else -> 80
        }
        PlayCategory.STRAIGHT_FLUSH -> 55
        PlayCategory.JOKER_BOMB -> 100
        else -> null
    }

    fun evaluateBest(cards: List<GuanDanCard>): EvaluatedPlay? {
        if (cards.isEmpty()) return null
        return evaluateCards(cards).maxWithOrNull(
            compareBy<EvaluatedPlay> { bombPower(it) ?: 0 }
                .thenBy { it.cards.size }
                .thenBy { it.primaryValue }
        )
    }

    private fun evaluateCards(cards: List<GuanDanCard>): List<EvaluatedPlay> {
        val size = cards.size
        val wildCount = cards.count { it.isWild(levelRank) }
        val fixed = cards.filterNot { it.isWild(levelRank) }
        val countByRank = fixed.groupingBy { it.rank }.eachCount()
        val results = mutableListOf<EvaluatedPlay>()
        val jokerCount = cards.count { it.isJoker() }

        if (size == 1) {
            results.add(EvaluatedPlay(PlayCategory.SINGLE, cards, cardValue(cards.first()), description = "单张"))
        }
        if (size == 2 && canSameRank(countByRank, wildCount, 2)) {
            results.add(EvaluatedPlay(PlayCategory.PAIR, cards, bestSameRankValue(countByRank), description = "对子"))
        }
        if (size == 3 && canSameRank(countByRank, wildCount, 3)) {
            results.add(EvaluatedPlay(PlayCategory.TRIPLE, cards, bestSameRankValue(countByRank), description = "三张"))
        }
        if (size in 4..8 && canSameRank(countByRank, wildCount, size) && jokerCount == 0) {
            results.add(EvaluatedPlay(PlayCategory.BOMB, cards, bestSameRankValue(countByRank), description = "${size}张炸弹"))
        }
        if (size == 4 && jokerCount == 4) {
            results.add(EvaluatedPlay(PlayCategory.JOKER_BOMB, cards, 100, description = "四王炸"))
        }
        if (size == 5) {
            evaluateTripleWithPair(cards, countByRank, wildCount)?.let(results::add)
            evaluateStraight(cards, wildCount)?.let(results::add)
            evaluateStraightFlush(cards, wildCount)?.let(results::add)
        }
        if (size == 6) {
            evaluatePairStraight(cards, countByRank, wildCount)?.let(results::add)
        }
        if (size == 6) {
            evaluateTripleStraight(cards, countByRank, wildCount)?.let(results::add)
        }
        return results
    }

    private fun evaluateTripleWithPair(
        cards: List<GuanDanCard>,
        countByRank: Map<Rank, Int>,
        wildCount: Int
    ): EvaluatedPlay? {
        for (tripleRank in normalRanks) {
            val needTriple = 3 - (countByRank[tripleRank] ?: 0)
            if (needTriple !in 0..wildCount) continue
            val remainingWild = wildCount - needTriple
            val pairPossible = normalRanks.any { pairRank ->
                pairRank != tripleRank && 2 - (countByRank[pairRank] ?: 0) in 0..remainingWild
            }
            if (pairPossible) {
                return EvaluatedPlay(PlayCategory.TRIPLE_WITH_PAIR, cards, rankValue(tripleRank), description = "三带二")
            }
        }
        return null
    }

    private fun evaluateStraight(cards: List<GuanDanCard>, wildCount: Int): EvaluatedPlay? {
        if (cards.any { it.isJoker() } || cards.size != 5) return null
        return straightHighValue(cards, wildCount, sameSuit = false)?.let {
            EvaluatedPlay(PlayCategory.STRAIGHT, cards, it, description = "顺子")
        }
    }

    private fun evaluateStraightFlush(cards: List<GuanDanCard>, wildCount: Int): EvaluatedPlay? {
        if (cards.any { it.isJoker() } || cards.size != 5) return null
        return straightHighValue(cards, wildCount, sameSuit = true)?.let {
            EvaluatedPlay(PlayCategory.STRAIGHT_FLUSH, cards, it, description = "同花顺")
        }
    }

    private fun straightHighValue(cards: List<GuanDanCard>, wildCount: Int, sameSuit: Boolean): Int? {
        val fixed = cards.filterNot { it.isWild(levelRank) }
        if (sameSuit && fixed.map { it.suit }.distinct().size > 1) return null
        val fixedValues = fixed.map { sequenceValue(it.rank) }
        if (fixedValues.distinct().size != fixedValues.size) return null
        val lowAceStraight = listOf(14, 2, 3, 4, 5)
        val windows = listOf(lowAceStraight) +
            (2..10).map { start -> (start until start + 5).toList() }
        return windows.filter { window ->
            fixedValues.all { it in window } && window.count { it !in fixedValues } <= wildCount
        }.maxOfOrNull { window -> if (window == lowAceStraight) 5 else window.last() }
    }

    private fun evaluatePairStraight(
        cards: List<GuanDanCard>,
        countByRank: Map<Rank, Int>,
        wildCount: Int
    ): EvaluatedPlay? {
        if (cards.any { it.isJoker() }) return null
        val pairCount = cards.size / 2
        if (pairCount < 3) return null
        return sequenceWindows(pairCount).filter { window ->
            var needed = 0
            for (value in window) {
                val rank = rankFromSequenceValue(value) ?: return@filter false
                needed += max(0, 2 - (countByRank[rank] ?: 0))
            }
            needed <= wildCount
        }.maxOfOrNull { it.last() }?.let {
            EvaluatedPlay(PlayCategory.PAIR_STRAIGHT, cards, it, description = "${pairCount}连对")
        }
    }

    private fun evaluateTripleStraight(
        cards: List<GuanDanCard>,
        countByRank: Map<Rank, Int>,
        wildCount: Int
    ): EvaluatedPlay? {
        if (cards.any { it.isJoker() }) return null
        val tripleCount = cards.size / 3
        if (tripleCount < 2) return null
        return sequenceWindows(tripleCount).filter { window ->
            var needed = 0
            for (value in window) {
                val rank = rankFromSequenceValue(value) ?: return@filter false
                needed += max(0, 3 - (countByRank[rank] ?: 0))
            }
            needed <= wildCount
        }.maxOfOrNull { it.last() }?.let {
            EvaluatedPlay(PlayCategory.TRIPLE_STRAIGHT, cards, it, description = "${tripleCount}连三张")
        }
    }

    private fun sequenceWindows(size: Int): List<List<Int>> {
        val lowAce = if (size >= 2) listOf(14) + (2 until 2 + size - 1) else emptyList()
        return listOf(lowAce) + (2..(15 - size)).map { start -> (start until start + size).toList() }
    }

    private fun canSameRank(countByRank: Map<Rank, Int>, wildCount: Int, size: Int): Boolean {
        return normalRanks.any { rank -> (countByRank[rank] ?: 0) + wildCount >= size } ||
            countByRank.keys.any { it == Rank.SMALL_JOKER || it == Rank.BIG_JOKER } && wildCount == 0 && countByRank.size == 1
    }

    private fun bestSameRankValue(countByRank: Map<Rank, Int>): Int {
        return countByRank.keys.singleOrNull()?.let(::cardRankValue) ?: rankValue(levelRank)
    }

    private fun generateCandidatePlays(hand: List<GuanDanCard>): List<EvaluatedPlay> {
        val plays = mutableListOf<EvaluatedPlay>()
        val sortedHand = hand.sortedForHand()
        fun add(cards: List<GuanDanCard>) {
            evaluateCards(cards).forEach { plays.add(it) }
        }

        sortedHand.forEach { add(listOf(it)) }
        val byRank = sortedHand.groupBy { it.rank }
        val wilds = sortedHand.filter { it.isWild(levelRank) }
        for (rank in normalRanks + listOf(Rank.SMALL_JOKER, Rank.BIG_JOKER)) {
            val fixed = byRank[rank].orEmpty().filterNot { it.isWild(levelRank) }
            for (size in 2..8) {
                val needed = size - fixed.size
                if (needed in 0..wilds.size) {
                    chooseCards(wilds, needed).forEach { wildChoice ->
                        add((fixed.take(size) + wildChoice).take(size))
                    }
                }
            }
        }
        val jokers = sortedHand.filter { it.isJoker() }
        if (jokers.size == 4) add(jokers)

        generateFullHouses(sortedHand).forEach(::add)
        generateSequences(sortedHand, groupSize = 1, minGroups = 5, maxGroups = 5).forEach(::add)
        generateSequences(sortedHand, groupSize = 2, minGroups = 3, maxGroups = 3).forEach(::add)
        generateSequences(sortedHand, groupSize = 3, minGroups = 2, maxGroups = 2).forEach(::add)

        return plays.distinctBy { playKey(it) }.sortedWith(
            compareBy<EvaluatedPlay> { it.isBombLike }
                .thenBy { it.cards.size }
                .thenBy { it.primaryValue }
        )
    }

    private fun chooseCards(cards: List<GuanDanCard>, count: Int): List<List<GuanDanCard>> {
        if (count < 0 || count > cards.size) return emptyList()
        if (count == 0) return listOf(emptyList())
        val selections = mutableListOf<List<GuanDanCard>>()
        fun collect(start: Int, current: MutableList<GuanDanCard>) {
            if (current.size == count) {
                selections += current.toList()
                return
            }
            val stillNeeded = count - current.size
            for (index in start..cards.size - stillNeeded) {
                current += cards[index]
                collect(index + 1, current)
                current.removeAt(current.lastIndex)
            }
        }
        collect(0, mutableListOf())
        return selections
    }

    private fun generateFullHouses(hand: List<GuanDanCard>): List<List<GuanDanCard>> {
        val byRank = hand.groupBy { it.rank }
        val wilds = hand.filter { it.isWild(levelRank) }
        val results = mutableListOf<List<GuanDanCard>>()
        for (tripleRank in normalRanks) {
            val tripleFixed = byRank[tripleRank].orEmpty().filterNot { it.isWild(levelRank) }.take(3)
            val tripleNeed = 3 - tripleFixed.size
            if (tripleNeed !in 0..wilds.size) continue
            val tripleWildChoices = chooseCards(wilds, tripleNeed)
            for (pairRank in normalRanks) {
                if (pairRank == tripleRank) continue
                val pairFixed = byRank[pairRank].orEmpty().filterNot { it.isWild(levelRank) }.take(2)
                val pairNeed = 2 - pairFixed.size
                tripleWildChoices.forEach { tripleWildCards ->
                    val remainingWilds = wilds.filterNot { wild -> tripleWildCards.any { it.id == wild.id } }
                    if (pairNeed in 0..remainingWilds.size) {
                        chooseCards(remainingWilds, pairNeed).forEach { pairWildCards ->
                            results.add(tripleFixed + tripleWildCards + pairFixed + pairWildCards)
                        }
                    }
                }
            }
        }
        return results
    }

    private fun generateSequences(
        hand: List<GuanDanCard>,
        groupSize: Int,
        minGroups: Int,
        maxGroups: Int
    ): List<List<GuanDanCard>> {
        val wilds = hand.filter { it.isWild(levelRank) }
        val fixedByValue = hand.filterNot { it.isWild(levelRank) || it.isJoker() }
            .groupBy { sequenceValue(it.rank) }
        val results = mutableListOf<List<GuanDanCard>>()
        for (groups in minGroups..maxGroups) {
            for (window in sequenceWindows(groups)) {
                val chosen = mutableListOf<GuanDanCard>()
                var wildNeed = 0
                for (value in window) {
                    val fixed = fixedByValue[value].orEmpty().take(groupSize)
                    chosen.addAll(fixed)
                    wildNeed += groupSize - fixed.size
                }
                if (wildNeed in 0..wilds.size) {
                    chooseCards(wilds, wildNeed).forEach { wildChoice -> results.add(chosen + wildChoice) }
                }

                if (groupSize == 1) {
                    for (suit in listOf(Suit.SPADE, Suit.HEART, Suit.CLUB, Suit.DIAMOND)) {
                        val suited = mutableListOf<GuanDanCard>()
                        var suitedNeed = 0
                        for (value in window) {
                            val card = fixedByValue[value].orEmpty().firstOrNull { it.suit == suit }
                            if (card == null) suitedNeed++ else suited.add(card)
                        }
                        if (suitedNeed in 0..wilds.size) {
                            chooseCards(wilds, suitedNeed).forEach { wildChoice -> results.add(suited + wildChoice) }
                        }
                    }
                }
            }
        }
        return results
    }

    private fun playKey(play: EvaluatedPlay): String {
        val ids = play.cards.map { it.id }.sorted().joinToString(",")
        return "${play.category}-$ids-${play.primaryValue}"
    }

    private fun displayValue(value: Int): String {
        return normalRanks.firstOrNull { rankValue(it) == value }?.label ?: value.toString()
    }

    private fun List<GuanDanCard>.sortedForHand(): List<GuanDanCard> = sortedWith(
        compareByDescending<GuanDanCard> { cardValue(it) }
            .thenBy { it.suit.ordinal }
            .thenBy { it.id }
    )

    private fun cardValue(card: GuanDanCard): Int {
        if (card.rank == Rank.BIG_JOKER) return 200
        if (card.rank == Rank.SMALL_JOKER) return 190
        if (card.rank == levelRank) return 180
        return card.rank.baseValue
    }

    private fun cardRankValue(rank: Rank): Int {
        return when (rank) {
            Rank.BIG_JOKER -> 200
            Rank.SMALL_JOKER -> 190
            else -> rankValue(rank)
        }
    }

    private fun rankValue(rank: Rank): Int {
        return if (rank == levelRank) 15 else rank.baseValue
    }

    private fun sequenceValue(rank: Rank): Int = rank.baseValue

    private fun rankFromSequenceValue(value: Int): Rank? = normalRanks.firstOrNull { it.baseValue == value }
}
