package io.github.unusul.hub.notilog

import io.github.unusul.hub.notifications.CapturedNotification
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

/** Texts follow the real Revolut wordings; amounts, merchants and balances are made up. */
class RevolutPaymentTest {

    @Test
    fun testParseSpentInEuro() {
        val payment = RevolutPayment.parse(revolut("Bar Demo", "🍔 Hai speso 7,40 €\nSaldo di EUR: 100,00 €"))!!
        assertEquals(BigDecimal("7.40"), payment.amount)
        assertEquals("Bar Demo", payment.merchant)
        assertEquals("🍔", payment.emoji)
    }

    @Test
    fun testParseSpentWholeAmount() =
        assertEquals(BigDecimal("130"), RevolutPayment.parse(revolut("Negozio", "🛒 Hai speso 130 €"))!!.amount)

    @Test
    fun testParsePaidInForeignCurrency() {
        val text = "Hai pagato 9,99 € (10,80 USD) presso Demo Host 🛍️\nSaldo EUR: 200,00 €"
        val payment = RevolutPayment.parse(revolut("Demo Host", text))!!
        assertEquals(BigDecimal("9.99"), payment.amount)
        assertEquals("Demo Host", payment.merchant)
        assertEquals("🛍", payment.emoji)
    }

    @Test
    fun testParsePaidWithoutEmoji() =
        assertNull(RevolutPayment.parse(revolut("Demo", "Hai pagato 5,00 € (5,40 USD) presso Demo"))!!.emoji)

    @Test
    fun testParseJointAccount() =
        assertTrue(RevolutPayment.parse(revolut("Bar", "☕ Hai speso 1,20 € dal conto cointestato"))!!.jointAccount)

    @Test
    fun testParseRejectsCardAuthorization() =
        assertNull(RevolutPayment.parse(revolut("Demo Host", "La tua carta è stata autorizzata per i pagamenti futuri presso Demo Host")))

    @Test
    fun testParseRejectsPromo() =
        assertNull(RevolutPayment.parse(revolut("Revolut", "Scopri le nuove offerte per te")))

    @Test
    fun testParseRejectsOtherApp() =
        assertNull(RevolutPayment.parse(notification("com.example.other", "Bar", "🍔 Hai speso 7,40 €")))

    @Test
    fun testGuessSkipsBalance() {
        val payment = RevolutPayment.guess(revolut("Demo", "Saldo EUR: 200,00 €\nAddebito di 12,50 € in arrivo"))!!
        assertEquals(BigDecimal("12.50"), payment.amount)
        assertEquals("Demo", payment.merchant)
        assertNull(payment.emoji)
        assertFalse(payment.jointAccount)
    }

    @Test
    fun testGuessWithoutAmount() =
        assertNull(RevolutPayment.guess(revolut("Demo", "La tua carta è stata autorizzata per i pagamenti futuri presso Demo")))

    @Test
    fun testGuessOnlyBalance() = assertNull(RevolutPayment.guess(revolut("Demo", "Saldo EUR: 200,00 €")))

    private fun revolut(title: String, text: String) = notification(RevolutPayment.PACKAGE, title, text)

    private fun notification(packageName: String, title: String, text: String) = CapturedNotification(
        packageName = packageName, postedAt = 0L, key = "k", title = title, text = text, bigText = null,
        subText = null, ticker = null, category = null, channelId = null,
    )
}
