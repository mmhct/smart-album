// UserApiService.kt
package com.example.pa.data.network

import com.example.pa.data.model.user.*
import io.reactivex.rxjava3.core.Observable
import retrofit2.Call
import retrofit2.http.*

interface UserApiService {

    /***
     * 用户注册
     *
     * 注册一个新用户
     */
    @POST("user/register")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    @POST("user/register")
    fun registerRx(@Body request: RegisterRequest): Observable<RegisterResponse>

    /***
     * 获取用户信息
     *
     * 登录并获取用户信息和token
     */
    @GET("user/info")
    fun getUserInfo(): Call<UserInfoResponse>

    @GET("user/info")
    fun getUserInfoRx(): Observable<UserInfoResponse>

    /***
     * 用户登录
     *
     * 执行登录操作
     */
    @POST("user/login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("user/login")
    fun loginRx(@Body request: LoginRequest): Observable<LoginResponse>
}
