package io.github.unusul.hub.notifications

import android.app.Notification
import android.service.notification.StatusBarNotification
import org.json.JSONObject

/**
 * The readable content of a posted notification, detached from the framework objects.
 * [id] and [used] are set once the notification is stored (0 / false before).
 */
data class CapturedNotification(
    val packageName: String,
    val postedAt: Long,
    val key: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val subText: String?,
    val ticker: String?,
    val category: String?,
    val channelId: String?,
    val id: Long = 0,
    val used: Boolean = false,
) {
    /** Best single line to show: the expanded text when present, else the short one. */
    val body: String?
        get() = bigText ?: text

    /** Stable identity used to skip the same notification posted again unchanged. */
    val fingerprint: String
        get() = listOf(packageName, postedAt, key, title, text, bigText).joinToString("\u0001").hashCode().toString(16)

    fun toJson(): JSONObject = JSONObject()
        .put("package", packageName)
        .put("postedAt", postedAt)
        .put("key", key)
        .putOpt("title", title)
        .putOpt("text", text)
        .putOpt("bigText", bigText)
        .putOpt("subText", subText)
        .putOpt("ticker", ticker)
        .putOpt("category", category)
        .putOpt("channelId", channelId)
        .put("used", used)

    companion object {
        fun from(sbn: StatusBarNotification): CapturedNotification {
            val notification = sbn.notification
            val extras = notification.extras
            return CapturedNotification(
                packageName = sbn.packageName,
                postedAt = sbn.postTime,
                key = sbn.key,
                title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
                subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
                ticker = notification.tickerText?.toString(),
                category = notification.category,
                channelId = notification.channelId,
            )
        }
    }
}
