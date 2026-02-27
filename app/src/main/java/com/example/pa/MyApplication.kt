package com.example.pa

import android.app.Application
import android.content.Context
import android.util.Log
import com.example.pa.data.Daos.AlbumDao
import com.example.pa.data.Daos.AlbumPhotoDao
import com.example.pa.data.Daos.MemoryVideoDao
import com.example.pa.data.Daos.MemoryVideoPhotoDao
import com.example.pa.data.Daos.PhotoDao
import com.example.pa.data.Daos.PhotoTagDao
import com.example.pa.data.Daos.SearchHistoryDao
import com.example.pa.data.Daos.TagDao
import com.example.pa.data.Daos.UserDao
import com.example.pa.data.DatabaseHelper
import com.example.pa.data.FileRepository
import com.example.pa.data.MainRepository
import com.example.pa.data.cloudRepository.GroupRepository
import com.example.pa.data.cloudRepository.UserRepository
import org.tensorflow.lite.support.common.FileUtil
import java.io.IOException

class MyApplication : Application() {
    private var databaseHelper: DatabaseHelper? = null // 这里是数据库帮助类的实例，有个警告，
    // 但是getInstance方法之后是直接执行了onCreate
    private var mainRepository: MainRepository? = null
    private var fileRepository: FileRepository? = null
    private var userRepository: UserRepository? = null
    private var groupRepository: GroupRepository? = null
    private var userDao: UserDao? = null
    private var photoDao: PhotoDao? = null
    private var albumDao: AlbumDao? = null
    private var albumPhotoDao: AlbumPhotoDao? = null
    private var tagDao: TagDao? = null
    private var photoTagDao: PhotoTagDao? = null
    private var searchHistoryDao: SearchHistoryDao? = null
    private var memoryVideoDao: MemoryVideoDao? = null
    private var memoryVideoPhotoDao: MemoryVideoPhotoDao? = null

    companion object {
        private var instance: MyApplication? = null
        private var appContext: Context? = null

        fun getAppContext(): Context? = appContext

        // 测试专用
        fun setTestDaoProviders(
            pt: PhotoTagDao?,
            p: PhotoDao?,
            t: TagDao?,
            sh: SearchHistoryDao?,
            mr: MainRepository?
        ) {
            instance!!.photoTagDao = pt
            instance!!.photoDao = p
            instance!!.tagDao = t
            instance!!.searchHistoryDao = sh
            instance!!.mainRepository = mr
        }

        fun getInstance(): MyApplication = instance!!
    }

    fun getUserRepository(): UserRepository? = userRepository

    fun getGroupRepository(): GroupRepository? = groupRepository

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        instance = this

        // 初始化数据库帮助类
        databaseHelper = DatabaseHelper.getInstance(this)

        // 初始化所有DAO
        initializeDaos()
        mainRepository = MainRepository(
            userDao,
            albumDao,
            albumPhotoDao,
            photoDao, photoTagDao,
            tagDao, searchHistoryDao,
            memoryVideoDao,
            memoryVideoPhotoDao,
            this
        )

        try {
            insertAllTags()
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        fileRepository = FileRepository(this)
        userRepository = UserRepository(this)
        groupRepository = GroupRepository()

        Log.d("MyApplication", "Application and DAOs initialized")
    }

    private fun initializeDaos() {
        userDao = UserDao(this)
        photoDao = PhotoDao(this)
        albumDao = AlbumDao(this)
        albumPhotoDao = AlbumPhotoDao(this)
        tagDao = TagDao(this)
        photoTagDao = PhotoTagDao(this)
        searchHistoryDao = SearchHistoryDao(this)
        memoryVideoDao = MemoryVideoDao(this)
        memoryVideoPhotoDao = MemoryVideoPhotoDao(this)
    }

    @Throws(IOException::class)
    private fun insertAllTags() {
        // 这里可以添加一些默认的标签
        val labels = FileUtil.loadLabels(this, "labels_mobilenet_quant_v1_224.txt")
        for (label in labels) {
            tagDao!!.addTag(label, true)
        }
    }

    // DAO 获取方法
    fun getUserDao(): UserDao? = userDao

    fun getPhotoDao(): PhotoDao? = photoDao

    fun getAlbumDao(): AlbumDao? = albumDao

    fun getAlbumPhotoDao(): AlbumPhotoDao? = albumPhotoDao

    fun getTagDao(): TagDao? = tagDao

    fun getPhotoTagDao(): PhotoTagDao? = photoTagDao

    fun getSearchHistoryDao(): SearchHistoryDao? = searchHistoryDao

    fun getMemoryVideoDao(): MemoryVideoDao? = memoryVideoDao

    fun getMemoryVideoPhotoDao(): MemoryVideoPhotoDao? = memoryVideoPhotoDao

    fun getMainRepository(): MainRepository? = mainRepository

    fun getFileRepository(): FileRepository? = fileRepository
}
