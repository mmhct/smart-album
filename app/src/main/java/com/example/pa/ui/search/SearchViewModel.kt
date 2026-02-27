package com.example.pa.ui.search

import android.annotation.SuppressLint
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pa.MyApplication
import com.example.pa.data.Daos.PhotoDao
import com.example.pa.data.Daos.PhotoTagDao
import com.example.pa.data.Daos.SearchHistoryDao
import com.example.pa.data.Daos.TagDao
import com.example.pa.data.MainRepository
import java.util.Collections
import java.util.Random

class SearchViewModel : ViewModel() {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: 生成所有方法，自己修改了loadRecommendations的内容，改变了searchImages的逻辑
     */

    private val mSuggestions: MutableLiveData<List<String>>
    private val mSearchResults: MutableLiveData<List<String>>
    private val mRecommendations = MutableLiveData<List<String>>()
    private val hasSearchHistory = MutableLiveData<Boolean>()
    private val searchHistory = MutableLiveData<List<String>>()

    private val photoTagDao: PhotoTagDao
    private val photoDao: PhotoDao
    private val tagDao: TagDao
    private val searchHistoryDao: SearchHistoryDao
    private val mainRepository: MainRepository

    init {
        photoTagDao = MyApplication.getInstance().getPhotoTagDao()!!
        photoDao = MyApplication.getInstance().getPhotoDao()!!
        tagDao = MyApplication.getInstance().getTagDao()!!
        searchHistoryDao = MyApplication.getInstance().getSearchHistoryDao()!!
        mainRepository = MyApplication.getInstance().getMainRepository()!!

        mSuggestions = MutableLiveData<List<String>>().also { it.value = ArrayList() }
        mSearchResults = MutableLiveData<List<String>>().also { it.value = ArrayList() }
    }

    fun getSuggestions(): LiveData<List<String>> = mSuggestions

    fun getSearchResults(): LiveData<List<String>> = mSearchResults

    fun getRecommendations(): LiveData<List<String>> = mRecommendations

    fun updateSuggestions(query: String) {
        val suggestions = mutableListOf<String>()
        val cursor = tagDao.getAllTags()
        if (cursor != null) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range")
                val tagName = cursor.getString(cursor.getColumnIndex("name"))
                if (tagName.contains(query) && tagName != query) suggestions.add(tagName)
            }
            cursor.close()
        }
        val limited = if (suggestions.size > 5) suggestions.subList(0, 5) else suggestions
        mSuggestions.value = limited
    }

    fun checkSearchHistory(userId: Int) {
        val exists = searchHistoryDao.hasSearchHistory(userId)
        hasSearchHistory.value = exists
    }

    fun searchImages(query: String) {
        val results = mainRepository.getPhotoPathByTagName(query)
        mSearchResults.value = results ?: ArrayList()
    }

    fun loadRecommendations() {
        // 模拟从数据库获取推荐词
        val recommendations = mutableListOf<String>()
        val cursor = tagDao.getNonAiRecognizedTags()
        if (cursor != null) {
            while (cursor.moveToNext()) {
                @SuppressLint("Range")
                val tagName = cursor.getString(cursor.getColumnIndex("name"))
                recommendations.add(tagName)
            }
            cursor.close()
        }

        // 随机选择3-5个推荐词
        Collections.shuffle(recommendations)
        val count = 3 + Random().nextInt(3) // 3-5个
        mRecommendations.value = recommendations.subList(0, minOf(count, recommendations.size))
    }

    fun saveSearchHistory(query: String) {
        // 添加搜索历史
        searchHistoryDao.addSearchHistory(1, query) //TODO:这里暂时写id为1，后面要改
    }

    fun getSearchHistory(): LiveData<List<String>> = searchHistory

    fun loadSearchHistory(userId: Int) {
        val cursor = searchHistoryDao.getSearchHistoryByUser(userId, 5) // Fetch from DAO
        val history: List<String>? = if (cursor != null) {
            val list = mutableListOf<String>()
            while (cursor.moveToNext()) {
                @SuppressLint("Range")
                val query = cursor.getString(cursor.getColumnIndex("query"))
                list.add(query)
            }
            cursor.close()
            list
        } else {
            null
        }
        searchHistory.value = history ?: ArrayList()
    }
}
