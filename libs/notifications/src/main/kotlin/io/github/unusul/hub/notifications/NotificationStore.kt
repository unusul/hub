package io.github.unusul.hub.notifications

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

/** Local SQLite log of captured notifications. Data never leaves the device unless exported. */
class NotificationStore private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fingerprint TEXT NOT NULL UNIQUE,
                package TEXT NOT NULL,
                posted_at INTEGER NOT NULL,
                notif_key TEXT NOT NULL,
                title TEXT, text TEXT, big_text TEXT, sub_text TEXT,
                ticker TEXT, category TEXT, channel_id TEXT,
                used INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE $TABLE ADD COLUMN used INTEGER NOT NULL DEFAULT 0")
    }

    /** Saves the notification; returns its row id, or null when the same one was already stored. */
    fun save(notification: CapturedNotification): Long? =
        writableDatabase.insertWithOnConflict(TABLE, null, notification.toValues(), SQLiteDatabase.CONFLICT_IGNORE)
            .takeIf { it != -1L }

    /** Every stored notification, newest first. */
    fun all(): List<CapturedNotification> =
        readableDatabase.query(TABLE, null, null, null, null, null, "posted_at DESC").use { it.readAll() }

    fun find(id: Long): CapturedNotification? =
        readableDatabase.query(TABLE, null, "id = ?", arrayOf(id.toString()), null, null, null).use { it.readAll().firstOrNull() }

    fun setUsed(id: Long, used: Boolean) {
        val values = ContentValues().apply { put("used", if (used) 1 else 0) }
        writableDatabase.update(TABLE, values, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    /** Deletes the notifications posted before [cutoffMillis]; returns how many. */
    fun deleteOlderThan(cutoffMillis: Long): Int =
        writableDatabase.delete(TABLE, "posted_at < ?", arrayOf(cutoffMillis.toString()))

    /** Deletes everything; returns how many rows were removed. */
    fun deleteAll(): Int = writableDatabase.delete(TABLE, "1", null)

    fun exportJson(): String = JSONArray(all().map { it.toJson() }).toString(2)

    private fun CapturedNotification.toValues() = ContentValues().apply {
        put("fingerprint", fingerprint)
        put("package", packageName)
        put("posted_at", postedAt)
        put("notif_key", key)
        put("title", title)
        put("text", text)
        put("big_text", bigText)
        put("sub_text", subText)
        put("ticker", ticker)
        put("category", category)
        put("channel_id", channelId)
        put("used", if (used) 1 else 0)
    }

    private fun Cursor.readAll(): List<CapturedNotification> {
        val rows = ArrayList<CapturedNotification>(count)
        while (moveToNext()) rows += readRow()
        return rows
    }

    private fun Cursor.readRow() = CapturedNotification(
        packageName = string("package")!!,
        postedAt = long("posted_at"),
        key = string("notif_key")!!,
        title = string("title"),
        text = string("text"),
        bigText = string("big_text"),
        subText = string("sub_text"),
        ticker = string("ticker"),
        category = string("category"),
        channelId = string("channel_id"),
        id = long("id"),
        used = long("used") != 0L,
    )

    private fun Cursor.long(column: String): Long = getLong(getColumnIndexOrThrow(column))

    private fun Cursor.string(column: String): String? = getColumnIndexOrThrow(column).let { if (isNull(it)) null else getString(it) }

    companion object {
        private const val DB_NAME = "captured_notifications.db"
        private const val DB_VERSION = 2
        private const val TABLE = "captured"

        @Volatile
        private var instance: NotificationStore? = null

        fun get(context: Context): NotificationStore =
            instance ?: synchronized(this) {
                instance ?: NotificationStore(context.applicationContext).also { instance = it }
            }
    }
}
