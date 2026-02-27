package com.example.pa.data

import android.content.Context
import android.net.Uri
import com.example.pa.data.model.post.Post
import com.example.pa.data.model.UploadResponse
import com.example.pa.data.cloudRepository.PhotoRepository

class MockDataManager private constructor() {

    private val groupPosts: MutableMap<String, MutableList<Post>> = HashMap() // 群组ID -> 帖子列表
    private val photoRepository: PhotoRepository = PhotoRepository()

    companion object {
        private var instance: MockDataManager? = null

        fun getInstance(): MockDataManager {
            if (instance == null) {
                instance = MockDataManager()
            }
            return instance!!
        }
    }

    fun getMockPosts(groupId: String): List<Post> {
        return groupPosts.getOrDefault(groupId, mutableListOf())
    }

    fun addMockPost(imageUri: Uri, groupId: String, context: Context, listener: OnPostAddedListener?) {
        // 使用PhotoRepository上传照片
        photoRepository.uploadPhoto(imageUri, context, object : PhotoRepository.PhotoCallback<UploadResponse> {
            override fun onSuccess(response: UploadResponse) {
                // 上传成功后，创建新的帖子
                val newId = getNextPostId(groupId)
                val newPost = Post(newId, arrayOf(response.path), "2024-03-20")

                // 将帖子添加到对应群组
                if (!groupPosts.containsKey(groupId)) {
                    groupPosts[groupId] = mutableListOf()
                }
                groupPosts[groupId]!!.add(0, newPost)

                listener?.onPostAdded(newPost)
            }

            override fun onError(errorMessage: String) {
                listener?.onError(errorMessage)
            }
        })
    }

    private fun getNextPostId(groupId: String): Int {
        val posts = groupPosts.getOrDefault(groupId, mutableListOf())
        return posts.size + 1
    }

    interface OnPostAddedListener {
        fun onPostAdded(post: Post)
        fun onError(errorMessage: String)
    }
}
