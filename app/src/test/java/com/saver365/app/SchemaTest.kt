package com.saver365.app

import com.saver365.app.data.DB_VERSION
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** The files in app/schemas are made by each build. Those of released versions must stay as they are on the phones of the users. */
class SchemaTest {
    /** One line for every released version. Add the next one, never change an old one. */
    private val released = mapOf(1 to "eb4bc5e683bb17a2b4c45b1b7f335f65", 2 to "ee35ea05958f2e3f9315c1fb09b10197")

    private fun schema(version: Int) = JSONObject(File("schemas/com.saver365.app.data.SaverDb/$version.json").readText()).getJSONObject("database")

    @Test fun everyVersionHasItsFile() {
        assertEquals("a new version needs a migration and a line above", (1..DB_VERSION).toSet(), released.keys)
        for ((version, hash) in released) assertEquals("tables of version $version changed", hash, schema(version).getString("identityHash"))
    }
}
