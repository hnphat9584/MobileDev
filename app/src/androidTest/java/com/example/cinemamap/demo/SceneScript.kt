package com.example.cinemamap.demo

import org.json.JSONArray
import org.json.JSONObject

/** One scene file: `prep` steps run fast and unrecorded, `steps` run at tempo while recording. */
data class SceneScript(val id: String, val prep: List<Step>, val steps: List<Step>, val tempo: Tempo) {
    companion object {
        fun parse(id: String, text: String, defaults: JSONObject): SceneScript {
            val root = JSONObject(text)
            fun read(name: String): List<Step> {
                val array = root.optJSONArray(name) ?: return emptyList()
                return (0 until array.length()).map { Step(array.getJSONObject(it)) }
            }
            val merged = JSONObject(defaults.toString())
            root.optJSONObject("tempo")?.let { override ->
                override.keys().forEach { key -> merged.put(key, override.get(key)) }
            }
            return SceneScript(id, read("prep"), read("steps"), Tempo(merged))
        }
    }
}

class Tempo(private val json: JSONObject) {
    val speed: Double get() = json.optDouble("speed", 1.0)
    val easing: String get() = json.optString("easing", "easeInOutCubic")
    fun ms(key: String, fallback: Long): Long = json.optLong(key, fallback)
}

/** Thin wrapper over the step object so new keys need no parser change. */
class Step(val json: JSONObject) {
    val op: String = json.getString("op")
    fun str(key: String): String? = if (json.has(key) && !json.isNull(key)) json.getString(key) else null
    fun float(key: String, fallback: Float): Float = json.optDouble(key, fallback.toDouble()).toFloat()
    fun long(key: String): Long? = if (json.has(key)) json.getLong(key) else null
    fun obj(key: String): JSONObject? = json.optJSONObject(key)

    /** `expect` may be a string or an array of strings. */
    val expects: List<String> = when (val value = json.opt("expect")) {
        is String -> listOf(value)
        is JSONArray -> (0 until value.length()).map { value.getString(it) }
        else -> emptyList()
    }

    val arg: String get() = str("id") ?: str("view") ?: str("to") ?: str("rotate") ?: ""
}
