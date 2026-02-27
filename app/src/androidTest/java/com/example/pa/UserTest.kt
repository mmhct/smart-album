package com.example.pa

import android.content.Context
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pa.data.cloudRepository.UserRepository
import com.example.pa.data.model.user.LoginResponse
import com.example.pa.data.model.user.RegisterResponse
import com.example.pa.util.removeLogin.removeLoginStatus
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserTest {
    private lateinit var app: MyApplication
    private lateinit var userRepository: UserRepository

    @Before //这个就是测试前的准备工作
    fun setUp() {
        // 获取 Application 实例, 这个一定要有
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApplication
        // 初始化 UserRepository
        userRepository = UserRepository(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    /**     * 测试用户相关功能
     * 注意：此测试需要网络权限和正确的服务器配置才能成功执行
     *
     *
     */

    @Test
    fun test_registerRx() {
        userRepository.registerRx("wang", "123@qq.com", "123456")
    }

    @Test
    fun test_register() {
        userRepository.register("wang", "123@qq.com", "123456",
            object : UserRepository.UserCallback<RegisterResponse> {
                override fun onSuccess(result: RegisterResponse) {
                    // 只判断成功状态
                    if (result.isSuccess) {
                        println("注册成功")
                        Log.d("success", "注册成功: ")
                    } else {
                        println("注册失败: ${result.message}")
                        Log.d("fail", "注册失败: ${result.message}")
                    }
                }

                override fun onError(errorMessage: String) {
                    // 网络错误等异常
                    System.err.println("请求失败: $errorMessage")
                    Log.e("error", "请求失败: $errorMessage")
                }
            })
    }

    @Test
    @Throws(InterruptedException::class)
    fun test_login() {
        // 测试登录功能
        userRepository.login("wang", "123456",
            object : UserRepository.UserCallback<LoginResponse> {
                override fun onSuccess(result: LoginResponse) {
                    if (result.isSuccess) {
                        println("登录成功")
                        Log.d("success", "登录成功: ")
                    } else {
                        println("登录失败: ${result.message}")
                        Log.d("fail", "登录失败: ${result.message}")
                    }
                }

                override fun onError(errorMessage: String) {
                    System.err.println("请求失败: $errorMessage")
                    Log.e("error", "请求失败: $errorMessage")
                }
            })
        Thread.sleep(5000)
    }

    @Test
    fun test_logout() {
        // 测试登出功能
        userRepository.logout()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val isLoggedIn = com.example.pa.util.checkLogin.checkLoginStatus(context)
        assertFalse("User should be logged out", isLoggedIn)
    }

    @Test
    fun test_removeLogin() {
        // 测试移除登录状态
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("is_logged_in", false)
            .apply()
        removeLoginStatus(context)
        val isLoggedIn = com.example.pa.util.checkLogin.checkLoginStatus(context)
        assertFalse("User should be logged out after removing login status", isLoggedIn)
    }
}
