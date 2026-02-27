package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class TagDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "Tag"
        const val COLUMN_ID = "id"
        const val COLUMN_NAME = "name"
        const val COLUMN_IS_AI_RECOGNIZED = "is_ai_recognized"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_NAME TEXT NOT NULL UNIQUE, " +
                    "$COLUMN_IS_AI_RECOGNIZED INTEGER DEFAULT 0)"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addTag(name: String?, isAiRecognized: Boolean): Long {
        if (name.isNullOrEmpty()) {
            Log.e("TagDao", "标签名称不合法")
            return -1
        }

        val values = ContentValues().apply {
            put(COLUMN_NAME, name)
            put(COLUMN_IS_AI_RECOGNIZED, if (isAiRecognized) 1 else 0)
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("TagDao", "添加标签失败: ${e.message}")
            -1
        }
    }

    fun getAllTags(): Cursor {
        return db.query(TABLE_NAME, null, null, null, null, null, "$COLUMN_NAME ASC")
    }

    fun getNonAiRecognizedTags(): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_IS_AI_RECOGNIZED = 0", null, null, null, "$COLUMN_NAME ASC")
    }

    fun getAiRecognizedTags(): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_IS_AI_RECOGNIZED = 1", null, null, null, "$COLUMN_NAME ASC")
    }

    fun getTagById(tagId: Int): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_ID = ?", arrayOf(tagId.toString()), null, null, null)
    }

    fun getTagIdByName(tagName: String): List<Int> { //已改为模糊查找，即查找所有包含tagName部分内容的标签
        //例如tagName为"物"，则会查找所有包含"植物""动物"的标签
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_NAME LIKE ?",
            arrayOf("%$tagName%"),
            null, null, null
        )
        if (cursor != null) {
            val tagIds = mutableListOf<Int>()
            while (cursor.moveToNext()) {
                @SuppressLint("Range") val tagId = cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
                tagIds.add(tagId)
            }
            cursor.close()
            return tagIds
        }
        return mutableListOf() // 如果没有找到，返回空列表
    }

    @SuppressLint("Range")
    fun getTagIdByNameSpec(tagName: String): Int { //精确查找，即查找所有严格符合tagName内容的标签
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_NAME = ?",
            arrayOf(tagName),
            null, null, null
        )
        if (cursor != null) {
            var tagId = -1 // 默认值为-1，表示未找到
            while (cursor.moveToNext()) {
                tagId = cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
            }
            cursor.close()
            return tagId
        }
        return -1 // 如果没有找到，返回空列表
    }

    fun getPhotoPathByTagId(tagId: Int): String? {
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_NAME),
            "$COLUMN_ID = ?",
            arrayOf(tagId.toString()),
            null, null, null
        )
        if (cursor != null && cursor.moveToFirst()) {
            @SuppressLint("Range") val photoPath = cursor.getString(cursor.getColumnIndex(PhotoDao.COLUMN_FILE_PATH))
            cursor.close()
            return photoPath
        }
        return null // 如果没有找到，返回null
    }

    fun getRandomTags(count: Int): Cursor {
        return db.rawQuery("SELECT * FROM $TABLE_NAME ORDER BY RANDOM() LIMIT $count", null)
    }

    fun deleteTag(tagId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(tagId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("TagDao", "删除标签失败", e)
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

    class Tag(
        val id: Int,
        val name: String,
        val isAiRecognized: Boolean
    )
}
