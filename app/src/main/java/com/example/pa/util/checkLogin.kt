package com.example.pa.util

import android.content.Context

object checkLogin {
    fun checkLoginStatus(context: Context): Boolean {
        val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("is_logged_in", false)
    }
}
