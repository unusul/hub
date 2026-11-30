package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.FilteredNotificationListener
import io.github.unusul.hub.update.ReleaseSource

/** Logs the notifications of the payment apps listed in [WatchedApps]. */
class WatchedAppsListener : FilteredNotificationListener() {
    override val watchedPackages: Set<String> = WatchedApps.LABELS.keys
}

object WatchedApps {
    /** Where the update button looks for new builds. */
    val RELEASE = ReleaseSource(owner = "unusul", repo = "hub", tag = "latest", apkAsset = "notilog-release.apk")

    /** Package name to the label shown in the log. */
    val LABELS = mapOf(
        "com.revolut.revolut" to "Revolut",
        "com.google.android.apps.walletnfcrel" to "Google Wallet",
    )

    fun labelOf(packageName: String): String = LABELS[packageName] ?: packageName
}
