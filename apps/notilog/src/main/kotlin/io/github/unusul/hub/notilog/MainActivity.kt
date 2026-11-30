package io.github.unusul.hub.notilog

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import io.github.unusul.hub.notifications.CapturedNotification
import io.github.unusul.hub.notifications.NotificationAccess
import io.github.unusul.hub.notifications.NotificationStore
import java.text.DateFormat
import java.util.Date

/** Shows whether notification access is on and the list of logged notifications. */
class MainActivity : Activity() {

    private val listener = WatchedAppsListener::class.java
    private val store by lazy { NotificationStore.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        padForSystemBars(findViewById(R.id.root))
        findViewById<ListView>(R.id.list).emptyView = findViewById(R.id.empty)
        bindButtons()
    }

    override fun onResume() {
        super.onResume()
        showAccessState()
        showLog()
    }

    private fun bindButtons() {
        findViewById<Button>(R.id.grant).setOnClickListener { startActivity(NotificationAccess.settingsIntent(this, listener)) }
        findViewById<Button>(R.id.app_info).setOnClickListener { startActivity(NotificationAccess.appInfoIntent(this)) }
        findViewById<Button>(R.id.refresh).setOnClickListener { showLog() }
        findViewById<Button>(R.id.share).setOnClickListener { shareLog() }
    }

    private fun showAccessState() {
        val granted = NotificationAccess.isGranted(this, listener)
        findViewById<TextView>(R.id.status).setText(if (granted) R.string.access_on else R.string.access_off)
        findViewById<View>(R.id.access_box).visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun showLog() {
        val rows = store.all()
        findViewById<ListView>(R.id.list).adapter = LogAdapter(rows)
        findViewById<TextView>(R.id.count).text = getString(R.string.count, rows.size)
    }

    private fun shareLog() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject))
            .putExtra(Intent.EXTRA_TEXT, store.exportJson())
        startActivity(Intent.createChooser(send, getString(R.string.share)))
    }

    private fun padForSystemBars(root: View) {
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars())
            view.setPadding(bars.left, view.paddingTop, bars.right, bars.bottom)
            insets
        }
    }

    private inner class LogAdapter(rows: List<CapturedNotification>) :
        ArrayAdapter<CapturedNotification>(this@MainActivity, android.R.layout.simple_list_item_2, android.R.id.text1, rows) {

        private val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent)
            val row = getItem(position)!!
            view.findViewById<TextView>(android.R.id.text1).text = headline(row)
            view.findViewById<TextView>(android.R.id.text2).text = row.body.orEmpty()
            return view
        }

        private fun headline(row: CapturedNotification) =
            "${WatchedApps.labelOf(row.packageName)} · ${format.format(Date(row.postedAt))} · ${row.title.orEmpty()}"
    }
}
