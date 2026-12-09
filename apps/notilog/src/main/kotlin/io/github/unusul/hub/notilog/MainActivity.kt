package io.github.unusul.hub.notilog

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import io.github.unusul.hub.notifications.CapturedNotification
import io.github.unusul.hub.notifications.InstalledApps
import io.github.unusul.hub.notifications.NotificationAccess
import io.github.unusul.hub.notifications.NotificationRetention
import io.github.unusul.hub.notifications.NotificationStore
import io.github.unusul.hub.ui.ListSwipe
import io.github.unusul.hub.ui.SystemBars
import io.github.unusul.hub.update.UpdateButton
import java.text.DateFormat
import java.util.Date

/**
 * Notification access state and the log, with one tab per app. Tapping a row that can go to its
 * destination sends it there (Financial today); other rows are dimmed and show their full text.
 * Swipe right toggles the «used» tick, swipe left deletes the row after a confirmation.
 */
class MainActivity : Activity() {

    private val listener = WatchedAppsListener::class.java
    private val store by lazy { NotificationStore.get(this) }
    private val apps by lazy { WatchedAppsStore(this) }
    private val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    private val labels = mutableMapOf<String, String>()
    private var tab: String? = null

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
        list.setOnItemClickListener { _, _, position, _ -> open(list.getItemAtPosition(position) as CapturedNotification) }
        ListSwipe.attach(list) { position, direction -> onSwipe(list.getItemAtPosition(position) as CapturedNotification, direction) }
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
        findViewById<TextView>(R.id.status).text =
            if (granted) getString(R.string.access_on, apps.packages().size) else getString(R.string.access_off)
        findViewById<View>(R.id.access_box).visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun showLog() {
        NotificationRetention(this).purge(store)
        val all = store.all()
        showTabs(all)
        val rows = all.filter { tab == null || it.packageName == tab }
        findViewById<ListView>(R.id.list).adapter = LogAdapter(rows)
        findViewById<TextView>(R.id.count).text = getString(R.string.count, rows.size)
    }

    /** «Tutte» plus one tab per listened app and per app still present in the log. */
    private fun showTabs(all: List<CapturedNotification>) {
        val packages = (apps.packages() + all.map { it.packageName }).sortedBy { labelOf(it).lowercase() }
        if (tab != null && tab !in packages) tab = null
        val bar = findViewById<LinearLayout>(R.id.tabs)
        bar.removeAllViews()
        bar.addView(tabButton(getString(R.string.tab_all), null))
        packages.forEach { bar.addView(tabButton(labelOf(it), it)) }
    }

    private fun tabButton(text: String, packageName: String?) = Button(this).apply {
        this.text = text
        isAllCaps = false
        alpha = if (packageName == tab) 1f else UNSELECTED_TAB
        setOnClickListener { tab = packageName; showLog() }
    }

    private fun labelOf(packageName: String) = labels.getOrPut(packageName) { InstalledApps.labelOf(this, packageName) }

    private fun statusOf(row: CapturedNotification) = RowStatus.of(this, row, apps)

    private fun open(row: CapturedNotification) {
        val status = statusOf(row)
        if (status.actionable) openInFinancial(row) else showDetail(row, status)
    }

    private fun openInFinancial(row: CapturedNotification) = startActivity(OpenFinancialActivity.intent(this, row.id))

    /** Full text of a row that cannot be sent with a tap; a joint-account payment can still go to Financial. */
    private fun showDetail(row: CapturedNotification, status: RowStatus) {
        val dialog = AlertDialog.Builder(this)
            .setTitle(row.title.orEmpty().ifEmpty { labelOf(row.packageName) })
            .setMessage(detailText(row, status))
            .setNegativeButton(R.string.close, null)
        val guess = guessFor(row, status)
        when {
            status.payment != null -> dialog.setPositiveButton(R.string.open_in_financial) { _, _ -> openInFinancial(row) }
            guess != null -> dialog.setPositiveButton(getString(R.string.open_anyway, FinancialLink.euro(guess))) { _, _ ->
                startActivity(OpenFinancialActivity.intent(this, row.id, guess = true))
            }
        }
        dialog.show()
    }

    /** Amount read from a dimmed row of an app sent to Financial, to open it anyway and fix it there. */
    private fun guessFor(row: CapturedNotification, status: RowStatus) =
        if (status.payment == null && apps.destinationOf(row.packageName) == Destination.FINANCIAL) RevolutPayment.guess(row) else null

    private fun detailText(row: CapturedNotification, status: RowStatus) = listOfNotNull(
        "${labelOf(row.packageName)} · ${format.format(Date(row.postedAt))}",
        row.body,
        row.subText,
        status.reason?.let { getString(R.string.reason, it) },
    ).joinToString("\n\n")

    private fun onSwipe(row: CapturedNotification, direction: ListSwipe.Direction) = when (direction) {
        ListSwipe.Direction.RIGHT -> toggleUsed(row)
        ListSwipe.Direction.LEFT -> confirmDelete(row)
    }

    private fun toggleUsed(row: CapturedNotification) {
        store.setUsed(row.id, !row.used)
        showLog()
    }

    private fun confirmDelete(row: CapturedNotification) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_one_title)
            .setMessage(listOfNotNull(row.title, row.body).joinToString("\n"))
            .setPositiveButton(R.string.delete) { _, _ -> store.delete(row.id); showLog() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private inner class LogAdapter(rows: List<CapturedNotification>) :
        ArrayAdapter<CapturedNotification>(this@MainActivity, android.R.layout.simple_list_item_2, android.R.id.text1, rows) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent)
            val row = getItem(position)!!
            val status = statusOf(row)
            view.translationX = 0f
            view.alpha = if (status.actionable) 1f else DIMMED
            view.findViewById<TextView>(android.R.id.text1).text = headline(row, status)
            view.findViewById<TextView>(android.R.id.text2).text = row.body.orEmpty()
            return view
        }

        private fun headline(row: CapturedNotification, status: RowStatus) = listOfNotNull(
            if (row.used) "✓" else null,
            format.format(Date(row.postedAt)),
            if (tab == null) labelOf(row.packageName) else null,
            status.payment?.let { "${FinancialLink.euro(it)} · ${it.merchant}" } ?: row.title.orEmpty(),
            status.reason,
        ).joinToString(" · ")
    }

    private companion object {
        const val DIMMED = 0.45f
        const val UNSELECTED_TAB = 0.55f
    }
}
