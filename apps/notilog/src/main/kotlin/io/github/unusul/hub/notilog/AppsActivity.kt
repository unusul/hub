package io.github.unusul.hub.notilog

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import io.github.unusul.hub.notifications.InstalledApps
import io.github.unusul.hub.ui.SystemBars

/**
 * Pick the apps to listen to and, for each, the hub app that receives its notifications.
 * Listened apps are listed first; the filter searches by name.
 */
class AppsActivity : Activity() {

    private val store by lazy { WatchedAppsStore(this) }
    private var all: List<InstalledApps.Entry> = emptyList()
    private val adapter = AppsAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apps)
        SystemBars.padContent(findViewById(R.id.root))
        findViewById<ListView>(R.id.apps).adapter = adapter
        findViewById<EditText>(R.id.filter).addTextChangedListener(FilterWatcher())
        loadApps()
    }

    private fun loadApps() = Thread {
        val apps = InstalledApps.launchable(this)
        runOnUiThread { all = apps; refresh() }
    }.start()

    private fun refresh() {
        val query = findViewById<EditText>(R.id.filter).text.toString().trim().lowercase()
        adapter.rows = all
            .filter { query.isEmpty() || it.label.lowercase().contains(query) }
            .sortedBy { if (store.isWatched(it.packageName)) 0 else 1 }
        findViewById<TextView>(R.id.loading).visibility = if (all.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun toggle(app: InstalledApps.Entry, watched: Boolean) {
        if (watched) store.watch(app.packageName, store.destinationOf(app.packageName) ?: Destination.NONE)
        else store.unwatch(app.packageName)
        adapter.notifyDataSetChanged()
    }

    private fun chooseDestination(app: InstalledApps.Entry) {
        val options = Destination.entries
        val current = options.indexOf(store.destinationOf(app.packageName) ?: Destination.NONE)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.send_to_title, app.label))
            .setSingleChoiceItems(options.map { getString(it.label) }.toTypedArray(), current) { dialog, which ->
                store.watch(app.packageName, options[which])
                adapter.notifyDataSetChanged()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private inner class FilterWatcher : TextWatcher {
        override fun afterTextChanged(s: Editable?) = refresh()
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
    }

    private inner class AppsAdapter : BaseAdapter() {
        var rows: List<InstalledApps.Entry> = emptyList()
            set(value) { field = value; notifyDataSetChanged() }

        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(parent.context).inflate(R.layout.row_app, parent, false)
            bind(view, rows[position])
            return view
        }

        private fun bind(view: View, app: InstalledApps.Entry) {
            val watched = store.isWatched(app.packageName)
            view.findViewById<ImageView>(R.id.icon).setImageDrawable(app.icon)
            view.findViewById<TextView>(R.id.name).text = app.label
            val check = view.findViewById<CheckBox>(R.id.check)
            check.setOnCheckedChangeListener(null)
            check.isChecked = watched
            check.setOnCheckedChangeListener { _, isChecked -> toggle(app, isChecked) }
            val destination = view.findViewById<Button>(R.id.destination)
            destination.visibility = if (watched) View.VISIBLE else View.GONE
            destination.text = getString(R.string.send_to, getString((store.destinationOf(app.packageName) ?: Destination.NONE).label))
            destination.setOnClickListener { chooseDestination(app) }
            view.setOnClickListener { check.toggle() }
        }
    }
}
