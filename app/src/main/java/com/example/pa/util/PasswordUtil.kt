package com.example.pa.util

import android.util.Log
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException

object PasswordUtil {

    // 使用SHA-256进行密码哈希
    @Throws(NoSuchAlgorithmException::class)
    fun sha256(password: String): String {
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(password.toByteArray())

            // 转换为十六进制字符串
            val hexString = StringBuilder()
            for (b in hash) {
                val hex = Integer.toHexString(0xff and b.toInt())
                if (hex.length == 1) hexString.append('0')
                hexString.append(hex)
            }
            return hexString.toString()
        } catch (e: NoSuchAlgorithmException) {
            Log.e("PasswordUtil", "SHA-256算法不可用", e)
            throw e
        }
    }
}
