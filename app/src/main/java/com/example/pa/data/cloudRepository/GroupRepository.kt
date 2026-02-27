package com.example.pa.data.cloudRepository

import android.content.Context
import android.net.Uri
import com.example.pa.data.model.UploadResponse
import com.example.pa.data.model.group.GroupInfo
import com.example.pa.data.model.group.GroupOperationResponse
import com.example.pa.data.model.group.JoinGroupRequest
import com.example.pa.data.network.GroupApiService
import com.example.pa.data.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * 群组相关API的仓库类
 * 处理与群组相关的网络请求
 */
class GroupRepository {

    private val apiService: GroupApiService = RetrofitClient.getInstance().getGroupApiService()
    private val photoRepository: PhotoRepository = PhotoRepository()

    /**
     * 回调接口，用于异步处理API响应
     * @param <T> 响应类型
     */
    interface GroupCallback<T> {
        fun onSuccess(result: T)
        fun onError(errorMessage: String)
    }

    /**
     * 创建新群组
     * @param groupInfo 群组信息
     * @param callback 回调接口
     */
    fun createGroup(groupInfo: GroupInfo, callback: GroupCallback<GroupInfo>) {
        apiService.createGroup(groupInfo).enqueue(object : Callback<GroupInfo> {
            override fun onResponse(call: Call<GroupInfo>, response: Response<GroupInfo>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("创建群组失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<GroupInfo>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 获取可加入的公开群组
     * @param page 页码
     * @param size 每页条数
     * @param callback 回调接口
     */
    fun getAvailableGroups(page: Int, size: Int, callback: GroupCallback<List<GroupInfo>>) {
        apiService.getAvailableGroups(page, size).enqueue(object : Callback<List<GroupInfo>> {
            override fun onResponse(call: Call<List<GroupInfo>>, response: Response<List<GroupInfo>>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("获取公开群组失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<GroupInfo>>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 加入群组
     * @param groupId 群组ID
     * @param invitationCode 邀请码(可为null)
     * @param callback 回调接口
     */
    fun joinGroup(groupId: String, invitationCode: String?, callback: GroupCallback<GroupOperationResponse>) {
        val request = JoinGroupRequest(invitationCode)
        apiService.joinGroup(groupId, request).enqueue(object : Callback<GroupOperationResponse> {
            override fun onResponse(call: Call<GroupOperationResponse>, response: Response<GroupOperationResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("加入群组失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<GroupOperationResponse>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 获取当前用户已加入的群组
     * @param callback 回调接口
     */
    fun getJoinedGroups(callback: GroupCallback<List<GroupInfo>>) {
        apiService.getJoinedGroups().enqueue(object : Callback<List<GroupInfo>> {
            override fun onResponse(call: Call<List<GroupInfo>>, response: Response<List<GroupInfo>>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("获取已加入群组失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<GroupInfo>>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 退出群组
     * @param groupId 群组ID
     * @param callback 回调接口
     */
    fun leaveGroup(groupId: String, callback: GroupCallback<GroupOperationResponse>) {
        apiService.leaveGroup(groupId).enqueue(object : Callback<GroupOperationResponse> {
            override fun onResponse(call: Call<GroupOperationResponse>, response: Response<GroupOperationResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("退出群组失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<GroupOperationResponse>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 上传群组照片
     * @param groupId 群组ID
     * @param imageUri 图片URI
     * @param context 上下文
     * @param callback 回调接口
     */
    fun uploadGroupPhoto(groupId: String, imageUri: Uri, context: Context, callback: GroupCallback<UploadResponse>) {
        try {
            // 复用photoRepository中准备文件的逻辑
            val photoPart = photoRepository.prepareFilePart("photo", imageUri, context)
            apiService.uploadGroupPhoto(groupId, photoPart).enqueue(object : Callback<UploadResponse> {
                override fun onResponse(call: Call<UploadResponse>, response: Response<UploadResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        callback.onSuccess(response.body()!!)
                    } else {
                        callback.onError("上传群组照片失败: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<UploadResponse>, t: Throwable) {
                    callback.onError("网络错误: ${t.message}")
                }
            })
        } catch (e: Exception) {
            callback.onError("准备文件失败: ${e.message}")
        }
    }

    /**
     * 获取群组照片列表
     * @param groupId 群组ID
     * @param callback 回调接口
     */
    fun getGroupPhotos(groupId: String, callback: GroupCallback<List<String>>) {
        apiService.getGroupPhotos(groupId).enqueue(object : Callback<List<String>> {
            override fun onResponse(call: Call<List<String>>, response: Response<List<String>>) {
                if (response.isSuccessful && response.body() != null) {
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("获取群组照片列表失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<String>>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }
}
