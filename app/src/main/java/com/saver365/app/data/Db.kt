package com.saver365.app.data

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
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "challenge")
data class ChallengeRow(@PrimaryKey val id: Int = 1, val startEpochDay: Long)

@Entity(tableName = "day")
data class DayRow(
    @PrimaryKey val dayIndex: Int, val number: Int, val opened: Boolean = false, val place: String? = null,
    /** What was really saved, in minor units. Null when it was the amount of the card. */
    val ownMinor: Long? = null,
)

@Entity(tableName = "plan_change")
data class PlanRow(@PrimaryKey val fromIndex: Int, val maxUnits: Int)

@Entity(tableName = "entry")
data class EntryRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayIndex: Int,
    val amountMinor: Long,
    val place: String,
)

@Dao
interface SaverDao {
    @Query("SELECT * FROM challenge WHERE id = 1")
    fun challenge(): Flow<ChallengeRow?>

    @Query("SELECT * FROM day ORDER BY dayIndex")
    fun days(): Flow<List<DayRow>>

    @Query("SELECT * FROM plan_change ORDER BY fromIndex")
    fun plans(): Flow<List<PlanRow>>

    @Query("SELECT * FROM entry ORDER BY id")
    fun entries(): Flow<List<EntryRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putChallenge(row: ChallengeRow)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDays(rows: List<DayRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPlan(row: PlanRow)

    @Insert
    suspend fun addEntry(row: EntryRow)

    @Query("DELETE FROM entry WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("SELECT * FROM entry ORDER BY id")
    suspend fun entriesNow(): List<EntryRow>

    @Query("SELECT * FROM challenge WHERE id = 1")
    suspend fun challengeNow(): ChallengeRow?

    @Query("SELECT * FROM day ORDER BY dayIndex")
    suspend fun daysNow(): List<DayRow>

    @Query("SELECT * FROM plan_change ORDER BY fromIndex")
    suspend fun plansNow(): List<PlanRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPlans(rows: List<PlanRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putEntries(rows: List<EntryRow>)

    @Query("DELETE FROM day")
    suspend fun clearDays()

    @Query("DELETE FROM plan_change")
    suspend fun clearPlans()

    @Query("DELETE FROM plan_change WHERE fromIndex >= :index")
    suspend fun clearPlansFrom(index: Int)

    @Query("DELETE FROM entry")
    suspend fun clearEntries()

    @Query("DELETE FROM challenge")
    suspend fun clearChallenge()

    @Transaction
    suspend fun clearAll() {
        clearChallenge()
        clearDays()
        clearPlans()
        clearEntries()
    }

    @Transaction
    suspend fun startNew(startEpochDay: Long, order: List<Int>, maxUnits: Int) {
        clearDays()
        clearPlans()
        clearEntries()
        putDays(order.mapIndexed { i, number -> DayRow(i, number) })
        putPlan(PlanRow(0, maxUnits))
        putChallenge(ChallengeRow(startEpochDay = startEpochDay))
    }

    /** Replaces a challenge that has not begun yet. Extras that were already added stay, on the first day. */
    @Transaction
    suspend fun startEarlier(startEpochDay: Long, order: List<Int>, maxUnits: Int) {
        val extras = entriesNow()
        startNew(startEpochDay, order, maxUnits)
        putEntries(extras.map { it.copy(dayIndex = 0) })
    }

    /** Everything at one moment, or null when no challenge has been started. */
    @Transaction
    suspend fun backup(settings: Settings): Backup? =
        challengeNow()?.let { Backup(it, daysNow(), plansNow(), entriesNow(), settings) }

    /** Replaces the whole record. If anything fails, also in [saveSettings], the old record stays. */
    @Transaction
    suspend fun restore(backup: Backup, saveSettings: suspend () -> Unit) {
        clearAll()
        putDays(backup.days)
        putPlans(backup.plans)
        putEntries(backup.entries)
        putChallenge(backup.challenge)
        saveSettings()
    }

    /** Changes the own amounts, the extras and the settings together, or none of them. */
    @Transaction
    suspend fun changeAmounts(change: (List<DayRow>, List<EntryRow>) -> Pair<List<DayRow>, List<EntryRow>>, saveSettings: suspend () -> Unit) {
        val (days, entries) = change(daysNow(), entriesNow())
        putDays(days)
        putEntries(entries)
        saveSettings()
    }

    @Transaction
    suspend fun changePlan(fromIndex: Int, maxUnits: Int) {
        clearPlansFrom(fromIndex)
        putPlan(PlanRow(fromIndex, maxUnits))
    }
}

const val DB_VERSION = 2

/** 1.0.1: the amount that was really saved. All days that are there stay as they are. */
const val ADD_OWN_AMOUNT = "ALTER TABLE `day` ADD COLUMN `ownMinor` INTEGER"

private val From1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) = db.execSQL(ADD_OWN_AMOUNT)
}

@Database(
    entities = [ChallengeRow::class, DayRow::class, PlanRow::class, EntryRow::class],
    version = DB_VERSION,
    // The files in app/schemas show every version, so that a migration can be tested with old data. Never change one of a released version.
    exportSchema = true,
)
abstract class SaverDb : RoomDatabase() {
    abstract fun dao(): SaverDao

    companion object {
        fun open(context: Context): SaverDb =
            Room.databaseBuilder(context, SaverDb::class.java, "saver.db")
                // One database file, so the phone's backup always copies a complete one.
                .setJournalMode(JournalMode.TRUNCATE)
                // Never add a destructive fallback: it would erase the savings.
                .addMigrations(From1To2)
                .build()
    }
}
