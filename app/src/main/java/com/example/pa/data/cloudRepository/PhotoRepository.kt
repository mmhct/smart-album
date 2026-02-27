package com.example.pa.data.cloudRepository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import com.example.pa.data.model.Photo
import com.example.pa.data.model.UploadResponse
import com.example.pa.data.network.PhotoApiService
import com.example.pa.data.network.RetrofitClient
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

// 创建仓库类来处理网络请求
// PhotoRepository.kt
class PhotoRepository {

    private val apiService: PhotoApiService = RetrofitClient.getInstance().getPhotoApiService()

    interface PhotoCallback<T> {
        fun onSuccess(result: T)
        fun onError(errorMessage: String)
    }

    // 使用标准Retrofit回调方式获取照片
    fun getPhotos(callback: PhotoCallback<List<Photo>>) {
        apiService.getPhotos().enqueue(object : Callback<List<Photo>> {
            override fun onResponse(call: Call<List<Photo>>, response: Response<List<Photo>>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("Failed to load photos: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<Photo>>, t: Throwable) {
                callback.onError("Network error: ${t.message}")
            }
        })
    }

    // 上传照片 (标准回调)
    fun uploadPhoto(imageUri: Uri, context: Context, callback: PhotoCallback<UploadResponse>) {
        try {
            val photoPart = prepareFilePart("photo", imageUri, context)
            apiService.uploadPhoto(photoPart).enqueue(object : Callback<UploadResponse> {
                override fun onResponse(call: Call<UploadResponse>, response: Response<UploadResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        callback.onSuccess(response.body()!!)
                    } else {
                        callback.onError("Failed to upload photo: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<UploadResponse>, t: Throwable) {
                    callback.onError("Network error: ${t.message}")
                }
            })
        } catch (e: IOException) {
            callback.onError("Error preparing file: ${e.message}")
        }
    }

    // 删除照片 (标准回调)
    fun deletePhoto(filename: String, callback: PhotoCallback<Map<String, String>>) {
        apiService.deletePhoto(filename).enqueue(object : Callback<Map<String, String>> {
            override fun onResponse(call: Call<Map<String, String>>, response: Response<Map<String, String>>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("Failed to delete photo: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<Map<String, String>>, t: Throwable) {
                callback.onError("Network error: ${t.message}")
            }
        })
    }

    // 工具方法: 准备文件上传
    @Throws(IOException::class)
    fun prepareFilePart(partName: String, fileUri: Uri, context: Context): MultipartBody.Part {
        var mimeType = context.contentResolver.getType(fileUri)
        if (mimeType == null) {
            mimeType = "image/jpeg"
        }

        val file = createTempFileFromUri(context, fileUri)
        val requestFile = RequestBody.create(MediaType.parse(mimeType), file)
        return MultipartBody.Part.createFormData(partName, file.name, requestFile)
    }

    // 工具方法: 从Uri创建临时文件
    @Throws(IOException::class)
    private fun createTempFileFromUri(context: Context, uri: Uri): File {
        val fileName = getFileName(context, uri)
        val file = File(context.cacheDir, fileName)

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open input stream for URI: $uri")

        val outputStream = FileOutputStream(file)
        val buffer = ByteArray(4096)
        var bytesRead: Int
        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
            outputStream.write(buffer, 0, bytesRead)
        }

        outputStream.close()
        inputStream.close()

        return file
    }

    // 工具方法: 从Uri获取文件名
    private fun getFileName(context: Context, uri: Uri): String {
        var result: String? = null
        if ("content" == uri.scheme) {
            context.contentResolver.query(uri, null, null, null, null).use { cursor ->
                if (cursor != null && cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex >= 0) {
                        result = cursor.getString(columnIndex)
                    }
                }
            }
        }

        if (result == null) {
            val path = uri.path
            if (path != null) {
                val cut = path.lastIndexOf('/')
                result = if (cut != -1) {
                    path.substring(cut + 1)
                } else {
                    path
                }
            }
        }

        return result ?: "photo_${System.currentTimeMillis()}.jpg"
    }
}
