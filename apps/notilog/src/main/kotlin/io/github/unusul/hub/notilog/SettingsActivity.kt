package io.github.unusul.hub.notilog

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import android.widget.Switch
import android.widget.Toast
import io.github.unusul.hub.notifications.NotificationRetention
import io.github.unusul.hub.notifications.NotificationStore
import io.github.unusul.hub.ui.SystemBars

/** Retention, emoji → category associations, export and deletion of the log. */
class SettingsActivity : Activity() {

    private val store by lazy { NotificationStore.get(this) }
    private val retention by lazy { NotificationRetention(this) }
    private val categories by lazy { EmojiCategories(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        SystemBars.padContent(findViewById(R.id.root))
        bindRetention()
        bindAlertSound()
        bindCategories()
        findViewById<Button>(R.id.apps).setOnClickListener { startActivity(Intent(this, AppsActivity::class.java)) }
        findViewById<Button>(R.id.export).setOnClickListener { exportLog() }
        findViewById<Button>(R.id.delete_all).setOnClickListener { confirmDeleteAll() }
    }

    private fun bindRetention() {
        val spinner = findViewById<Spinner>(R.id.retention)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, resources.getStringArray(R.array.retention_labels))
        spinner.setSelection(NotificationRetention.CHOICES.indexOf(retention.days).coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = applyRetention(position)
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun applyRetention(position: Int) {
        retention.days = NotificationRetention.CHOICES[position]
        retention.purge(store)
    }

    private fun bindAlertSound() {
        val switch = findViewById<Switch>(R.id.alert_sound)
        switch.isChecked = PaymentAlert.soundEnabled(this)
        switch.setOnCheckedChangeListener { _, checked -> PaymentAlert.setSoundEnabled(this, checked) }
    }

    private fun bindCategories() {
        val list = findViewById<ListView>(R.id.categories)
        list.emptyView = findViewById(R.id.categories_empty)
        list.setOnItemClickListener { _, _, position, _ -> editCategory(categories.all()[position]) }
        showCategories()
    }

    private fun showCategories() {
        val rows = categories.all().map { (emoji, category) -> "$emoji   →   ${category.ifEmpty { getString(R.string.category_empty) }}" }
        findViewById<ListView>(R.id.categories).adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, rows)
    }

    private fun editCategory(entry: Pair<String, String>) {
        val input = EditText(this).apply { setText(entry.second); setSingleLine() }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.category_for, entry.first))
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ -> saveCategory(entry.first, input.text.toString()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun saveCategory(emoji: String, category: String) {
        categories.set(emoji, category)
        showCategories()
    }

    private fun exportLog() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject))
            .putExtra(Intent.EXTRA_TEXT, store.exportJson())
        startActivity(Intent.createChooser(send, getString(R.string.export)))
    }

    private fun confirmDeleteAll() {
        val count = store.all().size
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_all)
            .setMessage(getString(R.string.delete_all_confirm, count))
            .setPositiveButton(R.string.delete) { _, _ -> deleteAll() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteAll() {
        val removed = store.deleteAll()
        Toast.makeText(this, getString(R.string.deleted, removed), Toast.LENGTH_LONG).show()
    }
}
