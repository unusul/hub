package io.github.unusul.hub.notilog

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context

/**
 * The app's own «Registra 14,21 € · Conad?» notification; tapping it opens Financial.
 * Android fixes a channel's sound once created, so the sound setting picks one of two channels.
 */
object PaymentAlert {

    private const val CHANNEL_SOUND = "payments"
    private const val CHANNEL_SILENT = "payments_silent"
    private const val PREFS = "payment_alert"
    private const val KEY_SOUND = "sound"

    fun soundEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SOUND, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) = prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply()

    fun show(context: Context, id: Long, payment: RevolutPayment, category: String?) {
        val manager = manager(context)
        val channel = if (soundEnabled(context)) soundChannel(context) else silentChannel(context)
        manager.createNotificationChannel(channel)
        manager.notify(id.toInt(), build(context, channel.id, id, payment, category))
    }

    fun cancel(context: Context, id: Long) = manager(context).cancel(id.toInt())

    private fun soundChannel(context: Context) =
        NotificationChannel(CHANNEL_SOUND, context.getString(R.string.alert_channel), NotificationManager.IMPORTANCE_DEFAULT)

    private fun silentChannel(context: Context) =
        NotificationChannel(CHANNEL_SILENT, context.getString(R.string.alert_channel_silent), NotificationManager.IMPORTANCE_LOW)

    private fun build(context: Context, channelId: String, id: Long, payment: RevolutPayment, category: String?): Notification =
        Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(context.getString(R.string.alert_title, FinancialLink.euro(payment), payment.merchant))
            .setContentText(listOfNotNull(payment.emoji, category).joinToString(" ").ifEmpty { null })
            .setContentIntent(openIntent(context, id))
            .setAutoCancel(true)
            .build()

    private fun openIntent(context: Context, id: Long): PendingIntent = PendingIntent.getActivity(
        context,
        id.toInt(),
        OpenFinancialActivity.intent(context, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)
}
