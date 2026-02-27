package com.example.pa.data.network

import com.example.pa.data.model.post.CreatePostRequest
import com.example.pa.data.model.post.PostResponse
import io.reactivex.rxjava3.core.Observable
import retrofit2.Call
import retrofit2.http.*

interface PostApiService {

    /**
     * 上传图片到指定群组
     */
    @POST("groups/{groupId}/posts")
    fun uploadImages(
        @Path("groupId") groupId: String,
        @Body request: CreatePostRequest
    ): Call<PostResponse>

    @POST("groups/{groupId}/posts")
    fun uploadImagesRx(
        @Path("groupId") groupId: String,
        @Body request: CreatePostRequest
    ): Observable<PostResponse>

    /**
     * 获取指定群组的图片列表
     */
    @GET("groups/{groupId}/posts")
    fun getImages(@Path("groupId") groupId: String): Call<PostResponse>

    @GET("groups/{groupId}/posts")
    fun getImagesRx(@Path("groupId") groupId: String): Observable<PostResponse>
}
