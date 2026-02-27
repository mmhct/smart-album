package com.example.pa.data.Daos

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class GroupMemberDao(context: Context) {

    companion object {
        const val TABLE_NAME = "GroupMembers"
        const val COLUMN_ID = "id"
        const val COLUMN_GROUP_ID = "group_id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_JOIN_TIME = "join_time"
        const val COLUMN_ROLE = "role" // 可以是 "admin" 或 "member"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_GROUP_ID INTEGER NOT NULL, " +
                    "$COLUMN_USER_ID INTEGER NOT NULL, " +
                    "$COLUMN_JOIN_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_ROLE TEXT DEFAULT 'member', " +
                    "FOREIGN KEY ($COLUMN_GROUP_ID) REFERENCES ${GroupDao.TABLE_NAME}(${GroupDao.COLUMN_ID}), " +
                    "FOREIGN KEY ($COLUMN_USER_ID) REFERENCES ${UserDao.TABLE_NAME}(${UserDao.COLUMN_ID}), " +
                    "UNIQUE($COLUMN_GROUP_ID, $COLUMN_USER_ID))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    /**
     * 添加群组成员
     */
    fun addMember(groupId: Int, userId: Int, role: String): Long {
        val values = ContentValues().apply {
            put(COLUMN_GROUP_ID, groupId)
            put(COLUMN_USER_ID, userId)
            put(COLUMN_ROLE, role)
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("GroupMemberDao", "添加群组成员失败: ${e.message}")
            -1
        }
    }

    /**
     * 移除群组成员
     */
    fun removeMember(groupId: Int, userId: Int): Boolean {
        return try {
            val affected = db.delete(
                TABLE_NAME,
                "$COLUMN_GROUP_ID = ? AND $COLUMN_USER_ID = ?",
                arrayOf(groupId.toString(), userId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupMemberDao", "移除群组成员失败: ${e.message}")
            false
        }
    }

    /**
     * 更新成员角色
     */
    fun updateMemberRole(groupId: Int, userId: Int, role: String): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_ROLE, role)
        }

        return try {
            val affected = db.update(
                TABLE_NAME, values,
                "$COLUMN_GROUP_ID = ? AND $COLUMN_USER_ID = ?",
                arrayOf(groupId.toString(), userId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("GroupMemberDao", "更新成员角色失败: ${e.message}")
            false
        }
    }

    /**
     * 获取群组的所有成员
     */
    fun getGroupMembers(groupId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_GROUP_ID = ?",
            arrayOf(groupId.toString()),
            null, null, "$COLUMN_JOIN_TIME ASC"
        )
    }

    /**
     * 获取用户加入的所有群组
     */
    fun getUserGroups(userId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, "$COLUMN_JOIN_TIME DESC"
        )
    }

    /**
     * 检查用户是否是群组成员
     */
    fun isMember(groupId: Int, userId: Int): Boolean {
        db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_GROUP_ID = ? AND $COLUMN_USER_ID = ?",
            arrayOf(groupId.toString(), userId.toString()),
            null, null, null
        ).use { cursor ->
            return cursor.count > 0
        }
    }

    /**
     * 获取用户在群组中的角色
     */
    fun getMemberRole(groupId: Int, userId: Int): String? {
        db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ROLE),
            "$COLUMN_GROUP_ID = ? AND $COLUMN_USER_ID = ?",
            arrayOf(groupId.toString(), userId.toString()),
            null, null, null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ROLE))
            }
            return null
        }
    }
}
