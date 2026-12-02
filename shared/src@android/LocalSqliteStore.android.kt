package org.bayoumebytes.ledgerflow.core.preferences

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

private var databaseHelper: SQLiteOpenHelper? = null

fun initializeLocalDatabase(context: Context) {
    val appContext = context.applicationContext
    AppPreferenceContext.context = appContext
    val file = java.io.File(appContext.noBackupFilesDir, "ledgerflow.sqlite")
    databaseHelper = object : SQLiteOpenHelper(appContext, file.absolutePath, null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE local_values (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
        }
        override fun onOpen(db: SQLiteDatabase) {
            super.onOpen(db)
            db.rawQuery("PRAGMA busy_timeout=5000", null).use { it.moveToFirst() }
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}

actual object LocalSqliteStore {
    actual fun read(key: String): String? {
        val db = databaseHelper?.readableDatabase ?: return null
        db.rawQuery("SELECT value FROM local_values WHERE key = ?", arrayOf(key)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    actual fun write(key: String, value: String) {
        val db = databaseHelper?.writableDatabase ?: return
        val row = ContentValues().apply { put("key", key); put("value", value) }
        check(db.insertWithOnConflict("local_values", null, row, SQLiteDatabase.CONFLICT_REPLACE) != -1L) {
            "Could not save local SQLite data"
        }
    }

    actual fun delete(key: String) {
        databaseHelper?.writableDatabase?.delete("local_values", "key = ?", arrayOf(key))
    }
}
