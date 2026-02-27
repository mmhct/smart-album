package com.example.pa.util

import android.content.Context

object removeLogin {
    fun removeLoginStatus(context: Context) {
        val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        prefs.edit().remove("is_logged_in").apply()
        prefs.edit().remove("auth_token").apply()
    }
}
