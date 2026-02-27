package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class SearchHistoryDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "SearchHistory"
        const val COLUMN_ID = "id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_QUERY = "query"
        const val COLUMN_CREATED_TIME = "created_time"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_USER_ID INTEGER NOT NULL, " +
                    "$COLUMN_QUERY TEXT NOT NULL, " +
                    "$COLUMN_CREATED_TIME TEXT DEFAULT (datetime('now')), " +
                    "FOREIGN KEY($COLUMN_USER_ID) REFERENCES " +
                    "${UserDao.TABLE_NAME}(${UserDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addSearchHistory(userId: Int, query: String?): Long {
        if (query.isNullOrEmpty()) {
            Log.e("SearchHistoryDao", "搜索内容为空")
            return -1
        }

        val values = ContentValues().apply {
            put(COLUMN_USER_ID, userId)
            put(COLUMN_QUERY, query)
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("SearchHistoryDao", "添加搜索记录失败: ${e.message}")
            -1
        }
    }

    fun hasSearchHistory(userId: Int): Boolean {
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, null
        )
        val hasHistory = cursor != null && cursor.count > 0
        cursor?.close()
        return hasHistory
    }

    fun getSearchHistoryByUser(userId: Int, limit: Int): Cursor {
        return db.rawQuery(
            "SELECT * FROM $TABLE_NAME" +
                    " WHERE $COLUMN_USER_ID = ? " +
                    " GROUP BY $COLUMN_QUERY" +
                    " ORDER BY MAX($COLUMN_CREATED_TIME) DESC " +
                    " LIMIT ?",
            arrayOf(userId.toString(), limit.toString())
        )
    }

    fun clearUserHistory(userId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_USER_ID = ?", arrayOf(userId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("SearchHistoryDao", "清除搜索历史失败", e)
            false
        }
    }

    fun clearTable() {
        db.beginTransaction()
        try {
            db.delete(TABLE_NAME, null, null)
            db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_NAME'")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    class SearchHistory(
        val id: Int,
        val userId: Int,
        val query: String,
        val createdTime: String
    )
}
