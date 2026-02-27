package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class MemoryVideoDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "MemoryVideo"
        const val COLUMN_ID = "id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_NAME = "name"
        const val COLUMN_THEME = "theme"
        const val COLUMN_CREATED_TIME = "created_time"
        const val COLUMN_MUSIC_URL = "music_url"
        const val COLUMN_VIDEO_URL = "video_url"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_USER_ID INTEGER NOT NULL, " +
                    "$COLUMN_NAME TEXT NOT NULL, " +
                    "$COLUMN_THEME TEXT, " +
                    "$COLUMN_CREATED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_MUSIC_URL TEXT, " +
                    "$COLUMN_VIDEO_URL TEXT, " +
                    "FOREIGN KEY($COLUMN_USER_ID) REFERENCES " +
                    "${UserDao.TABLE_NAME}(${UserDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addMemoryVideo(userId: Int, name: String?, theme: String?, musicUrl: String?): Long {
        if (name.isNullOrEmpty()) {
            Log.e("MemoryVideoDao", "视频名称不合法")
            return -1
        }

        val values = ContentValues().apply {
            put(COLUMN_USER_ID, userId)
            put(COLUMN_NAME, name)
            put(COLUMN_THEME, theme)
            put(COLUMN_MUSIC_URL, musicUrl)
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("MemoryVideoDao", "添加记忆视频失败: ${e.message}")
            -1
        }
    }

    fun updateVideoUrl(videoId: Int, videoUrl: String): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_VIDEO_URL, videoUrl)
        }

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(videoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("MemoryVideoDao", "更新视频URL失败", e)
            false
        }
    }

    fun getMemoryVideosByUser(userId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$COLUMN_CREATED_TIME DESC"
        )
    }

    fun deleteMemoryVideo(videoId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(videoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("MemoryVideoDao", "删除记忆视频失败", e)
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

    class MemoryVideo(
        val id: Int,
        val userId: Int,
        val name: String,
        val theme: String?,
        val createdTime: String,
        val musicUrl: String?,
        val videoUrl: String?
    )
}
