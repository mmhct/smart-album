package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper
import java.util.Collections

class GroupDao(private val context: Context) {

    companion object {
        const val TABLE_NAME = "Groups"
        const val COLUMN_ID = "id"
        const val COLUMN_NAME = "name"
        const val COLUMN_DESCRIPTION = "description"
        const val COLUMN_CREATED_TIME = "created_time"
        const val COLUMN_CREATOR_ID = "creator_id"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_NAME TEXT NOT NULL, " +
                    "$COLUMN_DESCRIPTION TEXT, " +
                    "$COLUMN_CREATED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_CREATOR_ID INTEGER NOT NULL)"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    /**
     * 创建新群组
     */
    fun createGroup(name: String, description: String, creatorId: Int): Long {
        val values = ContentValues().apply {
            put(COLUMN_NAME, name)
            put(COLUMN_DESCRIPTION, description)
            put(COLUMN_CREATOR_ID, creatorId)
        }

        return try {
            val groupId = db.insert(TABLE_NAME, null, values)
            if (groupId != -1L) {
                // 将创建者添加为群组管理员
                val groupMemberDao = GroupMemberDao(context)
                groupMemberDao.addMember(groupId.toInt(), creatorId, "admin")
            }
            groupId
        } catch (e: SQLException) {
            Log.e("GroupDao", "创建群组失败: ${e.message}")
            -1
        }
    }

    /**
     * 获取群组信息
     */
    fun getGroup(groupId: Int): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_ID = ?", arrayOf(groupId.toString()), null, null, null)
    }

    /**
     * 更新群组信息
     */
    fun updateGroup(groupId: Int, name: String, description: String): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_NAME, name)
            put(COLUMN_DESCRIPTION, description)
        }

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(groupId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupDao", "更新群组失败: ${e.message}")
            false
        }
    }

    /**
     * 删除群组
     */
    fun deleteGroup(groupId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(groupId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupDao", "删除群组失败: ${e.message}")
            false
        }
    }

    /**
     * 获取用户创建的所有群组
     */
    fun getGroupsByCreator(creatorId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_CREATOR_ID = ?",
            arrayOf(creatorId.toString()),
            null, null, "$COLUMN_CREATED_TIME DESC"
        )
    }

    /**
     * 获取用户所在的所有群组
     */
    fun getUserGroups(userId: Int): Cursor? {
        val groupMemberDao = GroupMemberDao(context)
        val memberCursor = groupMemberDao.getUserGroups(userId)

        if (memberCursor != null && memberCursor.moveToFirst()) {
            val groupIds = mutableListOf<Int>()
            do {
                val groupId = memberCursor.getInt(memberCursor.getColumnIndexOrThrow(GroupMemberDao.COLUMN_GROUP_ID))
                groupIds.add(groupId)
            } while (memberCursor.moveToNext())
            memberCursor.close()

            if (groupIds.isNotEmpty()) {
                val placeholders = Collections.nCopies(groupIds.size, "?").joinToString(",")
                val args = groupIds.map { it.toString() }.toTypedArray()

                return db.query(
                    TABLE_NAME, null,
                    "$COLUMN_ID IN ($placeholders)",
                    args,
                    null, null,
                    "$COLUMN_CREATED_TIME DESC"
                )
            }
        }
        return null
    }

    /**
     * 检查群组是否存在
     */
    fun isGroupExists(groupId: Int): Boolean {
        db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_ID = ?",
            arrayOf(groupId.toString()),
            null, null, null
        ).use { cursor ->
            return cursor.count > 0
        }
    }
}
