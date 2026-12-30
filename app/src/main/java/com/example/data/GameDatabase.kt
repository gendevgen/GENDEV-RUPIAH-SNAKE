package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
  @PrimaryKey val id: Int = 1,
  val name: String = "Pemain Sultan",
  val bankBalance: Long = 250_000L, // Starter virtual allowance to try the shop immediately
  val activeSkinId: String = "emerald_classic",
  val activePetId: String = "none",
  val maxInventorySlots: Int = 3,
  val totalMatches: Int = 0,
  val totalKills: Int = 0,
  val totalBills: Int = 0,
  val totalCombos: Int = 0,
  val totalBanked: Long = 0L,
  val bestLength: Int = 14,
  val bestWallet: Long = 0L,
  val bossesDefeated: Int = 0,
  val graphicsQuality: String = "MEDIUM",
  val controlScheme: String = "VIRTUAL_JOYSTICK",
  val soundEnabled: Boolean = true,
  // Revenge Arena stats & cosmetics
  val duelWins: Int = 0,
  val duelLosses: Int = 0,
  val duelDraws: Int = 0,
  val duelFlees: Int = 0,
  val doubleKoCount: Int = 0,
  val dailyDuelBonusDate: Int = 0,
  val dailyDuelBonusTotal: Long = 0L,
  val activeGloveId: String = "red_classic",
  val activeGhostCostumeId: String = "mist_white",
  val activeHitEffectId: String = "comic_stars",
  val activeVictoryPoseId: String = "champ_flex",
  // Rare items & Mystery Chest stats
  val activeRareSkillId: String = "",
  val totalChestsOpened: Int = 0,
  val totalRareSpent: Long = 0L,
  val totalRareSkillsUsed: Int = 0,
)

@Entity(tableName = "owned_rare_items")
data class OwnedRareItemEntity(
  @PrimaryKey val itemId: String,
  val unlocked: Boolean = true,
  val purchaseCount: Int = 0,
  val acquiredVia: String = "SHOP", // "SHOP", "CHEST", "SECRET"
  val unlockedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chest_logs")
data class ChestLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val rarityName: String,
  val rewardTitle: String,
  val isDuplicate: Boolean,
  val coinRebate: Long,
  val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "owned_items")
data class OwnedItemEntity(
  @PrimaryKey val itemId: String,
  val count: Int = 0,
  val equippedOrder: Int = -1, // -1 = not equipped, 0..3 = active slot
)

@Entity(tableName = "unlocked_cosmetics")
data class UnlockedCosmeticEntity(
  @PrimaryKey val key: String, // "SKIN:id", "PET:id", "BOSS:id", "ACH:id"
  val unlockedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "rival_records")
data class RivalRecordEntity(
  @PrimaryKey val name: String,
  val personality: String,
  val winsAgainstPlayer: Int = 0,
  val lossesToPlayer: Int = 0,
  val grudgeLevel: Int = 0,
  val lastSeenMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val modeName: String,
  val finalRank: Int,
  val totalParticipants: Int,
  val walletEarned: Long,
  val bankDeposited: Long,
  val maxLength: Int,
  val billsEaten: Int,
  val kills: Int,
  val combosTriggered: Int,
  val durationSec: Int,
  val replaySummary: String,
  val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_progress")
data class DailyProgressEntity(
  @PrimaryKey val challengeId: String,
  val progress: Int = 0,
  val claimed: Boolean = false,
)

@Dao
interface GameDao {
  @Query("SELECT * FROM player_profile WHERE id = 1")
  fun observeProfile(): Flow<PlayerProfileEntity?>

  @Query("SELECT * FROM player_profile WHERE id = 1")
  suspend fun getProfile(): PlayerProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: PlayerProfileEntity)

  @Query("SELECT * FROM owned_items")
  fun observeOwnedItems(): Flow<List<OwnedItemEntity>>

  @Query("SELECT * FROM owned_items")
  suspend fun getOwnedItems(): List<OwnedItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOwnedItem(item: OwnedItemEntity)

  @Query("SELECT * FROM unlocked_cosmetics")
  fun observeUnlocked(): Flow<List<UnlockedCosmeticEntity>>

  @Query("SELECT * FROM unlocked_cosmetics")
  suspend fun getUnlocked(): List<UnlockedCosmeticEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUnlocked(entity: UnlockedCosmeticEntity)

  @Query("SELECT * FROM rival_records ORDER BY (winsAgainstPlayer + lossesToPlayer) DESC")
  fun observeRivals(): Flow<List<RivalRecordEntity>>

  @Query("SELECT * FROM rival_records WHERE name = :name")
  suspend fun getRival(name: String): RivalRecordEntity?

  @Query("SELECT * FROM rival_records")
  suspend fun getAllRivals(): List<RivalRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRival(rival: RivalRecordEntity)

  @Query("SELECT * FROM match_history ORDER BY timestampMs DESC LIMIT 25")
  fun observeMatchHistory(): Flow<List<MatchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatchHistory(entry: MatchHistoryEntity)

  @Query("SELECT * FROM daily_progress")
  fun observeDailyProgress(): Flow<List<DailyProgressEntity>>

  @Query("SELECT * FROM daily_progress WHERE challengeId = :id")
  suspend fun getDailyProgress(id: String): DailyProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDailyProgress(entry: DailyProgressEntity)

  @Query("SELECT * FROM owned_rare_items")
  fun observeOwnedRareItems(): Flow<List<OwnedRareItemEntity>>

  @Query("SELECT * FROM owned_rare_items")
  suspend fun getOwnedRareItems(): List<OwnedRareItemEntity>

  @Query("SELECT * FROM owned_rare_items WHERE itemId = :itemId")
  suspend fun getOwnedRareItem(itemId: String): OwnedRareItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOwnedRareItem(item: OwnedRareItemEntity)

  @Query("SELECT * FROM chest_logs ORDER BY timestampMs DESC LIMIT 20")
  fun observeChestLogs(): Flow<List<ChestLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertChestLog(entry: ChestLogEntity)
}

@Database(
  entities = [
    PlayerProfileEntity::class,
    OwnedItemEntity::class,
    UnlockedCosmeticEntity::class,
    RivalRecordEntity::class,
    MatchHistoryEntity::class,
    DailyProgressEntity::class,
    OwnedRareItemEntity::class,
    ChestLogEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class GameDatabase : RoomDatabase() {
  abstract fun gameDao(): GameDao

  companion object {
    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE player_profile ADD COLUMN activeRareSkillId TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE player_profile ADD COLUMN totalChestsOpened INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_profile ADD COLUMN totalRareSpent INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE player_profile ADD COLUMN totalRareSkillsUsed INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS owned_rare_items (
            itemId TEXT NOT NULL PRIMARY KEY,
            unlocked INTEGER NOT NULL,
            purchaseCount INTEGER NOT NULL,
            acquiredVia TEXT NOT NULL,
            unlockedAtMs INTEGER NOT NULL
          )
          """.trimIndent(),
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS chest_logs (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            rarityName TEXT NOT NULL,
            rewardTitle TEXT NOT NULL,
            isDuplicate INTEGER NOT NULL,
            coinRebate INTEGER NOT NULL,
            timestampMs INTEGER NOT NULL
          )
          """.trimIndent(),
        )
      }
    }

    @Volatile
    private var INSTANCE: GameDatabase? = null

    fun getInstance(context: Context): GameDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          GameDatabase::class.java,
          "gendev_rupiah_snake.db",
        ).addMigrations(MIGRATION_2_3)
          .fallbackToDestructiveMigration(true)
          .build().also { INSTANCE = it }
      }
    }
  }
}
