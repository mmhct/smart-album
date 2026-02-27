package com.example.pa.util

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.example.pa.MyApplication
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object UriToPathHelper {

    private const val TAG = "UriToPathHelper"

    fun getPathFromUri(context: Context, uri: Uri?): String? {
        if (uri == null) {
            return null
        }

        // 尝试直接从Uri获取路径 (对 file:// URIs 有效)
        if ("file".equals(uri.scheme, ignoreCase = true)) {
            return uri.path
        }

        // 对于 content:// URIs, 复制到应用缓存目录
        val cacheDir = context.cacheDir
        val fileName = getFileName(uri) // 尝试获取原始文件名
        var tempFile: File? = null

        try {
            tempFile = File(cacheDir, "temp_${System.currentTimeMillis()}_$fileName")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                FileOutputStream(tempFile).use { outputStream ->
                    val buffer = ByteArray(4096) // 4KB buffer
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                    }
                }
            } ?: run {
                Log.e(TAG, "InputStream is null for URI: $uri")
                return null
            }
            Log.d(TAG, "File copied to: ${tempFile.absolutePath}")
            return tempFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Error copying URI to cache file", e)
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete() // 清理失败的临时文件
            }
            return null // 或者抛出自定义异常
        }
    }

    fun getRealPathFromUri(context: Context, uri: Uri): String? {
        val projection = arrayOf(MediaStore.Images.Media.DATA)
        try {
            context.contentResolver.query(
                uri,
                projection,
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                    return cursor.getString(columnIndex)
                }
            }
        } catch (e: SecurityException) {
            Log.e("Photo", "Error getting real path: ${e.message}")
        }
        return null
    }

    // 简单的文件名提取 (可能不总是准确，取决于URI提供者)
    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                android.provider.MediaStore.Images.Media.query(
                    MyApplication.getAppContext().contentResolver, // 请确保你有可用的 Context
                    uri,
                    arrayOf(android.provider.MediaStore.Images.ImageColumns.DISPLAY_NAME),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val columnIndex = cursor.getColumnIndex(android.provider.MediaStore.Images.ImageColumns.DISPLAY_NAME)
                        if (columnIndex != -1) {
                            result = cursor.getString(columnIndex)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to get display name for content URI: $uri", e)
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result!!.lastIndexOf('/')
            if (cut != -1) {
                result = result!!.substring(cut + 1)
            }
        }
        // 如果文件名包含非法字符，进行清理或替换
        result = result?.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            ?: UUID.randomUUID().toString() // 备用文件名
        return result
    }

    // 批量URI转换为String
    fun uriToString(uris: List<Uri>): List<String> {
        return uris.map { it.toString() }
    }

    fun stringToUri(uris: List<String>): List<Uri> {
        return uris.map { Uri.parse(it) }
    }
}
