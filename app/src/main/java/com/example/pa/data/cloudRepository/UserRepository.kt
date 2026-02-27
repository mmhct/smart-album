package com.example.pa.data.cloudRepository

import android.content.Context
import android.content.SharedPreferences
import com.example.pa.data.model.user.*
import com.example.pa.data.network.UserApiService
import com.example.pa.data.network.RetrofitClient
import com.google.gson.Gson
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class UserRepository(context: Context) {

    private val apiService: UserApiService = RetrofitClient.getInstance().getUserApiService()
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)

    companion object {
        var username: String? = null
            private set

        fun getUsername(): String? = username
    }

    interface UserCallback<T> {
        fun onSuccess(result: T)
        fun onError(errorMessage: String)
    }

    // ==================== 认证相关 ====================

    /**
     * 用户注册（回调方式）
     */
    fun register(username: String, email: String, password: String, callback: UserCallback<RegisterResponse>) {
        val request = RegisterRequest(username, email, password)
        apiService.register(request).enqueue(object : Callback<RegisterResponse> {
            override fun onResponse(call: Call<RegisterResponse>, response: Response<RegisterResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    saveAuthToken(response.body()!!.token)
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("注册失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 用户注册（RxJava方式）
     */
    fun registerRx(username: String, email: String, password: String): Observable<RegisterResponse> {
        return apiService.registerRx(RegisterRequest(username, email, password))
            .doOnNext { response -> saveAuthToken(response.token) }
            .subscribeOn(Schedulers.io())
    }

    /**
     * 用户登录（回调方式）
     */
    fun login(username: String, password: String, callback: UserCallback<LoginResponse>) {
        val request = LoginRequest(username, password)
        apiService.login(request).enqueue(object : Callback<LoginResponse> {
            override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    saveAuthToken(response.body()!!.token)
                    saveUserInfo(response.body()!!.user)
                    Companion.username = username
                    callback.onSuccess(response.body()!!)
                } else {
                    when (response.code()) {
                        401 -> callback.onError("登录失败: 用户名或密码错误")
                        400 -> callback.onError("登录失败: 需要账户和密码")
                        else -> callback.onError("登录失败: ${response.code()}")
                    }
                }
            }

            override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 用户登录（RxJava方式）
     */
    fun loginRx(username: String, password: String): Observable<LoginResponse> {
        return apiService.loginRx(LoginRequest(username, password))
            .doOnNext { response ->
                saveAuthToken(response.token)
                saveUserInfo(response.user)
            }
            .subscribeOn(Schedulers.io())
    }

    /**
     * 退出登录（清除本地凭证）
     */
    fun logout() {
        sharedPreferences.edit()
            .remove("auth_token")
            .remove("current_user")
            .apply()
    }

    // ==================== 用户信息操作 ====================

    /**
     * 获取当前用户信息（回调方式）
     */
    fun fetchUserInfo(callback: UserCallback<UserInfoResponse>) {
        apiService.getUserInfo().enqueue(object : Callback<UserInfoResponse> {
            override fun onResponse(call: Call<UserInfoResponse>, response: Response<UserInfoResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    saveUserInfo(response.body()!!.user)
                    callback.onSuccess(response.body()!!)
                } else {
                    callback.onError("获取用户信息失败: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<UserInfoResponse>, t: Throwable) {
                callback.onError("网络错误: ${t.message}")
            }
        })
    }

    /**
     * 获取当前用户信息（RxJava方式）
     */
    fun fetchUserInfoRx(): Observable<UserInfoResponse> {
        return apiService.getUserInfoRx()
            .doOnNext { response -> saveUserInfo(response.user) }
            .subscribeOn(Schedulers.io())
    }

    // ==================== 密码相关操作 ====================

    // ==================== 本地存储方法 ====================

    /**
     * 保存认证Token
     */
    private fun saveAuthToken(token: String) {
        sharedPreferences.edit()
            .putString("auth_token", token)
            .apply()
    }

    /**
     * 保存用户信息到本地
     */
    private fun saveUserInfo(user: User) {
        sharedPreferences.edit()
            .putString("current_user", Gson().toJson(user))
            .apply()
    }

    /**
     * 获取当前保存的用户信息
     */
    fun getCurrentUser(): User? {
        val userJson = sharedPreferences.getString("current_user", null)
        return if (userJson != null) {
            Gson().fromJson(userJson, User::class.java)
        } else null
    }

    /**
     * 检查是否已登录
     */
    fun isLoggedIn(): Boolean {
        return sharedPreferences.contains("auth_token")
    }

    /**
     * 获取当前认证Token
     */
    fun getAuthToken(): String? {
        return sharedPreferences.getString("auth_token", null)
    }
}
