package com.subha.app.data

import com.subha.app.domain.DayStart
import org.json.JSONArray
import org.json.JSONObject

/** JSON (de)serialization of stored values. Lenient on read: bad entries are skipped, never thrown. */
object Codec {
    private val DATE_KEY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private fun obj(raw: String?): JSONObject? = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
    private fun arr(raw: String?): JSONArray? = raw?.let { runCatching { JSONArray(it) }.getOrNull() }

    fun parseCustomGroups(raw: String?): List<DhikrGroup> {
        val a = arr(raw) ?: return emptyList()
        val out = ArrayList<DhikrGroup>()
        for (i in 0 until a.length()) {
            val g = a.optJSONObject(i) ?: continue
            val id = g.opt("id") as? String ?: continue
            val itemsArr = g.optJSONArray("items") ?: continue
            val items = ArrayList<GroupItem>()
            for (j in 0 until itemsArr.length()) {
                val it = itemsArr.optJSONObject(j) ?: continue
                val itemId = it.opt("id") as? String ?: continue
                items += GroupItem(itemId, sanitizeTarget(it.opt("target")), it.optString("text", ""))
            }
            if (items.isEmpty()) continue
            out += DhikrGroup(
                id = id,
                title = g.optString("title").ifBlank { "مجموعة بدون اسم" },
                icon = g.optString("icon").ifBlank { "📿" },
                items = items
            )
        }
        return out
    }

    fun encodeCustomGroups(groups: List<DhikrGroup>): String = JSONArray().apply {
        groups.forEach { g ->
            put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("icon", g.icon)
                put("isPreset", false)
                put("items", JSONArray().apply {
                    g.items.forEach { put(JSONObject().put("id", it.id).put("text", it.text).put("target", it.target)) }
                })
            })
        }
    }.toString()

    fun parseCustomLibrary(raw: String?): List<Dhikr> {
        val a = arr(raw) ?: return emptyList()
        val out = ArrayList<Dhikr>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.opt("id") as? String ?: continue
            val text = o.opt("text") as? String ?: continue
            if (text.isBlank()) continue
            out += Dhikr(
                id = id,
                text = text,
                category = o.optString("category").ifBlank { "أذكار" },
                virtue = o.optString("virtue", ""),
                defaultTarget = sanitizeTarget(o.opt("defaultTarget")),
                isCustom = true
            )
        }
        return out
    }

    fun encodeCustomLibrary(items: List<Dhikr>): String = JSONArray().apply {
        items.forEach {
            put(
                JSONObject().put("id", it.id).put("text", it.text).put("category", it.category)
                    .put("virtue", it.virtue).put("defaultTarget", it.defaultTarget)
            )
        }
    }.toString()

    /** Valid days only, positive counts only, newest [HISTORY_DAYS_KEPT] days. */
    fun parseHistory(raw: String?): Map<String, Int> {
        val o = obj(raw) ?: return emptyMap()
        val out = LinkedHashMap<String, Int>()
        o.keys().asSequence().filter { DATE_KEY.matches(it) }.sorted().toList()
            .takeLast(HISTORY_DAYS_KEPT)
            .forEach { k ->
                val v = parseIntLenient(o.opt(k)?.toString()) ?: 0
                if (v > 0) out[k] = v
            }
        return out
    }

    fun encodeHistory(history: Map<String, Int>): String = JSONObject(history as Map<*, *>).toString()

    fun parseProgress(raw: String?): Map<String, GroupProgress> {
        val o = obj(raw) ?: return emptyMap()
        val out = HashMap<String, GroupProgress>()
        o.keys().forEach { id ->
            val p = o.optJSONObject(id) ?: return@forEach
            val date = p.optString("d")
            if (DATE_KEY.matches(date)) out[id] = GroupProgress(maxOf(0, p.optInt("i")), maxOf(0, p.optInt("c")), date)
        }
        return out
    }

    fun encodeProgress(progress: Map<String, GroupProgress>): String = JSONObject().apply {
        progress.forEach { (id, p) -> put(id, JSONObject().put("i", p.index).put("c", p.count).put("d", p.date)) }
    }.toString()

    fun parseDone(raw: String?): Map<String, String> {
        val o = obj(raw) ?: return emptyMap()
        return o.keys().asSequence().mapNotNull { id ->
            (o.opt(id) as? String)?.takeIf { DATE_KEY.matches(it) }?.let { id to it }
        }.toMap()
    }

    fun encodeDone(done: Map<String, String>): String = JSONObject(done as Map<*, *>).toString()

    fun parseDayStart(raw: String?): DayStart? {
        val o = obj(raw) ?: return null
        val date = o.optString("date").takeIf { DATE_KEY.matches(it) } ?: return null
        val last = (o.opt("last") as? String)?.takeIf { DATE_KEY.matches(it) }
        return DayStart(date, maxOf(0, o.optInt("streak")), maxOf(0, o.optInt("best")), last)
    }

    fun encodeDayStart(d: DayStart?): String? = d?.let {
        JSONObject().put("date", it.date).put("streak", it.streak).put("best", it.best)
            .put("last", it.lastCountDate ?: JSONObject.NULL).toString()
    }
}
