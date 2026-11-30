package io.github.unusul.hub.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

/** Receives the installer's status: opens the system confirmation, or reports a failure. */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> openConfirmation(context, intent)
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> reportFailure(context, intent)
        }
    }

    private fun openConfirmation(context: Context, intent: Intent) {
        @Suppress("DEPRECATION")
        val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
        context.startActivity(confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun reportFailure(context: Context, intent: Intent) {
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        Toast.makeText(context, context.getString(R.string.hub_update_install_failed, detail), Toast.LENGTH_LONG).show()
    }

    companion object {
        fun pendingIntent(context: Context, sessionId: Int): PendingIntent = PendingIntent.getBroadcast(
            context,
            sessionId,
            Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
    }
}
