package com.enginex.remote.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SessionPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("enginex_remote_prefs", Context.MODE_PRIVATE)

    var lastIp: String
        get() = prefs.getString("last_ip", "192.168.0.15") ?: "192.168.0.15"
        set(value) = prefs.edit().putString("last_ip", value.trim()).apply()

    var lastCode: String
        get() = prefs.getString("last_code", "") ?: ""
        set(value) = prefs.edit().putString("last_code", value.trim()).apply()

    fun savedProfiles(): List<SavedDeckProfile> {
        val raw = prefs.getString("profiles", "[]") ?: "[]"
        val out = mutableListOf<SavedDeckProfile>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += SavedDeckProfile(
                    name = o.optString("name", "Prime 4"),
                    ip = o.optString("ip", ""),
                    code = o.optString("code", "")
                )
            }
        }
        return out.filter { it.ip.isNotBlank() }
    }

    fun saveProfile(name: String, ip: String, code: String) {
        val list = savedProfiles().filterNot { it.ip == ip }.toMutableList()
        list.add(0, SavedDeckProfile(name.ifBlank { "Prime 4" }, ip.trim(), code.trim()))
        val arr = JSONArray()
        list.take(6).forEach {
            arr.put(JSONObject().apply {
                put("name", it.name)
                put("ip", it.ip)
                put("code", it.code)
            })
        }
        prefs.edit().putString("profiles", arr.toString()).apply()
    }
}
