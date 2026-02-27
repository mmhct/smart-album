package com.example.pa.data.network

import android.database.Observable
import com.example.pa.data.model.UploadResponse
import com.example.pa.data.model.group.GroupInfo
import com.example.pa.data.model.group.GroupOperationResponse
import com.example.pa.data.model.group.JoinGroupRequest

//import io.reactivex.rxjava3.core.Observable
import okhttp3.MultipartBody
import retrofit2.Call
import retrofit2.http.*

interface GroupApiService {

    @POST("groups")
    fun createGroup(
        @Body groupInfo: GroupInfo
    ): Call<GroupInfo>

    // 添加群组照片上传接口
    @Multipart
    @POST("groups/{groupId}/photos")
    fun uploadGroupPhoto(
        @Path("groupId") groupId: String,
        @Part photo: MultipartBody.Part
    ): Call<UploadResponse>

    // 获取群组照片列表
    @GET("groups/{groupId}/photos")
    fun getGroupPhotos(@Path("groupId") groupId: String): Call<List<String>>

    @POST("groups/{groupId}/join")
    fun joinGroup(
        @Path("groupId") groupId: String,
        @Body request: JoinGroupRequest
    ): Call<GroupOperationResponse>

    @POST("groups/{groupId}/join")
    fun joinGroupRx(
        @Path("groupId") groupId: String,
        @Body request: JoinGroupRequest
    ): Observable<GroupOperationResponse>

    // 获取当前用户已加入的群组
    @GET("users/me/groups")
    fun getJoinedGroups(): Call<List<GroupInfo>>

    @GET("users/me/groups")
    fun getJoinedGroupsRx(): Observable<List<GroupInfo>>

    // 获取可加入的公开群组
    @GET("groups/public")
    fun getAvailableGroups(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Call<List<GroupInfo>>

    @GET("groups/public")
    fun getAvailableGroupsRx(
        @Query("page") page: Int,
        @Query("size") size: Int
    ): Observable<List<GroupInfo>>

    // 退出群组
    @POST("groups/{groupId}/leave")
    fun leaveGroup(@Path("groupId") groupId: String): Call<GroupOperationResponse>
}
