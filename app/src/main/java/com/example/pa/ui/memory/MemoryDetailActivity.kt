// MemoryDetailActivity.kt
package com.example.pa.ui.memory

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.pa.R

class MemoryDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_memory_detail)

        // 获取传递的记忆相册ID
        val memoryName = intent.getStringExtra("memory_name")

        // 加载Fragment
        if (savedInstanceState == null) {
            val fragment: Fragment = MemoryDetailFragment.newInstance(memoryName)
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit()
        }
    }
}
