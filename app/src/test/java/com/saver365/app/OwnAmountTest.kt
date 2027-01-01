package com.saver365.app

import com.saver365.app.data.*
import com.saver365.app.logic.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDate

/** The amount that was really saved, when it was not that of the card. */
class OwnAmountTest {
    private val rupee = Countries.byCode("IN")
    private fun challenge(own: Map<Int, Long> = emptyMap(), saved: Int = 0, plan: Int = 365) = Challenge(
        LocalDate.of(2027, 1, 1), (1..365).map { Day(it, it <= saved, Place.BANK.takeIf { _ -> it <= saved }, own[it - 1]) }, listOf(PlanChange(0, plan)), emptyList(), 100,
    )

    /** The two totals of the spec: the card says 96. */
    @Test fun onlyTheDifferenceChangesTheTotal() {
        assertEquals(66_795_00L, Stats(challenge(saved = 96), 95).total)
        assertEquals(66_749_00L, Stats(challenge(mapOf(95 to 50_00L), 96), 95).total)
        assertEquals(66_849_00L, Stats(challenge(mapOf(95 to 150_00L), 96), 95).total)
    }

    @Test fun everyFigureUsesTheRealAmount() {
        val c = challenge(mapOf(2 to 1000_50L), 5)
        val s = Stats(c, 4)
        assertEquals(1_00 + 2_00 + 1000_50 + 4_00 + 5_00L, s.saved)
        assertEquals(s.saved, c.balances()[Place.BANK])
        assertEquals(2, s.biggestIndex)
        assertEquals(s.saved / 5, s.average)
        assertEquals(s.saved, s.cumulative.last())
        assertEquals(s.saved, s.months.single().second)
        assertEquals(s.saved, s.calendar.first().saved)
        assertTrue("2027-01-03,Day,3,1000.5,Saved,BANK" in Csv.of(c, Money(rupee)))
    }

    @Test fun oneLargeAmountDoesNotMakeTheOthersPale() {
        val s = Stats(challenge(mapOf(0 to 90_000_00L), 300), 299)
        assertEquals(1f, s.shareOf(0))
        assertEquals(300f / 365, s.shareOf(299), .0001f)
    }

    @Test fun aLargeAmountIsAskedAbout() {
        val c = challenge()
        assertFalse("below the maximum of the plan", c.isLarge(0, 365_00))
        assertTrue(c.isLarge(0, 365_01))
        assertFalse("three times the card", c.isLarge(299, 900_00))
        assertTrue(c.isLarge(299, 900_01))
        assertEquals(1_00L..365_00L, c.limitsAt(0))
        assertEquals(2_00L..730_00L, challenge(plan = 730).limitsAt(5))
    }

    @Test fun stepsAreRoundAndComeBack() {
        fun up(units: Long) = nextAmount(units * 100, true, 100) / 100
        fun down(units: Long) = nextAmount(units * 100, false, 100) / 100
        assertEquals(listOf(1L, 2L, 20L, 25L, 100L, 200L, 1000L, 1100L, 11_000L), listOf(0L, 1L, 19L, 20L, 95L, 192L, 990L, 1000L, 10_000L).map(::up))
        assertEquals(listOf(1L, 1L, 19L, 20L, 95L, 190L, 990L, 1000L, 10_000L), listOf(0L, 1L, 20L, 25L, 100L, 192L, 1000L, 1100L, 11_000L).map(::down))
        var at = 1L
        repeat(200) { val next = nextAmount(at * 100, true, 100) / 100; assertTrue(next > at); assertEquals(at, down(next)); at = next }
        assertEquals(100_00L, nextAmount(96_50, true, 100))
        assertEquals(95_00L, nextAmount(96_50, false, 100))
    }

    @Test fun lighterPlanAfterFiveSmallSavings() {
        val half = (0 until 5).associate { 200 + it to 100_00L } // The cards say 201 to 205.
        fun stats(own: Map<Int, Long>, plan: Int = 365) = Stats(challenge(own, 205, plan), 205)
        assertTrue(stats(half).savesLess && stats(half).needsLighterPlan && !stats(half).savesNothing)
        assertFalse("four are not enough", stats(half - 204).savesLess)
        assertFalse("half is not less than half", stats(half + (204 to 102_50L)).savesLess)
        assertFalse("already light", stats(half, LIGHT_MAX).savesLess)
    }

    @Test fun anotherCountryKeepsTheSumOfEachPlace() {
        val days = listOf(DayRow(0, 5, true, "BANK", 10_50), DayRow(1, 6, true, "CASH", 3_33), DayRow(2, 7, true, "BANK"), DayRow(3, 8))
        val entries = listOf(EntryRow(1, 0, -10_50, "BANK"), EntryRow(2, 0, 1_49, "CASH"))
        val (newDays, newEntries) = moveAmounts(days, entries, rupee, Countries.byCode("US"))
        assertEquals("only own amounts are written", listOf(0, 1), newDays.map { it.dayIndex }.sorted())
        fun sum(place: String) = newDays.filter { it.place == place }.sumOf { it.ownMinor!! } + newEntries.filter { it.place == place }.sumOf { it.amountMinor }
        assertEquals(0L, sum("BANK"))
        assertEquals(5L, sum("CASH")) // 4.82 rupees become 5 cents.
    }

    // The database

    private fun Connection.run(sql: String) = createStatement().use { it.execute(sql) }
    private fun Connection.rows(sql: String): List<List<Any?>> = createStatement().use { s ->
        s.executeQuery(sql).use { r -> buildList { while (r.next()) add((1..r.metaData.columnCount).map { r.getObject(it) }) } }
    }
    private fun create(version: Int): Connection = DriverManager.getConnection("jdbc:sqlite::memory:").apply {
        val tables = JSONObject(File("schemas/com.saver365.app.data.SaverDb/$version.json").readText()).getJSONObject("database").getJSONArray("entities")
        for (i in 0 until tables.length()) tables.getJSONObject(i).let { run(it.getString("createSql").replace("\${TABLE_NAME}", it.getString("tableName"))) }
    }

    /** Runs the real command on the tables of 1.0.0 with six months of savings in them. */
    @Test fun theDatabaseOfTheFirstVersionKeepsEverything() {
        val old = BackupFile.read(File("../test-data/365Saver-test-6-months.json").readText())
        create(1).use { db ->
            db.run("INSERT INTO challenge VALUES (1, ${old.challenge.startEpochDay})")
            old.days.forEach { db.run("INSERT INTO day VALUES (${it.dayIndex}, ${it.number}, ${if (it.opened) 1 else 0}, ${it.place?.let { p -> "'$p'" } ?: "NULL"})") }
            old.plans.forEach { db.run("INSERT INTO plan_change VALUES (${it.fromIndex}, ${it.maxUnits})") }
            old.entries.forEach { db.run("INSERT INTO entry VALUES (${it.id}, ${it.dayIndex}, ${it.amountMinor}, '${it.place}')") }
            val lists = listOf("SELECT * FROM challenge", "SELECT dayIndex, number, opened, place FROM day", "SELECT * FROM plan_change", "SELECT * FROM entry")
            val before = lists.map { db.rows(it) }
            assertEquals(365, before[1].size)
            db.run(ADD_OWN_AMOUNT)
            assertEquals(before, lists.map { db.rows(it) })
            assertEquals(listOf(listOf<Any?>(365)), db.rows("SELECT COUNT(*) FROM day WHERE ownMinor IS NULL"))
            // Room compares the tables in the same way and refuses others.
            create(2).use { new -> for (table in listOf("challenge", "day", "plan_change", "entry")) assertEquals(new.rows("PRAGMA table_info($table)"), db.rows("PRAGMA table_info($table)")) }
        }
    }
}
