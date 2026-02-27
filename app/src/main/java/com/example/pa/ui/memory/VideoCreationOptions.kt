package com.example.pa.ui.memory

import android.net.Uri

class VideoCreationOptions private constructor(builder: Builder) {
    val imageUris: List<Uri> = builder.imageUris
    val musicUri: Uri? = builder.musicUri
    var musicVolume: Float = builder.musicVolume // 音乐音量 (0.0f - 1.0f)
    val outputFilePath: String = builder.outputFilePath // 生成视频的完整输出路径

    val transitionType: TransitionType = builder.transitionType
    val imageDisplayDurationMs: Int = builder.imageDisplayDurationMs // 每张图片显示时长（毫秒）
    val transitionDurationMs: Int = builder.transitionDurationMs     // 过渡效果时长（毫秒）
    val videoResolution: String = builder.videoResolution             // 例如 "1280x720", "1920x1080"
    val videoBitrate: Int = builder.videoBitrate                     // 例如 5000000 (5 Mbps)
    val audioBitrate: Int = builder.audioBitrate                     // 例如 128000 (128 kbps)
    val frameRate: Int = builder.frameRate                           // 例如 25 或 30

    // ==================== 建造者模式 Builder 类 ====================

    class Builder(
        val imageUris: List<Uri>, // 必选
        val outputFilePath: String // 必选
    ) {
        var musicUri: Uri? = null // 可选
        var musicVolume: Float = 1.0f // 默认 100% 音量

        // 可选属性的默认值 (与原构造函数中的默认值一致)
        var transitionType: TransitionType = TransitionType.FADE
        var imageDisplayDurationMs: Int = 3000 // 默认3秒
        var transitionDurationMs: Int = 1000   // 默认1秒
        var videoResolution: String = "1280x720"
        var videoBitrate: Int = 4000 * 1000 // 4 Mbps
        var audioBitrate: Int = 128 * 1000  // 128 kbps
        var frameRate: Int = 25

        init {
            // 参数校验 (可选，但推荐)
            if (imageUris.isEmpty()) {
                throw IllegalArgumentException("Image URIs cannot be null or empty")
            }
            if (outputFilePath.isEmpty()) {
                throw IllegalArgumentException("Output file path cannot be null or empty")
            }
        }

        // Setter 方法，返回 Builder 自身，实现链式调用
        fun setMusicUri(musicUri: Uri?): Builder {
            this.musicUri = musicUri
            return this
        }

        fun setMusicVolume(musicVolume: Float): Builder {
            if (musicVolume < 0.0f || musicVolume > 1.0f) {
                throw IllegalArgumentException("Music volume must be between 0.0 and 1.0")
            }
            this.musicVolume = musicVolume
            return this
        }

        fun setTransitionType(transitionType: TransitionType): Builder {
            this.transitionType = transitionType
            return this
        }

        fun setImageDisplayDurationMs(imageDisplayDurationMs: Int): Builder {
            if (imageDisplayDurationMs <= 0) throw IllegalArgumentException("Image display duration must be positive")
            this.imageDisplayDurationMs = imageDisplayDurationMs
            return this
        }

        fun setTransitionDurationMs(transitionDurationMs: Int): Builder {
            if (transitionDurationMs < 0) throw IllegalArgumentException("Transition duration cannot be negative")
            this.transitionDurationMs = transitionDurationMs
            return this
        }

        fun setVideoResolution(videoResolution: String): Builder {
            // 可以添加分辨率格式校验
            this.videoResolution = videoResolution
            return this
        }

        fun setVideoBitrate(videoBitrate: Int): Builder {
            if (videoBitrate <= 0) throw IllegalArgumentException("Video bitrate must be positive")
            this.videoBitrate = videoBitrate
            return this
        }

        fun setAudioBitrate(audioBitrate: Int): Builder {
            if (audioBitrate < 0) throw IllegalArgumentException("Audio bitrate cannot be negative") // 0 表示没有音频
            this.audioBitrate = audioBitrate
            return this
        }

        fun setFrameRate(frameRate: Int): Builder {
            if (frameRate <= 0) throw IllegalArgumentException("Frame rate must be positive")
            this.frameRate = frameRate
            return this
        }

        // 构建方法，返回最终的 VideoCreationOptions 对象
        fun build(): VideoCreationOptions = VideoCreationOptions(this)
    }
}
