package com.saver365.app

import com.saver365.app.data.Backup
import com.saver365.app.data.BackupFile
import com.saver365.app.data.ChallengeRow
import com.saver365.app.data.DayRow
import com.saver365.app.data.EntryRow
import com.saver365.app.data.PlanRow
import com.saver365.app.data.Settings
import com.saver365.app.data.moveAmounts
import com.saver365.app.logic.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

/** Plays whole challenges with random taps and counts everything a second time, in the simplest way. */
class LedgerTest {
    private val plans = listOf(LIGHT_MAX, BASE_MAX, DOUBLE_MAX, CUSTOM_MIN, 11, 366, 999, 1234, CUSTOM_MAX)

    @Test fun yearTotalIsExactForEveryPlanAndCurrency() {
        for (country in Countries.all) for (plan in plans) for (seed in 1L..3L) {
            val order = Engine.buildOrder(365, seed)
            assertEquals((1..365).toList(), order.sorted())
            val c = Challenge(LocalDate.of(2027, 1, 1), order.map { Day(it) }, listOf(PlanChange(0, plan)), emptyList(), country.unitMinor)
            // Half up, worked out with whole numbers in another way: the amount is the last a with (2a - 1) * 365 <= 2 * n * plan.
            val expected = (1..365).sumOf { n -> maxOf(1L, (1L..plan).last { a -> (2 * a - 1) * 365 <= 2L * n * plan || a == 1L }) } * country.unitMinor
            assertEquals("${country.code} $plan", expected, Stats(c, 364).total)
            assertEquals(expected, Challenge.figures(order, plan, country.unitMinor).total)
            assertEquals(expected, Stats(c, 364).calendar.sumOf { it.possible })
            val all = c.copy(days = c.days.map { it.copy(opened = true, place = Place.BANK) })
            assertEquals(expected, Stats(all, 364).saved)
            assertEquals(1f, Stats(all, 364).progress)
        }
        assertEquals(66_795_00L, Stats(Challenge(LocalDate.of(2027, 1, 1), (1..365).map { Day(it) }, listOf(PlanChange(0, 365)), emptyList(), 100), 0).total)
    }

    /** What is shown and typed is exactly what is kept. */
    @Test fun textAndInputKeepEveryAmount() {
        val random = Random(5)
        for (country in Countries.all) {
            val money = Money(country)
            repeat(400) {
                val minor = random.nextLong(1, 900_000_000)
                assertEquals(minor, money.parse(money.input(minor)))
                assertEquals(minor.toString().padStart(3, '0'), money.number(minor).filter { it.isDigit() }.let { if (country.decimals > 0 && minor % 100 == 0L) it + "00" else it }.padStart(3, '0'))
            }
        }
    }

    @Test fun everyFigureAgreesAfterAnyMixOfActions() {
        repeat(60) { round ->
            val random = Random(round)
            var country = Countries.all[round % Countries.all.size]
            val length = if (round % 4 == 0) random.nextInt(30, 367) else 365
            val start = LocalDate.of(2027, 1, 1).plusDays(random.nextLong(0, 800))
            var c = Challenge(start, Engine.buildOrder(length, round.toLong()).map { Day(it) }, listOf(PlanChange(0, plans[round % plans.size])), emptyList(), country.unitMinor)
            val numbers = c.days.map { it.number }.sorted()
            var id = 1L
            var today = 0
            while (today < length) {
                fun change(i: Int, day: Day) { c = c.copy(days = c.days.toMutableList().also { it[i] = day }) }
                repeat(random.nextInt(0, 4)) {
                    val before = Stats(c, today)
                    val place = Place.entries.random(random)
                    when (random.nextInt(11)) {
                        0, 1, 2 -> if (!c.days[today].saved) {
                            change(today, c.days[today].copy(opened = true, place = place))
                            assertEquals(before.saved + c.amountAt(today), Stats(c, today).saved)
                        }
                        3 -> before.pending.randomOrNull(random)?.let { late ->
                            change(late, c.days[late].copy(opened = true, place = place))
                            assertEquals(before.saved + c.amountAt(late), Stats(c, today).saved)
                            assertEquals(before.pending - late, Stats(c, today).pending)
                        }
                        4 -> before.savedIndices.randomOrNull(random)?.let { undo ->
                            // The app refuses this when the money was already taken out again.
                            val amount = c.amountAt(undo)
                            if (c.balances().getValue(c.days[undo].place!!) >= amount) {
                                change(undo, c.days[undo].copy(place = null, ownMinor = null))
                                assertEquals(before.saved - amount, Stats(c, today).saved)
                                assertEquals("The card is back", c.cardAt(undo), c.amountAt(undo))
                            }
                        }
                        // An own amount, less or more than the card, today or on a pending day.
                        5, 9 -> (before.pending + today).filter { !c.days[it].saved }.randomOrNull(random)?.let { i ->
                            val card = c.cardAt(i)
                            val own = random.nextLong(c.unitMinor, card * 4 + c.unitMinor + 1)
                            val others = c.days.indices.filter { it != i }.map(c::amountAt)
                            change(i, c.days[i].copy(opened = true, place = place, ownMinor = own))
                            assertEquals(before.saved + own, Stats(c, today).saved)
                            assertEquals("Only the difference", before.total + own - card, Stats(c, today).total)
                            assertEquals("No other day changes", others, c.days.indices.filter { it != i }.map(c::amountAt))
                        }
                        10 -> if (random.nextInt(8) == 0) {
                            val to = Countries.all.random(random)
                            val (days, entries) = moveAmounts(rows(c), entryRows(c), country, to)
                            val old = c
                            val own = days.associate { it.dayIndex to it.ownMinor }
                            c = c.copy(
                                days = c.days.mapIndexed { i, d -> d.copy(ownMinor = own[i]) }, unitMinor = to.unitMinor,
                                entries = entries.sortedBy { it.id }.map { Entry(it.id, it.dayIndex, it.amountMinor, Place.valueOf(it.place)) },
                            )
                            for ((where, sum) in old.balances()) assertEquals("moved within half a unit", sum.toDouble() * to.unitMinor / country.unitMinor, c.balances().getValue(where).toDouble(), .5)
                            assertTrue(c.days.all { it.ownMinor == null || it.ownMinor!! > 0 })
                            country = to
                        }
                        6 -> c = c.copy(entries = c.entries + Entry(id++, today, random.nextLong(1, 90_000), place))
                        7 -> c.balances()[place]?.takeIf { it > 0 }?.let { c = c.copy(entries = c.entries + Entry(id++, today, -random.nextLong(1, it + 1), place)) }
                        8 -> if (random.nextInt(8) == 0) {
                            val from = c.lastFixed(today) + 1
                            c = c.copy(plans = c.plans.filter { it.fromIndex < from } + PlanChange(from, plans.random(random)))
                            assertEquals("A new plan never touches what was saved", before.saved, Stats(c, today).saved)
                        }
                    }
                    check(c, today, country)
                }
                assertEquals("Every number stays once", numbers, c.days.map { it.number }.sorted())
                today += random.nextInt(1, 6)
            }
            for (later in listOf(length - 1, length, length + 40)) check(c, later, country)
        }
    }

    private fun rows(c: Challenge) = c.days.mapIndexed { n, d -> DayRow(n, d.number, d.opened, d.place?.name, d.ownMinor) }
    private fun entryRows(c: Challenge) = c.entries.map { EntryRow(it.id, it.dayIndex, it.amountMinor, it.place.name) }

    private fun check(c: Challenge, today: Int, country: Country) {
        val s = Stats(c, today)
        val saved = c.days.indices.filter { c.days[it].saved }.sumOf { c.amountAt(it) } + c.entries.sumOf { it.amountMinor }
        assertEquals(saved, s.saved)
        assertTrue(saved >= 0)
        assertEquals("places", saved, c.balances().values.sum())
        assertTrue(c.balances().values.all { it >= 0 })
        assertEquals("chart", saved, s.cumulative.last())
        assertEquals("calendar", s.fromDays, s.calendar.sumOf { it.saved })
        assertEquals(s.savedIndices.size, s.calendar.sumOf { it.savedDays })
        assertEquals(s.pending.size, s.calendar.sumOf { it.pendingDays })
        assertEquals(s.total, s.calendar.sumOf { it.possible })
        assertEquals("bar", if (s.total == 0L) 0f else minOf(1f, saved.toFloat() / s.total), s.progress)
        // The streak: count back from today; a day that is not over yet does not break it.
        // After the end the last streak stays.
        var i = minOf(today, c.length - 1)
        if (today < c.length && !c.days[i].saved) i--
        var streak = 0
        while (i in c.days.indices && c.days[i].saved) { streak++; i-- }
        assertEquals("streak", streak, s.streak)
        assertTrue(s.bestStreak >= s.streak && s.consistency in 0..100 && s.estimate >= s.saved)
        // The table for Excel has the same sum.
        val money = Money(country)
        val sum = Csv.of(c, money).lines().drop(1).filter { it.isNotBlank() }.map { it.split(',') }.filter { it[1] != "Day" || it[4] == "Saved" }
            .sumOf { it[3].toBigDecimal() * country.minorPerMajor.toBigDecimal() }
        assertEquals(0, sum.compareTo(saved.toBigDecimal()))
        // Backup, delete all, restore.
        val file = Backup(
            ChallengeRow(startEpochDay = c.start.toEpochDay()), rows(c), c.plans.map { PlanRow(it.fromIndex, it.maxUnits) }, entryRows(c), Settings(countryCode = country.code),
        )
        if (today % 7 == 0) assertEquals(file, BackupFile.read(BackupFile.write(file)))
    }

    @Test fun chartEndsWithTheTotalAfterUndoingAnEarlySaving() {
        val days = (1..365).map { Day(it, opened = it == 200, place = Place.BANK.takeIf { _ -> it == 200 }) }
        val c = Challenge(LocalDate.of(2027, 1, 1), days, listOf(PlanChange(0, 365)), listOf(Entry(1, 5, -50_00, Place.BANK)), 100)
        val s = Stats(c, 199)
        assertEquals(150_00L, s.saved)
        assertEquals(150_00L, s.cumulative.last())
        assertEquals(0L, s.cumulative[5])
    }

    /** The app counts whole dates. Neither summer time nor another time zone can give a day twice or skip one. */
    @Test fun daysDoNotDependOnTheClock() {
        val c = Challenge(LocalDate.of(2027, 1, 1), Engine.buildOrder(365, 1).map { Day(it) }, listOf(PlanChange(0, 365)), emptyList(), 100)
        for (zone in listOf("Asia/Kolkata", "Europe/Berlin", "America/New_York", "Australia/Lord_Howe", "Pacific/Apia", "Africa/Casablanca").map(ZoneId::of)) {
            var time = LocalDateTime.of(2027, 1, 1, 0, 30).atZone(zone)
            var last = -1
            while (time.year == 2027) {
                val index = c.indexOf(time.toLocalDate())
                assertTrue("$zone $time", index == last || index == last + 1)
                last = index
                time = time.plusHours(1)
            }
            assertEquals(364, last)
        }
        // A flight west: the same moment can be the day before again. Nothing that was saved gets lost.
        val moment = LocalDateTime.of(2027, 3, 10, 2, 0).atZone(ZoneId.of("Asia/Kolkata"))
        val there = c.indexOf(moment.toLocalDate()); val here = c.indexOf(moment.withZoneSameInstant(ZoneId.of("America/New_York")).toLocalDate())
        assertEquals(there - 1, here)
        val saved = c.copy(days = c.days.mapIndexed { i, d -> if (i <= there) d.copy(opened = true, place = Place.BANK) else d })
        assertEquals(Stats(saved, there).saved, Stats(saved, here).saved)
        assertEquals(Stats(saved, there).streak, Stats(saved, here).streak)
    }

    @Test fun startsAroundTheNewYear() {
        val last = LocalDate.of(2026, 12, 31)
        assertEquals("1 January is offered first", LocalDate.of(2027, 1, 1), StartRules.default(last))
        assertTrue(StartRules.allowed(last, last))
        assertTrue(!StartRules.canEndWithYear(last))
        val c = Challenge(last, Engine.buildOrder(Engine.lengthOf(last, false), 2).map { Day(it) }, listOf(PlanChange(0, 365)), emptyList(), 100)
        assertEquals(LocalDate.of(2027, 12, 30), c.end)
        assertEquals(1, c.indexOf(LocalDate.of(2027, 1, 1)))
        val waiting = Stats(c, c.indexOf(LocalDate.of(2026, 12, 1)))
        assertEquals(0, waiting.streak); assertEquals(0L, waiting.saved); assertTrue(waiting.pending.isEmpty()); assertEquals(66_795_00L, waiting.total)
        assertEquals(LocalDate.of(2028, 12, 30), LocalDate.of(2028, 1, 1).plusDays(364)) // A leap year has one day more than the challenge.
        assertEquals(366, Engine.lengthOf(LocalDate.of(2028, 1, 1), thisYearOnly = true))
    }
}
