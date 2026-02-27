package com.example.pa.data.network

import com.example.pa.data.model.Photo
import com.example.pa.data.model.UploadResponse
import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.*

// 创建Retrofit服务接口
// PhotoApiService.kt
interface PhotoApiService {

    @GET("photos")
    fun getPhotos(): Call<List<Photo>>

    @Multipart
    @POST("upload")
    fun uploadPhoto(@Part photo: MultipartBody.Part): Call<UploadResponse>

    @DELETE("photos/{filename}")
    fun deletePhoto(@Path("filename") filename: String): Call<Map<String, String>>
}
