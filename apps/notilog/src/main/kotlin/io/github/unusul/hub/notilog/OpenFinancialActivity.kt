package io.github.unusul.hub.notilog

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import io.github.unusul.hub.notifications.NotificationStore

/**
 * Invisible step between a tap (alert or log row) and Financial: ticks the notification as used,
 * removes the alert and opens the prefilled link.
 */
class OpenFinancialActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        open(intent.getLongExtra(EXTRA_ID, -1))
        finish()
    }

    private fun open(id: Long) {
        val store = NotificationStore.get(this)
        val payment = store.find(id)?.let { RevolutPayment.parse(it) }
        if (payment == null) {
            Toast.makeText(this, R.string.not_a_payment, Toast.LENGTH_LONG).show()
            return
        }
        store.setUsed(id, true)
        PaymentAlert.cancel(this, id)
        val category = EmojiCategories(this).categoryOf(payment.emoji)
        startActivity(Intent(Intent.ACTION_VIEW, FinancialLink.build(payment, category)))
    }

    companion object {
        private const val EXTRA_ID = "notification_id"

        fun intent(context: Context, id: Long): Intent =
            Intent(context, OpenFinancialActivity::class.java).putExtra(EXTRA_ID, id)
    }
}
