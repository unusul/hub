package io.github.unusul.hub.notifications

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

/**
 * The apps the user can launch, to pick which ones to listen to. Needs a `<queries>` entry for
 * MAIN/LAUNCHER in the app manifest (Android 11+ package visibility), not QUERY_ALL_PACKAGES.
 */
object InstalledApps {

    data class Entry(val packageName: String, val label: String, val icon: Drawable)

    /** Launchable apps except [context]'s own, sorted by label. Slow-ish: call off the main thread. */
    fun launchable(context: Context): List<Entry> {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { Entry(it.packageName, pm.getApplicationLabel(it).toString(), pm.getApplicationIcon(it)) }
            .sortedBy { it.label.lowercase() }
    }

    /** The app's name, or the package name when the app is not installed (any more). */
    fun labelOf(context: Context, packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        packageName
    }
}
