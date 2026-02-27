package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.model.Photo
import com.example.pa.data.DatabaseHelper
import com.google.gson.Gson

class PhotoDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    // ===================== 表结构常量 =====================
    companion object {
        const val TABLE_NAME = "Photo"
        const val COLUMN_ID = "id"
        const val COLUMN_USER_ID = "user_id"
        const val COLUMN_TYPE = "type"
        const val COLUMN_FILE_PATH = "file_path"
        const val COLUMN_FILE_URL = "file_url"
        const val COLUMN_UPLOADED_TIME = "uploaded_time"
        const val COLUMN_TAKEN_TIME = "taken_time"
        const val COLUMN_LONGITUDE = "longitude"
        const val COLUMN_LATITUDE = "latitude"
        const val COLUMN_LOCATION = "location"
        const val COLUMN_DESCRIPTION = "description"
        const val COLUMN_AI_OBJECTS = "ai_objects"

        // 建表SQL（包含外键约束）
        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COLUMN_USER_ID INTEGER NOT NULL, " +
                    "$COLUMN_TYPE TEXT NOT NULL DEFAULT 'photo' CHECK ($COLUMN_TYPE IN ('photo', 'video')), " +
                    "$COLUMN_FILE_PATH TEXT, " +
                    "$COLUMN_FILE_URL TEXT, " +
                    "$COLUMN_UPLOADED_TIME TEXT DEFAULT (datetime('now')), " +
                    "$COLUMN_TAKEN_TIME TEXT, " +
                    "$COLUMN_LONGITUDE REAL, " +
                    "$COLUMN_LATITUDE REAL, " +
                    "$COLUMN_LOCATION TEXT, " +
                    "$COLUMN_DESCRIPTION TEXT, " +
                    "$COLUMN_AI_OBJECTS TEXT, " +
                    "FOREIGN KEY($COLUMN_USER_ID) REFERENCES " +
                    "${UserDao.TABLE_NAME}(${UserDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase
    private val gson = Gson()

    init {
        // 启用外键约束
        enableForeignKeys()
    }

    // SQLite默认关闭外键约束，需手动启用
    private fun enableForeignKeys() {
        db.execSQL("PRAGMA foreign_keys = ON;")
    }

    // ===================== 核心CRUD操作 =====================

    /**
     * 添加照片（基础信息）
     *
     * @return 新照片ID，失败返回-1
     */
    fun addPhoto(userId: Int, type: String, filePath: String): Long {
        // 参数校验
        if (!isValidType(type)) {
            Log.e("PhotoDao", "类型必须为 photo 或 video")
            return -1
        }

        if (!isUserExists(userId)) {
            Log.e("PhotoDao", "用户ID不存在")
            return -1
        }

        val values = ContentValues().apply {
            put(COLUMN_USER_ID, userId)
            put(COLUMN_TYPE, type.lowercase())
            put(COLUMN_FILE_PATH, filePath)
            put(COLUMN_AI_OBJECTS, "test")
        }

        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("PhotoDao", "添加照片失败: ${e.message}")
            -1
        }
    }

    /**
     * 添加完整照片信息（包括位置和AI数据）
     */
    fun addFullPhoto(photo: Photo): Long {
        if (!isValidPhoto(photo)) return -1

        val values = photoToContentValues(photo)
        return try {
            db.insert(TABLE_NAME, null, values)
        } catch (e: SQLException) {
            Log.e("PhotoDao", "添加完整照片失败", e)
            -1
        }
    }

    /**
     * 更新照片描述信息
     */
    fun updateDescription(photoId: Int, description: String): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_DESCRIPTION, description)
        }

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(photoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoDao", "更新描述失败", e)
            false
        }
    }

    /**
     * 更新AI识别结果
     */
    fun updateAIObjects(photoId: Int, aiObjects: List<String>): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_AI_OBJECTS, gson.toJson(aiObjects))
        }

        return try {
            val affected = db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(photoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoDao", "更新AI数据失败", e)
            false
        }
    }

    /**
     * 删除照片（级联删除相关数据需在数据库定义）
     */
    fun deletePhoto(photoId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(photoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoDao", "删除照片失败$photoId", e)
            false
        }
    }

    /**
     * 根据路径删除照片（级联删除相关数据需在数据库定义）
     */
    fun deletePhotoByUri(uri: String): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_FILE_PATH = ?", arrayOf(uri.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("PhotoDao", "删除照片失败", e)
            false
        }
    }

    // ===================== 查询方法 =====================

    /**
     * 根据ID获取照片详情
     */
    fun getPhotoById(photoId: Int): Photo? {
        return try {
            db.query(TABLE_NAME, null, "$COLUMN_ID = ?", arrayOf(photoId.toString()), null, null, null).use { cursor ->
                cursorToPhoto(cursor)
            }
        } catch (e: Exception) {
            Log.e("PhotoDao", "查询照片失败", e)
            Log.e("PhotoDao", "ID: $photoId")
            null
        }
    }

    @SuppressLint("Range")
    fun getPhotoPathById(photoId: Int): String? {
        return try {
            db.query(TABLE_NAME, arrayOf(COLUMN_FILE_PATH), "$COLUMN_ID = ?", arrayOf(photoId.toString()), null, null, null).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndex(COLUMN_FILE_PATH))
                } else null
            }
        } catch (e: Exception) {
            Log.e("PhotoDao", "查询照片路径失败", e)
            Log.e("PhotoDao", "ID: $photoId")
            null
        }
    }

    @SuppressLint("Range")
    fun getPhotoIdByPath(path: String): Int {
        return try {
            db.query(TABLE_NAME, arrayOf(COLUMN_ID), "$COLUMN_FILE_PATH = ?", arrayOf(path.toString()), null, null, null).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
                } else -1
            }
        } catch (e: Exception) {
            Log.e("PhotoDao", "查询照片路径失败", e)
            Log.e("PhotoDao", "Uri: $path")
            -1
        }
    }

    /**
     * 获取用户的All Photos
     */
    fun getPhotosByUser(userId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, "$COLUMN_UPLOADED_TIME DESC" // 按上传时间倒序
        )
    }

    /**
     * 获取用户的All Photos路径
     */
    @SuppressLint("Range")
    fun getPhotoPathByUser(userId: Int): List<String> {
        val photoPaths = mutableListOf<String>()
        return try {
            db.query(TABLE_NAME, arrayOf(COLUMN_FILE_PATH), "$COLUMN_ID = ?", arrayOf(userId.toString()), null, null, null).use { cursor ->
                while (cursor.moveToFirst()) {
                    photoPaths.add(cursor.getString(cursor.getColumnIndex(COLUMN_FILE_PATH)))
                }
            }
            photoPaths
        } catch (e: Exception) {
            Log.e("PhotoDao", "查询照片路径失败", e)
            Log.e("PhotoDao", "User: $userId")
            photoPaths
        }
    }

    // 使用分页查询替代全量加载
    fun getPhotoPathByUser(userId: Int, page: Int, pageSize: Int): List<String> {
        val uris = mutableListOf<String>()

        val query = "SELECT $COLUMN_FILE_PATH" +
                " FROM $TABLE_NAME" +
                " WHERE $COLUMN_USER_ID = ?" +
                " LIMIT ? OFFSET ?"

        val cursor = db.rawQuery(query, arrayOf(
            userId.toString(),
            pageSize.toString(),
            (page * pageSize).toString()
        ))

        while (cursor.moveToNext()) {
            uris.add(cursor.getString(0))
        }
        cursor.close()
        return uris
    }

    /**
     * 获取最近上传的照片（分页）
     */
    fun getRecentPhotos(limit: Int): Cursor {
        return db.query(
            TABLE_NAME, null, null, null, null, null,
            "$COLUMN_UPLOADED_TIME DESC",
            limit.toString()
        )
    }

    // 添加将 Cursor 转换为 Photo 列表的方法
    fun getPhotosByUserAsList(userId: Int): List<Photo> {
        val photos = mutableListOf<Photo>()
        return try {
            getPhotosByUser(userId).use { cursor ->
                Log.d("CursorCount", "Total rows: ${cursor.count}")
                while (cursor.moveToNext()) {
                    Log.d("CursorData", "Row: ${cursor.getString(0)}, ${cursor.getString(1)}")
                    val photo = cursorToPhoto(cursor)
                    if (photo != null) {
                        photos.add(photo)
//                    return photos;
                    }
                }
            }
            photos
        } catch (e: Exception) {
            Log.e("PhotoDao", "加载用户照片失败", e)
            photos
        }
    }

    // ===================== 工具方法 =====================

    // 数据转换：Cursor → Photo
    private fun cursorToPhoto(cursor: Cursor?): Photo? {
        if (cursor == null || cursor.count == 0) return null

        @SuppressLint("Range") val id = cursor.getInt(cursor.getColumnIndex(COLUMN_ID))
        @SuppressLint("Range") val userId = cursor.getInt(cursor.getColumnIndex(COLUMN_USER_ID))
        @SuppressLint("Range") val type = cursor.getString(cursor.getColumnIndex(COLUMN_TYPE))
        @SuppressLint("Range") val filePath = cursor.getString(cursor.getColumnIndex(COLUMN_FILE_PATH))
        @SuppressLint("Range") val fileUrl = cursor.getString(cursor.getColumnIndex(COLUMN_FILE_URL))
        @SuppressLint("Range") val uploadedTime = cursor.getString(cursor.getColumnIndex(COLUMN_UPLOADED_TIME))
        @SuppressLint("Range") val takenTime = cursor.getString(cursor.getColumnIndex(COLUMN_TAKEN_TIME))
        @SuppressLint("Range") val longitude = cursor.getDouble(cursor.getColumnIndex(COLUMN_LONGITUDE))
        @SuppressLint("Range") val latitude = cursor.getDouble(cursor.getColumnIndex(COLUMN_LATITUDE))
        @SuppressLint("Range") val location = cursor.getString(cursor.getColumnIndex(COLUMN_LOCATION))
        @SuppressLint("Range") val description = cursor.getString(cursor.getColumnIndex(COLUMN_DESCRIPTION))
        @SuppressLint("Range") val aiJson = cursor.getString(cursor.getColumnIndex(COLUMN_AI_OBJECTS))

//        List<String> aiObjects = Arrays.asList(gson.fromJson(aiJson, String[].class));
        val aiObjects = mutableListOf<String>()
        aiObjects.add(aiJson)

        return Photo(id, userId, type, filePath, fileUrl, uploadedTime, takenTime,
            longitude, latitude, location, description, aiObjects)
    }

    // 数据转换：Photo → ContentValues
    private fun photoToContentValues(photo: Photo): ContentValues {
        return ContentValues().apply {
            put(COLUMN_USER_ID, photo.userId)
            put(COLUMN_TYPE, photo.type)
            put(COLUMN_FILE_PATH, photo.filePath)
            put(COLUMN_FILE_URL, photo.fileUrl)
            put(COLUMN_TAKEN_TIME, photo.takenTime)
            put(COLUMN_LONGITUDE, photo.longitude)
            put(COLUMN_LATITUDE, photo.latitude)
            put(COLUMN_LOCATION, photo.location)
            put(COLUMN_DESCRIPTION, photo.description)
            put(COLUMN_AI_OBJECTS, gson.toJson(photo.aiObjects))
        }
    }

    // ===================== 校验方法 =====================

    private fun isValidType(type: String): Boolean {
        return "photo".equals(type, ignoreCase = true) || "video".equals(type, ignoreCase = true)
    }

    private fun isUserExists(userId: Int): Boolean {
        db.rawQuery(
            "SELECT 1 FROM ${UserDao.TABLE_NAME} WHERE ${UserDao.COLUMN_ID} = ?",
            arrayOf(userId.toString())
        ).use { cursor ->
            return cursor.count > 0
        }
    }

    private fun isValidPhoto(photo: Photo?): Boolean {
        return photo != null &&
                isValidType(photo.type) &&
                isUserExists(photo.userId) &&
                photo.filePath != null
    }

    // ===================== 测试辅助 =====================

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
}
