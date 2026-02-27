package com.example.pa.data.model

import android.net.Uri
import androidx.annotation.NonNull
import androidx.annotation.Nullable

class MusicItem(
    val name: String,           // 用于显示在下拉菜单中的名称
    val uri: Uri?               // 音乐文件的 Uri (可以是资源 Uri, 文件 Uri, 或网络 Uri)
) {
    // 重写 toString() 方便 ArrayAdapter 直接使用
    override fun toString(): String = name
}
