package com.example.data

import android.content.Context

class BackupPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastExportedAt(): Long = prefs.getLong(KEY_LAST_EXPORTED_AT, 0L)

    fun recordExportNow(timestamp: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_EXPORTED_AT, timestamp).apply()
    }

    fun hasSeenTutorial(): Boolean = prefs.getBoolean(KEY_TUTORIAL_SEEN, false)

    fun markTutorialSeen() {
        prefs.edit().putBoolean(KEY_TUTORIAL_SEEN, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "lumen_prefs"
        private const val KEY_LAST_EXPORTED_AT = "last_exported_at"
        private const val KEY_TUTORIAL_SEEN = "has_seen_tutorial"
        const val REMINDER_INTERVAL_MILLIS = 7L * 24L * 60L * 60L * 1000L

        fun shouldShowReminder(lastExportedAt: Long, now: Long = System.currentTimeMillis()): Boolean {
            return lastExportedAt <= 0L || (now - lastExportedAt) > REMINDER_INTERVAL_MILLIS
        }

        fun daysSinceExport(lastExportedAt: Long, now: Long = System.currentTimeMillis()): Int {
            if (lastExportedAt <= 0L) return -1
            return ((now - lastExportedAt).coerceAtLeast(0L) / SpacedRepetition.DAY_MILLIS).toInt()
        }
    }
}
