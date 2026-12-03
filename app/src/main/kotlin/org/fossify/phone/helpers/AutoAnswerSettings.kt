package org.fossify.phone.helpers

import android.content.Context
import androidx.core.content.edit

class AutoAnswerSettings(context: Context) {
    private val prefs = context.getSharedPreferences("auto_answer", Context.MODE_PRIVATE)
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit { putBoolean("enabled", value && AutoAnswerPolicy.normalize(number) != null) }
    val number: String get() = prefs.getString("number", "").orEmpty()
    var lastResult: String
        get() = prefs.getString("last_result", "none").orEmpty()
        set(value) = prefs.edit { putString("last_result", value) }

    fun saveNumber(number: String) {
        // Changing the destination always requires explicitly enabling again.
        prefs.edit {
            putString("number", number)
            putBoolean("enabled", false)
            putString("last_result", "none")
        }
    }
}
