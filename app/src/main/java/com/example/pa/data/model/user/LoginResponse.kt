package com.example.pa.data.model.user

data class LoginResponse(
    val success: Boolean,
    val token: String?,
    val message: String?,
    val user: User?
)
