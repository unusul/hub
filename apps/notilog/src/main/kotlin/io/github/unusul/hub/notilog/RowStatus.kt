package io.github.unusul.hub.notilog

import android.content.Context
import io.github.unusul.hub.notifications.CapturedNotification

/**
 * What a logged notification can do: [payment] is set when a tap can send it to its destination;
 * otherwise [reason] says why the row is shown dimmed.
 */
data class RowStatus(val payment: RevolutPayment?, val reason: String?) {

    val actionable: Boolean
        get() = reason == null

    companion object {
        fun of(context: Context, row: CapturedNotification, apps: WatchedAppsStore): RowStatus =
            when (apps.destinationOf(row.packageName) ?: Destination.NONE) {
                Destination.FINANCIAL -> forFinancial(context, row)
                Destination.MEMO_LAND -> RowStatus(null, context.getString(R.string.reason_memo_land_todo))
                Destination.NONE -> RowStatus(null, context.getString(R.string.reason_no_destination))
            }

        private fun forFinancial(context: Context, row: CapturedNotification): RowStatus {
            if (row.packageName != RevolutPayment.PACKAGE) return RowStatus(null, context.getString(R.string.reason_format_unknown))
            val payment = RevolutPayment.parse(row) ?: return RowStatus(null, context.getString(R.string.reason_not_payment))
            return RowStatus(payment, if (payment.jointAccount) context.getString(R.string.joint_account) else null)
        }
    }
}
