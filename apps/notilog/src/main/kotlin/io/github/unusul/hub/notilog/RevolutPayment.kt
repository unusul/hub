package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.CapturedNotification
import java.math.BigDecimal

/**
 * A card payment read from a Revolut notification:
 * title = merchant, text = "<emoji> Hai speso 14,21 €\nSaldo di EUR: 486,57 €";
 * a whole amount comes without decimals ("Hai speso 130 €").
 */
data class RevolutPayment(
    val amount: BigDecimal,
    val merchant: String,
    val emoji: String?,
    val jointAccount: Boolean,
    val postedAt: Long,
) {
    companion object {
        const val PACKAGE = "com.revolut.revolut"

        private val SPENT = Regex("""^(.*?)\s*Hai speso\s+([\d.]+(?:,\d{1,2})?)\s*€""")
        private const val JOINT_MARK = "cointestat"
        private const val VARIATION_SELECTOR = "️"

        /** Null when the notification is not a Revolut card payment (promos, transfers, …). */
        fun parse(notification: CapturedNotification): RevolutPayment? {
            if (notification.packageName != PACKAGE) return null
            val match = SPENT.find(notification.text ?: notification.bigText ?: return null) ?: return null
            return RevolutPayment(
                amount = parseEuro(match.groupValues[2]),
                merchant = notification.title?.trim().orEmpty(),
                emoji = normalizeEmoji(match.groupValues[1]),
                jointAccount = isJointAccount(notification),
                postedAt = notification.postedAt,
            )
        }

        fun normalizeEmoji(raw: String): String? = raw.replace(VARIATION_SELECTOR, "").trim().ifEmpty { null }

        private fun parseEuro(italian: String) = BigDecimal(italian.replace(".", "").replace(',', '.'))

        private fun isJointAccount(notification: CapturedNotification) =
            listOfNotNull(notification.title, notification.text, notification.bigText, notification.subText)
                .any { it.contains(JOINT_MARK, ignoreCase = true) }
    }
}
