package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallet_profile")
data class WalletProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "محمد العلي",
    val isVerifiedAccount: Boolean = true,
    val walletBalanceCents: Long = 1500L, // 15.00 ر.س
    val totalConvertedPoints: Int = 0,
    val globalDailyCapPoints: Int = 1200,
    val todayEarnedPoints: Int = 0,
    val lastResetDayKey: String = "",
    val loginStreakDays: Int = 3,
    val lastDailyBoxDayKey: String = "",
    val rewardBudgetPoolCents: Long = 500000L, // 5,000.00 ر.س ميزانية المكافآت المعلنة
    val blockedCheatAttempts: Int = 0
)

@Entity(tableName = "game_configs")
data class GameConfigEntity(
    @PrimaryKey val gameId: String,
    val typeKey: String, // SPIN_WHEEL, QUIZ, MEMORY, NUMBER_PUZZLE, SPEED, DAILY_LUCK, CUSTOM_TRIVIA
    val titleAr: String,
    val subtitleAr: String,
    val rulesAr: String,
    val isEnabled: Boolean = true,
    val isEmergencyStopped: Boolean = false,
    val emergencyReason: String = "",
    val rewardPointsBase: Int,
    val maxDailyAttempts: Int,
    val todayAttemptsUsed: Int = 0,
    val dailyEarnCap: Int,
    val todayPointsEarned: Int = 0,
    val gamePointsBalance: Int = 0,
    val totalPlays: Int = 0,
    val totalPointsDistributed: Int = 0,
    val adBonusPoints: Int = 25,
    val lastPlayedDayKey: String = "",
    val accentStyle: String = "EMERALD",
    val sortOrder: Int = 0
)

@Entity(tableName = "reward_transactions")
data class RewardTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gameId: String,
    val gameTitleAr: String,
    val type: String, // GAME_WIN, AD_BONUS, COMPETITION_PRIZE, WALLET_CONVERT, DAILY_STREAK, BLOCKED_CHEAT
    val pointsDelta: Int,
    val walletDeltaCents: Long = 0L,
    val descriptionAr: String,
    val verificationHash: String,
    val status: String, // VERIFIED, REJECTED_CHEAT, REJECTED_CAP
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "competitions")
data class CompetitionEntity(
    @PrimaryKey val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val periodType: String, // DAILY, WEEKLY
    val prizePoolPoints: Int,
    val targetScore: Int,
    val currentProgress: Int = 0,
    val minGamesRequired: Int = 1,
    val isActive: Boolean = true,
    val isClaimed: Boolean = false,
    val rulesAr: String,
    val endsAtLabel: String
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey val id: String,
    val playerName: String,
    val points: Int,
    val isVerified: Boolean = true,
    val isCurrentUser: Boolean = false,
    val rankBadge: String = "لاعب موثق"
)
