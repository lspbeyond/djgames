package com.gamecollection.flingeggs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Deterministic, non-Android simulation of one complete match from level 2 through A. */
class GuanDanPolicySimulationTest {
    private data class SingleRoundSimulation(val winnerTeam: Int, val actionTrace: List<String>)
    private data class TributeRoundSimulation(
        val winnerTeam: Int,
        val tributeMessage: String,
        val actionTrace: List<String>
    )

    data class RoundResult(
        val round: Int,
        val level: Rank,
        val winner: String,
        val team0Order: String,
        val team1Order: String,
        val nextLevel: Rank,
        val turns: Int
    )

    @Test
    fun simulateMatchFromTwoUntilAAndPrintEveryRoundResult() {
        (listOf(
            20261213, 7, 42, 1234, 2025,
            17, 99, 31415, 101, 2024,
            86, 408, 2718, 314, 111,
            999, 8080, 12345, 98765, 1955,
            301, 302, 303, 304, 305,
            406, 507, 608, 709, 810,
            911, 1012, 1113, 1214, 1315,
            1416, 1517, 1618, 1719, 1820
        ) + (3_000..3_059).toList()).forEachIndexed { seedIndex, seed ->
            val initialLeader = seedIndex % 4
            val engine = GuanDanGameEngine(Random(seed), simulationFirstLeader = initialLeader)
            engine.startNewGame()
            val results = mutableListOf<RoundResult>()
            var round = 1

            while (engine.snapshot().matchWinnerTeam == null && round <= 80) {
                if (round > 1) engine.startNewGame()
                val start = engine.snapshot()
                var turns = 0
                while (!engine.snapshot().gameOver && turns < 1_000) {
                    if (engine.isBotTurn()) {
                        assertTrue("Bot stalled at round $round, turn $turns", engine.playCurrentBotTurn())
                    } else {
                        val hint = engine.requestHint()
                        if (hint.play == null) {
                            val before = engine.snapshot()
                            assertTrue("Hint returned no play but pass was rejected at round=$round turn=$turns player=${before.currentPlayer} trick=${before.currentTrick} hand=${before.players[0].hand.map { it.shortName(before.levelRank) }} message=${before.message}", engine.humanPass())
                        } else assertTrue(engine.humanPlaySelected())
                    }
                    turns++
                }
                val end = engine.snapshot()
                assertTrue("Round $round did not finish", end.gameOver)
                val order = end.finishedOrder.map { end.players[it].name }
                results += RoundResult(
                    round = round,
                    level = start.levelRank,
                    winner = if (end.players[end.finishedOrder.first()].team == 0) "己方" else "对方",
                    team0Order = order.filter { name -> end.players.first { it.name == name }.team == 0 }.joinToString("、"),
                    team1Order = order.filter { name -> end.players.first { it.name == name }.team == 1 }.joinToString("、"),
                    nextLevel = end.levelRank,
                    turns = turns
                )
                round++
            }

            assertNotNull("Match should finish at A", engine.snapshot().matchWinnerTeam)
            assertTrue("Match should contain rounds", results.isNotEmpty())
            results.forEach { result ->
                println("SIM seed=$seed round=${result.round} level=${result.level.label} winner=${result.winner} team0=[${result.team0Order}] team1=[${result.team1Order}] next=${result.nextLevel.label} turns=${result.turns}")
            }
            println("SIM seed=$seed initialLeader=$initialLeader")
            println("SIM seed=$seed matchWinnerTeam=${engine.snapshot().matchWinnerTeam} rounds=${results.size}")
        }
    }

    /** Paired single-round comparison. Both seats receive the identical deal and leader. */
    @Test
    fun compareTacticalPolicyWithBaselineOnIdenticalDeals() {
        val seeds = (0 until 160).map { 91_000 + it * 131 }
        var tacticalWins = 0
        var baselineWins = 0
        val byLeader = IntArray(4)

        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val tacticalTeam = 0
            val firstWinner = simulateSingleRound(
                seed, leader, tacticalTeam,
                threatWeights = mapOf(1 - tacticalTeam to 20),
                bombPreservationScale = mapOf(0 to 3.0, 1 to 1.0)
            )
            val secondWinner = simulateSingleRound(
                seed, leader, 1 - tacticalTeam,
                threatWeights = mapOf(tacticalTeam to 20),
                bombPreservationScale = mapOf(0 to 1.0, 1 to 3.0)
            )
            if (firstWinner == tacticalTeam) tacticalWins++ else baselineWins++
            if (secondWinner == 1 - tacticalTeam) tacticalWins++ else baselineWins++
            byLeader[leader] += (if (firstWinner == tacticalTeam) 1 else 0) +
                (if (secondWinner == 1 - tacticalTeam) 1 else 0)
            println("PAIRED seed=$seed leader=$leader tacticalSeat0=$firstWinner tacticalSeat1=$secondWinner")
        }
        println("PAIRED_RESULT tactical=$tacticalWins baseline=$baselineWins deals=${seeds.size} leaderWins=${byLeader.joinToString()}")
        assertEquals(seeds.size * 2, tacticalWins + baselineWins)
    }

    @Test
    fun compareBombFinishBonusesOnPairedDeals() {
        val seeds = (0 until 64).map { 15_700_127 + it * 373 }
        listOf(0, 55, 110, 165).forEach { candidateBonus ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            var changedTraces = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    bombFinishBonus = mapOf(0 to candidateBonus, 1 to 110)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    bombFinishBonus = mapOf(0 to 110, 1 to candidateBonus)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
                val currentTrace = simulateSingleRoundWithTrace(
                    seed = seed, leader = leader, tacticalTeam = 0,
                    bombFinishBonus = mapOf(0 to 110, 1 to 110)
                ).actionTrace
                val candidateTrace = simulateSingleRoundWithTrace(
                    seed = seed, leader = leader, tacticalTeam = 0,
                    bombFinishBonus = mapOf(0 to candidateBonus, 1 to 110)
                ).actionTrace
                if (currentTrace != candidateTrace) changedTraces++
            }
            println("BOMB_FINISH_BONUS candidate=$candidateBonus current=110 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun validateBombFinishBonusCandidateOnFreshHoldout() {
        val seeds = (0 until 128).map { 16_100_131 + it * 379 }
        val candidateBonus = 0
        var candidateWins = 0
        var currentWins = 0
        var candidatePairWins = 0
        var currentPairWins = 0
        var splitPairs = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombFinishBonus = mapOf(0 to candidateBonus, 1 to 110)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombFinishBonus = mapOf(0 to 110, 1 to candidateBonus)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            currentWins += 2 - winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> currentPairWins++
                else -> splitPairs++
            }
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombFinishBonus = mapOf(0 to 110, 1 to 110)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombFinishBonus = mapOf(0 to candidateBonus, 1 to 110)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("BOMB_FINISH_HOLDOUT candidate=$candidateBonus current=110 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + currentWins)
        assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
    }

    @Test
    fun crossPlayCurrentPolicyAgainstDistinctBotStyles() {
        val seeds = (0 until 96).map { 15_300_113 + it * 367 }
        data class Style(
            val name: String,
            val bombScale: Double,
            val threatWeight: Int,
            val controlScale: Double,
            val handCountWeight: Int,
            val blockPenalty: Pair<Int, Int>,
            val finalPassPenalty: Int
        )
        val styles = listOf(
            Style("保守留炸", 5.0, 3, 1.0, 100, 70 to 12, 35),
            Style("积极抢牌", 1.0, 12, 0.75, 100, 150 to 40, 120),
            Style("牌型优先", 1.0, 3, 1.5, 125, 70 to 12, 35)
        )
        styles.forEach { style ->
            var currentWins = 0
            var styleWins = 0
            val leaderWins = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val currentOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to 3.0, 1 to style.bombScale),
                    threatWeights = mapOf(0 to 3, 1 to style.threatWeight),
                    controlValueScale = mapOf(0 to 1.0, 1 to style.controlScale),
                    handCountWeight = mapOf(0 to 100, 1 to style.handCountWeight),
                    blockPenalties = mapOf(0 to (70 to 12), 1 to style.blockPenalty),
                    finalPassControlPenalties = mapOf(0 to 35, 1 to style.finalPassPenalty)
                )
                val currentOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to style.bombScale, 1 to 3.0),
                    threatWeights = mapOf(0 to style.threatWeight, 1 to 3),
                    controlValueScale = mapOf(0 to style.controlScale, 1 to 1.0),
                    handCountWeight = mapOf(0 to style.handCountWeight, 1 to 100),
                    blockPenalties = mapOf(0 to style.blockPenalty, 1 to (70 to 12)),
                    finalPassControlPenalties = mapOf(0 to style.finalPassPenalty, 1 to 35)
                )
                val wins = (if (currentOnTeam0 == 0) 1 else 0) + (if (currentOnTeam1 == 1) 1 else 0)
                currentWins += wins
                styleWins += 2 - wins
                leaderWins[leader] += wins
            }
            println("CROSS_PLAY style=${style.name} current=$currentWins styleWins=$styleWins deals=${seeds.size} leaderWins=${leaderWins.joinToString()}")
            assertEquals(seeds.size * 2, currentWins + styleWins)
        }
    }

    @Test
    fun refineLowThreatWeightsAgainstCurrentPolicyOnPairedDeals() {
        val seeds = (0 until 80).map { 141_000 + it * 157 }
        listOf(0, 3, 6, 9, 12).forEach { candidateWeight ->
            var candidateWins = 0
            var currentWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed, leader, 0, mapOf(0 to candidateWeight, 1 to 20), bothTeamsTactical = true
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed, leader, 1, mapOf(1 to candidateWeight, 0 to 20), bothTeamsTactical = true
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                currentWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("THREAT_REFINE candidate=$candidateWeight current=20 candidateWins=$candidateWins currentWins=$currentWins leaderWins=${byLeader.joinToString()}")
        }
        assertEquals(80, seeds.size)
    }

    @Test
    fun compareThreatWeightsThreeAndSixOnPairedDeals() {
        val seeds = (0 until 160).map { 161_000 + it * 163 }
        var weightThreeWins = 0
        var weightSixWins = 0
        val byLeader = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val weightThreeOnTeam0 = simulateSingleRound(
                seed, leader, 0, mapOf(0 to 3, 1 to 6), bothTeamsTactical = true
            )
            val weightThreeOnTeam1 = simulateSingleRound(
                seed, leader, 1, mapOf(1 to 3, 0 to 6), bothTeamsTactical = true
            )
            val weightThreeWonInFirst = weightThreeOnTeam0 == 0
            val weightThreeWonInSecond = weightThreeOnTeam1 == 1
            weightThreeWins += (if (weightThreeWonInFirst) 1 else 0) + (if (weightThreeWonInSecond) 1 else 0)
            weightSixWins += (if (weightThreeWonInFirst) 0 else 1) + (if (weightThreeWonInSecond) 0 else 1)
            byLeader[leader] += (if (weightThreeWonInFirst) 1 else 0) + (if (weightThreeWonInSecond) 1 else 0)
        }
        println("THREAT_DIRECT weight3=$weightThreeWins weight6=$weightSixWins leaderWeight3Wins=${byLeader.joinToString()}")
        assertEquals(seeds.size * 2, weightThreeWins + weightSixWins)
    }

    @Test
    fun compareThreatWeightsNineAndThreeOnFreshHoldout() {
        val seeds = (0 until 128).map { 10_700_059 + it * 283 }
        var weightNineWins = 0
        var weightThreeWins = 0
        var ninePairWins = 0
        var threePairWins = 0
        var splitPairs = 0
        val byLeader = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val nineOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                threatWeights = mapOf(0 to 9, 1 to 3)
            )
            val nineOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                threatWeights = mapOf(0 to 3, 1 to 9)
            )
            val winsInPair = (if (nineOnTeam0 == 0) 1 else 0) + (if (nineOnTeam1 == 1) 1 else 0)
            weightNineWins += winsInPair
            weightThreeWins += 2 - winsInPair
            byLeader[leader] += winsInPair
            when (winsInPair) {
                2 -> ninePairWins++
                0 -> threePairWins++
                else -> splitPairs++
            }
        }
        println("THREAT_DIRECT_HOLDOUT weight9=$weightNineWins weight3=$weightThreeWins ninePairWins=$ninePairWins threePairWins=$threePairWins splitPairs=$splitPairs leaderWins=${byLeader.joinToString()}")
        assertEquals(seeds.size * 2, weightNineWins + weightThreeWins)
        assertEquals(seeds.size, ninePairWins + threePairWins + splitPairs)
    }

    @Test
    fun compareThreatSamplingDepthOnPairedDeals() {
        val seeds = (0 until 64).map { 181_000 + it * 167 }
        listOf(24, 48, 96).forEach { candidateSamples ->
            var candidateWins = 0
            var baselineWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = 0,
                    bothTeamsTactical = true,
                    threatSamples = mapOf(0 to candidateSamples, 1 to 48)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = 1,
                    bothTeamsTactical = true,
                    threatSamples = mapOf(1 to candidateSamples, 0 to 48)
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("THREAT_SAMPLES candidate=$candidateSamples baseline=48 candidateWins=$candidateWins baselineWins=$baselineWins leaderWins=${byLeader.joinToString()}")
        }
        assertEquals(64, seeds.size)
    }

    /** Fresh holdout for the only sampling-depth setting that edged out 48 in the first sweep. */
    @Test
    fun validateThreatSamplingDepthNinetySixOnFreshHoldout() {
        val seeds = (0 until 128).map { 2_700_001 + it * 191 }
        var candidateWins = 0
        var baselineWins = 0
        var changed = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                threatSamples = mapOf(0 to 96, 1 to 48)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                threatSamples = mapOf(1 to 96, 0 to 48)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)

            val trace48 = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, threatSamples = mapOf(0 to 48)
            ).actionTrace
            val trace96 = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, threatSamples = mapOf(0 to 96)
            ).actionTrace
            if (trace48 != trace96) changed++
        }
        println("THREAT_SAMPLES_HOLDOUT candidate=96 baseline=48 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changed/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    /** Tests whether a smaller increase in the threat sample budget keeps the observed gain. */
    @Test
    fun compareThreatSamplingDepthSeventyTwoOnFreshHoldout() {
        val seeds = (0 until 128).map { 2_900_003 + it * 197 }
        var candidateWins = 0
        var baselineWins = 0
        var changed = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                threatSamples = mapOf(0 to 72, 1 to 48)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                threatSamples = mapOf(1 to 72, 0 to 48)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
            val trace48 = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, threatSamples = mapOf(0 to 48)
            ).actionTrace
            val trace72 = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, threatSamples = mapOf(0 to 72)
            ).actionTrace
            if (trace48 != trace72) changed++
        }
        println("THREAT_SAMPLES_HOLDOUT candidate=72 baseline=48 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changed/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    /** Uses public opponent passes as soft evidence about sampled hands. */
    @Test
    fun comparePublicPassEvidenceStrengthOnPairedDeals() {
        val seeds = (0 until 64).map { 3_100_007 + it * 211 }
        listOf(0.05, 0.15, 0.35, 0.7).forEach { evidenceStrength ->
            var candidateWins = 0
            var baselineWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    passEvidence = mapOf(0 to evidenceStrength, 1 to 0.0)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    passEvidence = mapOf(0 to 0.0, 1 to evidenceStrength)
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("PASS_EVIDENCE strength=$evidenceStrength candidateWins=$candidateWins baselineWins=$baselineWins leaderWins=${byLeader.joinToString()}")
            assertEquals(seeds.size * 2, candidateWins + baselineWins)
        }
    }

    @Test
    fun validatePublicPassEvidenceOnFreshHoldout() {
        val seeds = (0 until 128).map { 3_500_009 + it * 223 }
        var evidenceWins = 0
        var uniformWins = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val evidenceOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                passEvidence = mapOf(0 to 0.15, 1 to 0.0)
            )
            val evidenceOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                passEvidence = mapOf(0 to 0.0, 1 to 0.15)
            )
            evidenceWins += (if (evidenceOnTeam0 == 0) 1 else 0) + (if (evidenceOnTeam1 == 1) 1 else 0)
            uniformWins += (if (evidenceOnTeam0 == 0) 0 else 1) + (if (evidenceOnTeam1 == 1) 0 else 1)
            val uniformTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, passEvidence = mapOf(0 to 0.0, 1 to 0.0)
            ).actionTrace
            val evidenceTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0, passEvidence = mapOf(0 to 0.15, 1 to 0.0)
            ).actionTrace
            if (uniformTrace != evidenceTrace) changedTraces++
        }
        println("PASS_EVIDENCE_HOLDOUT strength=0.15 evidenceWins=$evidenceWins uniformWins=$uniformWins changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, evidenceWins + uniformWins)
    }

    @Test
    fun compareControlCardPreservationWeightsOnPairedDeals() {
        val seeds = (0 until 64).map { 3_900_011 + it * 227 }
        listOf(0.0, 0.5, 1.0, 1.5, 2.0).forEach { candidateScale ->
            var candidateWins = 0
            var baselineWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    controlValueScale = mapOf(0 to candidateScale, 1 to 1.0)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    controlValueScale = mapOf(0 to 1.0, 1 to candidateScale)
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("CONTROL_SCALE candidate=$candidateScale baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins leaderWins=${byLeader.joinToString()}")
            assertEquals(seeds.size * 2, candidateWins + baselineWins)
        }
    }

    @Test
    fun validateControlCardPreservationWeightOnePointFiveOnFreshHoldout() {
        val seeds = (0 until 128).map { 4_200_013 + it * 229 }
        var candidateWins = 0
        var baselineWins = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                controlValueScale = mapOf(0 to 1.5, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                controlValueScale = mapOf(0 to 1.0, 1 to 1.5)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                controlValueScale = mapOf(0 to 1.0, 1 to 1.0)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                controlValueScale = mapOf(0 to 1.5, 1 to 1.0)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("CONTROL_SCALE_HOLDOUT candidate=1.5 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    @Test
    fun validateControlCardPreservationWeightOnePointTwoFiveOnFreshHoldout() {
        val seeds = (0 until 128).map { 4_600_019 + it * 233 }
        var candidateWins = 0
        var baselineWins = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                controlValueScale = mapOf(0 to 1.25, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                controlValueScale = mapOf(0 to 1.0, 1 to 1.25)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                controlValueScale = mapOf(0 to 1.0, 1 to 1.0)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                controlValueScale = mapOf(0 to 1.25, 1 to 1.0)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("CONTROL_SCALE_HOLDOUT candidate=1.25 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    @Test
    fun compareHandCountPriorityWeightsOnPairedDeals() {
        val seeds = (0 until 64).map { 11_700_073 + it * 311 }
        listOf(75, 100, 125, 150).forEach { candidateWeight ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    handCountWeight = mapOf(0 to candidateWeight, 1 to 100)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    handCountWeight = mapOf(0 to 100, 1 to candidateWeight)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
            }
            println("HAND_COUNT_WEIGHT candidate=$candidateWeight current=100 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun validateHandCountPriorityWeightSeventyFiveOnFreshHoldout() {
        val seeds = (0 until 128).map { 12_100_079 + it * 313 }
        var candidateWins = 0
        var currentWins = 0
        var changedTraces = 0
        var candidatePairWins = 0
        var currentPairWins = 0
        var splitPairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                handCountWeight = mapOf(0 to 75, 1 to 100)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                handCountWeight = mapOf(0 to 100, 1 to 75)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            currentWins += 2 - winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> currentPairWins++
                else -> splitPairs++
            }
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                handCountWeight = mapOf(0 to 100, 1 to 100)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                handCountWeight = mapOf(0 to 75, 1 to 100)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("HAND_COUNT_HOLDOUT candidate=75 current=100 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + currentWins)
        assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
    }

    @Test
    fun compareWildCardConservationCostsOnPairedDeals() {
        val seeds = (0 until 64).map { 12_500_083 + it * 317 }
        listOf(0, 9, 18, 27, 36).forEach { candidateCost ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    wildCardCost = mapOf(0 to candidateCost, 1 to 18)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    wildCardCost = mapOf(0 to 18, 1 to candidateCost)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
            }
            println("WILD_COST candidate=$candidateCost current=18 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun compareWildCardCostNineAndEighteenAcrossLevelRanks() {
        val seeds = (0 until 256).map { 12_900_089 + it * 331 }
        val levels = listOf(Rank.TWO, Rank.SIX, Rank.TEN, Rank.ACE)
        var candidateWins = 0
        var currentWins = 0
        var candidatePairWins = 0
        var currentPairWins = 0
        var splitPairs = 0
        val winsByLevel = IntArray(levels.size)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val level = levels[index % levels.size]
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                wildCardCost = mapOf(0 to 9, 1 to 18), startingLevel = level
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                wildCardCost = mapOf(0 to 18, 1 to 9), startingLevel = level
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            currentWins += 2 - winsInPair
            winsByLevel[index % levels.size] += winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> currentPairWins++
                else -> splitPairs++
            }
        }
        println("WILD_COST_LEVELS candidate=9 current=18 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs levels=${levels.mapIndexed { index, rank -> "${rank.label}:${winsByLevel[index]}/${(seeds.size / levels.size) * 2}" }}")
        assertEquals(seeds.size * 2, candidateWins + currentWins)
        assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
    }

    @Test
    fun comparePartnerShapeLeadBonusesOnPairedDeals() {
        val seeds = (0 until 64).map { 13_300_097 + it * 337 }
        listOf(0, 4, 9, 14, 20).forEach { candidateBonus ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    partnerShapeLeadBonus = mapOf(0 to candidateBonus, 1 to 9)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    partnerShapeLeadBonus = mapOf(0 to 9, 1 to candidateBonus)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
            }
            println("PARTNER_LEAD_BONUS candidate=$candidateBonus current=9 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun comparePrintedWildSingleCostFixAcrossLevelRanks() {
        val seeds = (0 until 128).map { 14_100_103 + it * 349 }
        val levels = listOf(Rank.TWO, Rank.SIX, Rank.TEN, Rank.ACE)
        var fixedWins = 0
        var legacyWins = 0
        val winsByLevel = IntArray(levels.size)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val levelIndex = index % levels.size
            val level = levels[levelIndex]
            val fixedOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                startingLevel = level, chargePrintedWildSingles = setOf(1)
            )
            val fixedOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                startingLevel = level, chargePrintedWildSingles = setOf(0)
            )
            val winsInPair = (if (fixedOnTeam0 == 0) 1 else 0) + (if (fixedOnTeam1 == 1) 1 else 0)
            fixedWins += winsInPair
            legacyWins += 2 - winsInPair
            winsByLevel[levelIndex] += winsInPair
        }
        println("WILD_SINGLE_COST_FIX fixed=$fixedWins legacy=$legacyWins levelWins=${levels.mapIndexed { index, rank -> "${rank.label}:${winsByLevel[index]}/64" }}")
        assertEquals(seeds.size * 2, fixedWins + legacyWins)
    }

    @Test
    fun validatePartnerShapeLeadBonusTwentyOnFreshHoldout() {
        val seeds = (0 until 128).map { 13_900_101 + it * 347 }
        var candidateWins = 0
        var currentWins = 0
        var candidatePairWins = 0
        var currentPairWins = 0
        var splitPairs = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                partnerShapeLeadBonus = mapOf(0 to 20, 1 to 9)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                partnerShapeLeadBonus = mapOf(0 to 9, 1 to 20)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            currentWins += 2 - winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> currentPairWins++
                else -> splitPairs++
            }
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                partnerShapeLeadBonus = mapOf(0 to 9, 1 to 9)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                partnerShapeLeadBonus = mapOf(0 to 20, 1 to 9)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("PARTNER_LEAD_HOLDOUT candidate=20 current=9 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + currentWins)
        assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
    }

    @Test
    fun compareBombPreservationWeightsOnPairedDeals() {
        val seeds = (0 until 64).map { 4_900_021 + it * 239 }
        listOf(0.0, 0.5, 1.0, 1.5, 2.0).forEach { candidateScale ->
            var candidateWins = 0
            var baselineWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to candidateScale, 1 to 1.0)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to 1.0, 1 to candidateScale)
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("BOMB_PRESERVATION candidate=$candidateScale baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins leaderWins=${byLeader.joinToString()}")
            assertEquals(seeds.size * 2, candidateWins + baselineWins)
        }
    }

    @Test
    fun validateBombPreservationWeightTwoOnFreshHoldout() {
        val seeds = (0 until 128).map { 5_300_031 + it * 241 }
        var candidateWins = 0
        var baselineWins = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 2.0)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 1.0)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("BOMB_PRESERVATION_HOLDOUT candidate=2.0 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    @Test
    fun replicateBombPreservationWeightTwoOnLargerHoldout() {
        val seeds = (0 until 256).map { 5_900_033 + it * 251 }
        var candidateWins = 0
        var baselineWins = 0
        var changedTraces = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 2.0)
            )
            val candidateWonFirst = candidateOnTeam0 == 0
            val candidateWonSecond = candidateOnTeam1 == 1
            candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            baselineWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
            val currentTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 1.0)
            ).actionTrace
            val candidateTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            ).actionTrace
            if (currentTrace != candidateTrace) changedTraces++
        }
        println("BOMB_PRESERVATION_LARGE_HOLDOUT candidate=2.0 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
    }

    @Test
    fun confirmBombPreservationWeightTwoOnIndependentDeals() {
        val seeds = (0 until 256).map { 6_700_037 + it * 257 }
        var candidateWins = 0
        var baselineWins = 0
        var candidatePairWins = 0
        var baselinePairWins = 0
        var splitPairs = 0
        val byLeader = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 2.0)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            baselineWins += 2 - winsInPair
            byLeader[leader] += winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> baselinePairWins++
                else -> splitPairs++
            }
        }
        println("BOMB_PRESERVATION_CONFIRM candidate=2.0 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins candidatePairWins=$candidatePairWins baselinePairWins=$baselinePairWins splitPairs=$splitPairs leaderWins=${byLeader.joinToString()}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
        assertEquals(seeds.size, candidatePairWins + baselinePairWins + splitPairs)
    }

    @Test
    fun confirmBombPreservationWeightTwoOnLargePairedSample() {
        val seeds = (0 until 512).map { 7_300_041 + it * 263 }
        var candidateWins = 0
        var baselineWins = 0
        var candidatePairWins = 0
        var baselinePairWins = 0
        var splitPairs = 0
        val byLeader = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 1.0, 1 to 2.0)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            baselineWins += 2 - winsInPair
            byLeader[leader] += winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> baselinePairWins++
                else -> splitPairs++
            }
        }
        println("BOMB_PRESERVATION_LARGE_PAIRED candidate=2.0 baseline=1.0 candidateWins=$candidateWins baselineWins=$baselineWins candidatePairWins=$candidatePairWins baselinePairWins=$baselinePairWins splitPairs=$splitPairs leaderWins=${byLeader.joinToString()}")
        assertEquals(seeds.size * 2, candidateWins + baselineWins)
        assertEquals(seeds.size, candidatePairWins + baselinePairWins + splitPairs)
    }

    @Test
    fun compareBombPreservationWeightsOnePointFiveAndTwoOnPairedDeals() {
        val seeds = (0 until 256).map { 8_100_043 + it * 269 }
        var scaleOnePointFiveWins = 0
        var scaleTwoWins = 0
        var scaleOnePointFivePairWins = 0
        var scaleTwoPairWins = 0
        var splitPairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val scaleOnePointFiveOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 1.5, 1 to 2.0)
            )
            val scaleOnePointFiveOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 1.5)
            )
            val winsInPair = (if (scaleOnePointFiveOnTeam0 == 0) 1 else 0) +
                (if (scaleOnePointFiveOnTeam1 == 1) 1 else 0)
            scaleOnePointFiveWins += winsInPair
            scaleTwoWins += 2 - winsInPair
            when (winsInPair) {
                2 -> scaleOnePointFivePairWins++
                0 -> scaleTwoPairWins++
                else -> splitPairs++
            }
        }
        println("BOMB_PRESERVATION_DIRECT scale1.5Wins=$scaleOnePointFiveWins scale2.0Wins=$scaleTwoWins scale1.5PairWins=$scaleOnePointFivePairWins scale2.0PairWins=$scaleTwoPairWins splitPairs=$splitPairs")
        assertEquals(seeds.size * 2, scaleOnePointFiveWins + scaleTwoWins)
        assertEquals(seeds.size, scaleOnePointFivePairWins + scaleTwoPairWins + splitPairs)
    }

    @Test
    fun compareStrongerBombPreservationWeightsAgainstCurrentTwo() {
        val seeds = (0 until 64).map { 9_100_051 + it * 271 }
        listOf(2.5, 3.0).forEach { candidateScale ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to candidateScale, 1 to 2.0)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to 2.0, 1 to candidateScale)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
            }
            println("BOMB_PRESERVATION_STRONG candidate=$candidateScale current=2.0 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun screenVeryStrongBombPreservationWeights() {
        val seeds = (0 until 64).map { 9_500_057 + it * 277 }
        listOf(3.5, 4.0).forEach { candidateScale ->
            var candidateWins = 0
            var currentWins = 0
            var candidatePairWins = 0
            var currentPairWins = 0
            var splitPairs = 0
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to candidateScale, 1 to 2.0)
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                    bombPreservationScale = mapOf(0 to 2.0, 1 to candidateScale)
                )
                val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
                candidateWins += winsInPair
                currentWins += 2 - winsInPair
                when (winsInPair) {
                    2 -> candidatePairWins++
                    0 -> currentPairWins++
                    else -> splitPairs++
                }
            }
            println("BOMB_PRESERVATION_VERY_STRONG candidate=$candidateScale current=2.0 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
            assertEquals(seeds.size * 2, candidateWins + currentWins)
            assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
        }
    }

    @Test
    fun validateBombPreservationWeightThreeOnFreshHoldout() {
        val seeds = (0 until 256).map { 10_100_061 + it * 281 }
        var candidateWins = 0
        var currentWins = 0
        var candidatePairWins = 0
        var currentPairWins = 0
        var splitPairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val candidateOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 3.0, 1 to 2.0)
            )
            val candidateOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                bombPreservationScale = mapOf(0 to 2.0, 1 to 3.0)
            )
            val winsInPair = (if (candidateOnTeam0 == 0) 1 else 0) + (if (candidateOnTeam1 == 1) 1 else 0)
            candidateWins += winsInPair
            currentWins += 2 - winsInPair
            when (winsInPair) {
                2 -> candidatePairWins++
                0 -> currentPairWins++
                else -> splitPairs++
            }
        }
        println("BOMB_PRESERVATION_HOLDOUT candidate=3.0 current=2.0 candidateWins=$candidateWins currentWins=$currentWins candidatePairWins=$candidatePairWins currentPairWins=$currentPairWins splitPairs=$splitPairs")
        assertEquals(seeds.size * 2, candidateWins + currentWins)
        assertEquals(seeds.size, candidatePairWins + currentPairWins + splitPairs)
    }

    @Test
    fun compareNearOutBlockingAggressionOnPairedDeals() {
        val seeds = (0 until 64).map { 191_000 + it * 173 }
        val candidates = listOf(50 to 10, 70 to 12, 150 to 40)
        candidates.forEach { candidatePenalties ->
            var candidateWins = 0
            var currentWins = 0
            val byLeader = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                val candidateOnTeam0 = simulateSingleRound(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = 0,
                    bothTeamsTactical = true,
                    blockPenalties = mapOf(0 to candidatePenalties, 1 to (70 to 12))
                )
                val candidateOnTeam1 = simulateSingleRound(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = 1,
                    bothTeamsTactical = true,
                    blockPenalties = mapOf(1 to candidatePenalties, 0 to (70 to 12))
                )
                val candidateWonFirst = candidateOnTeam0 == 0
                val candidateWonSecond = candidateOnTeam1 == 1
                candidateWins += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
                currentWins += (if (candidateWonFirst) 0 else 1) + (if (candidateWonSecond) 0 else 1)
                byLeader[leader] += (if (candidateWonFirst) 1 else 0) + (if (candidateWonSecond) 1 else 0)
            }
            println("BLOCK_PENALTY candidate=$candidatePenalties current=70,12 candidateWins=$candidateWins currentWins=$currentWins leaderWins=${byLeader.joinToString()}")
        }
        assertEquals(64, seeds.size)
    }

    @Test
    fun compareSampledNearOutFinishRiskWithFixedBlockPenalty() {
        val seeds = (0 until 64).map { 10_900_067 + it * 293 }
        var sampledPolicyWins = 0
        var fixedPenaltyWins = 0
        var changedTraces = 0
        var sampledPairWins = 0
        var fixedPairWins = 0
        var splitPairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val sampledOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                nearOutProbabilityTeams = setOf(0)
            )
            val sampledOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                nearOutProbabilityTeams = setOf(1)
            )
            val winsInPair = (if (sampledOnTeam0 == 0) 1 else 0) + (if (sampledOnTeam1 == 1) 1 else 0)
            sampledPolicyWins += winsInPair
            fixedPenaltyWins += 2 - winsInPair
            when (winsInPair) {
                2 -> sampledPairWins++
                0 -> fixedPairWins++
                else -> splitPairs++
            }
            val fixedTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                nearOutProbabilityTeams = emptySet()
            ).actionTrace
            val sampledTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                nearOutProbabilityTeams = setOf(0)
            ).actionTrace
            if (fixedTrace != sampledTrace) changedTraces++
        }
        println("NEAR_OUT_FINISH_MODEL sampled=$sampledPolicyWins fixed=$fixedPenaltyWins sampledPairWins=$sampledPairWins fixedPairWins=$fixedPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, sampledPolicyWins + fixedPenaltyWins)
        assertEquals(seeds.size, sampledPairWins + fixedPairWins + splitPairs)
    }

    @Test
    fun validateSampledNearOutFinishRiskOnFreshHoldout() {
        val seeds = (0 until 128).map { 11_300_071 + it * 307 }
        var sampledPolicyWins = 0
        var fixedPenaltyWins = 0
        var changedTraces = 0
        var sampledPairWins = 0
        var fixedPairWins = 0
        var splitPairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val sampledOnTeam0 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 0, bothTeamsTactical = true,
                nearOutProbabilityTeams = setOf(0)
            )
            val sampledOnTeam1 = simulateSingleRound(
                seed = seed, leader = leader, tacticalTeam = 1, bothTeamsTactical = true,
                nearOutProbabilityTeams = setOf(1)
            )
            val winsInPair = (if (sampledOnTeam0 == 0) 1 else 0) + (if (sampledOnTeam1 == 1) 1 else 0)
            sampledPolicyWins += winsInPair
            fixedPenaltyWins += 2 - winsInPair
            when (winsInPair) {
                2 -> sampledPairWins++
                0 -> fixedPairWins++
                else -> splitPairs++
            }
            val fixedTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0
            ).actionTrace
            val sampledTrace = simulateSingleRoundWithTrace(
                seed = seed, leader = leader, tacticalTeam = 0,
                nearOutProbabilityTeams = setOf(0)
            ).actionTrace
            if (fixedTrace != sampledTrace) changedTraces++
        }
        println("NEAR_OUT_FINISH_HOLDOUT sampled=$sampledPolicyWins fixed=$fixedPenaltyWins sampledPairWins=$sampledPairWins fixedPairWins=$fixedPairWins splitPairs=$splitPairs changedTraces=$changedTraces/${seeds.size}")
        assertEquals(seeds.size * 2, sampledPolicyWins + fixedPenaltyWins)
        assertEquals(seeds.size, sampledPairWins + fixedPairWins + splitPairs)
    }

    @Test
    fun measureNearOutPenaltyDecisionChangesAgainstCurrentPolicy() {
        val seeds = (0 until 32).map { 201_000 + it * 179 }
        var candidateWins = 0
        var currentWins = 0
        var gamesWithDifferentTraces = 0
        var turnsBeforeFirstDifference = 0
        var tracePairs = 0
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            val aggressiveOnTeam0 = simulateSingleRoundWithTrace(
                seed, leader, 0,
                blockPenalties = mapOf(0 to (150 to 40), 1 to (70 to 12)),
                bothTeamsTactical = true
            )
            val currentOnTeam0 = simulateSingleRoundWithTrace(
                seed, leader, 0,
                blockPenalties = mapOf(0 to (70 to 12), 1 to (70 to 12)),
                bothTeamsTactical = true
            )
            val aggressiveOnTeam1 = simulateSingleRoundWithTrace(
                seed, leader, 1,
                blockPenalties = mapOf(1 to (150 to 40), 0 to (70 to 12)),
                bothTeamsTactical = true
            )
            val currentOnTeam1 = simulateSingleRoundWithTrace(
                seed, leader, 1,
                blockPenalties = mapOf(1 to (70 to 12), 0 to (70 to 12)),
                bothTeamsTactical = true
            )
            candidateWins += (if (aggressiveOnTeam0.winnerTeam == 0) 1 else 0) +
                (if (currentOnTeam0.winnerTeam == 1) 1 else 0) +
                (if (aggressiveOnTeam1.winnerTeam == 1) 1 else 0) +
                (if (currentOnTeam1.winnerTeam == 0) 1 else 0)
            currentWins += (if (aggressiveOnTeam0.winnerTeam == 1) 1 else 0) +
                (if (currentOnTeam0.winnerTeam == 0) 1 else 0) +
                (if (aggressiveOnTeam1.winnerTeam == 0) 1 else 0) +
                (if (currentOnTeam1.winnerTeam == 1) 1 else 0)
            listOf(
                aggressiveOnTeam0.actionTrace to currentOnTeam0.actionTrace,
                aggressiveOnTeam1.actionTrace to currentOnTeam1.actionTrace
            ).forEach { (first, second) ->
                var commonPrefix = 0
                while (commonPrefix < minOf(first.size, second.size) && first[commonPrefix] == second[commonPrefix]) {
                    commonPrefix++
                }
                tracePairs++
                turnsBeforeFirstDifference += commonPrefix
                if (commonPrefix < first.size || commonPrefix < second.size) gamesWithDifferentTraces++
            }
        }
        println("BLOCK_TRACE aggressiveWins=$candidateWins currentWins=$currentWins differingDeals=$gamesWithDifferentTraces/$tracePairs turnsBeforeFirstDifference=$turnsBeforeFirstDifference")
        assertEquals(128, candidateWins + currentWins)
    }

    @Test
    fun compareFinalPassControlPenaltyOnPairedDeals() {
        val seeds = (0 until 32).map { 211_000 + it * 181 }
        val currentPenalty = 35
        listOf(35, 70, 120).forEach { candidatePenalty ->
            var candidateWins = 0
            var currentWins = 0
            var differentTraces = 0
            val leaderWins = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                listOf(0, 1).forEach { candidateTeam ->
                    val candidate = simulateSingleRoundWithTrace(
                        seed = seed,
                        leader = leader,
                        tacticalTeam = candidateTeam,
                        finalPassControlPenalties = mapOf(candidateTeam to candidatePenalty, (1 - candidateTeam) to currentPenalty),
                        bothTeamsTactical = true
                    )
                    val current = simulateSingleRoundWithTrace(
                        seed = seed,
                        leader = leader,
                        tacticalTeam = candidateTeam,
                        finalPassControlPenalties = mapOf(0 to currentPenalty, 1 to currentPenalty),
                        bothTeamsTactical = true
                    )
                    if (candidate.actionTrace != current.actionTrace) differentTraces++
                    if (candidate.winnerTeam == candidateTeam) {
                        candidateWins++
                        leaderWins[leader]++
                    } else currentWins++
                    if (current.winnerTeam == candidateTeam) currentWins++ else candidateWins++
                }
            }
            println("FINAL_PASS_PENALTY candidate=$candidatePenalty current=$currentPenalty candidateWins=$candidateWins currentWins=$currentWins differentTraces=$differentTraces/${seeds.size * 2} leaderWins=${leaderWins.joinToString()}")
            assertEquals(seeds.size * 4, candidateWins + currentWins)
        }
    }

    @Test
    fun validateFinalPassControlPenaltyOnHoldoutDeals() {
        val seeds = (0 until 64).map { 217_000 + it * 193 }
        val currentPenalty = 35
        listOf(70, 120).forEach { candidatePenalty ->
            var candidateWins = 0
            var currentWins = 0
            var differentTraces = 0
            val leaderWins = IntArray(4)
            seeds.forEachIndexed { index, seed ->
                val leader = index % 4
                listOf(0, 1).forEach { candidateTeam ->
                    val candidate = simulateSingleRoundWithTrace(
                        seed = seed,
                        leader = leader,
                        tacticalTeam = candidateTeam,
                        finalPassControlPenalties = mapOf(candidateTeam to candidatePenalty, (1 - candidateTeam) to currentPenalty),
                        bothTeamsTactical = true
                    )
                    val current = simulateSingleRoundWithTrace(
                        seed = seed,
                        leader = leader,
                        tacticalTeam = candidateTeam,
                        finalPassControlPenalties = mapOf(0 to currentPenalty, 1 to currentPenalty),
                        bothTeamsTactical = true
                    )
                    if (candidate.actionTrace != current.actionTrace) differentTraces++
                    if (candidate.winnerTeam == candidateTeam) {
                        candidateWins++
                        leaderWins[leader]++
                    } else currentWins++
                    if (current.winnerTeam == candidateTeam) currentWins++ else candidateWins++
                }
            }
            println("FINAL_PASS_HOLDOUT candidate=$candidatePenalty current=$currentPenalty candidateWins=$candidateWins currentWins=$currentWins differentTraces=$differentTraces/${seeds.size * 2} leaderWins=${leaderWins.joinToString()}")
            assertEquals(seeds.size * 4, candidateWins + currentWins)
        }
    }

    @Test
    fun replicateFinalPassControlPenaltyOnLargerHoldout() {
        val seeds = (0 until 256).map { 241_000 + it * 197 }
        val candidatePenalty = 120
        val currentPenalty = 35
        var candidateWins = 0
        var currentWins = 0
        var differentTraces = 0
        val leaderWins = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            listOf(0, 1).forEach { candidateTeam ->
                val candidate = simulateSingleRoundWithTrace(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = candidateTeam,
                    finalPassControlPenalties = mapOf(candidateTeam to candidatePenalty, (1 - candidateTeam) to currentPenalty),
                    bothTeamsTactical = true
                )
                val current = simulateSingleRoundWithTrace(
                    seed = seed,
                    leader = leader,
                    tacticalTeam = candidateTeam,
                    finalPassControlPenalties = mapOf(0 to currentPenalty, 1 to currentPenalty),
                    bothTeamsTactical = true
                )
                if (candidate.actionTrace != current.actionTrace) differentTraces++
                if (candidate.winnerTeam == candidateTeam) {
                    candidateWins++
                    leaderWins[leader]++
                } else currentWins++
                if (current.winnerTeam == candidateTeam) currentWins++ else candidateWins++
            }
        }
        println("FINAL_PASS_REPLICATION candidate=$candidatePenalty current=$currentPenalty candidateWins=$candidateWins currentWins=$currentWins differentTraces=$differentTraces/${seeds.size * 2} leaderWins=${leaderWins.joinToString()}")
        assertEquals(seeds.size * 4, candidateWins + currentWins)
    }

    @Test
    fun compareDynamicAndLegacyTributeEstimatorsAcrossPairedMatches() {
        val seeds = (0 until 128).map { 281_000 + it * 223 }
        var dynamicWins = 0
        var legacyWins = 0
        val winsByLeader = IntArray(4)
        seeds.forEachIndexed { index, seed ->
            val leader = index % 4
            listOf(0, 1).forEach { dynamicTeam ->
                val winner = simulateCompleteMatch(
                    seed = seed,
                    leader = leader,
                    legacyEstimatorTeams = setOf(1 - dynamicTeam)
                )
                if (winner == dynamicTeam) {
                    dynamicWins++
                    winsByLeader[leader]++
                } else legacyWins++
            }
        }
        println("TRIBUTE_ESTIMATOR dynamic=$dynamicWins legacy=$legacyWins pairedSeeds=${seeds.size} dynamicWinsByLeader=${winsByLeader.joinToString()}")
        assertEquals(seeds.size * 2, dynamicWins + legacyWins)
    }

    private fun simulateCompleteMatch(seed: Int, leader: Int, legacyEstimatorTeams: Set<Int>): Int {
        val engine = GuanDanGameEngine(
            random = Random(seed),
            simulationFirstLeader = leader,
            simulationLegacyTributeEstimatorTeams = legacyEstimatorTeams
        )
        engine.startNewGame()
        var rounds = 0
        while (engine.snapshot().matchWinnerTeam == null && rounds < 80) {
            if (rounds > 0) engine.startNewGame()
            var turns = 0
            while (!engine.snapshot().gameOver && turns < 1_000) {
                if (engine.isBotTurn()) {
                    assertTrue("Bot stalled in paired tribute match seed=$seed", engine.playCurrentBotTurn())
                } else {
                    val hint = engine.requestHint()
                    if (hint.play == null) assertTrue(engine.humanPass()) else assertTrue(engine.humanPlaySelected())
                }
                turns++
            }
            assertTrue("Round did not finish in paired tribute match seed=$seed", engine.snapshot().gameOver)
            rounds++
        }
        return engine.snapshot().matchWinnerTeam
            ?: throw AssertionError("Match did not finish in paired tribute match seed=$seed")
    }

    @Test
    fun compareDynamicAndLegacyEstimatorsOnDoubleDownTributeScenarios() {
        val seeds = (0 until 64).map { 301_000 + it * 227 }
        var dynamicWins = 0
        var legacyWins = 0
        var differentTributeChoices = 0
        var differentTraces = 0
        val winsByReceiverTeam = IntArray(2)
        seeds.forEach { seed ->
            listOf(0, 1).forEach { receiverTeam ->
                val previousOrder = if (receiverTeam == 0) listOf(0, 2, 1, 3) else listOf(1, 3, 0, 2)
                val dynamic = simulateDoubleDownTributeRound(seed, previousOrder, legacy = false)
                val legacy = simulateDoubleDownTributeRound(seed, previousOrder, legacy = true)
                if (dynamic.tributeMessage != legacy.tributeMessage) differentTributeChoices++
                if (dynamic.actionTrace != legacy.actionTrace) differentTraces++
                if (dynamic.winnerTeam == receiverTeam) {
                    dynamicWins++
                    winsByReceiverTeam[receiverTeam]++
                } else legacyWins++
                if (legacy.winnerTeam == receiverTeam) legacyWins++ else dynamicWins++
            }
        }
        println("TRIBUTE_ROUND dynamic=$dynamicWins legacy=$legacyWins deals=${seeds.size * 2} differentTributes=$differentTributeChoices/${seeds.size * 2} differentTraces=$differentTraces/${seeds.size * 2} dynamicWinsByReceiver=${winsByReceiverTeam.joinToString()}")
        assertEquals(seeds.size * 4, dynamicWins + legacyWins)
    }

    private fun simulateDoubleDownTributeRound(
        seed: Int,
        previousOrder: List<Int>,
        legacy: Boolean
    ): TributeRoundSimulation {
        val engine = GuanDanGameEngine(
            random = Random(seed),
            simulationLegacyTributeEstimatorTeams = if (legacy) setOf(0, 1) else emptySet(),
            simulationPreviousFinishedOrder = previousOrder
        )
        engine.startNewGame()
        val tributeMessage = engine.snapshot().message
        assertTrue("Expected double-down tribute for seed=$seed", tributeMessage.contains("双下进贡") || tributeMessage.contains("双大王抗贡"))
        var turns = 0
        val actionTrace = mutableListOf<String>()
        while (!engine.snapshot().gameOver && turns < 1_000) {
            val actor = engine.snapshot().currentPlayer
            if (engine.isBotTurn()) {
                assertTrue("Bot stalled in tribute deal seed=$seed", engine.playCurrentBotTurn())
            } else {
                val hint = engine.requestHint()
                if (hint.play == null) assertTrue(engine.humanPass()) else assertTrue(engine.humanPlaySelected())
            }
            actionTrace += "$actor:${engine.snapshot().players[actor].lastAction}"
            turns++
        }
        val end = engine.snapshot()
        assertTrue("Tribute deal did not finish seed=$seed", end.gameOver)
        return TributeRoundSimulation(
            winnerTeam = end.players[end.finishedOrder.first()].team,
            tributeMessage = tributeMessage,
            actionTrace = actionTrace
        )
    }

    private fun simulateSingleRound(
        seed: Int,
        leader: Int,
        tacticalTeam: Int,
        threatWeights: Map<Int, Int> = emptyMap(),
        threatSamples: Map<Int, Int> = emptyMap(),
        passEvidence: Map<Int, Double> = emptyMap(),
        controlValueScale: Map<Int, Double> = emptyMap(),
        bombPreservationScale: Map<Int, Double> = emptyMap(),
        bombFinishBonus: Map<Int, Int> = emptyMap(),
        handCountWeight: Map<Int, Int> = emptyMap(),
        wildCardCost: Map<Int, Int> = emptyMap(),
        partnerShapeLeadBonus: Map<Int, Int> = emptyMap(),
        chargePrintedWildSingles: Set<Int> = emptySet(),
        nearOutProbabilityTeams: Set<Int> = emptySet(),
        blockPenalties: Map<Int, Pair<Int, Int>> = emptyMap(),
        finalPassControlPenalties: Map<Int, Int> = emptyMap(),
        bothTeamsTactical: Boolean = false,
        startingLevel: Rank? = null
    ): Int = simulateSingleRoundWithTrace(
        seed,
        leader,
        tacticalTeam,
        threatWeights,
        threatSamples,
        passEvidence,
        controlValueScale,
        bombPreservationScale,
        bombFinishBonus,
        handCountWeight,
        wildCardCost,
        partnerShapeLeadBonus,
        chargePrintedWildSingles,
        nearOutProbabilityTeams,
        blockPenalties,
        finalPassControlPenalties,
        bothTeamsTactical,
        startingLevel
    ).winnerTeam

    private fun simulateSingleRoundWithTrace(
        seed: Int,
        leader: Int,
        tacticalTeam: Int,
        threatWeights: Map<Int, Int> = emptyMap(),
        threatSamples: Map<Int, Int> = emptyMap(),
        passEvidence: Map<Int, Double> = emptyMap(),
        controlValueScale: Map<Int, Double> = emptyMap(),
        bombPreservationScale: Map<Int, Double> = emptyMap(),
        bombFinishBonus: Map<Int, Int> = emptyMap(),
        handCountWeight: Map<Int, Int> = emptyMap(),
        wildCardCost: Map<Int, Int> = emptyMap(),
        partnerShapeLeadBonus: Map<Int, Int> = emptyMap(),
        chargePrintedWildSingles: Set<Int> = emptySet(),
        nearOutProbabilityTeams: Set<Int> = emptySet(),
        blockPenalties: Map<Int, Pair<Int, Int>> = emptyMap(),
        finalPassControlPenalties: Map<Int, Int> = emptyMap(),
        bothTeamsTactical: Boolean = false,
        startingLevel: Rank? = null
    ): SingleRoundSimulation {
        val engine = GuanDanGameEngine(
            Random(seed),
            leader,
            simulationInitialLevelRank = startingLevel,
            simulationThreatWeightsByTeam = threatWeights,
            simulationThreatSamplesByTeam = threatSamples,
            simulationPassEvidenceByTeam = passEvidence,
            simulationControlValueScaleByTeam = controlValueScale,
            simulationBombPreservationScaleByTeam = bombPreservationScale,
            simulationBombFinishBonusByTeam = bombFinishBonus,
            simulationHandCountWeightByTeam = handCountWeight,
            simulationWildCardCostByTeam = wildCardCost,
            simulationPartnerShapeLeadBonusByTeam = partnerShapeLeadBonus,
            simulationChargePrintedWildSinglesByTeam = chargePrintedWildSingles,
            simulationNearOutFinishProbabilityTeams = nearOutProbabilityTeams,
            simulationNearOutBlockPenaltiesByTeam = blockPenalties,
            simulationFinalPassControlPenaltyByTeam = finalPassControlPenalties,
            tacticalTeams = if (bothTeamsTactical) setOf(0, 1) else setOf(tacticalTeam)
        )
        engine.startNewGame()
        var turns = 0
        val actionTrace = mutableListOf<String>()
        while (!engine.snapshot().gameOver && turns < 1_000) {
            val actor = engine.snapshot().currentPlayer
            if (engine.isBotTurn()) {
                assertTrue("Bot stalled on paired seed=$seed", engine.playCurrentBotTurn())
            } else {
                val hint = engine.requestHint()
                if (hint.play == null) assertTrue(engine.humanPass())
                else assertTrue(engine.humanPlaySelected())
            }
            actionTrace += "$actor:${engine.snapshot().players[actor].lastAction}"
            turns++
        }
        val end = engine.snapshot()
        assertTrue("Paired deal did not finish seed=$seed", end.gameOver)
        return SingleRoundSimulation(end.players[end.finishedOrder.first()].team, actionTrace)
    }

}
