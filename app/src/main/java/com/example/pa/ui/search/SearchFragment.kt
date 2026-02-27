package com.example.pa.ui.search

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R
import com.example.pa.databinding.FragmentSearchBinding
import com.example.pa.ui.photo.PhotoDetailActivity
import com.google.android.flexbox.FlexboxLayout

class SearchFragment : Fragment() {
    /**
     * AI-generated-content
     * tool: Deepseek
     * version: latest
     * usage: 生成整体模板，改动了部分参数和变化逻辑.
     */

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private lateinit var searchViewModel: SearchViewModel
    private lateinit var imageAdapter: ImageAdapter
    private val suggestions: MutableList<String> = ArrayList() // 这个是一点就有的那个推荐词，随机刷的
    private lateinit var suggestionAdapter: ArrayAdapter<String>
    private lateinit var flexboxRecommendations: FlexboxLayout

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        searchViewModel = ViewModelProvider(this).get(SearchViewModel::class.java)

        _binding = FragmentSearchBinding.inflate(inflater, container, false)

        val clearButton: ImageView = binding.clearButton // 清除按钮

        val root = binding.root

        flexboxRecommendations = binding.flexboxRecommendations
        // 加载推荐词
        searchViewModel.loadRecommendations()

        // 观察推荐词变化
        searchViewModel.getRecommendations().observe(viewLifecycleOwner) { recommendations ->
            updateRecommendations(recommendations)
        }

        val searchBox: EditText = binding.searchBox
        val suggestionList: ListView = binding.suggestionList // 这个是一点就有的那个推荐词，随机刷的
        val imageRecyclerView: RecyclerView = binding.imageRecyclerView
        val descriptionText: TextView = binding.descriptionText
        val searchHistoryBox: LinearLayout = binding.searchHistoryBox
        val recommendationBox: LinearLayout = binding.recommendationBox
        recommendationBox.visibility = View.VISIBLE

        // 初始化推荐词列表
        suggestionAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, suggestions)
        suggestionList.adapter = suggestionAdapter

        // 搜索历史
        searchViewModel.checkSearchHistory(1) // Replace with actual user ID
        searchViewModel.getSearchHistory().observe(viewLifecycleOwner) { history ->
            if (!history.isNullOrEmpty() && binding.searchBox.text.toString().isEmpty()) {
                searchHistoryBox.visibility = View.VISIBLE
                binding.searchHistoryList.removeAllViews() // Clear existing views

                for (item in history) {
                    val textView = TextView(context)
                    textView.text = item
                    textView.textSize = 18f
                    textView.setPadding(16, 8, 16, 8)
                    textView.setBackgroundResource(R.drawable.recommendation_bg) // Custom background
                    textView.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))

                    val params = FlexboxLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    params.setMargins(8, 8, 8, 8)
                    textView.layoutParams = params

                    // Set click listener for each history item
                    textView.setOnClickListener {
                        binding.searchBox.setText(item)
                        binding.searchBox.setSelection(item.length)
                        searchViewModel.searchImages(item)
                    }

                    binding.searchHistoryList.addView(textView) // Add to FlexboxLayout
                }
            } else {
                searchHistoryBox.visibility = View.GONE
            }
        }
        // Load search history for a specific user
        searchViewModel.loadSearchHistory(1) // Replace with actual user ID，更新搜索历史显示

        // 初始化图片展示 RecyclerView
        imageRecyclerView.layoutManager = GridLayoutManager(context, 3) // 3列网格布局
        imageAdapter = ImageAdapter(ArrayList())
        imageRecyclerView.adapter = imageAdapter

        // 点击展示大图
        imageAdapter.setOnImageClickListener(object : ImageAdapter.OnImageClickListener {
            override fun onImageClick(imagePath: String) {
                val context: Context? = context
                // ***如果点了图片，就说明是一次有效搜索，就把它加进历史记录***
                val searchQuery = binding.searchBox.text.toString()
                if (searchQuery.isNotEmpty()) {
                    searchViewModel.saveSearchHistory(searchQuery)
                }
                if (context != null) {
                    val intent = Intent(context, PhotoDetailActivity::class.java)
                    val imageUri = Uri.parse(imagePath)
                    intent.putExtra("Uri", imageUri)
                    startActivity(intent)

                    activity?.overridePendingTransition(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                    )
                }
            }
        })

        // 监听输入框内容变化
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                if (s.isEmpty()) {
                    // 直接推荐框是猜你想搜，模糊推荐是输入几个字符，然后根据对应字符提示完整的标签
                    // 如果输入框为空，显示默认图片并隐藏 RecyclerView
                    descriptionText.visibility = View.VISIBLE
                    imageRecyclerView.visibility = View.GONE
                    suggestionList.visibility = View.GONE // 隐藏推荐框
                    searchViewModel.loadSearchHistory(1) // Replace with actual user ID，更新搜索历史显示
                    // 显示搜索历史框和直接推荐词框
                    searchHistoryBox.visibility = View.VISIBLE
                    recommendationBox.visibility = View.VISIBLE
                } else {
                    // 如果输入框有内容，隐藏默认图片并显示 RecyclerView
                    descriptionText.visibility = View.GONE
                    imageRecyclerView.visibility = View.VISIBLE
                    suggestionList.visibility = View.VISIBLE // 显示模糊推荐框
                    // 这里下个sprint实现

                    // 隐藏搜索历史框和直接推荐词框
                    searchHistoryBox.visibility = View.GONE
                    recommendationBox.visibility = View.GONE

                    // 更新模糊推荐词列表
                    searchViewModel.updateSuggestions(s.toString())
                    // 触发搜索逻辑
                    searchViewModel.searchImages(s.toString())
                }
            }

            override fun afterTextChanged(s: Editable) {}
        })

        // 修改原有TextWatcher，添加图标状态管理
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                // 更新右侧清除按钮可见性
                clearButton.visibility = if (s.isNotEmpty()) View.VISIBLE else View.GONE
                // 控制清除按钮的显示与隐藏

                if (s.isEmpty()) {
                    descriptionText.visibility = View.VISIBLE
                    imageRecyclerView.visibility = View.GONE
                    suggestionList.visibility = View.GONE
                } else {
                    descriptionText.visibility = View.GONE
                    imageRecyclerView.visibility = View.VISIBLE
                    suggestionList.visibility = View.VISIBLE
                    searchViewModel.updateSuggestions(s.toString())
                    searchViewModel.searchImages(s.toString())
                }
            }

            override fun afterTextChanged(s: Editable) {}
        })

        clearButton.setOnClickListener {
            searchBox.setText("")
            descriptionText.visibility = View.VISIBLE
            imageRecyclerView.visibility = View.GONE
            suggestionList.visibility = View.GONE
        }

        // 设置推荐词点击事件
        suggestionList.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            // 获取点击的推荐词
            val selectedSuggestion = suggestions[position]
            // 将推荐词填入输入框
            searchBox.setText(selectedSuggestion)
            // 触发搜索逻辑
            searchViewModel.searchImages(selectedSuggestion)
            // 隐藏推荐框
            suggestionList.visibility = View.GONE
        }

        // 观察推荐词的变化
        searchViewModel.getSuggestions().observe(viewLifecycleOwner) { newSuggestions ->
            suggestions.clear()
            suggestions.addAll(newSuggestions)
            suggestionAdapter.notifyDataSetChanged() // 通知 Adapter 数据已更新
        }

        // 观察搜索结果图片的变化
        searchViewModel.getSearchResults().observe(viewLifecycleOwner) { images ->
            imageAdapter.updateImages(images) // 更新图片列表
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateRecommendations(recommendations: List<String>) {
        flexboxRecommendations.removeAllViews()

        for (keyword in recommendations) {
            val textView = TextView(context)
            textView.text = keyword
            textView.textSize = 18f
            textView.setPadding(16, 8, 16, 8)
            textView.setBackgroundResource(R.drawable.recommendation_bg)
            textView.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))

            val params = FlexboxLayout.LayoutParams(
                // 宽高包裹内容
                // 这两行代码不是重复的，是设置宽高的参数，哈哈哈哈，笑嘻了
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 8, 8)
            textView.layoutParams = params

            // 点击推荐词时，填入搜索框并搜索
            textView.setOnClickListener {
                binding.searchBox.setText(keyword)
                binding.searchBox.setSelection(keyword.length)
                searchViewModel.searchImages(keyword)
            }
            //TODO:是不是还要完善一下点击推荐词后关闭补全框的功能

            flexboxRecommendations.addView(textView)
        }
    }
}
