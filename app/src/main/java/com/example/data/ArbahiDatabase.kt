package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WalletProfileEntity::class,
        GameConfigEntity::class,
        RewardTransactionEntity::class,
        CompetitionEntity::class,
        LeaderboardEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ArbahiDatabase : RoomDatabase() {
    abstract fun walletDao(): WalletDao
    abstract fun gameConfigDao(): GameConfigDao
    abstract fun rewardTransactionDao(): RewardTransactionDao
    abstract fun competitionDao(): CompetitionDao
    abstract fun leaderboardDao(): LeaderboardDao

    companion object {
        @Volatile
        private var INSTANCE: ArbahiDatabase? = null

        fun getInstance(context: Context): ArbahiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArbahiDatabase::class.java,
                    "arbahi_gaming.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
