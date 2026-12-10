package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    fun observeProfile(): Flow<WalletProfileEntity?>

    @Query("SELECT * FROM wallet_profile WHERE id = 1")
    suspend fun getProfileOnce(): WalletProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: WalletProfileEntity)
}

@Dao
interface GameConfigDao {
    @Query("SELECT * FROM game_configs ORDER BY sortOrder ASC")
    fun observeGames(): Flow<List<GameConfigEntity>>

    @Query("SELECT * FROM game_configs ORDER BY sortOrder ASC")
    suspend fun getGamesOnce(): List<GameConfigEntity>

    @Query("SELECT * FROM game_configs WHERE gameId = :gameId")
    suspend fun getGameById(gameId: String): GameConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<GameConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameConfigEntity)

    @Update
    suspend fun updateGame(game: GameConfigEntity)
}

@Dao
interface RewardTransactionDao {
    @Query("SELECT * FROM reward_transactions ORDER BY timestampMillis DESC")
    fun observeTransactions(): Flow<List<RewardTransactionEntity>>

    @Insert
    suspend fun insertTransaction(tx: RewardTransactionEntity)
}

@Dao
interface CompetitionDao {
    @Query("SELECT * FROM competitions ORDER BY periodType ASC")
    fun observeCompetitions(): Flow<List<CompetitionEntity>>

    @Query("SELECT * FROM competitions")
    suspend fun getCompetitionsOnce(): List<CompetitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompetitions(items: List<CompetitionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompetition(item: CompetitionEntity)
}

@Dao
interface LeaderboardDao {
    @Query("SELECT * FROM leaderboard_entries ORDER BY points DESC")
    fun observeLeaderboard(): Flow<List<LeaderboardEntryEntity>>

    @Query("SELECT * FROM leaderboard_entries WHERE id = :id")
    suspend fun getById(id: String): LeaderboardEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<LeaderboardEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: LeaderboardEntryEntity)
}
