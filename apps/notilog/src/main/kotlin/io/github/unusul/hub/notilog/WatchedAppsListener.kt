package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.CapturedNotification
import io.github.unusul.hub.notifications.FilteredNotificationListener
import io.github.unusul.hub.notifications.NotificationRetention
import io.github.unusul.hub.notifications.NotificationStore
import io.github.unusul.hub.update.ReleaseSource

/**
 * Logs the notifications of the apps chosen in settings. For a Revolut card payment sent to
 * Financial it registers the emoji and, unless it is the joint account, posts the «Registra…?» alert.
 */
class WatchedAppsListener : FilteredNotificationListener() {

    override val watchedPackages: Set<String>
        get() = WatchedAppsStore(this).packages()

    override fun onWatchedNotification(notification: CapturedNotification) {
        val store = NotificationStore.get(this)
        NotificationRetention(this).purge(store)
        val id = store.save(notification) ?: return
        val status = RowStatus.of(this, notification, WatchedAppsStore(this))
        val payment = status.payment ?: return
        val categories = EmojiCategories(this)
        categories.register(payment.emoji)
        if (status.actionable) PaymentAlert.show(this, id, payment, categories.categoryOf(payment.emoji))
    }
}

object WatchedApps {
    /** Where the update button looks for new builds. */
    val RELEASE = ReleaseSource(owner = "unusul", repo = "hub", tag = "latest", apkAsset = "notilog-release.apk")
}
