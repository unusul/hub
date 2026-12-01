package io.github.unusul.hub.notilog

import android.net.Uri
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Link that opens Financial with a new movement already filled in:
 * x = amount (negative for an expense), n = merchant, cat = external category (optional),
 * d = local date-time of the payment, da = source.
 */
object FinancialLink {

    private const val BASE = "https://unusul.github.io/financial/"
    private const val SOURCE = "revolut"

    fun build(payment: RevolutPayment, category: String?): Uri = Uri.parse(BASE).buildUpon()
        .appendQueryParameter("x", "-" + payment.amount.toPlainString())
        .appendQueryParameter("n", payment.merchant)
        .apply { if (!category.isNullOrBlank()) appendQueryParameter("cat", category) }
        .appendQueryParameter("d", localDateTime(payment.postedAt))
        .appendQueryParameter("da", SOURCE)
        .build()

    /** "14,21 €" */
    fun euro(payment: RevolutPayment): String = NumberFormat.getCurrencyInstance(Locale.ITALY).format(payment.amount)

    private fun localDateTime(millis: Long): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).truncatedTo(ChronoUnit.MINUTES).toString()
}
