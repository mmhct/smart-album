// RegisterResponse.kt
package com.example.pa.data.model.user

import com.google.gson.annotations.SerializedName

data class RegisterResponse(
    @SerializedName("success") // 使用 Gson 注解匹配 JSON 字段
    val success: Boolean,

    @SerializedName("token")
    val token: String?,

    @SerializedName("message")
    val message: String?,

    @SerializedName("user")
    val user: User?
)
