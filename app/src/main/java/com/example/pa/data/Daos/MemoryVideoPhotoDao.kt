package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class MemoryVideoPhotoDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "MemoryVideoPhoto"
        const val COLUMN_MEMORY_VIDEO_ID = "memory_video_id"
        const val COLUMN_PHOTO_ID = "photo_id"
        const val COLUMN_SEQUENCE = "sequence"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_MEMORY_VIDEO_ID INTEGER, " +
                    "$COLUMN_PHOTO_ID INTEGER, " +
                    "$COLUMN_SEQUENCE INTEGER, " +
                    "PRIMARY KEY ($COLUMN_MEMORY_VIDEO_ID, $COLUMN_PHOTO_ID), " +
                    "FOREIGN KEY($COLUMN_MEMORY_VIDEO_ID) REFERENCES " +
                    "${MemoryVideoDao.TABLE_NAME}(${MemoryVideoDao.COLUMN_ID}), " +
                    "FOREIGN KEY($COLUMN_PHOTO_ID) REFERENCES " +
                    "${PhotoDao.TABLE_NAME}(${PhotoDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addPhotoToMemoryVideo(memoryVideoId: Int, photoId: Int, sequence: Int): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_MEMORY_VIDEO_ID, memoryVideoId)
            put(COLUMN_PHOTO_ID, photoId)
            put(COLUMN_SEQUENCE, sequence)
        }

        return try {
            val result = db.insert(TABLE_NAME, null, values)
            result != -1L
        } catch (e: SQLException) {
            Log.e("MemoryVideoPhotoDao", "添加照片到记忆视频失败: ${e.message}")
            false
        }
    }

    fun getPhotosInMemoryVideo(memoryVideoId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_MEMORY_VIDEO_ID = ?",
            arrayOf(memoryVideoId.toString()),
            null, null,
            "$COLUMN_SEQUENCE ASC"
        )
    }

    fun updatePhotoSequence(memoryVideoId: Int, photoId: Int, newSequence: Int): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_SEQUENCE, newSequence)
        }

        return try {
            val affected = db.update(
                TABLE_NAME, values,
                "$COLUMN_MEMORY_VIDEO_ID = ? AND $COLUMN_PHOTO_ID = ?",
                arrayOf(memoryVideoId.toString(), photoId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("MemoryVideoPhotoDao", "更新照片顺序失败", e)
            false
        }
    }

    fun removePhotoFromMemoryVideo(memoryVideoId: Int, photoId: Int): Boolean {
        return try {
            val affected = db.delete(
                TABLE_NAME,
                "$COLUMN_MEMORY_VIDEO_ID = ? AND $COLUMN_PHOTO_ID = ?",
                arrayOf(memoryVideoId.toString(), photoId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("MemoryVideoPhotoDao", "从记忆视频移除照片失败", e)
            false
        }
    }

    fun clearTable() {
        db.beginTransaction()
        try {
            db.delete(TABLE_NAME, null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
