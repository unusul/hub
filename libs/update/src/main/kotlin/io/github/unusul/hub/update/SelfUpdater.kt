package io.github.unusul.hub.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Updates the running app from a GitHub release: compares the installed versionCode with the
 * release's build number, downloads the APK and hands it to the system installer.
 * The user confirms the install in a system dialog; the APK must be signed with the same key.
 * Callbacks run on the main thread.
 */
class SelfUpdater(context: Context, private val source: ReleaseSource) {

    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    fun installedBuild(): Long = app.packageManager.getPackageInfo(app.packageName, 0).longVersionCode

    fun installedVersionName(): String = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()

    /** False until the user allows this app to install apps (once, in system settings). */
    fun canInstall(): Boolean = app.packageManager.canRequestPackageInstalls()

    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))

    fun check(onResult: (UpdateCheck) -> Unit) = inBackground(onResult) {
        val latest = readLatestBuild()
        val installed = installedBuild()
        if (latest > installed) UpdateCheck.Available(installed, latest) else UpdateCheck.UpToDate(installed)
    }

    /** Downloads the APK and starts the install; [onFailure] is called only if that fails before the system takes over. */
    fun downloadAndInstall(onFailure: (Exception) -> Unit) = EXECUTOR.execute {
        try {
            install()
        } catch (e: Exception) {
            main.post { onFailure(e) }
        }
    }

    private fun inBackground(onResult: (UpdateCheck) -> Unit, block: () -> UpdateCheck) = EXECUTOR.execute {
        val result = try {
            block()
        } catch (e: Exception) {
            UpdateCheck.Failed(e)
        }
        main.post { onResult(result) }
    }

    private fun readLatestBuild(): Long =
        JSONObject(open(source.assetUrl(ReleaseSource.BUILD_INFO)).use { it.reader().readText() }).getLong("build")

    private fun install() {
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(app.packageName)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            writeApk(session)
            session.commit(InstallResultReceiver.pendingIntent(app, sessionId).intentSender)
        }
    }

    private fun writeApk(session: PackageInstaller.Session) {
        open(source.assetUrl(source.apkAsset)).use { input ->
            session.openWrite("update.apk", 0, -1).use { output ->
                input.copyTo(output)
                session.fsync(output)
            }
        }
    }

    private fun open(url: String): InputStream {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.useCaches = false
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            throw IOException("HTTP ${connection.responseCode} for $url")
        }
        return connection.inputStream
    }

    private companion object {
        val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
