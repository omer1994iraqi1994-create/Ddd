package com.example.domain

import com.example.data.GameConfigEntity
import com.example.data.WalletProfileEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PlaySessionTicket(
    val sessionId: String,
    val gameId: String,
    val nonce: String,
    val issuedAtMillis: Long,
    val signature: String
)

data class SpinWheelSegment(
    val index: Int,
    val labelAr: String,
    val points: Int,
    val probabilityPercent: Int
)

data class DailyBoxTier(
    val titleAr: String,
    val points: Int,
    val probabilityPercent: Int
)

sealed class SessionStartResult {
    data class Approved(val ticket: PlaySessionTicket) : SessionStartResult()
    data class Denied(val reasonAr: String) : SessionStartResult()
}

sealed class SettlementOutcome {
    data class Credited(
        val awardedPoints: Int,
        val cappedByDailyLimit: Boolean,
        val signatureHash: String,
        val messageAr: String
    ) : SettlementOutcome()

    data class Rejected(
        val isTamperSuspected: Boolean,
        val reasonAr: String
    ) : SettlementOutcome()
}

class RewardSettlementEngine {
    private val secureRandom = SecureRandom()
    private val consumedSessions = mutableSetOf<String>()

    val wheelSegments: List<SpinWheelSegment> = listOf(
        SpinWheelSegment(0, "15 نقطة", 15, 25),
        SpinWheelSegment(1, "30 نقطة", 30, 22),
        SpinWheelSegment(2, "50 نقطة", 50, 18),
        SpinWheelSegment(3, "20 نقطة", 20, 15),
        SpinWheelSegment(4, "80 نقطة", 80, 10),
        SpinWheelSegment(5, "40 نقطة", 40, 6),
        SpinWheelSegment(6, "120 نقطة", 120, 3),
        SpinWheelSegment(7, "200 نقطة", 200, 1)
    )

    val dailyBoxTiers: List<DailyBoxTier> = listOf(
        DailyBoxTier("مكافأة البداية", 25, 45),
        DailyBoxTier("هدية فضية", 50, 30),
        DailyBoxTier("كنز زمردي", 90, 15),
        DailyBoxTier("جائزة ذهبية", 140, 8),
        DailyBoxTier("الجائزة الكبرى", 250, 2)
    )

    fun currentDayKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    fun issueSession(game: GameConfigEntity, profile: WalletProfileEntity): SessionStartResult {
        if (game.isEmergencyStopped) {
            return SessionStartResult.Denied(
                game.emergencyReason.ifBlank { "تم إيقاف هذه اللعبة مؤقتاً من الإدارة للصيانة والفحص." }
            )
        }
        if (!game.isEnabled) {
            return SessionStartResult.Denied("هذه اللعبة معطّلة حالياً من لوحة تحكم الإدارة.")
        }
        if (!profile.isVerifiedAccount) {
            return SessionStartResult.Denied("يجب توثيق الحساب لمنع الحسابات الوهمية قبل اللعب.")
        }
        if (game.todayAttemptsUsed >= game.maxDailyAttempts) {
            return SessionStartResult.Denied("وصلت للحد الأقصى من المحاولات اليومية (${game.maxDailyAttempts}) لهذه اللعبة.")
        }
        if (game.todayPointsEarned >= game.dailyEarnCap) {
            return SessionStartResult.Denied("وصلت للسقف اليومي للأرباح (${game.dailyEarnCap} نقطة) في هذه اللعبة.")
        }
        if (profile.todayEarnedPoints >= profile.globalDailyCapPoints) {
            return SessionStartResult.Denied("وصلت للسقف اليومي العام للأرباح (${profile.globalDailyCapPoints} نقطة) اليوم.")
        }
        if (profile.rewardBudgetPoolCents < 100L) {
            return SessionStartResult.Denied("ميزانية المكافآت للدورة الحالية قيد التحديث من الإدارة.")
        }

        val sessionId = UUID.randomUUID().toString()
        val nonce = UUID.randomUUID().toString().take(12)
        val issuedAt = System.currentTimeMillis()
        val signature = sha256("$sessionId:$nonce:${game.gameId}:$issuedAt")
        return SessionStartResult.Approved(
            PlaySessionTicket(
                sessionId = sessionId,
                gameId = game.gameId,
                nonce = nonce,
                issuedAtMillis = issuedAt,
                signature = signature
            )
        )
    }

    fun rollVerifiedWheelSegment(): SpinWheelSegment {
        val roll = secureRandom.nextInt(100) + 1
        var cumulative = 0
        for (segment in wheelSegments) {
            cumulative += segment.probabilityPercent
            if (roll <= cumulative) return segment
        }
        return wheelSegments.first()
    }

    fun rollVerifiedDailyBox(streakDays: Int): Pair<DailyBoxTier, Int> {
        val roll = secureRandom.nextInt(100) + 1
        var cumulative = 0
        var chosen = dailyBoxTiers.first()
        for (tier in dailyBoxTiers) {
            cumulative += tier.probabilityPercent
            if (roll <= cumulative) {
                chosen = tier
                break
            }
        }
        val streakBonus = (streakDays.coerceAtMost(7)) * 5
        return chosen to streakBonus
    }

    fun validateAndComputeSettlement(
        ticket: PlaySessionTicket,
        game: GameConfigEntity,
        profile: WalletProfileEntity,
        rawScore: Int,
        minDurationMs: Long,
        maxAllowedPoints: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): SettlementOutcome {
        val expectedSig = sha256("${ticket.sessionId}:${ticket.nonce}:${ticket.gameId}:${ticket.issuedAtMillis}")
        if (expectedSig != ticket.signature || ticket.gameId != game.gameId) {
            return SettlementOutcome.Rejected(true, "تم رفض المكافأة: توقيع الجلسة غير صالح.")
        }
        if (!consumedSessions.add(ticket.sessionId)) {
            return SettlementOutcome.Rejected(true, "تم رفض المكافأة: محاولة إعادة إرسال نتيجة مكررة.")
        }
        val elapsed = nowMillis - ticket.issuedAtMillis
        if (elapsed < minDurationMs) {
            return SettlementOutcome.Rejected(true, "تم رصد سرعة غير طبيعية (${elapsed}ms) — لم تُحتسب النقاط.")
        }
        if (rawScore < 0 || rawScore > maxAllowedPoints) {
            return SettlementOutcome.Rejected(true, "تم رصد قيمة نقاط غير منطقية ($rawScore) — تم حظر المكافأة.")
        }
        if (game.isEmergencyStopped || !game.isEnabled) {
            return SettlementOutcome.Rejected(false, "تم إيقاف اللعبة من الإدارة قبل احتساب النتيجة.")
        }
        if (game.todayAttemptsUsed >= game.maxDailyAttempts) {
            return SettlementOutcome.Rejected(false, "تم استهلاك جميع المحاولات اليومية المسموحة.")
        }

        val gameRemainingCap = (game.dailyEarnCap - game.todayPointsEarned).coerceAtLeast(0)
        val globalRemainingCap = (profile.globalDailyCapPoints - profile.todayEarnedPoints).coerceAtLeast(0)
        val budgetCapPoints = (profile.rewardBudgetPoolCents).toInt().coerceAtLeast(0) // 1 cent = 1 point at 100pts=100c

        val maxPossibleAward = minOf(gameRemainingCap, globalRemainingCap, budgetCapPoints)
        if (maxPossibleAward <= 0) {
            return SettlementOutcome.Rejected(false, "تم الوصول إلى السقف اليومي للمكافآت أو نفاد ميزانية الدورة.")
        }

        val finalPoints = rawScore.coerceAtMost(maxPossibleAward)
        val wasCapped = finalPoints < rawScore
        val txHash = sha256("${ticket.sessionId}:$finalPoints:$nowMillis").take(16)
        val message = if (wasCapped) {
            "تم احتساب $finalPoints نقطة (تم تطبيق سقف الأرباح اليومي)."
        } else {
            "تم التحقق وإضافة $finalPoints نقطة إلى رصيد اللعبة."
        }
        return SettlementOutcome.Credited(
            awardedPoints = finalPoints,
            cappedByDailyLimit = wasCapped,
            signatureHash = txHash,
            messageAr = message
        )
    }

    fun createIntegrityHash(payload: String): String = sha256(payload).take(16)

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
