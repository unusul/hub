package io.github.unusul.hub.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Base listener: keeps only the notifications of [watchedPackages] and hands them to
 * [onWatchedNotification], which by default saves them in [NotificationStore].
 *
 * An app subclasses it and declares the subclass in its manifest with the permission
 * BIND_NOTIFICATION_LISTENER_SERVICE.
 */
abstract class FilteredNotificationListener : NotificationListenerService() {

    /** Package names to keep; an empty set keeps every app. */
    protected abstract val watchedPackages: Set<String>

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (isWatched(sbn.packageName)) {
            onWatchedNotification(CapturedNotification.from(sbn))
        }
    }

    protected open fun onWatchedNotification(notification: CapturedNotification) {
        NotificationStore.get(this).save(notification)
    }

    private fun isWatched(packageName: String) =
        watchedPackages.isEmpty() || packageName in watchedPackages
}
