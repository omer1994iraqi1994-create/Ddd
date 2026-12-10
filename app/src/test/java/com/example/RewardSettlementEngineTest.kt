package com.example

import com.example.data.GameConfigEntity
import com.example.data.WalletProfileEntity
import com.example.domain.RewardSettlementEngine
import com.example.domain.SessionStartResult
import com.example.domain.SettlementOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardSettlementEngineTest {

    private fun sampleProfile(todayEarned: Int = 0, globalCap: Int = 1200) = WalletProfileEntity(
        id = 1,
        isVerifiedAccount = true,
        globalDailyCapPoints = globalCap,
        todayEarnedPoints = todayEarned,
        rewardBudgetPoolCents = 10000L
    )

    private fun sampleGame(
        attemptsUsed: Int = 0,
        maxAttempts: Int = 3,
        todayEarned: Int = 0,
        dailyCap: Int = 200,
        emergencyStop: Boolean = false
    ) = GameConfigEntity(
        gameId = "spin_wheel",
        typeKey = "SPIN_WHEEL",
        titleAr = "عجلة الحظ",
        subtitleAr = "",
        rulesAr = "",
        isEnabled = true,
        isEmergencyStopped = emergencyStop,
        rewardPointsBase = 50,
        maxDailyAttempts = maxAttempts,
        todayAttemptsUsed = attemptsUsed,
        dailyEarnCap = dailyCap,
        todayPointsEarned = todayEarned
    )

    @Test
    fun `rejects instant completion cheat attempt`() {
        val engine = RewardSettlementEngine()
        val game = sampleGame()
        val profile = sampleProfile()
        val start = engine.issueSession(game, profile) as SessionStartResult.Approved

        val outcome = engine.validateAndComputeSettlement(
            ticket = start.ticket,
            game = game,
            profile = profile,
            rawScore = 50,
            minDurationMs = 2000L,
            maxAllowedPoints = 200,
            nowMillis = start.ticket.issuedAtMillis + 100L
        )
        assertTrue(outcome is SettlementOutcome.Rejected)
        assertTrue((outcome as SettlementOutcome.Rejected).isTamperSuspected)
    }

    @Test
    fun `rejects replay attack on already consumed session`() {
        val engine = RewardSettlementEngine()
        val game = sampleGame()
        val profile = sampleProfile()
        val start = engine.issueSession(game, profile) as SessionStartResult.Approved
        val validTime = start.ticket.issuedAtMillis + 3000L

        val first = engine.validateAndComputeSettlement(
            ticket = start.ticket,
            game = game,
            profile = profile,
            rawScore = 50,
            minDurationMs = 1000L,
            maxAllowedPoints = 200,
            nowMillis = validTime
        )
        assertTrue(first is SettlementOutcome.Credited)

        val replay = engine.validateAndComputeSettlement(
            ticket = start.ticket,
            game = game,
            profile = profile,
            rawScore = 50,
            minDurationMs = 1000L,
            maxAllowedPoints = 200,
            nowMillis = validTime + 500L
        )
        assertTrue(replay is SettlementOutcome.Rejected)
        assertTrue((replay as SettlementOutcome.Rejected).isTamperSuspected)
    }

    @Test
    fun `clamps reward to remaining daily cap`() {
        val engine = RewardSettlementEngine()
        val game = sampleGame(todayEarned = 180, dailyCap = 200)
        val profile = sampleProfile()
        val start = engine.issueSession(game, profile) as SessionStartResult.Approved

        val outcome = engine.validateAndComputeSettlement(
            ticket = start.ticket,
            game = game,
            profile = profile,
            rawScore = 80,
            minDurationMs = 1000L,
            maxAllowedPoints = 200,
            nowMillis = start.ticket.issuedAtMillis + 2500L
        )
        assertTrue(outcome is SettlementOutcome.Credited)
        val credited = outcome as SettlementOutcome.Credited
        assertEquals(20, credited.awardedPoints)
        assertTrue(credited.cappedByDailyLimit)
    }

    @Test
    fun `denies session when emergency stopped`() {
        val engine = RewardSettlementEngine()
        val start = engine.issueSession(sampleGame(emergencyStop = true), sampleProfile())
        assertTrue(start is SessionStartResult.Denied)
    }
}
