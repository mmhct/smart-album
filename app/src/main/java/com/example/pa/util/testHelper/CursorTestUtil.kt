package com.example.pa.util.testHelper

import android.database.Cursor
import android.database.MatrixCursor

object CursorTestUtil {

    fun createAlbumCursor(): Cursor {
        val cursor = MatrixCursor(
            arrayOf("id", "name", "user_id", "is_auto_generated", "is_collaborative", "visibility", "created_time", "cover")
        )
        cursor.addRow(arrayOf<Any?>(1, "测试", 1, 0, 0, "private", "2024-01-01", null))
        return cursor
    }

    fun createEmptyCursor(): Cursor {
        return MatrixCursor(
            arrayOf("id", "name", "user_id", "is_auto_generated", "is_collaborative", "visibility", "created_time", "cover")
        )
    }

    fun createCursorWithAlbumName(name: String): Cursor {
        val cursor = MatrixCursor(
            arrayOf("id", "name", "user_id", "is_auto_generated", "is_collaborative", "visibility", "created_time", "cover")
        )
        cursor.addRow(arrayOf<Any?>(1, name, 1, 0, 0, "private", "2024-01-01", null))
        return cursor
    }
}
