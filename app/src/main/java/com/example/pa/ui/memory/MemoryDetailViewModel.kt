package com.example.pa.ui.memory

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.Nullable
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pa.MyApplication
import com.example.pa.data.FileRepository
import com.example.pa.ui.album.PhotoinAlbumViewModel
import com.example.pa.util.SingleLiveEvent
import com.example.pa.util.UriToPathHelper
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MemoryDetailViewModel : ViewModel() {

    companion object {
        private const val TAG = "MemoryDetailViewModel"
        private const val PREFS_NAME = "MemoryVideoPrefs" // SharedPreferences 文件名
        private const val KEY_LAST_VIDEO_URI = "LastVideoUri" // SharedPreferences Key
    }

    private val photoUris = MutableLiveData<List<Uri>>()
    private val fileRepository: FileRepository
    private val photoinAlbumViewModel: PhotoinAlbumViewModel
    private val videoCreationService: FFmpegVideoCreationService
    private val uriToPathHelper: UriToPathHelper // 用于 MediaStore 保存时的路径处理
    private val _isCreatingVideo = MutableLiveData(false)
    val isCreatingVideo: LiveData<Boolean> = _isCreatingVideo // 暴露给 Fragment 观察
    private val _toastMessage = SingleLiveEvent<String>()
    val toastMessage: LiveData<String> = _toastMessage // 暴露给 Fragment 观察 Toast 消息

    // 用于文件操作的线程池，避免阻塞 ViewModel
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val appContext: Context // 保存 Context
    private var currentMemoryIdentifier: String? = null
    private val prefs: SharedPreferences // SharedPreferences 实例
    private val _currentVideoUri = MutableLiveData<Uri?>(null)
    val currentVideoUri: LiveData<Uri?> = _currentVideoUri

    constructor() {
        this.appContext = MyApplication.getInstance().applicationContext
        this.fileRepository = FileRepository(appContext)
        this.videoCreationService = FFmpegVideoCreationService(appContext)
        this.uriToPathHelper = UriToPathHelper()
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) // 初始化 SharedPreferences
        this.photoinAlbumViewModel = PhotoinAlbumViewModel()
    }

    constructor(
        context: Context,
        fileRepository: FileRepository,
        videoCreationService: FFmpegVideoCreationService, // 使用具体的实现类
        uriToPathHelper: UriToPathHelper,
        photoinAlbumViewModel: PhotoinAlbumViewModel
    ) {
        this.appContext = context
        this.fileRepository = fileRepository
        this.videoCreationService = videoCreationService
        this.uriToPathHelper = uriToPathHelper
        this.photoinAlbumViewModel = photoinAlbumViewModel
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) // 初始化 SharedPreferences
    }

    fun getPhotoUris(): LiveData<List<Uri>> = photoUris

    fun loadPhotos(memoryName: String) {
        val sampleUris = fileRepository.getAlbumImages(memoryName)
        photoUris.value = sampleUris
    }

    fun updatePhotos(newUris: List<Uri>) {
        photoUris.value = newUris
    }

    /**
     * 触发视频生成 (使用用户定制参数)
     *
     * @param targetWidth    目标宽度
     * @param targetHeight   目标高度
     * @param durationMs     图片显示时长 (毫秒)
     * @param transitionType 转场类型
     * @param frameRate      帧率
     * @param musicUri       音乐 Uri (可选)
     * @param musicVolume    音乐音量 (0.0 - 1.0)
     */
    fun exportVideo(
        targetWidth: Int, targetHeight: Int, durationMs: Int,
        transitionType: TransitionType, frameRate: Int, @Nullable musicUri: Uri?, musicVolume: Float
    ) {
        if (_isCreatingVideo.value == true) {
            _toastMessage.value = "视频正在生成中，请稍候..."
            return
        }

        val imageUris = photoUris.value
        if (imageUris.isNullOrEmpty()) {
            _toastMessage.value = "没有图片可用于生成视频"
            return
        }

        _isCreatingVideo.value = true // 设置状态为正在生成
        _toastMessage.value = "开始生成视频..."
        Log.d(TAG, "Starting video creation for testing...")

        // 1. 创建一个临时的输出文件路径 (FFmpeg 会写入这里)
        val tempOutputFile = File(MyApplication.getInstance().cacheDir, "temp_export_video_${UUID.randomUUID()}.mp4")
        val tempOutputFilePath = tempOutputFile.absolutePath
        Log.d(TAG, "Temp output file path for FFmpeg: $tempOutputFilePath")

        // 2. 构建 VideoCreationOptions (使用 Builder)
        val builder = VideoCreationOptions.Builder(imageUris, tempOutputFilePath)
            .setVideoResolution("${targetWidth}x${targetHeight}")
            .setImageDisplayDurationMs(durationMs.toLong())
            .setTransitionType(transitionType)
            .setFrameRate(frameRate)
            .setMusicVolume(musicVolume) // 设置音量
            // 你可以根据需要，让用户也定制转场时长和比特率，或者使用默认值
            .setTransitionDurationMs(500) // 示例: 使用默认值或从定制页获取
            .setVideoBitrate(2000000)      // 示例: 使用默认值或从定制页获取
            .setAudioBitrate(128000)       // 示例: 使用默认值或从定制页获取

        if (musicUri != null) {
            builder.setMusicUri(musicUri)
        }

        val options = builder.build()

        // 3. 调用 FFmpegVideoCreationService 开始创建
        videoCreationService.createVideo(options, object : VideoCreationService.VideoCreationCallback {
            override fun onProgress(progress: Float) {
                // 可以在这里更新一个 LiveData 来显示进度条
            }

            override fun onSuccess(tempOutputPath: String) {
                Log.d(TAG, "FFmpeg creation success, temp path: $tempOutputPath")
                // 将临时文件复制到 MediaStore 并在后台线程处理
                ioExecutor.execute { saveVideoFromTempToMediaStore(tempOutputPath) }
                // 注意：isCreatingVideo 的状态更新放到 saveVideoFromTempToMediaStore 内部的 finally 块中
            }

            override fun onFailure(errorMessage: String) {
                Log.e(TAG, "Video creation failed: $errorMessage")
                _toastMessage.postValue("视频生成失败: $errorMessage") // 使用 postValue 确保在主线程更新 LiveData
                _isCreatingVideo.postValue(false) // 更新状态
                // 清理 FFmpeg 尝试创建的临时输出文件
                val tempFile = File(tempOutputFilePath)
                if (tempFile.exists()) {
                    if (tempFile.delete()) {
                        Log.d(TAG, "Deleted temporary output file on failure: $tempOutputFilePath")
                    } else {
                        Log.w(TAG, "Failed to delete temporary output file on failure: $tempOutputFilePath")
                    }
                } else {
                    Log.d(TAG, "Temporary output file did not exist on failure: $tempOutputFilePath")
                }
            }
        })
    }

    /**
     * 将 FFmpeg 生成的临时视频文件复制到 MediaStore (DCIM/Memory 目录)
     * 这个方法将在后台线程中执行
     *
     * @param tempFilePath FFmpeg 生成的临时文件的路径
     */
    private fun saveVideoFromTempToMediaStore(tempFilePath: String) {
        val tempFile = File(tempFilePath)
        if (!tempFile.exists()) {
            Log.e(TAG, "Temporary video file does not exist for saving: $tempFilePath")
            _toastMessage.postValue("保存失败：临时视频文件丢失") // 在后台线程更新 LiveData
            _isCreatingVideo.postValue(false)
            return
        }

        val context = MyApplication.getInstance().applicationContext
        if (context == null) {
            Log.e(TAG, "Application Context is null, cannot save video.")
            _toastMessage.postValue("保存失败：应用上下文丢失")
            _isCreatingVideo.postValue(false)
            return
        }

        // 目标文件名和相对路径
        val fileName = "exported_memory_${System.currentTimeMillis()}.mp4"
        val relativePath = Environment.DIRECTORY_DCIM + File.separator + "Memory" // 指定保存到 DCIM/Memory

        val values = ContentValues()
        values.put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
        values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        values.put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000)
        values.put(MediaStore.Video.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
            values.put(MediaStore.Video.Media.IS_PENDING, 1)
        } else {
            val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Memory")
            if (!directory.exists()) {
                // 注意：在Android 10以下，创建目录可能需要 WRITE_EXTERNAL_STORAGE 权限
                val created = directory.mkdirs()
                if (!created) {
                    Log.e(TAG, "Failed to create directory: ${directory.absolutePath}")
                    _toastMessage.postValue("保存失败：无法创建存储目录")
                    _isCreatingVideo.postValue(false)
                    return
                }
            }
            val finalFile = File(directory, fileName)
            values.put(MediaStore.Video.Media.DATA, finalFile.absolutePath)
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        var newVideoUri: Uri? = null
        try {
            newVideoUri = context.contentResolver.insert(collection, values)
            if (newVideoUri == null) {
                throw IOException("创建媒体库记录失败")
            }

            context.contentResolver.openOutputStream(newVideoUri).use { os ->
                FileInputStream(tempFile).use { `is` ->
                    if (os == null) {
                        throw IOException("获取 OutputStream 失败")
                    }
                    val buffer = ByteArray(4096)
                    var len: Int
                    while (`is`.read(buffer).also { len = it } != -1) {
                        os.write(buffer, 0, len)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(newVideoUri, values, null, null)
            } else {
                val directory = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Memory")
                val finalFile = File(directory, fileName)
                // 对于旧版本，手动触发媒体扫描
                android.media.MediaScannerConnection.scanFile(
                    context,
                    arrayOf(finalFile.absolutePath),
                    arrayOf("video/mp4"),
                    null
                )
            }

            Log.d(TAG, "Video successfully saved to MediaStore: ${newVideoUri}")
            _toastMessage.postValue("视频已导出至 DCIM/Memory 目录") // 在后台线程更新 LiveData

            // 将最新生成的视频保存下来，用于在 MemoryDetailFragment展示
            _currentVideoUri.postValue(newVideoUri) // 更新 LiveData
            saveLastVideoUri(newVideoUri)         // 保存到 SharedPreferences

        } catch (e: Exception) {
            Log.e(TAG, "Failed to save video to MediaStore", e)
            _toastMessage.postValue("视频保存失败: ${e.message}") // 在后台线程更新 LiveData

            if (newVideoUri != null) {
                try {
                    context.contentResolver.delete(newVideoUri, null, null)
                } catch (deleteException: Exception) {
                    Log.e(TAG, "Failed to delete incomplete MediaStore record", deleteException)
                }
            }
        } finally {
            // 无论保存成功或失败，都尝试删除 FFmpeg 生成的临时文件
            if (tempFile.exists()) {
                if (tempFile.delete()) {
                    Log.d(TAG, "Temporary file deleted: $tempFilePath")
                } else {
                    Log.w(TAG, "Failed to delete temporary file: $tempFilePath")
                }
            }
            _isCreatingVideo.postValue(false) // 完成后更新状态
        }
    }

    override fun onCleared() {
        super.onCleared()
        // 当 ViewModel 被销毁时，取消正在进行的 FFmpeg 任务和关闭线程池
        videoCreationService.cancelCurrentTask()
        ioExecutor.shutdownNow() // 立即关闭线程池
    }

    // 将上次保存的视频 Uri导出
    private fun loadLastVideoUriInternal() { // 改为内部方法
        if (currentMemoryIdentifier.isNullOrEmpty()) {
            Log.w(TAG, "Cannot load last video URI, memory identifier is not set.")
            _currentVideoUri.postValue(null) // 没有标识符则不加载，或设置为null
            return
        }
        val dynamicKey = "${KEY_LAST_VIDEO_URI}_${currentMemoryIdentifier}" // 动态生成键名
        val uriString = prefs.getString(dynamicKey, null)
        if (uriString != null) {
            _currentVideoUri.postValue(Uri.parse(uriString))
            Log.d(TAG, "Loaded last video URI for $currentMemoryIdentifier: $uriString")
        } else {
            _currentVideoUri.postValue(null) // 确保 LiveData 更新为 null
            Log.d(TAG, "No last video URI found for $currentMemoryIdentifier")
        }
    }

    // 在生成视频之后，将最新的 Uri保存至 prefs
    fun saveLastVideoUri(videoUri: Uri?) {
        if (currentMemoryIdentifier.isNullOrEmpty()) {
            Log.w(TAG, "Cannot save last video URI, memory identifier is not set.")
            return
        }
        val dynamicKey = "${KEY_LAST_VIDEO_URI}_${currentMemoryIdentifier}" // 动态生成键名
        if (videoUri != null) {
            prefs.edit().putString(dynamicKey, videoUri.toString()).apply()
            Log.d(TAG, "Saved last video URI for $currentMemoryIdentifier: $videoUri")
        } else {
            prefs.edit().remove(dynamicKey).apply()
            Log.d(TAG, "Removed last video URI for $currentMemoryIdentifier")
        }
    }

    // 新增一个初始化方法或修改现有加载方法来设置标识符并加载数据
    fun loadMemoryDetails(memoryIdentifier: String) {
        if (memoryIdentifier.isEmpty()) {
            Log.e(TAG, "Memory identifier cannot be null or empty.")
            // 可以清除旧数据或显示错误
            photoUris.value = emptyList() // 清空图片
            _currentVideoUri.value = null // 清空视频 URI
            return
        }
        this.currentMemoryIdentifier = memoryIdentifier
        Log.d(TAG, "Loading details for memory: $memoryIdentifier")
        loadPhotos(memoryIdentifier)       // 加载相册图片
        loadLastVideoUriInternal() // 加载该相册对应的上次播放的视频 URI
    }

    fun addPhotosToCurrentMemory(newPhotoUris: ArrayList<Uri>) {
        if (newPhotoUris.isEmpty()) {
            return
        }

        val currentPhotos = photoUris.value
        val updatedPhotos: MutableList<Uri> = if (currentPhotos == null) {
            ArrayList(newPhotoUris)
        } else {
            ArrayList(currentPhotos).also { it.addAll(newPhotoUris) }
        }
        photoUris.value = updatedPhotos // 更新 LiveData，UI 会自动刷新
        _toastMessage.value = "${newPhotoUris.size} 张照片已添加"

        photoinAlbumViewModel.copyPhotosToAlbum(newPhotoUris, currentMemoryIdentifier)
    }

    // 你可能需要一个获取当前相册标识符的方法，如果其他地方需要
    fun getCurrentMemoryIdentifier(): String? = currentMemoryIdentifier
}
