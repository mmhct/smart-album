package com.example.pa.data.model
// Photo.kt - 对应后端返回的图片数据

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Log

class Photo(
    val id: Int,
    val userId: Int,
    val type: String,
    var filePath: String?,
    val fileUrl: String,  // 未来删除
    val uploadedTime: String,
    val takenTime: String,
    val longitude: Double,
    val latitude: Double,
    val location: String,
    val description: String,
    val aiObjects: List<String>
) {
    var filename: String? = null // 添加这个字段以保持兼容性

    init {
        // 从文件路径提取文件名
        if (filePath != null) {
            val lastSlash = filePath!!.lastIndexOf('/')
            if (lastSlash >= 0 && lastSlash < filePath!!.length - 1) {
                filename = filePath!!.substring(lastSlash + 1)
            }
        }
    }

    // 从 URI 获取相册名（通过 MediaStore）
    fun extractAlbumName(context: Context): String? {
        val projection = arrayOf(MediaStore.Images.Media.RELATIVE_PATH)
        try {
            context.contentResolver.query(
                Uri.parse(filePath),
                projection,
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val path = cursor.getString(0)
                    return parseAlbumNameFromRelativePath(path)
                }
            }
        } catch (e: SecurityException) {
            Log.e("Photo", "权限不足无法查询URI: $filePath")
        }
        return null
    }

    // 解析相对路径获取相册名（如 "DCIM/Vacation" → "Vacation"）
    private fun parseAlbumNameFromRelativePath(relativePath: String?): String? {
        if (relativePath == null) return null
        val segments = relativePath.split("/")
        for (i in segments.indices) {
            if (segments[i] == Environment.DIRECTORY_DCIM && i + 1 < segments.size) {
                return segments[i + 1]
            }
        }
        return null
    }
}
