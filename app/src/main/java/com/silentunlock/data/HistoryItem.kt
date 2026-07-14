package com.silentunlock.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryItem(
    val sender: String,
    val timestamp: Long,
    val durationMinutes: Int,
    val isSuccess: Boolean
) {
    fun toJsonObject(): JSONObject {
        return JSONObject().apply {
            put("sender", sender)
            put("timestamp", timestamp)
            put("duration", durationMinutes)
            put("success", isSuccess)
        }
    }

    companion object {
        fun fromJsonObject(json: JSONObject): HistoryItem {
            return HistoryItem(
                sender = json.getString("sender"),
                timestamp = json.getLong("timestamp"),
                durationMinutes = json.getInt("duration"),
                isSuccess = json.getBoolean("success")
            )
        }

        // Shared Helper for History Storage via SharedPrefs
        fun getHistory(context: Context): List<HistoryItem> {
            val prefs = context.getSharedPreferences("silent_unlock_history", Context.MODE_PRIVATE)
            val jsonStr = prefs.getString("logs", "[]") ?: "[]"
            val array = JSONArray(jsonStr)
            val list = mutableListOf<HistoryItem>()
            for (i in 0 until array.length()) {
                list.add(fromJsonObject(array.getJSONObject(i)))
            }
            return list.sortedByDescending { it.timestamp } // Latest first
        }

        fun addHistoryItem(context: Context, item: HistoryItem) {
            val list = getHistory(context).toMutableList()
            list.add(item)
            val array = JSONArray()
            list.forEach { array.put(it.toJsonObject()) }
            context.getSharedPreferences("silent_unlock_history", Context.MODE_PRIVATE)
                .edit()
                .putString("logs", array.toString())
                .apply()
        }

        fun clearHistory(context: Context) {
            context.getSharedPreferences("silent_unlock_history", Context.MODE_PRIVATE)
                .edit()
                .remove("logs")
                .apply()
        }
    }
}
