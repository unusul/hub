package io.github.unusul.hub.fakerevolut

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout

/**
 * One button per test case; the same cases can be posted from adb with `-e case <name>`.
 * Texts copy real Revolut notifications (HUB docs/notifiche-pagamenti.md); the joint-account
 * text is a guess until a real one is seen.
 */
class MainActivity : Activity() {

    private data class Case(val title: String, val text: String)

    private val cases = linkedMapOf(
        "conad" to Case("Conad", "🛒 Hai speso 14,21 €\nSaldo di EUR: 486,57 €"),
        "amazon" to Case("Amazon", "🛍 Hai speso 29,99 €\nSaldo di EUR: 456,58 €"),
        "cointestato" to Case("Esselunga", "🛒 Hai speso 52,30 €\nSaldo del conto cointestato: 812,40 €"),
        "bar" to Case("Bar Centrale", "☕ Hai speso 1.234,50 €\nSaldo di EUR: 120,00 €"),
        "promo" to Case("Revolut", "Scopri le nuove offerte di dicembre"),
        "usd" to Case("Demo Host", "Hai pagato 9,99 € (10,80 USD) presso Demo Host 🛍️\nSaldo EUR: 200,00 €"),
        "autorizzata" to Case("Demo Host", "La tua carta è stata autorizzata per i pagamenti futuri presso Demo Host"),
        "ignoto" to Case("Demo Shop", "Addebito di 12,50 € in arrivo\nSaldo EUR: 187,50 €"),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        setContentView(buttons())
        intent.getStringExtra("case")?.let { post(it) }
    }

    private fun buttons() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(32, 160, 32, 32)
        cases.keys.forEach { name -> addView(Button(context).apply { text = name; setOnClickListener { post(name) } }) }
    }

    private fun post(name: String) {
        val case = cases[name] ?: return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, CHANNEL, NotificationManager.IMPORTANCE_DEFAULT))
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(case.title)
            .setContentText(case.text)
            .setStyle(Notification.BigTextStyle().bigText(case.text))
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private companion object {
        const val CHANNEL = "Revolut"
    }
}
