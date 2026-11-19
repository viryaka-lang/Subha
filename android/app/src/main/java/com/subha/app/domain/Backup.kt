package com.subha.app.domain

import com.subha.app.data.Keys
import com.subha.app.data.SCHEMA_VERSION
import org.json.JSONObject

/** Backup file format shared with the PWA: {app:"subha", schema, exportedAt, data:{key: string}}. */
object Backup {
    fun build(data: Map<String, String>, exportedAt: String): String = JSONObject()
        .put("app", "subha")
        .put("schema", SCHEMA_VERSION)
        .put("exportedAt", exportedAt)
        .put("data", JSONObject(data as Map<*, *>))
        .toString(2)

    /** Returns the known string values to restore, or null if [text] is not a Subha backup. */
    fun parse(text: String): Map<String, String>? = runCatching {
        val payload = JSONObject(text)
        require(payload.optString("app") == "subha")
        val d = payload.getJSONObject("data")
        val out = HashMap<String, String>()
        d.keys().forEach { key ->
            val value = d.opt(key)
            if ((key in Keys.BACKUP || key in Keys.LEGACY) && value is String) out[key] = value
        }
        // Files without a schema come from v1 and must go through the migration.
        if (!d.has(Keys.schema)) out[Keys.schema] = "1"
        out
    }.getOrNull()
}
