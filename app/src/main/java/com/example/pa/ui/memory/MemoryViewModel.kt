package com.example.pa.ui.memory

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pa.data.Daos.MemoryVideoDao.MemoryVideo

class MemoryViewModel : ViewModel() {
    private val memoryVideos = MutableLiveData<List<MemoryVideo>>()

    init {
        val sampleList = mutableListOf(
            MemoryVideo(1, 1001, "Graduation", "Memory", "2023/06/20", "", ""),
            MemoryVideo(2, 1001, "Trip", "Nature", "2024/02/15", "", ""),
            MemoryVideo(3, 1001, "Family", "Warmth", "2024/12/01", "", "")
        )
        memoryVideos.value = sampleList
    }

    fun getMemoryVideos(): LiveData<List<MemoryVideo>> = memoryVideos
}
