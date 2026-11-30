package io.github.unusul.hub.notifications

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Checks and requests the notification access the user must grant by hand in system settings. */
object NotificationAccess {

    fun isGranted(context: Context, listener: Class<out FilteredNotificationListener>): Boolean =
        context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(ComponentName(context, listener))

    /** Intent to the settings page where the user turns the access on. */
    fun settingsIntent(context: Context, listener: Class<out FilteredNotificationListener>): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, listener).flattenToString(),
        )

    /** Intent to the app's info page, where Android 13+ hides "Allow restricted settings" for sideloaded apps. */
    fun appInfoIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(android.net.Uri.fromParts("package", context.packageName, null))
}
