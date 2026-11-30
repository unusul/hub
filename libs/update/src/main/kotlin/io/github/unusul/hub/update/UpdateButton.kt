package io.github.unusul.hub.update

import android.app.Activity
import android.widget.Button
import android.widget.Toast

/**
 * Wires a button to [SelfUpdater]: asks once for the install permission, then checks the
 * release and, when a newer build exists, downloads and installs it.
 */
class UpdateButton private constructor(
    private val activity: Activity,
    private val button: Button,
    source: ReleaseSource,
) {
    private val updater = SelfUpdater(activity, source)

    private fun onClick() {
        if (!updater.canInstall()) {
            toast(R.string.hub_update_allow_installs)
            activity.startActivity(updater.installPermissionIntent())
            return
        }
        button.isEnabled = false
        updater.check(::onChecked)
    }

    private fun onChecked(result: UpdateCheck) = when (result) {
        is UpdateCheck.Available -> startDownload(result.latest)
        is UpdateCheck.UpToDate -> done(activity.getString(R.string.hub_update_up_to_date, result.installed))
        is UpdateCheck.Failed -> done(activity.getString(R.string.hub_update_failed, result.error.message.orEmpty()))
    }

    private fun startDownload(build: Long) {
        toast(activity.getString(R.string.hub_update_downloading, build))
        updater.downloadAndInstall { done(activity.getString(R.string.hub_update_failed, it.message.orEmpty())) }
    }

    private fun done(message: String) {
        button.isEnabled = true
        toast(message)
    }

    private fun toast(message: String) = Toast.makeText(activity, message, Toast.LENGTH_LONG).show()

    private fun toast(resId: Int) = toast(activity.getString(resId))

    companion object {
        /** Binds [button] and returns the installed version name, handy for a label. */
        fun bind(activity: Activity, button: Button, source: ReleaseSource): String {
            val binding = UpdateButton(activity, button, source)
            button.setOnClickListener { binding.onClick() }
            return binding.updater.installedVersionName()
        }
    }
}
