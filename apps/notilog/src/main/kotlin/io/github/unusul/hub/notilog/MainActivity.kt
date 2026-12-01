package io.github.unusul.hub.notilog

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import io.github.unusul.hub.notifications.CapturedNotification
import io.github.unusul.hub.notifications.NotificationAccess
import io.github.unusul.hub.notifications.NotificationRetention
import io.github.unusul.hub.notifications.NotificationStore
import io.github.unusul.hub.ui.SystemBars
import io.github.unusul.hub.update.UpdateButton
import java.text.DateFormat
import java.util.Date

/**
 * Notification access state and the log. Tapping a payment opens Financial prefilled,
 * a long press toggles the «used» tick.
 */
class MainActivity : Activity() {

    private val listener = WatchedAppsListener::class.java
    private val store by lazy { NotificationStore.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        SystemBars.padContent(findViewById(R.id.root))
        bindList()
        bindButtons()
        askToPostNotifications()
    }

    override fun onResume() {
        super.onResume()
        showAccessState()
        showLog()
    }

    private fun bindList() {
        val list = findViewById<ListView>(R.id.list)
        list.emptyView = findViewById(R.id.empty)
        list.setOnItemClickListener { _, _, position, _ -> openInFinancial(list.getItemAtPosition(position) as CapturedNotification) }
        list.setOnItemLongClickListener { _, _, position, _ -> toggleUsed(list.getItemAtPosition(position) as CapturedNotification) }
    }

    private fun bindButtons() {
        findViewById<Button>(R.id.grant).setOnClickListener { startActivity(NotificationAccess.settingsIntent(this, listener)) }
        findViewById<Button>(R.id.app_info).setOnClickListener { startActivity(NotificationAccess.appInfoIntent(this)) }
        findViewById<Button>(R.id.refresh).setOnClickListener { showLog() }
        findViewById<Button>(R.id.settings).setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        val version = UpdateButton.bind(this, findViewById(R.id.update), WatchedApps.RELEASE)
        findViewById<TextView>(R.id.version).text = getString(R.string.version, version)
    }

    private fun askToPostNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun showAccessState() {
        val granted = NotificationAccess.isGranted(this, listener)
        findViewById<TextView>(R.id.status).setText(if (granted) R.string.access_on else R.string.access_off)
        findViewById<View>(R.id.access_box).visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun showLog() {
        NotificationRetention(this).purge(store)
        val rows = store.all()
        findViewById<ListView>(R.id.list).adapter = LogAdapter(rows)
        findViewById<TextView>(R.id.count).text = getString(R.string.count, rows.size)
    }

    private fun openInFinancial(row: CapturedNotification) = startActivity(OpenFinancialActivity.intent(this, row.id))

    private fun toggleUsed(row: CapturedNotification): Boolean {
        store.setUsed(row.id, !row.used)
        showLog()
        return true
    }

    private inner class LogAdapter(rows: List<CapturedNotification>) :
        ArrayAdapter<CapturedNotification>(this@MainActivity, android.R.layout.simple_list_item_2, android.R.id.text1, rows) {

        private val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent)
            val row = getItem(position)!!
            view.findViewById<TextView>(android.R.id.text1).text = headline(row)
            view.findViewById<TextView>(android.R.id.text2).text = row.body.orEmpty()
            return view
        }

        private fun headline(row: CapturedNotification): String {
            val payment = RevolutPayment.parse(row)
            val parts = listOfNotNull(
                if (row.used) "✓" else null,
                format.format(Date(row.postedAt)),
                payment?.let { "${FinancialLink.euro(it)} · ${it.merchant}" } ?: row.title.orEmpty(),
                if (payment?.jointAccount == true) getString(R.string.joint_account) else null,
            )
            return parts.joinToString(" · ")
        }
    }
}
