package com.example.pa.data.model

// UploadResponse.kt - 上传图片后的响应
data class UploadResponse(
    var message: String,
    var filename: String,
    var path: String
)
