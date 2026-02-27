// PhotoViewModel.kt
package com.example.pa.ui.photo

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.bumptech.glide.Glide
import com.example.pa.data.Daos.PhotoDao
import com.example.pa.data.FileRepository
import com.example.pa.data.cloudRepository.PhotoRepository
import com.example.pa.data.model.Photo
import com.example.pa.data.model.UploadResponse
import com.example.pa.ui.album.AlbumViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.ArrayList
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class PhotoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PhotoRepository = PhotoRepository()
    private val photos = MutableLiveData<List<Photo>>()
    private val isLoading = MutableLiveData(false)
    private val error = MutableLiveData<String?>(null)

    private var photoDao: PhotoDao = PhotoDao(application) // 添加 PhotoDao 引用
    private var fileRepository: FileRepository? = null
    private val currentUserId = 1 // 假设当前用户ID，根据实际逻辑获取
    // LiveData 用于持有图片列表，UI 层可以观察此数据的变化
    private val imageList = MutableLiveData<List<Photo>>(ArrayList())
    private val uriList = MutableLiveData<List<Uri>>(ArrayList())

    private val executorService: ExecutorService = Executors.newFixedThreadPool(4)

    fun getDeleteEvent(): MutableLiveData<AlbumViewModel.DeleteEvent> = deleteEvent

    private val deleteEvent = MutableLiveData<AlbumViewModel.DeleteEvent>()

    fun getURiList(): LiveData<List<Uri>> = uriList

    fun getImageList(): LiveData<List<Photo>> = imageList

    // Getter 方法
    fun getPhotos(): LiveData<List<Photo>> = photos
    fun getIsLoading(): LiveData<Boolean> = isLoading
    fun getError(): LiveData<String?> = error

    init {
        // 加载网络数据
        loadPhotos()
    }

    /*
    ====== 网络数据相关方法 ======
    */
    // 使用标准回调加载照片
    fun loadPhotos() {
        isLoading.value = true
        error.value = null

        repository.getPhotos(object : PhotoRepository.PhotoCallback<List<Photo>> {
            override fun onSuccess(result: List<Photo>) {
                photos.postValue(result)
                isLoading.postValue(false)
                // 同步到本地数据库
                syncPhotosToDatabase(result)
            }

            override fun onError(errorMessage: String) {
                error.postValue("加载图片失败: $errorMessage")
                isLoading.postValue(false)
                // 加载失败时从本地数据库获取
                loadPhotosFromDatabase()
            }
        })
    }

    // 上传照片 (标准回调)
    fun uploadPhoto(imageUri: Uri, context: Context) {
        isLoading.value = true
        error.value = null

        repository.uploadPhoto(imageUri, context, object : PhotoRepository.PhotoCallback<UploadResponse> {
            override fun onSuccess(result: UploadResponse) {
                // 上传成功后重新加载图片列表
                loadPhotos()
            }

            override fun onError(errorMessage: String) {
                error.postValue("上传图片失败: $errorMessage")
                isLoading.postValue(false)
            }
        })
    }

    // 删除照片 (标准回调)
    fun deletePhotos(photos: ArrayList<Uri>, albumName: String?) {
        Log.d("Delete", "找到图片${photos.size}")
        deleteEvent.postValue(AlbumViewModel.DeleteEvent(photos))
    }

    fun deletePhoto(filename: String) {
        isLoading.value = true
        error.value = null

        repository.deletePhoto(filename, object : PhotoRepository.PhotoCallback<Map<String, String>> {
            override fun onSuccess(result: Map<String, String>) {
                // 删除成功后重新加载图片列表
                loadPhotos()
                // 从本地数据库也删除该照片
                deletePhotoFromDatabase(filename)
            }

            override fun onError(errorMessage: String) {
                error.postValue("删除图片失败: $errorMessage")
                isLoading.postValue(false)
            }
        })
    }

    // ====== 本地数据库相关方法 ======

    // 初始化时传入 Context 或 PhotoDao（需根据项目结构调整）
    fun initPhotoDao(context: Context) {
        photoDao = PhotoDao(context)
    }

    //在后台线程中执行数据库操作 通过Handler将结果发送回主线程 避免了UI阻塞问题
    fun loadPhotosFromDatabase() {
        executorService.execute {
            val localPhotos = photoDao.getPhotosByUserAsList(currentUserId)
            Handler(Looper.getMainLooper()).post {
                imageList.value = localPhotos
            }
        }
    }

    // 将网络照片同步到本地数据库
    private fun syncPhotosToDatabase(networkPhotos: List<Photo>?) {
        if (networkPhotos == null) return

        executorService.execute {
            for (photo in networkPhotos) {
                // 检查是否已存在
                val existingPhoto = photoDao.getPhotoById(photo.id)
                if (existingPhoto == null) {
                    // 不存在则添加到数据库
                    photoDao.addFullPhoto(photo)
                }

                // 下载图片到本地文件系统
                if (photo.fileUrl != null) {
                    downloadAndSaveImage(getApplication(), photo)
                }
            }
        }
    }

    // 从数据库删除照片
    private fun deletePhotoFromDatabase(filename: String) {
        executorService.execute {
            // 查找并删除匹配文件名的照片
            val photos = photoDao.getPhotosByUserAsList(currentUserId)
            for (photo in photos) {
                if (photo.filename != null && photo.filename == filename) {
                    photoDao.deletePhoto(photo.id)
                    break
                }
            }
        }
    }

    // 初始化时传入 Context
    fun initFileRepository(context: Context) {
        fileRepository = FileRepository(context)
    }

    // 直接从文件系统里面读取 DCIM/Camera文件夹下的All Photos
    fun loadURIFromRepository() {
        val uriListResult = fileRepository?.getAlbumImages("All Photos")
        println(uriListResult)
        uriList.value = uriListResult ?: emptyList()
    }

    private fun downloadAndSaveImage(context: Context, photo: Photo) {
        executorService.execute {
            // 检查图片是否已存在
            var imageFile = File(photo.filePath)
            if (imageFile.exists()) {
                Log.d("PhotoViewModel", "Image already exists: ${photo.filePath}")
                return@execute
            }
            try {
                // 创建本地存储目录
                val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                val fileName = "photo_${photo.id}.jpg"
                imageFile = File(storageDir, fileName)

                // 如果文件已存在，跳过下载
                if (imageFile.exists()) {
                    updatePhotoPath(photo, imageFile.absolutePath)
                    return@execute
                }

                // 使用 Glide 下载图片
                val bitmap: Bitmap = Glide.with(context)
                    .asBitmap()
                    .load(photo.fileUrl)
                    .submit()
                    .get()

                // 保存到本地文件
                val fos = FileOutputStream(imageFile)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos)
                fos.close()

                // 更新照片路径并存入数据库
                updatePhotoPath(photo, imageFile.absolutePath)

                // 保存到数据库
                photoDao.addFullPhoto(photo)

                Log.d("PhotoViewModel", "Image saved: $fileName")

            } catch (e: Exception) {
                Log.e("PhotoViewModel", "Error saving image: ${e.message}")
            }
        }
    }

    private fun updatePhotoPath(photo: Photo, localPath: String) {
        // 更新数据库中的本地路径
        // TODO: 添加 updatePhotoPath 方法到 PhotoDao

        // 更新内存中的对象
        photo.filePath = localPath

        // 通知 UI 更新（需要在主线程执行）
        Handler(Looper.getMainLooper()).post {
            val currentList = uriList.value
            if (currentList != null) {
                uriList.value = ArrayList(currentList)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        executorService.shutdown()
    }

    // 提供对外更新图片列表的方法
    fun updateUriList(newUriList: List<Uri>) {
        uriList.value = newUriList
    }
}
