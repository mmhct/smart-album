package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper
import com.example.pa.data.Daos.GroupDao
import com.example.pa.data.Daos.PostDao

class GroupPostDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "GroupPost"
        const val COLUMN_GROUP_ID = "group_id"
        const val COLUMN_POST_ID = "post_id"
        const val COLUMN_ADDED_TIME = "added_time"
        const val COLUMN_VISIBILITY = "visibility"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_GROUP_ID INTEGER, " +
                    "$COLUMN_POST_ID INTEGER, " +
                    "$COLUMN_ADDED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_VISIBILITY TEXT DEFAULT 'visible' CHECK($COLUMN_VISIBILITY IN ('visible', 'hidden')), " +
                    "PRIMARY KEY ($COLUMN_GROUP_ID, $COLUMN_POST_ID), " +
                    "FOREIGN KEY($COLUMN_GROUP_ID) REFERENCES " +
                    "${GroupDao.TABLE_NAME}(${GroupDao.COLUMN_ID}) ON DELETE CASCADE, " +
                    "FOREIGN KEY($COLUMN_POST_ID) REFERENCES " +
                    "${PostDao.TABLE_NAME}(${PostDao.COLUMN_ID}) ON DELETE CASCADE)"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    init {
        enableForeignKeys()
    }

    private fun enableForeignKeys() {
        db.execSQL("PRAGMA foreign_keys = ON;")
    }

    /**
     * 将帖子添加到群组
     */
    fun addPostToGroup(groupId: Int, postId: Int): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_GROUP_ID, groupId)
            put(COLUMN_POST_ID, postId)
        }

        return try {
            Log.d("GroupPostDao", "添加帖子 $postId 到群组: $groupId")
            val result = db.insert(TABLE_NAME, null, values)
            result != -1L
        } catch (e: SQLException) {
            Log.e("GroupPostDao", "添加帖子到群组失败: ${e.message}")
            false
        }
    }

    /**
     * 从群组中移除帖子
     */
    fun removePostFromGroup(groupId: Int, postId: Int): Boolean {
        return try {
            val affected = db.delete(
                TABLE_NAME,
                "$COLUMN_GROUP_ID = ? AND $COLUMN_POST_ID = ?",
                arrayOf(groupId.toString(), postId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupPostDao", "从群组移除帖子失败", e)
            false
        }
    }

    /**
     * 获取群组中的所有帖子
     */
    fun getPostsInGroup(groupId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_GROUP_ID = ?",
            arrayOf(groupId.toString()),
            null, null, "$COLUMN_ADDED_TIME DESC"
        )
    }

    /**
     * 获取帖子所属的所有群组
     */
    fun getGroupsForPost(postId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_POST_ID = ?",
            arrayOf(postId.toString()),
            null, null, null
        )
    }

    /**
     * 更新帖子在群组中的可见性
     */
    fun updatePostVisibility(groupId: Int, postId: Int, visibility: String): Boolean {
        if (!isValidVisibility(visibility)) {
            Log.e("GroupPostDao", "可见性设置不合法")
            return false
        }

        val values = ContentValues().apply {
            put(COLUMN_VISIBILITY, visibility)
        }

        return try {
            val affected = db.update(
                TABLE_NAME, values,
                "$COLUMN_GROUP_ID = ? AND $COLUMN_POST_ID = ?",
                arrayOf(groupId.toString(), postId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupPostDao", "更新帖子可见性失败", e)
            false
        }
    }

    /**
     * 获取群组中可见的帖子
     */
    fun getVisiblePostsInGroup(groupId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_GROUP_ID = ? AND $COLUMN_VISIBILITY = 'visible'",
            arrayOf(groupId.toString()),
            null, null, "$COLUMN_ADDED_TIME DESC"
        )
    }

    /**
     * 检查帖子是否在群组中
     */
    fun isPostInGroup(groupId: Int, postId: Int): Boolean {
        db.query(
            TABLE_NAME,
            arrayOf(COLUMN_POST_ID),
            "$COLUMN_GROUP_ID = ? AND $COLUMN_POST_ID = ?",
            arrayOf(groupId.toString(), postId.toString()),
            null, null, null
        ).use { cursor ->
            return cursor.count > 0
        }
    }

    /**
     * 获取群组中的帖子数量
     */
    fun getPostCountInGroup(groupId: Int): Int {
        db.query(
            TABLE_NAME,
            arrayOf("COUNT(*)"),
            "$COLUMN_GROUP_ID = ?",
            arrayOf(groupId.toString()),
            null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getInt(0)
            }
            return 0
        }
    }

    // 校验可见性设置
    private fun isValidVisibility(visibility: String?): Boolean {
        return visibility != null &&
                (visibility == "visible" || visibility == "hidden")
    }

    // 清空表（测试用）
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
