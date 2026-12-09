package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.CapturedNotification
import java.math.BigDecimal

/**
 * A card payment read from a Revolut notification. Two wordings are known:
 * - in euro: title = merchant, text = "<emoji> Hai speso 14,21 €\nSaldo di EUR: 486,57 €";
 *   a whole amount comes without decimals ("Hai speso 130 €");
 * - in a foreign currency: text = "Hai pagato 10,33 € (11,17 USD) presso <merchant> <emoji>\nSaldo EUR: …".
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

        private const val EURO = """([\d.]+(?:,\d{1,2})?)\s*€"""
        private val SPENT = Regex("""^(.*?)\s*Hai speso\s+$EURO""")
        private val PAID = Regex("""Hai pagato\s+$EURO[^\n]*?\bpresso\s+([^\n]+)""")
        private val ANY_EURO = Regex(EURO)
        private const val BALANCE_MARK = "Saldo"
        private const val BALANCE_LOOKBEHIND = 20
        private const val JOINT_MARK = "cointestat"
        private const val VARIATION_SELECTOR = "️"

        /** Null when the notification is not a Revolut card payment (promos, transfers, …). */
        fun parse(notification: CapturedNotification): RevolutPayment? {
            if (notification.packageName != PACKAGE) return null
            val text = notification.text ?: notification.bigText ?: return null
            return parseSpent(notification, text) ?: parsePaid(notification, text)
        }

        /**
         * Best guess for a notification no known wording reads: the first euro amount that is not a balance,
         * merchant from the title, no emoji. Null when the text holds no such amount.
         */
        fun guess(notification: CapturedNotification): RevolutPayment? {
            val text = notification.body ?: return null
            val amount = ANY_EURO.findAll(text).firstOrNull { !isBalance(text, it.range.first) } ?: return null
            return payment(notification, amount.groupValues[1], null)
        }

        fun normalizeEmoji(raw: String): String? = raw.replace(VARIATION_SELECTOR, "").trim().ifEmpty { null }

        private fun parseSpent(notification: CapturedNotification, text: String): RevolutPayment? {
            val match = SPENT.find(text) ?: return null
            return payment(notification, match.groupValues[2], match.groupValues[1])
        }

        private fun parsePaid(notification: CapturedNotification, text: String): RevolutPayment? {
            val match = PAID.find(text) ?: return null
            return payment(notification, match.groupValues[1], trailingEmoji(match.groupValues[2]))
        }

        /** "CloudFlare 🛍️" → "🛍️"; empty when the last word has a letter or a digit. */
        private fun trailingEmoji(merchantAndEmoji: String): String {
            val last = merchantAndEmoji.trim().substringAfterLast(' ')
            return if (last.any { it.isLetterOrDigit() }) "" else last
        }

        private fun payment(notification: CapturedNotification, amount: String, emoji: String?) = RevolutPayment(
            amount = parseEuro(amount),
            merchant = notification.title?.trim().orEmpty(),
            emoji = emoji?.let { normalizeEmoji(it) },
            jointAccount = isJointAccount(notification),
            postedAt = notification.postedAt,
        )

        private fun isBalance(text: String, start: Int) =
            text.substring(maxOf(0, start - BALANCE_LOOKBEHIND), start).contains(BALANCE_MARK, ignoreCase = true)

        private fun parseEuro(italian: String) = BigDecimal(italian.replace(".", "").replace(',', '.'))

        private fun isJointAccount(notification: CapturedNotification) =
            listOfNotNull(notification.title, notification.text, notification.bigText, notification.subText)
                .any { it.contains(JOINT_MARK, ignoreCase = true) }
    }
}
