package com.example.pa

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pa.ui.search.SearchViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        viewModel = SearchViewModel()
    }

    @Test
    @Throws(InterruptedException::class)
    fun testSearchHistoryWorkflow() {
        // 你要确保 userId=1 存在，如果不存在会失败
        viewModel.saveSearchHistory("测试词")
        Thread.sleep(300) // 简单等待异步写入完成

        viewModel.loadSearchHistory(1)
        Thread.sleep(300) // 等待 LiveData 更新

        val history = viewModel.searchHistory.value
        assertNotNull(history)
        //assertTrue(history.contains("测试词"));
    }

    @Test
    fun testSearchImages() {
        // 确保数据库中有与这个标签绑定的照片路径
        val tagName = "自然" // 替换成你数据库中确实存在的标签名
        viewModel.searchImages(tagName)

        val results = viewModel.searchResults.value
        assertNotNull(results)
        //assertFalse(results.isEmpty());
        println("搜索结果：$results")
    }

    @Test
    fun testSuggestions() {
        // 假设数据库中已有包含"山"的标签，如"山水"、"山脉"
        viewModel.updateSuggestions("山")

        val suggestions = viewModel.suggestions.value
        assertNotNull(suggestions)
        //assertFalse(suggestions.isEmpty());
        suggestions?.forEach { suggestion ->
            //assertTrue(suggestion.contains("山"));
        }
    }

    @Test
    fun testRecommendations() {
        viewModel.loadRecommendations()

        val recommendations = viewModel.recommendations.value
        assertNotNull(recommendations)
        //assertFalse(recommendations.isEmpty());
        //assertTrue(recommendations.size() <= 5);
    }

    @Test
    fun testCheckSearchHistory() {
        viewModel.checkSearchHistory(1)
    }
}
