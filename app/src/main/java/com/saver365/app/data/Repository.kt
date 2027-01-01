package com.saver365.app.data

import com.saver365.app.growth.marksForNewChallenge
import com.saver365.app.logic.Challenge
import com.saver365.app.logic.Countries
import com.saver365.app.logic.Country
import com.saver365.app.logic.Day
import com.saver365.app.logic.Entry
import com.saver365.app.logic.Place
import com.saver365.app.logic.PlanChange
import com.saver365.app.logic.rescale
import com.saver365.app.logic.rescaleAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** The own amounts and the extras of one place are rounded together, so that its sum still fits. Returns only the days that change. */
fun moveAmounts(days: List<DayRow>, entries: List<EntryRow>, from: Country, to: Country): Pair<List<DayRow>, List<EntryRow>> {
    val own = days.filter { it.ownMinor != null }.groupBy { it.place }
    val extras = entries.groupBy { it.place }
    val newDays = mutableListOf<DayRow>()
    val newEntries = mutableListOf<EntryRow>()
    for (place in own.keys + extras.keys) {
        val first = own[place].orEmpty()
        val second = extras[place].orEmpty()
        val moved = rescaleAll(first.map { it.ownMinor!! } + second.map { it.amountMinor }, from, to)
        first.zip(moved) { row, minor -> newDays += row.copy(ownMinor = minor) }
        second.zip(moved.drop(first.size)) { row, minor -> newEntries += row.copy(amountMinor = minor) }
    }
    return newDays to newEntries
}

class Repository(private val dao: SaverDao, private val store: SettingsStore, val phoneCountry: String) {
    val settings: Flow<Settings> = store.flow

    fun country(settings: Settings): Country = Countries.byCode(settings.countryCode ?: phoneCountry)

    /** Null until the first challenge has been started. */
    val challenge: Flow<Challenge?> =
        combine(dao.challenge(), dao.days(), dao.plans(), dao.entries(), store.flow) { row, days, plans, entries, settings ->
            if (row == null || days.isEmpty()) return@combine null
            Challenge(
                start = LocalDate.ofEpochDay(row.startEpochDay),
                days = days.map { Day(it.number, it.opened, place(it.place), it.ownMinor) },
                plans = plans.map { PlanChange(it.fromIndex, it.maxUnits) },
                entries = entries.map { Entry(it.id, it.dayIndex, it.amountMinor, place(it.place) ?: Place.OTHER) },
                unitMinor = country(settings).unitMinor,
            )
        }

    private fun place(name: String?): Place? = Place.entries.firstOrNull { it.name == name }

    suspend fun startNew(start: LocalDate, order: List<Int>, maxUnits: Int) {
        dao.startNew(start.toEpochDay(), order, maxUnits)
        store.update { it.copy(celebrated = emptySet(), helpShownOn = -100, counted = marksForNewChallenge(it.counted), lostStreakOn = -1, ownPlan = 0) }
    }

    suspend fun startEarlier(start: LocalDate, order: List<Int>, maxUnits: Int) = dao.startEarlier(start.toEpochDay(), order, maxUnits)

    suspend fun setDay(index: Int, day: Day) =
        dao.putDays(listOf(DayRow(index, day.number, day.opened, day.place?.name, day.ownMinor)))

    /** Saves one day from the notification. Returns its amount, or null when there was nothing to save. */
    suspend fun saveDate(date: LocalDate, place: Place): Long? {
        val c = challenge.first() ?: return null
        val index = c.indexOf(date)
        val day = c.days.getOrNull(index) ?: return null
        if (day.saved) return null
        setDay(index, day.copy(opened = true, place = place))
        return c.amountAt(index)
    }

    /** Removes the savings, the goal and the reminder. Country, theme, language and the choice about usage data stay. */
    suspend fun deleteAll() {
        dao.clearAll()
        store.update { Settings(countryCode = it.countryCode, theme = it.theme, shareUsage = it.shareUsage) }
    }

    suspend fun backup(): Backup? = dao.backup(store.flow.first())

    /** Usage data that was switched off here stays off, whatever the file says. */
    suspend fun restore(backup: Backup) = dao.restore(backup) {
        store.update { now -> if (now.shareUsage == false) backup.settings.copy(shareUsage = false) else backup.settings }
    }

    suspend fun changePlan(fromIndex: Int, maxUnits: Int) = dao.changePlan(fromIndex, maxUnits)
    suspend fun addEntry(dayIndex: Int, minor: Long, place: Place) =
        dao.addEntry(EntryRow(dayIndex = dayIndex, amountMinor = minor, place = place.name))
    suspend fun deleteEntry(id: Long) = dao.deleteEntry(id)
    suspend fun updateSettings(change: (Settings) -> Settings) = store.update(change)

    /** The cards follow the scale of the new country; own amounts, extras and the goal are moved to it as well. */
    suspend fun setCountry(from: Country, to: Country) = dao.changeAmounts(
        change = { days, entries -> moveAmounts(days, entries, from, to) },
        saveSettings = {
            store.update {
                val moved = it.copy(countryCode = to.code, goalMinor = if (it.goalMinor > 0) maxOf(1L, rescale(it.goalMinor, from, to)) else 0L)
                // A goal that was already celebrated is still the same goal.
                if (it.goalKey in it.celebrated) moved.copy(celebrated = it.celebrated + moved.goalKey) else moved
            }
        },
    )
}
