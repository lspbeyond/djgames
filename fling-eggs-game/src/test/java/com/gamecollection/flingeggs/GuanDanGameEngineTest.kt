package com.gamecollection.flingeggs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GuanDanGameEngineTest {
    private val engine = GuanDanGameEngine(Random(1), simulationFirstLeader = 0)

    @Test
    fun convergedAndroidPolicyDefaultsAreExplicitAndStable() {
        assertEquals(100, GuanDanPolicyDefaults.HAND_COUNT_WEIGHT)
        assertEquals(3.0, GuanDanPolicyDefaults.BOMB_PRESERVATION_SCALE, 0.0)
        assertEquals(110, GuanDanPolicyDefaults.BOMB_FINISH_BONUS)
        assertEquals(18, GuanDanPolicyDefaults.WILD_SUBSTITUTION_COST)
        assertEquals(1.0, GuanDanPolicyDefaults.CONTROL_CARD_COST_SCALE, 0.0)
        assertEquals(9, GuanDanPolicyDefaults.PARTNER_SHAPE_LEAD_BONUS)
        assertEquals(3, GuanDanPolicyDefaults.THREAT_WEIGHT)
        assertEquals(48, GuanDanPolicyDefaults.UNKNOWN_HAND_SAMPLES)
        assertEquals(35, GuanDanPolicyDefaults.FINAL_PASS_CONTROL_PENALTY)
        assertEquals(70, GuanDanPolicyDefaults.NEAR_OUT_LOW_CARD_PENALTY)
        assertEquals(12, GuanDanPolicyDefaults.NEAR_OUT_HIGH_CARD_PENALTY)
    }

    @Test
    fun firstLeadIsRandomOutsideDeterministicSimulation() {
        val openings = (0 until 12).map { seed ->
            GuanDanGameEngine(Random(seed)).apply { startNewGame() }.snapshot()
        }
        val leaders = openings.map { it.currentPlayer }
        assertTrue("Opening leaders should vary across shuffled games", leaders.distinct().size > 1)
        assertTrue(leaders.any { it != 0 })
        openings.forEach { snapshot ->
            assertEquals(snapshot.players[snapshot.currentPlayer].team, snapshot.currentLevelTeam)
        }
    }

    @Test
    fun firstRoundLevelMarkerFollowsTheOpeningPlayerTeam() {
        val opening = GuanDanGameEngine(Random(99), simulationFirstLeader = 1)
            .apply { startNewGame() }
            .snapshot()

        assertEquals(1, opening.players[opening.currentPlayer].team)
        assertEquals(1, opening.currentLevelTeam)
    }

    @Test
    fun partnerPlacementDeterminesThreeTwoOrOneLevelPromotion() {
        assertEquals(3, engine.levelStepForPartnerPlacement(2))
        assertEquals(2, engine.levelStepForPartnerPlacement(3))
        assertEquals(1, engine.levelStepForPartnerPlacement(4))
    }

    @Test
    fun patternTendencyUsesRepeatedNetEvidenceAndCannotBeBothLikedAndDisliked() {
        assertEquals(0.8, patternPlayChoiceWeight(isLeading = true, cardsAfterPlay = 10), 0.0)
        assertEquals(0.0, patternPlayChoiceWeight(isLeading = false, cardsAfterPlay = 10), 0.0)
        assertTrue(patternPlayChoiceWeight(isLeading = true, cardsAfterPlay = 0) < 0.5)
        assertEquals(0.0, patternPassEvidenceWeight(isOpponentLead = false, sampledCanBeatProbability = 1.0), 0.0)
        assertEquals(0.0, patternPassEvidenceWeight(isOpponentLead = true, sampledCanBeatProbability = 0.2), 0.0)
        assertEquals(0.75, patternPassEvidenceWeight(isOpponentLead = true, sampledCanBeatProbability = 0.75), 0.0)
        assertEquals(
            PatternTendency.UNCLEAR,
            classifyPatternTendency(PatternBehaviorEvidence(0.8, 0.0, 1, 0))
        )
        assertEquals(
            PatternTendency.OFTEN_CHOSEN,
            classifyPatternTendency(PatternBehaviorEvidence(2.0, 0.2, 2, 1))
        )
        assertEquals(
            PatternTendency.OFTEN_PASSED,
            classifyPatternTendency(PatternBehaviorEvidence(0.3, 1.8, 1, 3))
        )
        assertEquals(
            PatternTendency.UNCLEAR,
            classifyPatternTendency(PatternBehaviorEvidence(1.8, 1.7, 2, 2))
        )
    }

    @Test
    fun turnOrderMovesToTheRightHandSeatThenAroundCounterclockwiseTable() {
        engine.startNewGame()
        assertEquals(0, engine.snapshot().currentPlayer)
        val hint = engine.requestHint()
        assertNotNull(hint.play)
        assertTrue(engine.humanPlaySelected())
        assertEquals(1, engine.snapshot().currentPlayer)
    }

    @Test
    fun redHeartLevelCardCompletesPair() {
        val cards = listOf(
            GuanDanCard(1, Rank.THREE, Suit.SPADE, 0),
            GuanDanCard(2, Rank.TWO, Suit.HEART, 0)
        )

        val play = engine.evaluateBest(cards)

        assertNotNull(play)
        assertEquals(PlayCategory.PAIR, play!!.category)
    }

    @Test
    fun straightFlushRanksBetweenFiveAndSix() {
        val straightFlush = engine.evaluateBest(
            listOf(
                GuanDanCard(1, Rank.THREE, Suit.SPADE, 0),
                GuanDanCard(2, Rank.FOUR, Suit.SPADE, 0),
                GuanDanCard(3, Rank.FIVE, Suit.SPADE, 0),
                GuanDanCard(4, Rank.SIX, Suit.SPADE, 0),
                GuanDanCard(5, Rank.SEVEN, Suit.SPADE, 0)
            )
        )
        val fourBomb = engine.evaluateBest((1..4).map { GuanDanCard(10 + it, Rank.ACE, Suit.CLUB, it) })
        val sixBomb = engine.evaluateBest((1..6).map { GuanDanCard(20 + it, Rank.KING, Suit.DIAMOND, it) })
        val jokerBomb = engine.evaluateBest(
            listOf(
                GuanDanCard(31, Rank.SMALL_JOKER, Suit.JOKER, 0),
                GuanDanCard(32, Rank.SMALL_JOKER, Suit.JOKER, 1),
                GuanDanCard(33, Rank.BIG_JOKER, Suit.JOKER, 0),
                GuanDanCard(34, Rank.BIG_JOKER, Suit.JOKER, 1)
            )
        )

        assertTrue(engine.canBeat(straightFlush!!, fourBomb))
        assertTrue(!engine.canBeat(straightFlush, sixBomb))
        assertTrue(engine.canBeat(sixBomb!!, straightFlush))
        assertTrue(engine.canBeat(jokerBomb!!, straightFlush))
    }

    @Test
    fun aceCanBeLowInFiveCardStraight() {
        val straight = engine.evaluateBest(
            listOf(
                GuanDanCard(1, Rank.ACE, Suit.SPADE, 0),
                GuanDanCard(2, Rank.TWO, Suit.CLUB, 0),
                GuanDanCard(3, Rank.THREE, Suit.DIAMOND, 0),
                GuanDanCard(4, Rank.FOUR, Suit.SPADE, 0),
                GuanDanCard(5, Rank.FIVE, Suit.CLUB, 0)
            )
        )

        assertNotNull(straight)
        assertEquals(PlayCategory.STRAIGHT, straight!!.category)
    }

    @Test
    fun twoThroughSixIsAValidFiveCardStraight() {
        val straight = engine.evaluateBest(
            listOf(
                GuanDanCard(41, Rank.TWO, Suit.SPADE, 0),
                GuanDanCard(42, Rank.THREE, Suit.CLUB, 0),
                GuanDanCard(43, Rank.FOUR, Suit.DIAMOND, 0),
                GuanDanCard(44, Rank.FIVE, Suit.SPADE, 1),
                GuanDanCard(45, Rank.SIX, Suit.CLUB, 1)
            )
        )
        assertEquals(PlayCategory.STRAIGHT, straight?.category)
        assertEquals(Rank.SIX.baseValue, straight?.primaryValue)
    }

    @Test
    fun pairStraightAndTripleStraightAreLimitedToSixCards() {
        val eightCardPairStraight = engine.evaluateBest(
            listOf(
                GuanDanCard(1, Rank.THREE, Suit.SPADE, 0),
                GuanDanCard(2, Rank.THREE, Suit.CLUB, 0),
                GuanDanCard(3, Rank.FOUR, Suit.SPADE, 0),
                GuanDanCard(4, Rank.FOUR, Suit.CLUB, 0),
                GuanDanCard(5, Rank.FIVE, Suit.SPADE, 0),
                GuanDanCard(6, Rank.FIVE, Suit.CLUB, 0),
                GuanDanCard(7, Rank.SIX, Suit.SPADE, 0),
                GuanDanCard(8, Rank.SIX, Suit.CLUB, 0)
            )
        )
        val nineCardTripleStraight = engine.evaluateBest(
            listOf(
                GuanDanCard(11, Rank.THREE, Suit.SPADE, 0),
                GuanDanCard(12, Rank.THREE, Suit.CLUB, 0),
                GuanDanCard(13, Rank.THREE, Suit.DIAMOND, 0),
                GuanDanCard(14, Rank.FOUR, Suit.SPADE, 0),
                GuanDanCard(15, Rank.FOUR, Suit.CLUB, 0),
                GuanDanCard(16, Rank.FOUR, Suit.DIAMOND, 0),
                GuanDanCard(17, Rank.FIVE, Suit.SPADE, 0),
                GuanDanCard(18, Rank.FIVE, Suit.CLUB, 0),
                GuanDanCard(19, Rank.FIVE, Suit.DIAMOND, 0)
            )
        )

        assertEquals(null, eightCardPairStraight)
        assertEquals(null, nineCardTripleStraight)
    }

    @Test
    fun aceLowPairAndTripleRunsAreRecognized() {
        val pairRun = listOf(
            GuanDanCard(101, Rank.ACE, Suit.SPADE, 0), GuanDanCard(102, Rank.ACE, Suit.CLUB, 0),
            GuanDanCard(103, Rank.TWO, Suit.SPADE, 0), GuanDanCard(104, Rank.TWO, Suit.CLUB, 0),
            GuanDanCard(105, Rank.THREE, Suit.SPADE, 0), GuanDanCard(106, Rank.THREE, Suit.CLUB, 0)
        )
        val tripleRun = listOf(
            GuanDanCard(111, Rank.ACE, Suit.SPADE, 0), GuanDanCard(112, Rank.ACE, Suit.CLUB, 0),
            GuanDanCard(113, Rank.ACE, Suit.DIAMOND, 0), GuanDanCard(114, Rank.TWO, Suit.SPADE, 0),
            GuanDanCard(115, Rank.TWO, Suit.CLUB, 0), GuanDanCard(116, Rank.TWO, Suit.DIAMOND, 0)
        )

        assertEquals(PlayCategory.PAIR_STRAIGHT, engine.evaluateBest(pairRun)?.category)
        assertEquals(PlayCategory.TRIPLE_STRAIGHT, engine.evaluateBest(tripleRun)?.category)
    }

    @Test
    fun hintSelectsLegalSuggestionForHumanTurn() {
        engine.startNewGame()

        val hint = engine.requestHint()
        val snapshot = engine.snapshot()

        assertTrue(snapshot.currentPlayer == 0)
        assertTrue(hint.suggestedCards.isNotEmpty())
        assertTrue(hint.analysis.contains("建议"))
        assertTrue(hint.references.isNotEmpty())
        assertTrue(hint.references.all { it.url.startsWith("https://mp.weixin.qq.com/s/") })
        assertTrue(snapshot.hintPopupVisible)
        assertEquals(
            listOf("下家机器人", "对家机器人", "上家机器人"),
            hint.playerInsights.map { it.seatLabel }
        )
        assertEquals(snapshot.players[1].hand.size, hint.playerInsights[0].remainingCards)
        assertEquals(snapshot.players[2].hand.size, hint.playerInsights[1].remainingCards)
        assertEquals(snapshot.players[3].hand.size, hint.playerInsights[2].remainingCards)
    }

    @Test
    fun autoHintIsEnabledByDefaultAndCanBeDismissedOrToggled() {
        engine.startNewGame()
        assertTrue(engine.snapshot().autoHintEnabled)

        engine.requestHint()
        assertTrue(engine.snapshot().hintPopupVisible)
        engine.dismissHintPopup()
        assertTrue(!engine.snapshot().hintPopupVisible)

        engine.setAutoHintEnabled(false)
        assertTrue(!engine.snapshot().autoHintEnabled)
        assertTrue(!engine.snapshot().hintPopupVisible)

        engine.setAutoHintEnabled(true)
        assertTrue(engine.snapshot().autoHintEnabled)
        assertTrue(engine.snapshot().hintPopupVisible)
    }

    @Test
    fun smartGroupingKeepsEveryPhysicalCardExactlyOnceAndModeDefaultsToSmart() {
        engine.startNewGame()
        val originalIds = engine.snapshot().players[0].hand.map { it.id }.sorted()

        assertEquals(HandArrangementMode.SMART, engine.snapshot().handArrangementMode)
        engine.groupHumanHand()
        val smartHand = engine.snapshot().players[0].hand
        assertEquals(originalIds, smartHand.map { it.id }.sorted())
        assertEquals(smartHand.size, smartHand.map { it.id }.toSet().size)

        engine.setHandArrangementMode(HandArrangementMode.POWER_ORDER)
        assertEquals(HandArrangementMode.POWER_ORDER, engine.snapshot().handArrangementMode)
        assertEquals(originalIds, engine.snapshot().players[0].hand.map { it.id }.sorted())
    }

    @Test
    fun selectedArrangementModeIsAppliedAfterEachHumanPlay() {
        engine.startNewGame()
        engine.setHandArrangementMode(HandArrangementMode.POWER_ORDER)
        val before = engine.snapshot().players[0].hand
        val hint = engine.requestHint()
        assertNotNull(hint.play)
        assertTrue(engine.humanPlaySelected())

        val snapshot = engine.snapshot()
        val expected = before.filterNot { card -> hint.suggestedCards.any { it.id == card.id } }
            .sortedWith(
                compareByDescending<GuanDanCard> {
                    when {
                        it.rank == Rank.BIG_JOKER -> 200
                        it.rank == Rank.SMALL_JOKER -> 190
                        it.rank == snapshot.levelRank -> 180
                        else -> it.rank.baseValue
                    }
                }.thenBy { it.suit.ordinal }.thenBy { it.id }
            )
        assertEquals(expected, snapshot.players[0].hand)
    }

    @Test
    fun smartModeRegroupsTheRemainingHandAfterEveryHumanPlay() {
        engine.startNewGame()
        val before = engine.snapshot().players[0].hand
        val hint = engine.requestHint()
        assertNotNull(hint.play)
        assertTrue(engine.humanPlaySelected())

        val hand = engine.snapshot().players[0].hand
        val expectedIds = before.filterNot { card -> hint.suggestedCards.any { it.id == card.id } }.map { it.id }.sorted()
        assertEquals(HandArrangementMode.SMART, engine.snapshot().handArrangementMode)
        assertEquals(expectedIds, hand.map { it.id }.sorted())
        assertEquals(hand.size, hand.map { it.id }.toSet().size)
    }

    @Test
    fun exactHandPartitionAvoidsGreedyLargestGroupTrap() {
        val engine = GuanDanGameEngine(Random(2))
        val hand = listOf(
            Rank.THREE, Rank.FOUR, Rank.FIVE, Rank.SIX,
            Rank.SEVEN, Rank.EIGHT, Rank.NINE, Rank.TEN
        ).mapIndexed { index, rank -> GuanDanCard(index + 1, rank, Suit.SPADE, 0) }
        val greedyTrap = EvaluatedPlay(
            PlayCategory.STRAIGHT_FLUSH,
            hand.take(5),
            Rank.SEVEN.baseValue
        )
        val optimalFirstGroup = EvaluatedPlay(
            PlayCategory.BOMB,
            hand.take(4),
            Rank.SIX.baseValue
        )
        val optimalSecondGroup = EvaluatedPlay(
            PlayCategory.BOMB,
            hand.drop(4),
            Rank.TEN.baseValue
        )

        assertEquals(2, engine.estimateHandCount(hand, listOf(greedyTrap, optimalFirstGroup, optimalSecondGroup)))
    }

    @Test
    fun policyHandEstimatorRechecksWildBombAfterHandDropsToTenCards() {
        val engine = GuanDanGameEngine(Random(23))
        engine.startNewGame()
        val hand = listOf(
            GuanDanCard(1, Rank.FOUR, Suit.SPADE, 0),
            GuanDanCard(2, Rank.FOUR, Suit.CLUB, 0),
            GuanDanCard(3, Rank.FOUR, Suit.DIAMOND, 0),
            GuanDanCard(4, Rank.TWO, Suit.HEART, 0),
            GuanDanCard(5, Rank.THREE, Suit.SPADE, 0),
            GuanDanCard(6, Rank.FIVE, Suit.SPADE, 0),
            GuanDanCard(7, Rank.SIX, Suit.CLUB, 0),
            GuanDanCard(8, Rank.SEVEN, Suit.DIAMOND, 0),
            GuanDanCard(9, Rank.EIGHT, Suit.HEART, 0),
            GuanDanCard(10, Rank.NINE, Suit.CLUB, 0),
            GuanDanCard(11, Rank.TEN, Suit.DIAMOND, 0)
        )
        val wildBomb = engine.evaluateBest(hand.take(4))!!
        assertEquals(PlayCategory.BOMB, wildBomb.category)
        assertTrue(!engine.isPermittedWildUse(wildBomb, hand, playerIndex = 0, target = null, leaderIndex = null))
        assertTrue(engine.isPermittedWildUse(wildBomb, hand.drop(1), playerIndex = 0, target = null, leaderIndex = null))

        val currentlyPermittedGroups = engine.legalPlays(hand, null).filter {
            engine.isPermittedWildUse(it, hand, playerIndex = 0, target = null, leaderIndex = null)
        }
        assertEquals(5, engine.estimateHandCount(hand, currentlyPermittedGroups))
        assertEquals(4, engine.estimatePolicyHandCount(hand, playerIndex = 0))
    }

    @Test
    fun tributeReturnEstimatorKeepsWildBombAvailableAfterHandDropsToTenCards() {
        val engine = GuanDanGameEngine(Random(29))
        engine.startNewGame()
        val hand = listOf(
            GuanDanCard(1, Rank.TWO, Suit.HEART, 0),
            GuanDanCard(2, Rank.EIGHT, Suit.SPADE, 0),
            GuanDanCard(3, Rank.EIGHT, Suit.HEART, 0),
            GuanDanCard(4, Rank.EIGHT, Suit.CLUB, 0),
            GuanDanCard(5, Rank.EIGHT, Suit.DIAMOND, 0),
            GuanDanCard(6, Rank.THREE, Suit.SPADE, 0),
            GuanDanCard(7, Rank.FOUR, Suit.SPADE, 0),
            GuanDanCard(8, Rank.FIVE, Suit.SPADE, 0),
            GuanDanCard(9, Rank.SEVEN, Suit.SPADE, 0),
            GuanDanCard(10, Rank.NINE, Suit.SPADE, 0),
            GuanDanCard(11, Rank.TEN, Suit.SPADE, 0)
        )
        val oldFixedCandidates = engine.legalPlays(hand, null).filter {
            engine.isPermittedWildUse(it, hand, playerIndex = 0, target = null, leaderIndex = null)
        }
        val afterReturn = hand.filterNot { it.id == 6 }

        assertEquals(7, engine.estimateHandCount(afterReturn, oldFixedCandidates))
        assertEquals(6, engine.estimateTributeReturnRemainder(hand, removedCardId = 6, playerIndex = 0))
    }

    @Test
    fun policyHandEstimatesAreStableWhenCandidateQueryOrderChanges() {
        var maxVisitedStates = 0
        var maxFallbackStates = 0
        for (seed in 0 until 512) {
            val engine = GuanDanGameEngine(Random(seed))
            engine.startNewGame()
            val hand = engine.snapshot().players[0].hand
            val subsets = engine.legalPlays(hand, null)
                .filter { engine.isPermittedWildUse(it, hand, playerIndex = 0, target = null, leaderIndex = null) }
                .map { play ->
                    val usedIds = play.cards.map { it.id }.toSet()
                    hand.filterNot { it.id in usedIds }
                }
                .distinctBy { subset -> subset.map { it.id }.sorted() }
            val forward = engine.estimatePolicyHandCountsInQueryOrder(hand, subsets, playerIndex = 0)
            val reverse = engine.estimatePolicyHandCountsInQueryOrder(hand, subsets.reversed(), playerIndex = 0).reversed()

            maxVisitedStates = maxOf(maxVisitedStates, forward.maxOfOrNull { it.visitedStates } ?: 0)
            maxFallbackStates = maxOf(maxFallbackStates, forward.maxOfOrNull { it.greedyFallbackStates } ?: 0)
            assertEquals("seed=$seed", forward.map { it.estimate }, reverse.map { it.estimate })
        }
        println("ESTIMATOR_ORDER seeds=512 maxVisited=$maxVisitedStates maxFallback=$maxFallbackStates")
    }

    @Test
    fun wildRankCardMayBePlayedAtItsPrintedRankButCannotFreelyFillAPair() {
        val engine = GuanDanGameEngine(Random(3))
        engine.startNewGame()
        val wild = GuanDanCard(501, Rank.TWO, Suit.HEART, 0)
        val three = GuanDanCard(502, Rank.THREE, Suit.CLUB, 0)
        val naturalSingle = engine.evaluateBest(listOf(wild))!!
        val wildcardPair = engine.evaluateBest(listOf(wild, three))!!

        assertEquals(PlayCategory.SINGLE, naturalSingle.category)
        assertTrue(engine.isPermittedWildUse(naturalSingle, listOf(wild), playerIndex = 0))
        assertEquals(PlayCategory.PAIR, wildcardPair.category)
        assertTrue(!engine.isPermittedWildUse(wildcardPair, listOf(wild, three), playerIndex = 0))
        assertEquals(0, engine.wildSubstitutionCount(naturalSingle))
        assertEquals(1, engine.wildSubstitutionCount(wildcardPair))
    }

    @Test
    fun policyHandEstimatorMatchesIndependentSubsetOracle() {
        val deck = buildList {
            var id = 0
            repeat(2) { deckIndex ->
                for (rank in Rank.entries.filter { it.baseValue <= Rank.ACE.baseValue }) {
                    for (suit in listOf(Suit.SPADE, Suit.HEART, Suit.CLUB, Suit.DIAMOND)) {
                        add(GuanDanCard(id++, rank, suit, deckIndex))
                    }
                }
                add(GuanDanCard(id++, Rank.SMALL_JOKER, Suit.JOKER, deckIndex))
                add(GuanDanCard(id++, Rank.BIG_JOKER, Suit.JOKER, deckIndex))
            }
        }

        repeat(60) { sampleIndex ->
            val handSize = 6 + sampleIndex % 5
            val hand = deck.shuffled(Random(15_000 + sampleIndex)).take(handSize)
            val engine = GuanDanGameEngine(Random(sampleIndex.toLong()))
            val memo = mutableMapOf<Long, Int>()

            fun oracle(mask: Long): Int {
                if (mask == 0L) return 0
                memo[mask]?.let { return it }
                val anchor = java.lang.Long.numberOfTrailingZeros(mask)
                var best = 1 + oracle(mask xor (1L shl anchor))
                val remainingIndexes = hand.indices.filter { index ->
                    index != anchor && mask and (1L shl index) != 0L
                }
                for (groupSize in 2..minOf(10, java.lang.Long.bitCount(mask))) {
                    val need = groupSize - 1
                    if (need > remainingIndexes.size) continue
                    val selected = IntArray(need)
                    fun choose(start: Int, depth: Int) {
                        if (depth == need) {
                            val groupIndexes = listOf(anchor) + selected.toList()
                            val groupMask = groupIndexes.fold(0L) { value, index -> value or (1L shl index) }
                            val cards = groupIndexes.map(hand::get)
                            val play = engine.evaluateBest(cards) ?: return
                            if (play.category == PlayCategory.SINGLE ||
                                !engine.isPermittedWildUse(play, hand.filterIndexed { index, _ -> mask and (1L shl index) != 0L }, 0)
                            ) return
                            best = minOf(best, 1 + oracle(mask xor groupMask))
                            return
                        }
                        val maxStart = remainingIndexes.size - (need - depth)
                        for (position in start..maxStart) {
                            selected[depth] = remainingIndexes[position]
                            choose(position + 1, depth + 1)
                        }
                    }
                    choose(0, 0)
                }
                memo[mask] = best
                return best
            }

            val fullMask = (1L shl hand.size) - 1L
            val expected = oracle(fullMask)
            val actual = engine.estimatePolicyHandCount(hand, 0)
            assertEquals(
                "Estimator mismatch sample=$sampleIndex hand=${hand.map { it.shortName(Rank.TWO) }}",
                expected,
                actual
            )
        }
    }

    @Test
    fun sharedBotAndHintPolicyCanPlayACompleteRound() {
        engine.startNewGame()
        var turns = 0
        while (!engine.snapshot().gameOver && turns < 1000) {
            if (engine.isBotTurn()) {
                assertTrue(engine.playCurrentBotTurn())
            } else {
                val hint = engine.requestHint()
                if (hint.play == null) {
                    assertTrue(engine.humanPass())
                } else {
                    assertTrue(engine.humanPlaySelected())
                }
            }
            turns++
        }
        val finalSnapshot = engine.snapshot()
        assertTrue("The policy should finish the round within 1000 turns", finalSnapshot.gameOver)
        val winner = finalSnapshot.players[finalSnapshot.finishedOrder.first()].team
        val otherTeam = 1 - winner
        assertEquals(finalSnapshot.teamLevels[winner], finalSnapshot.levelRank)
        assertTrue(finalSnapshot.teamLevels[winner].baseValue > Rank.TWO.baseValue)
        assertEquals(Rank.TWO, finalSnapshot.teamLevels[otherTeam])
        val summary = finalSnapshot.roundSummary
        assertNotNull(summary)
        assertTrue(finalSnapshot.roundSummaryVisible)
        assertEquals(winner, summary!!.winnerTeam)
        assertEquals(finalSnapshot.finishedOrder, summary.placements)
        assertEquals(finalSnapshot.levelRank, summary.upgradedLevel)
        engine.dismissRoundSummary()
        assertTrue(!engine.snapshot().roundSummaryVisible)

        engine.startNewGame()
        assertEquals(winner, engine.snapshot().currentLevelTeam)
    }
}
