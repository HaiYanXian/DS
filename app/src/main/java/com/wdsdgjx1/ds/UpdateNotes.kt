package com.wdsdgjx1.ds

import android.content.Context
import org.json.JSONObject

/** res/raw/update_notes.json: { versionCode, zh, en } */
data class UpdateNotes(val versionCode: Int, val zh: String, val en: String)

fun readUpdateNotes(context: Context): UpdateNotes {
    return try {
        val text = context.resources.openRawResource(R.raw.update_notes).bufferedReader().use { it.readText() }
        val json = JSONObject(text)
        UpdateNotes(
            versionCode = json.optInt("versionCode", 1),
            zh = json.optString("zh", ""),
            en = json.optString("en", ""),
        )
    } catch (e: Exception) {
        UpdateNotes(1, "", "")
    }
}
