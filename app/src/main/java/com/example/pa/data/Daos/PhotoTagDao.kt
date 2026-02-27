package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class PhotoTagDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "PhotoTag"
        const val COLUMN_PHOTO_ID = "photo_id"
        const val COLUMN_TAG_ID = "tag_id"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_PHOTO_ID INTEGER, " +
                    "$COLUMN_TAG_ID INTEGER, " +
                    "PRIMARY KEY ($COLUMN_PHOTO_ID, $COLUMN_TAG_ID), " +
                    "FOREIGN KEY($COLUMN_PHOTO_ID) REFERENCES " +
                    "${PhotoDao.TABLE_NAME}(${PhotoDao.COLUMN_ID}), " +
                    "FOREIGN KEY($COLUMN_TAG_ID) REFERENCES " +
                    "${TagDao.TABLE_NAME}(${TagDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addTagToPhoto(photoId: Int, tagId: Int): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_PHOTO_ID, photoId)
            put(COLUMN_TAG_ID, tagId)
        }

        return try {
            val result = db.insert(TABLE_NAME, null, values)
            result != -1L
        } catch (e: SQLException) {
            Log.e("PhotoTagDao", "添加标签到照片失败: ${e.message}")
            false
        }
    }

    @SuppressLint("Range")
    fun getTagsForPhoto(photoId: Int): List<Int> {
        val tagIds = mutableListOf<Int>()
        @SuppressLint("Recycle") val result = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_TAG_ID),
            "$COLUMN_PHOTO_ID = ?",
            arrayOf(photoId.toString()),
            null, null, null
        )

        if (result != null) {
            while (result.moveToNext()) {
                tagIds.add(result.getInt(result.getColumnIndex(COLUMN_TAG_ID)))
            }
            result.close()
        }
        return tagIds
    }

    @SuppressLint("Range")
    fun getPhotoIdsByTag(tagId: Int): List<Int> {
        val photoIds = mutableListOf<Int>()
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_PHOTO_ID),
            "$COLUMN_TAG_ID = ?",
            arrayOf(tagId.toString()),
            null, null, null
        )

        if (cursor != null) {
            while (cursor.moveToNext()) {
                photoIds.add(cursor.getInt(cursor.getColumnIndex(COLUMN_PHOTO_ID)))
            }
            cursor.close()
        }
        return photoIds
    }

    fun removeTagFromPhoto(photoId: Int, tagId: Int): Boolean {
        return try {
            val affected = db.delete(
                TABLE_NAME,
                "$COLUMN_PHOTO_ID = ? AND $COLUMN_TAG_ID = ?",
                arrayOf(photoId.toString(), tagId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoTagDao", "从照片移除标签失败", e)
            false
        }
    }

    fun removeTagFromPhotoByPhoto(photoId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_PHOTO_ID = ?", arrayOf(photoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoTagDao", "从照片移除标签失败", e)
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
