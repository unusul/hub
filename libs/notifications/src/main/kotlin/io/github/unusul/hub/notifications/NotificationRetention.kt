package io.github.unusul.hub.notifications

import android.content.Context

/** How many days the stored notifications are kept (0 = forever), saved in the app's preferences. */
class NotificationRetention(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var days: Int
        get() = prefs.getInt(KEY_DAYS, DEFAULT_DAYS)
        set(value) = prefs.edit().putInt(KEY_DAYS, value).apply()

    /** Deletes what is older than the retention; returns how many rows were removed. */
    fun purge(store: NotificationStore): Int =
        if (days <= 0) 0 else store.deleteOlderThan(System.currentTimeMillis() - days * DAY_MILLIS)

    companion object {
        const val DEFAULT_DAYS = 90
        const val FOREVER = 0

        /** Choices offered in settings, in display order. */
        val CHOICES = intArrayOf(7, 30, 90, 365, FOREVER)

        private const val PREFS = "hub_notifications"
        private const val KEY_DAYS = "retention_days"
        private const val DAY_MILLIS = 86_400_000L
    }
}
