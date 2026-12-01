package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.CapturedNotification
import io.github.unusul.hub.notifications.FilteredNotificationListener
import io.github.unusul.hub.notifications.NotificationRetention
import io.github.unusul.hub.notifications.NotificationStore
import io.github.unusul.hub.update.ReleaseSource

/**
 * Logs Revolut notifications; for a card payment it registers the emoji and, unless it is
 * the joint account, posts the «Registra…?» alert.
 */
class WatchedAppsListener : FilteredNotificationListener() {

    override val watchedPackages: Set<String> = WatchedApps.LABELS.keys

    override fun onWatchedNotification(notification: CapturedNotification) {
        val store = NotificationStore.get(this)
        NotificationRetention(this).purge(store)
        val id = store.save(notification) ?: return
        val payment = RevolutPayment.parse(notification) ?: return
        val categories = EmojiCategories(this)
        categories.register(payment.emoji)
        if (!payment.jointAccount) PaymentAlert.show(this, id, payment, categories.categoryOf(payment.emoji))
    }
}

object WatchedApps {
    /** Where the update button looks for new builds. */
    val RELEASE = ReleaseSource(owner = "unusul", repo = "hub", tag = "latest", apkAsset = "notilog-release.apk")

    /** Package name to the label shown in the log. */
    val LABELS = mapOf(RevolutPayment.PACKAGE to "Revolut")

    fun labelOf(packageName: String): String = LABELS[packageName] ?: packageName
}
