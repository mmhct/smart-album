package com.example.pa.data.model.post

import com.google.gson.annotations.SerializedName

class PostResponse {
    @SerializedName("success")
    var success: Boolean = false

    @SerializedName("message")
    var message: String? = null

    @SerializedName("post")
    var post: Post? = null

    @SerializedName("posts")
    var posts: List<Post>? = null
}
