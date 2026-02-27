package com.example.pa.ui.memory

import android.content.Context
import android.net.Uri
import android.util.Log
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.SessionState
import com.example.pa.util.UriToPathHelper
import java.io.File
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * AI-generated-content
 * tool: Gemini
 * version: 2.5 Pro
 * usage: I want Gemini to give me the structure about how to use the library Ffmpeg to generate video from pictures
 * I slightly adapt the generated code by modifying the implement details
 */

class FFmpegVideoCreationService(context: Context) : VideoCreationService {

    companion object {
        private const val TAG = "FFmpegVideoService"
    }

    private val context: Context = context.applicationContext
    private val executorService: ExecutorService = Executors.newSingleThreadExecutor() // 在后台线程执行 Ffmpeg
    private var currentSession: FFmpegSession? = null
    // 用于跟踪临时文件以便清理。主要跟踪由 UriToPathHelper 创建的临时输入文件。
    private val tempFilePaths = mutableListOf<String>()

    override fun createVideo(options: VideoCreationOptions, callback: VideoCreationService.VideoCreationCallback) {
        // Options 参数检查
        if (options.imageUris == null || options.imageUris.isEmpty()) {
            Log.e(TAG, "Image URIs list is null or empty in options.")
            callback.onFailure("没有提供图片，无法创建视频。")
            return
        }

        // 确保上一个任务（如果有）已取消或完成
        if (currentSession != null) {
            val state = currentSession!!.state
            // 检查会话是否仍在运行或处于其他非终结状态
            if (state == SessionState.RUNNING || state == SessionState.CREATED) { // CREATING 是一个短暂的初始状态
                Log.w(TAG, "Another video creation task is running or created (session ID: ${currentSession!!.sessionId}).")
                callback.onFailure("另一个视频创建任务正在进行中。")
                return
            }
        }

        // 清理之前的临时输入文件 (上次任务遗留的)
        clearTemporaryFiles()
        tempFilePaths.clear() // 清空列表，准备添加本次任务的临时输入文件

        // 在后台线程执行 Ffmpeg,避免阻塞
        executorService.submit {
            // 使用 Ffmpeg生成视频需要使用路径
            // === 遍历 Uri转化为路径 ===
            try {
                val imageFilePaths = mutableListOf<String>()
                for (i in options.imageUris.indices) {
                    val uri = options.imageUris[i]
                    val path = UriToPathHelper.getPathFromUri(context, uri) // UriToPathHelper 负责将 URI 转为路径，并可能创建临时文件

                    if (path != null) {
                        imageFilePaths.add(path)
                        Log.d(TAG, "Resolved image path for input $i: $path")
                        tempFilePaths.add(path)
                    } else {
                        Log.e(TAG, "Failed to get path for image URI at index $i: $uri")
                        callback.onFailure("无法处理其中一张图片 (索引 $i): ${uri}")
                        clearTemporaryFiles() // 清理已创建的临时输入文件
                        return@submit // 停止任务
                    }
                }

                if (imageFilePaths.isEmpty()) {
                    // Redundant check, but harmless
                    Log.e(TAG, "Image file paths list is unexpectedly empty after processing URIs.")
                    callback.onFailure("没有有效的图片输入路径。")
                    clearTemporaryFiles()
                    return@submit
                }

                // === 处理音乐 URI ===
                var musicFilePath: String? = null
                if (options.musicUri != null) {
                    musicFilePath = UriToPathHelper.getPathFromUri(context, options.musicUri)
                    if (musicFilePath == null) {
                        // 没有音乐则静音
                        Log.w(TAG, "无法获取音乐文件路径: ${options.musicUri}. 无背景音乐。")
                    } else {
                        Log.d(TAG, "Resolved music path: $musicFilePath")
                        // 假设 UriToPathHelper 创建了临时文件并返回其路径，则添加到清理列表
                        tempFilePaths.add(musicFilePath)
                    }
                }

                // === 构建 FFmpeg 命令 ===
                val ffmpegCommand = buildFFmpegCommand(imageFilePaths, musicFilePath, options)
                Log.d(TAG, "Executing FFmpeg command: $ffmpegCommand")

                val totalDuration = AtomicLong(calculateTotalVideoDurationMillis(imageFilePaths.size, options))

                // === 执行 FFmpeg 命令 ===
                currentSession = FFmpegKit.executeAsync(ffmpegCommand, { session ->
                    val returnCode = session.returnCode

                    // === Debug: 打印 FFmpeg 自身的详细输出和状态 ===
                    Log.d(TAG, "--- FFmpeg process finished ---")
                    Log.d(TAG, "Session ID: ${session.sessionId}")
                    Log.d(TAG, "State: ${session.state}")
                    Log.d(TAG, "Return Code: $returnCode")
                    if (!session.failStackTrace.isNullOrEmpty()) {
                        Log.e(TAG, "Fail Stack Trace:\n${session.failStackTrace}")
                    }
                    Log.d(TAG, "FFmpeg Output Log:\n${session.output}")
                    Log.d(TAG, "-----------------------------")

                    // 返回值
                    if (ReturnCode.isSuccess(returnCode)) {
                        Log.i(TAG, "FFmpeg command execution successful. Output: ${options.outputFilePath}")
                        // 任务成功，调用外部回调
                        callback.onSuccess(options.outputFilePath) // 将预期的输出路径传回
                    } else {
                        // 任务失败，构建详细错误信息
                        var failureMessage = String.format(
                            Locale.US, "FFmpeg command failed.%nState: %s, Return Code: %s.",
                            session.state, returnCode
                        )
                        if (!session.failStackTrace.isNullOrEmpty()) {
                            failureMessage += "\nDetail: ${session.failStackTrace.trim()}" // 添加精简的失败堆栈
                        }

                        Log.e(TAG, "Video creation failed. $failureMessage")
                        // 调用外部回调
                        callback.onFailure(failureMessage)
                    }

                    // 清理本次任务创建的临时输入文件 (Service 负责清理输入，Fragment 负责清理输出)
                    clearTemporaryFiles()
                    currentSession = null // 重置会话状态
                }, { log ->
                    Log.v(TAG, "FFmpeg log: ${log.message}")
                }, { statistics ->
                    // === 进度统计回调 ===
                    // FFmpeg 进度统计，用于更新进度条等 UI。
                    if (totalDuration.get() > 0 && statistics.time >= 0) { // statistics.getTime() 是已处理时长 (ms)
                        val progress = statistics.time.toFloat() / totalDuration.get()
                        callback.onProgress(minOf(1.0f, progress)) // 确保不超过1.0
                    }
                    Log.v(TAG, "FFmpeg statistics: time=${statistics.time}, speed=${statistics.speed}")
                })

            } catch (e: Exception) {
                // === 捕获 FFmpegKit.executeAsync 调用之前或其本身抛出的异常 ===
                Log.e(TAG, "Error during video creation process setup or calling FFmpeg.", e)
                callback.onFailure("视频创建过程中发生错误: ${e.message}")
                clearTemporaryFiles() // 清理已创建的临时输入文件
            }
        }
    }

    fun calculateTotalVideoDurationMillis(numImages: Int, options: VideoCreationOptions): Long {
        if (numImages <= 0) return 0 // Modified check for clarity

        var imageDisplayMs = options.imageDisplayDurationMs
        var transitionMs = options.transitionDurationMs

        // 如果图片显示时间太短
        if (imageDisplayMs <= 2 * transitionMs && numImages > 1) {
            imageDisplayMs = 2 * transitionMs + 100 // 前后切换的时间 + 0.1秒
            Log.w(TAG, "Image display duration (${options.imageDisplayDurationMs}ms) <= transition duration (${options.transitionDurationMs}ms). Adjusted image display for calculation to ${imageDisplayMs}ms.")
        } else if (imageDisplayMs <= 0) {
            imageDisplayMs = 3000 // 默认3秒
            Log.w(TAG, "Image display duration was <= 0. Defaulting to ${imageDisplayMs}ms.")
        }
        if (transitionMs < 0) {
            transitionMs = 0
            Log.w(TAG, "Transition duration was negative. Defaulting to ${transitionMs}ms.")
        }

        val totalDurationMs: Long
        if (numImages == 1) {
            // 只有一张图片
            totalDurationMs = imageDisplayMs
        } else {
            var effectiveSubsequentDuration = imageDisplayMs - transitionMs
            // Ensure effective subsequent duration is not negative (already handled by imageDisplayMs adjustment above, but double check)
            if (effectiveSubsequentDuration <= 0) effectiveSubsequentDuration = 1 // Ensure at least 1ms contribution
            totalDurationMs = imageDisplayMs + (numImages - 1) * effectiveSubsequentDuration
        }

        // 最终检查，确保总时长为正且不为 0
        if (totalDurationMs <= 0) {
            val adjusted = if (imageDisplayMs > 0) imageDisplayMs else 1000L // Fallback
            Log.w(TAG, "Calculated total duration was <= 0. Adjusting to ${adjusted}ms.")
            return adjusted
        }

        return totalDurationMs
    }

    private fun buildFFmpegCommand(imagePaths: List<String>, musicPath: String?, options: VideoCreationOptions): String {
        val command = StringBuilder()
        val numImages = imagePaths.size

        // 计算调整后的时长 (确保图片显示时间足够进行过渡)
        var imageDurationSec = options.imageDisplayDurationMs / 1000.0
        var transitionDurationSec = options.transitionDurationMs / 1000.0

        // 确保图片显示时间合理地长于过渡时间，以避免FFmpeg内部问题
        if (numImages > 1) {
            if (imageDurationSec <= transitionDurationSec) {
                imageDurationSec = transitionDurationSec + 0.1 // 必须比过渡时间长一点
                Log.w(TAG, "Image display duration was too short for transition. Adjusted to ${String.format(Locale.US, "%.3f", imageDurationSec)}s")
            }
        }
        // 确保时长为正
        if (imageDurationSec <= 0) {
            imageDurationSec = 1.0
            Log.w(TAG, "Image duration was <= 0. Defaulting to 1.0s.")
        }
        if (transitionDurationSec < 0) {
            transitionDurationSec = 0.0
            Log.w(TAG, "Transition duration was negative. Defaulting to 0s.")
        }

        val targetWidth: String
        val targetHeight: String
        try {
            val resolutionParts = options.videoResolution.split("x")
            targetWidth = resolutionParts[0].trim()
            targetHeight = resolutionParts[1].trim()
            // Basic format validation
            targetWidth.toInt()
            targetHeight.toInt()
        } catch (e: Exception) {
            Log.e(TAG, "Invalid video resolution format: ${options.videoResolution}", e)
            throw IllegalArgumentException("Invalid video resolution format: ${options.videoResolution}", e)
        }

        // --- 1. 输入图片和音频 ---
        for (imagePath in imagePaths) {
            if (!File(imagePath).exists()) {
                Log.e(TAG, "Input image file not found or invalid path: $imagePath")
                throw IllegalArgumentException("Input image file not found: $imagePath")
            }
            command.append("-loop 1 -t ").append(String.format(Locale.US, "%.3f", imageDurationSec))
                .append(" -i \"").append(imagePath).append("\" ")
        }

        val hasMusicInput = musicPath != null && File(musicPath).exists()
        if (hasMusicInput) {
            command.append("-stream_loop -1 -i \"").append(musicPath).append("\" ")
        } else {
            Log.d(TAG, "No valid music path provided or file not found. Adding silent audio track.")
            command.append("-f lavfi -i anullsrc=channel_layout=stereo:sample_rate=44100 ")
        }

        // --- 2. 构建 filter_complex (视频滤镜图) ---
        command.append("-filter_complex \"")

        // 2a. 处理每张图片：缩放并填充到目标分辨率
        for (i in 0 until numImages) {
            command.append(String.format(
                Locale.US, "[%d:v]setpts=PTS-STARTPTS,scale=%s:%s:force_original_aspect_ratio=decrease:eval=frame,",
                i, targetWidth, targetHeight
            ))
            command.append(String.format(Locale.US, "pad=%s:%s:-1:-1:color=white[v%d]", targetWidth, targetHeight, i))
            if (i < numImages - 1) {
                command.append(";")
            }
        }

        // 2b. 应用过渡效果 (xfade) 或处理单张图片情况
        if (numImages > 1) {
            command.append(";") // 分隔图片处理链和 xfade 链

            var prevStream = "v0"
            // 累积偏移量
            var accumulatedOffset = 0.0

            for (i in 0 until numImages - 1) {
                val currentStream = "v${i + 1}"
                val outputStreamLabel = if (i == numImages - 2) "final_video" else "vf$i"

                // 计算当前 xfade 的偏移量
                accumulatedOffset = if (i == 0) {
                    imageDurationSec - transitionDurationSec
                } else {
                    accumulatedOffset + (imageDurationSec - transitionDurationSec)
                }

                // 确保偏移量不为负
                if (accumulatedOffset < 0) {
                    accumulatedOffset = 0.0
                }

                command.append(String.format(
                    Locale.US, "[%s][%s]xfade=transition=%s:duration=%.3f:offset=%.3f[%s]",
                    prevStream,
                    currentStream,
                    options.transitionType.ffmpegFilterName,
                    transitionDurationSec,
                    accumulatedOffset, // 使用累积的动态偏移量
                    outputStreamLabel
                ))

                if (i < numImages - 2) {
                    command.append(";") // 链式 xfade 操作之间的分号
                }
                prevStream = outputStreamLabel
            }
        } else { // Only one image (numImages == 1)
            command.append(";[v0]format=yuv420p[final_video]")
        }

        command.append("\" ") // 关闭 filter_complex 字符串

        // --- 3. 映射流 ---
        command.append("-map \"[final_video]\" ")
        command.append("-map ").append(numImages).append(":a ") // 音频输入的索引是 numImages

        // --- 4. 输出设置 ---
        var finalVideoDurationSec = calculateTotalVideoDurationMillis(numImages, options) / 1000.0
        if (finalVideoDurationSec <= 0 && numImages > 0) {
            finalVideoDurationSec = if (imageDurationSec > 0) imageDurationSec else 1.0
            Log.w(TAG, "Calculated final video duration was <= 0. Adjusting to ${String.format(Locale.US, "%.3f", finalVideoDurationSec)}s.")
        } else if (finalVideoDurationSec <= 0) {
            finalVideoDurationSec = 0.1
        }

        command.append("-c:v libx264 -preset ultrafast ")
            .append("-profile:v baseline -level 3.0 ")
            .append("-r ").append(options.frameRate).append(" ")
            .append("-b:v ").append(options.videoBitrate).append(" ")
            .append("-c:a aac ")

        if (hasMusicInput) {
            command.append("-b:a ").append(options.audioBitrate).append(" ")
            val musicVolume = options.musicVolume // 获取音量
            if (musicVolume > 0.0f && musicVolume < 1.0f) {
                command.append("-af \"volume=").append(String.format(Locale.US, "%.2f", musicVolume)).append("\" ")
            }
        } else {
            command.append("-b:a 128000 ")
        }

        command.append("-pix_fmt yuv420p ")
            .append("-t ").append(String.format(Locale.US, "%.3f", finalVideoDurationSec)).append(" ")

        command.append("-y \"").append(options.outputFilePath).append("\"")

        return command.toString()
    }

    override fun cancelCurrentTask() {
        if (currentSession != null) {
            val state = currentSession!!.state
            // 检查会话是否仍在运行或处于其他非终结状态
            if (state == SessionState.RUNNING || state == SessionState.CREATED) { // CREATING 是一个短暂的初始状态
                Log.d(TAG, "Cancelling FFmpeg session: ${currentSession!!.sessionId}")
                FFmpegKit.cancel(currentSession!!.sessionId)
            } else {
                Log.d(TAG, "No active FFmpeg session to cancel or session is already finished. State: $state")
            }
        } else {
            Log.d(TAG, "No current FFmpeg session to cancel.")
        }
        clearTemporaryFiles() // 取消时也清理临时输入文件
    }

    /**
     * 清理由 UriToPathHelper 创建的临时输入文件。
     * 只删除位于应用的缓存目录且以 "temp_" 开头的文件，以确保安全。
     * 不负责清理 FFmpeg 生成的临时输出文件，那应该由调用者 (Fragment/ViewModel) 处理。
     */
    private fun clearTemporaryFiles() {
        Log.d(TAG, "Attempting to clean up ${tempFilePaths.size} temporary input files.")
        for (path in tempFilePaths) {
            val file = File(path)
            // 检查文件是否存在，并且是在应用的缓存目录，并且文件名以 "temp_" 开头
            // 这个检查很重要，防止误删原始文件
            if (file.exists() && file.parentFile != null && file.parentFile == context.cacheDir && file.name.startsWith("temp_")) {
                if (file.delete()) {
                    Log.d(TAG, "Deleted temporary input file: $path")
                } else {
                    Log.w(TAG, "Failed to delete temporary input file: $path")
                }
            } else {
                // 如果文件不存在，或者不在缓存目录/不是temp_开头，则不删除，可能是原始文件或不应清理
                Log.d(TAG, "Skipping cleanup for file (not temp or not in cache): $path")
            }
        }
        tempFilePaths.clear() // List is cleared at the beginning of createVideo
    }
}
