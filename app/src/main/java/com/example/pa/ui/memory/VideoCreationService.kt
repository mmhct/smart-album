package com.example.pa.ui.memory

interface VideoCreationService {
    interface VideoCreationCallback {
        fun onSuccess(outputPath: String)

        fun onFailure(errorMessage: String)

        fun onProgress(progress: Float) // 0.0f to 1.0f (可选)
    }

    fun createVideo(options: VideoCreationOptions, callback: VideoCreationCallback)

    fun cancelCurrentTask() // 可选的取消功能
}
