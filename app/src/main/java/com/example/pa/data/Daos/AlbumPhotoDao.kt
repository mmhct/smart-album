package com.example.pa.data.Daos

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.example.pa.data.DatabaseHelper

class AlbumPhotoDao(context: Context) {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: I directly copy the code from its response and modify the logic of some method, add some
     * methods we need but it did not generate, and add some logs.
     */

    companion object {
        const val TABLE_NAME = "AlbumPhoto"
        const val COLUMN_ALBUM_ID = "album_id"
        const val COLUMN_PHOTO_ID = "photo_id"
        const val COLUMN_ADDED_TIME = "added_time"

        const val CREATE_TABLE =
            "CREATE TABLE $TABLE_NAME (" +
                    "$COLUMN_ALBUM_ID INTEGER, " +
                    "$COLUMN_PHOTO_ID INTEGER, " +
                    "$COLUMN_ADDED_TIME TEXT DEFAULT (datetime('now')), " +
                    "PRIMARY KEY ($COLUMN_ALBUM_ID, $COLUMN_PHOTO_ID), " +
                    "FOREIGN KEY($COLUMN_ALBUM_ID) REFERENCES " +
                    "${AlbumDao.TABLE_NAME}(${AlbumDao.COLUMN_ID}), " +
                    "FOREIGN KEY($COLUMN_PHOTO_ID) REFERENCES " +
                    "${PhotoDao.TABLE_NAME}(${PhotoDao.COLUMN_ID}))"
    }

    private val db: SQLiteDatabase = DatabaseHelper.getInstance(context).writableDatabase

    fun addPhotoToAlbum(albumId: Int, photoId: Int): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_ALBUM_ID, albumId)
            put(COLUMN_PHOTO_ID, photoId)
        }

        return try {
            Log.d("AlbumPhotoDao", "addPhoto $photoId ToAlbum: $albumId")
            val result = db.insert(TABLE_NAME, null, values)
            result != -1L
        } catch (e: SQLException) {
            Log.e("AlbumPhotoDao", "添加照片到相册失败: ${e.message}")
            false
        }
    }

    fun getPhotosInAlbum(albumId: Int): Cursor {
        return db.query(
            TABLE_NAME, null,
            "$COLUMN_ALBUM_ID = ?",
            arrayOf(albumId.toString()),
            null, null, "$COLUMN_ADDED_TIME DESC"
        )
    }

    @SuppressLint("Range")
    fun getPhotoIdsInAlbum(albumId: Int): List<Int> {
        val photoIds = mutableListOf<Int>()
        val result = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_PHOTO_ID),
            "$COLUMN_ALBUM_ID = ?",
            arrayOf(albumId.toString()),
            null, null, null
        )
        if (result != null) {
            while (result.moveToNext()) {
                photoIds.add(result.getInt(result.getColumnIndex(COLUMN_PHOTO_ID)))
            }
            result.close()
        }
        return photoIds
    }

    fun removePhotoFromAlbum(albumId: Int, photoId: Int): Boolean {
        return try {
            val affected = db.delete(
                TABLE_NAME,
                "$COLUMN_ALBUM_ID = ? AND $COLUMN_PHOTO_ID = ?",
                arrayOf(albumId.toString(), photoId.toString())
            )
            affected > 0
        } catch (e: SQLException) {
            Log.e("AlbumPhotoDao", "从相册移除照片失败", e)
            false
        }
    }

    fun removePhotoFromAlbumByPhoto(photoId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_PHOTO_ID = ?", arrayOf(photoId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("AlbumPhotoDao", "从相册移除照片失败", e)
            false
        }
    }

    fun removePhotoFromAlbumByAlbum(albumId: Int): Boolean {
        return try {
            val affected = db.delete(TABLE_NAME, "$COLUMN_ALBUM_ID = ?", arrayOf(albumId.toString()))
            affected > 0
        } catch (e: SQLException) {
            Log.e("AlbumPhotoDao", "从相册移除照片失败", e)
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

    @SuppressLint("Range")
    fun getAlbumOfPhoto(photoId: Int): Int {
        @SuppressLint("Recycle") val result = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ALBUM_ID),
            "$COLUMN_PHOTO_ID = ?",
            arrayOf(photoId.toString()),
            null, null, null
        )
        return if (result != null && result.moveToFirst()) {
            Log.d("AlbumPhotoDao", "do")
            result.getInt(result.getColumnIndex(COLUMN_ALBUM_ID))
        } else {
            Log.e("AlbumPhotoDao", "Cursor is invalid for photoId: $photoId")
            -1
        }
    }
}
