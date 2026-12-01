package io.github.unusul.hub.notilog

import android.content.Context

/** Hub app that receives what is read from a notification. Each one has its own integration in code. */
enum class Destination(val label: Int) {
    FINANCIAL(R.string.dest_financial),
    MEMO_LAND(R.string.dest_memo_land),
    NONE(R.string.dest_none),
}

/**
 * Which apps are listened to and where their notifications go. Stored as preferences
 * `app:<package>` = destination name; a missing key means the app is not listened to.
 */
class WatchedAppsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    init {
        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            prefs.edit().putString(PREFIX + RevolutPayment.PACKAGE, Destination.FINANCIAL.name).putBoolean(KEY_SEEDED, true).apply()
        }
    }

    fun packages(): Set<String> = prefs.all.keys.filter { it.startsWith(PREFIX) }.map { it.removePrefix(PREFIX) }.toSet()

    fun isWatched(packageName: String): Boolean = prefs.contains(PREFIX + packageName)

    fun destinationOf(packageName: String): Destination? =
        prefs.getString(PREFIX + packageName, null)?.let { name -> Destination.entries.firstOrNull { it.name == name } ?: Destination.NONE }

    fun watch(packageName: String, destination: Destination) =
        prefs.edit().putString(PREFIX + packageName, destination.name).apply()

    fun unwatch(packageName: String) = prefs.edit().remove(PREFIX + packageName).apply()

    private companion object {
        const val PREFS = "watched_apps"
        const val PREFIX = "app:"
        const val KEY_SEEDED = "seeded"
    }
}
