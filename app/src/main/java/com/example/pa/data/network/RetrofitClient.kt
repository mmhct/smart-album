package com.example.pa.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import java.util.concurrent.TimeUnit

// 设置Retrofit客户端
// RetrofitClient.kt
class RetrofitClient private constructor() {

    private val retrofit: Retrofit

    private var photoApiService: PhotoApiService? = null
    private var userApiService: UserApiService? = null
    private var postApiService: PostApiService? = null
    private var groupApiService: GroupApiService? = null

    init {
        val loggingInterceptor = HttpLoggingInterceptor()
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY)

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(RxJava3CallAdapterFactory.create()) // 添加RxJava支持
            .build()

        //photoApiService = retrofit.create(PhotoApiService::class.java)
    }

    companion object {
        private const val BASE_URL = "http://172.18.36.66:8081/" // 替换为您服务器的实际IP和端口
        private var instance: RetrofitClient? = null

        @Synchronized
        fun getInstance(): RetrofitClient {
            if (instance == null) {
                instance = RetrofitClient()
            }
            return instance!!
        }

        fun getBaseUrl(): String = BASE_URL
    }

    // 获取PhotoApiService实例
    fun getPhotoApiService(): PhotoApiService {
        if (photoApiService == null) {
            photoApiService = retrofit.create(PhotoApiService::class.java)
        }
        return photoApiService!!
    }

    // 新增获取UserApiService实例的方法
    fun getUserApiService(): UserApiService {
        if (userApiService == null) {
            userApiService = retrofit.create(UserApiService::class.java)
        }
        return userApiService!!
    }

    fun getPostApiService(): PostApiService {
        if (postApiService == null) {
            postApiService = retrofit.create(PostApiService::class.java)
        }
        return postApiService!!
    }

    // 新增获取GroupApiService实例的方法
    fun getGroupApiService(): GroupApiService {
        if (groupApiService == null) {
            groupApiService = retrofit.create(GroupApiService::class.java)
        }
        return groupApiService!!
    }
}
