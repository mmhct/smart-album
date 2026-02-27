package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class UserDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    // 表结构常量
    companion object {
        const val TABLE_NAME = "User"
        const val COLUMN_ID = "id"
        const val COLUMN_USERNAME = "username"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_PASSWORD_HASH = "password_hash"
        const val COLUMN_CREATED_TIME = "created_time"
        const val COLUMN_AVATAR_PATH = "avatar_path"
        const val COLUMN_AVATAR_URL = "avatar_url"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_USERNAME TEXT NOT NULL UNIQUE CHECK(length($COLUMN_USERNAME) <= 20), " +
                    "$COLUMN_EMAIL TEXT NOT NULL UNIQUE, " +
                    "$COLUMN_PASSWORD_HASH TEXT NOT NULL, " +
                    "$COLUMN_CREATED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_AVATAR_PATH TEXT, " +
                    "$COLUMN_AVATAR_URL TEXT)"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    /**
     * 添加用户（带参数校验）
     * @return 新用户的ID，失败返回-1
     */
    fun addUser(username: String?, email: String?, passwordHash: String): Long {
        // 参数校验
        if (username.isNullOrEmpty() || username.length > 20) {
            Log.e("UserDao", "用户名不合法")
            return -1
        }

        if (!isValidEmail(email)) {
            Log.e("UserDao", "邮箱格式不正确")
            return -1
        }

        val values = ContentValues().apply {
            put(COLUMN_USERNAME, username)
            put(COLUMN_EMAIL, email)
            put(COLUMN_PASSWORD_HASH, passwordHash)
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("UserDao", "添加用户失败: ${e.message}")
            -1
        }
    }

    /**
     * 更新用户头像信息
     */
    fun updateUserAvatar(userId: Int, localPath: String?, remoteUrl: String?): Boolean {
        val values = ContentValues()
        if (localPath != null) values.put(COLUMN_AVATAR_PATH, localPath)
        if (remoteUrl != null) values.put(COLUMN_AVATAR_URL, remoteUrl)

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(userId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("UserDao", "更新头像失败", e)
            false
        }
    }

    /**
     * 根据用户名获取用户信息
     */
    fun getUserByUsername(username: String): User? {
        return try {
            db.query(TABLE_NAME, null, "$COLUMN_USERNAME = ?", arrayOf(username), null, null, null).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursorToUser(cursor)
                } else null
            }
        } catch (e: Exception) {
            Log.e("UserDao", "查询用户失败", e)
            null
        }
    }

    /**
     * 验证用户凭据
     */
    fun validateUser(username: String, passwordHash: String): Boolean {
        return try {
            db.query(
                TABLE_NAME,
                arrayOf(COLUMN_ID),
                "$COLUMN_USERNAME = ? AND $COLUMN_PASSWORD_HASH = ?",
                arrayOf(username, passwordHash),
                null, null, null
            ).use { cursor ->
                cursor.count > 0
            }
        } catch (e: Exception) {
            Log.e("UserDao", "验证用户失败", e)
            false
        }
    }

    // 清空表（测试用）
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

    // 辅助方法：Cursor转User对象
    private fun cursorToUser(cursor: Cursor): User {
        @SuppressLint("Range") val id = cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
        @SuppressLint("Range") val username = cursor.getString(cursor.getColumnIndex(COLUMN_USERNAME))
        @SuppressLint("Range") val email = cursor.getString(cursor.getColumnIndex(COLUMN_EMAIL))
        @SuppressLint("Range") val createdTime = cursor.getString(cursor.getColumnIndex(COLUMN_CREATED_TIME))
        @SuppressLint("Range") val avatarPath = cursor.getString(cursor.getColumnIndex(COLUMN_AVATAR_PATH))
        @SuppressLint("Range") val avatarUrl = cursor.getString(cursor.getColumnIndex(COLUMN_AVATAR_URL))

        return User(id, username, email, createdTime, avatarPath, avatarUrl)
    }

    // 邮箱格式校验（应用层实现）
    private fun isValidEmail(email: String?): Boolean {
        return email != null && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    // 用户数据模型（内部类）
    class User(
        val id: Int,
        val username: String,
        val email: String,
        val createdTime: String,
        val avatarPath: String?,
        val avatarUrl: String?
    )
}
