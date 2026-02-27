package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper
import com.example.pa.data.models.Post

class PostDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "Posts"
        const val COLUMN_ID = "id"
        const val COLUMN_IMAGE_URI = "image_uri"
        const val COLUMN_TITLE = "title"
        const val COLUMN_CONTENT = "content"
        const val COLUMN_AUTHOR_ID = "author_id"
        const val COLUMN_GROUP_ID = "group_id"
        const val COLUMN_CREATED_TIME = "created_time"
        const val COLUMN_LIKES = "likes"
        const val COLUMN_COMMENTS = "comments"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_IMAGE_URI TEXT NOT NULL, " +
                    "$COLUMN_TITLE TEXT NOT NULL, " +
                    "$COLUMN_CONTENT TEXT NOT NULL, " +
                    "$COLUMN_AUTHOR_ID INTEGER NOT NULL, " +
                    "$COLUMN_GROUP_ID INTEGER NOT NULL, " +
                    "$COLUMN_CREATED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_LIKES INTEGER DEFAULT 0, " +
                    "$COLUMN_COMMENTS INTEGER DEFAULT 0, " +
                    "FOREIGN KEY ($COLUMN_AUTHOR_ID) REFERENCES ${UserDao.TABLE_NAME}(${UserDao.COLUMN_ID}), " +
                    "FOREIGN KEY ($COLUMN_GROUP_ID) REFERENCES ${GroupDao.TABLE_NAME}(${GroupDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    /**
     * 创建新帖子
     */
    fun createPost(post: Post): Long {
        val values = ContentValues().apply {
            put(COLUMN_IMAGE_URI, post.imageUri)
            put(COLUMN_TITLE, post.title)
            put(COLUMN_CONTENT, post.content)
            put(COLUMN_AUTHOR_ID, post.authorId)
            put(COLUMN_GROUP_ID, post.groupId)
        }

        return try {
            Log.d("PostDao", "创建新帖子: ${post.title}")
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("PostDao", "创建帖子失败: ${e.message}")
            -1
        }
    }

    /**
     * 获取帖子信息
     */
    fun getPost(postId: Int): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_ID = ?", arrayOf(postId.toString()), null, null, null)
    }

    /**
     * 更新帖子信息
     */
    fun updatePost(post: Post): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_TITLE, post.title)
            put(COLUMN_CONTENT, post.content)
            put(COLUMN_IMAGE_URI, post.imageUri)
            put(COLUMN_GROUP_ID, post.groupId)
        }

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(post.id.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PostDao", "更新帖子失败: ${e.message}")
            false
        }
    }

    /**
     * 删除帖子
     */
    fun deletePost(postId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(postId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PostDao", "删除帖子失败: ${e.message}")
            false
        }
    }

    /**
     * 获取群组的所有帖子
     */
    fun getGroupPosts(groupId: Int): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_GROUP_ID = ?", arrayOf(groupId.toString()), null, null, "$COLUMN_CREATED_TIME DESC")
    }

    /**
     * 获取用户发布的所有帖子
     */
    fun getUserPosts(userId: Int): Cursor {
        return db.query(TABLE_NAME, null, "$COLUMN_AUTHOR_ID = ?", arrayOf(userId.toString()), null, null, "$COLUMN_CREATED_TIME DESC")
    }

    /**
     * 检查帖子是否存在
     */
    fun isPostExists(postId: Int): Boolean {
        db.query(TABLE_NAME, arrayOf(COLUMN_ID), "$COLUMN_ID = ?", arrayOf(postId.toString()), null, null, null).use { cursor ->
            return cursor.count > 0
        }
    }

    /**
     * 增加帖子点赞数
     */
    fun incrementLikes(postId: Int): Boolean {
        return try {
            db.execSQL(
                "UPDATE $TABLE_NAME SET $COLUMN_LIKES = $COLUMN_LIKES + 1 WHERE $COLUMN_ID = ?",
                arrayOf(postId.toString())
            )
            true
        } catch (e: SQLException) {
            Log.e("PostDao", "增加点赞数失败: ${e.message}")
            false
        }
    }

    /**
     * 增加帖子评论数
     */
    fun incrementComments(postId: Int): Boolean {
        return try {
            db.execSQL(
                "UPDATE $TABLE_NAME SET $COLUMN_COMMENTS = $COLUMN_COMMENTS + 1 WHERE $COLUMN_ID = ?",
                arrayOf(postId.toString())
            )
            true
        } catch (e: SQLException) {
            Log.e("PostDao", "增加评论数失败: ${e.message}")
            false
        }
    }

    // 辅助方法：Cursor转Post对象
    @SuppressLint("Range")
    fun cursorToPost(cursor: Cursor): Post {
        val post = Post()
        post.id = cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
        post.authorId = cursor.getInt(cursor.getColumnIndex(COLUMN_AUTHOR_ID))
        post.title = cursor.getString(cursor.getColumnIndex(COLUMN_TITLE))
        post.content = cursor.getString(cursor.getColumnIndex(COLUMN_CONTENT))
        post.imageUri = cursor.getString(cursor.getColumnIndex(COLUMN_IMAGE_URI))
        post.createdTime = cursor.getString(cursor.getColumnIndex(COLUMN_CREATED_TIME))
        post.groupId = cursor.getInt(cursor.getColumnIndex(COLUMN_GROUP_ID))
        return post
    }
}
