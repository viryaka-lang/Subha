package com.subha.app

import com.subha.app.data.Codec
import com.subha.app.data.Keys
import com.subha.app.domain.Backup
import com.subha.app.domain.Migration
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationBackupTest {

    @Test
    fun currentSchemaIsLeftAlone() {
        assertNull(Migration.migrate(mapOf(Keys.schema to "2")))
    }

    @Test
    fun v1TodayCountMovesIntoHistory() {
        val out = Migration.migrate(
            mapOf("subha_last_date" to "2025-03-10", "subha_today_count" to "40", Keys.streak to "3")
        )!!
        assertEquals("2", out[Keys.schema])
        assertEquals(40, JSONObject(out[Keys.history]!!).getInt("2025-03-10"))
        assertEquals("2025-03-10", out[Keys.lastCountDate])
        assertEquals("3", out[Keys.streak])
        assertEquals("3", out[Keys.bestStreak])
        assertFalse(out.containsKey("subha_last_date"))
        assertFalse(out.containsKey("subha_today_count"))
    }

    @Test
    fun v1StreakWithoutCountsTodayEndsYesterday() {
        val out = Migration.migrate(mapOf("subha_last_date" to "2025-03-10", "subha_today_count" to "0", Keys.streak to "4"))!!
        assertEquals("2025-03-09", out[Keys.lastCountDate])
        assertEquals("3", out[Keys.streak])
        assertEquals("4", out[Keys.bestStreak])
    }

    @Test
    fun tempGroupsAreDroppedAndActivePointsAtLibraryItem() {
        val groups = JSONArray()
            .put(JSONObject().put("id", "temp_1").put("items", JSONArray().put(JSONObject().put("id", "hawqala"))))
            .put(
                JSONObject().put("id", "custom_a").put("title", "x").put(
                    "items", JSONArray().put(JSONObject().put("id", "subhanallah_wabihamdihi").put("text", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"))
                )
            )
        val out = Migration.migrate(mapOf(Keys.customGroups to groups.toString(), Keys.activeGroup to "temp_1"))!!
        val kept = JSONArray(out[Keys.customGroups])
        assertEquals(1, kept.length())
        assertEquals("custom_a", kept.getJSONObject(0).getString("id"))
        assertEquals("subhanallah_wabihamdih", kept.getJSONObject(0).getJSONArray("items").getJSONObject(0).getString("id"))
        assertEquals("lib:hawqala", out[Keys.activeGroup])
    }

    @Test
    fun backupRoundTripKeepsKnownKeysOnly() {
        val json = Backup.build(mapOf(Keys.totalCount to "12", Keys.theme to "midnight"), "2026-11-19T00:00:00Z")
        val parsed = Backup.parse(json)!!
        assertEquals("12", parsed[Keys.totalCount])
        assertEquals("midnight", parsed[Keys.theme])

        val foreign = JSONObject().put("app", "subha").put(
            "data", JSONObject().put(Keys.schema, "2").put("evil_key", "x").put(Keys.streak, 5)
        )
        val p2 = Backup.parse(foreign.toString())!!
        assertFalse(p2.containsKey("evil_key"))
        assertFalse(p2.containsKey(Keys.streak)) // not a string → ignored, like the PWA
    }

    @Test
    fun backupWithoutSchemaIsMarkedV1() {
        val payload = JSONObject().put("app", "subha").put("data", JSONObject().put("subha_last_date", "2025-01-01"))
        val parsed = Backup.parse(payload.toString())!!
        assertEquals("1", parsed[Keys.schema])
        assertEquals("2025-01-01", parsed["subha_last_date"])
    }

    @Test
    fun invalidBackupsAreRejected() {
        assertNull(Backup.parse("not json"))
        assertNull(Backup.parse("""{"app":"other","data":{}}"""))
        assertNull(Backup.parse("""{"app":"subha"}"""))
    }

    @Test
    fun historyParsingDropsBadEntriesAndKeepsNewest400Days() {
        val o = JSONObject().put("bad", 5).put("2026-01-01", 0).put("2026-01-02", "7")
        for (i in 0 until 410) o.put(java.time.LocalDate.of(2024, 1, 1).plusDays(i.toLong()).toString(), 1)
        val h = Codec.parseHistory(o.toString())
        assertFalse(h.containsKey("bad"))
        assertFalse(h.containsKey("2026-01-01"))
        assertEquals(7, h["2026-01-02"])
        assertTrue(h.size <= 400)
        assertFalse(h.containsKey("2024-01-01")) // oldest dropped
    }

    @Test
    fun customGroupsRoundTripAndSkipInvalid() {
        val raw = JSONArray()
            .put(JSONObject().put("id", "g1").put("title", "").put("items", JSONArray().put(JSONObject().put("id", "a").put("target", "0"))))
            .put(JSONObject().put("id", "empty").put("items", JSONArray()))
            .put("garbage")
        val groups = Codec.parseCustomGroups(raw.toString())
        assertEquals(1, groups.size)
        assertEquals("مجموعة بدون اسم", groups[0].title)
        assertEquals(33, groups[0].items[0].target) // invalid target falls back
        assertEquals(groups, Codec.parseCustomGroups(Codec.encodeCustomGroups(groups)))
    }

    @Test
    fun progressAndDayStartRoundTrip() {
        val progress = mapOf("preset_morning" to com.subha.app.data.GroupProgress(4, 2, "2026-11-19"))
        assertEquals(progress, Codec.parseProgress(Codec.encodeProgress(progress)))
        val ds = com.subha.app.domain.DayStart("2026-11-19", 3, 5, null)
        assertNotNull(Codec.encodeDayStart(ds))
        assertEquals(ds, Codec.parseDayStart(Codec.encodeDayStart(ds)))
    }
}
