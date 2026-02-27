package com.example.pa.ui.album

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R
import com.example.pa.data.Daos.AlbumDao.Album

/**
 * AI-generated-content
 * tool: ChatGPT
 * version: 4o
 * usage: I described my UI design to it, and asked how to program.
 * I use the generated code as template.
 */
class AlbumFragment : Fragment(), AlbumAdapter.OnAlbumClickListener {

    private lateinit var albumViewModel: AlbumViewModel

    // 分组视图
    private lateinit var customSection: LinearLayout
    private lateinit var timeSection: LinearLayout
    private lateinit var locationSection: LinearLayout

    // RecyclerViews
    private lateinit var customRecyclerView: RecyclerView
    private lateinit var timeRecyclerView: RecyclerView
    private lateinit var locationRecyclerView: RecyclerView

    // 适配器
    private lateinit var customAdapter: AlbumAdapter
    private lateinit var timeAdapter: AlbumAdapter
    private lateinit var locationAdapter: AlbumAdapter

    // 分组箭头
    private lateinit var customArrow: ImageView
    private lateinit var timeArrow: ImageView
    private lateinit var locationArrow: ImageView

    // 其他视图
    private lateinit var addIcon: ImageView
    private lateinit var manageIcon: ImageView
    private lateinit var maskLayer: FrameLayout
    private lateinit var inputContainer: LinearLayout
    private lateinit var confirm: Button
    private lateinit var cancel: Button

    override fun onResume() {
        super.onResume()
        if (checkPermissions()) {
            albumViewModel.loadAlbums()
        } else {
            Toast.makeText(context, "需要权限才能创建相册", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("MissingInflatedId", "SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // 使用 inflater 加载 fragment_album 布局文件
        val rootView = inflater.inflate(R.layout.fragment_album, container, false)

        // 初始化分组视图
        customSection = rootView.findViewById(R.id.custom_section)
        timeSection = rootView.findViewById(R.id.time_section)
        locationSection = rootView.findViewById(R.id.location_section)

        customArrow = rootView.findViewById(R.id.custom_arrow)
        timeArrow = rootView.findViewById(R.id.time_arrow)
        locationArrow = rootView.findViewById(R.id.location_arrow)

        val customHeader: View = rootView.findViewById(R.id.custom_header)
        val timeHeader: View = rootView.findViewById(R.id.time_header)
        val locationHeader: View = rootView.findViewById(R.id.location_header)

        // 初始化 RecyclerViews
        customRecyclerView = rootView.findViewById(R.id.custom_recycler_view)
        timeRecyclerView = rootView.findViewById(R.id.time_recycler_view)
        locationRecyclerView = rootView.findViewById(R.id.location_recycler_view)

        // 设置布局管理器
        customRecyclerView.layoutManager = GridLayoutManager(context, 3)
        timeRecyclerView.layoutManager = GridLayoutManager(context, 3)
        locationRecyclerView.layoutManager = GridLayoutManager(context, 3)

        // 初始化适配器
        customAdapter = AlbumAdapter(ArrayList(), this, AlbumType.CUSTOM)
        timeAdapter = AlbumAdapter(ArrayList(), this, AlbumType.TIME)
        locationAdapter = AlbumAdapter(ArrayList(), this, AlbumType.LOCATION)

        customRecyclerView.adapter = customAdapter
        timeRecyclerView.adapter = timeAdapter
        locationRecyclerView.adapter = locationAdapter

        // 初始化右上角的图标
        addIcon = rootView.findViewById(R.id.add_icon)
        manageIcon = rootView.findViewById(R.id.order_icon)
//        setIcon = rootView.findViewById(R.id.set_icon)

        // 遮罩层和输入栏
        maskLayer = rootView.findViewById(R.id.mask_layer)
        inputContainer = rootView.findViewById(R.id.input_container)
        confirm = rootView.findViewById(R.id.btnConfirm)
        cancel = rootView.findViewById(R.id.btnCancel)

        // 获取 ViewModel
        albumViewModel = ViewModelProvider(requireActivity()).get(AlbumViewModel::class.java)

        // 观察相册列表变化
        albumViewModel.getAlbumList().observe(viewLifecycleOwner) { albums ->
            // 按类型分类相册
            val customAlbums = mutableListOf<Album>()
            val timeAlbums = mutableListOf<Album>()
            val locationAlbums = mutableListOf<Album>()

            for (album in albums) {
                if (album.isAutoGenerated) {
                    if (album.name.contains("-")) {
                        timeAlbums.add(album)
                    } else {
                        locationAlbums.add(album)
                    }
                } else {
                    customAlbums.add(album)
                }
            }
            Log.d("Album", "customAlbums: ${customAlbums.size}\ntimeAlbums: ${timeAlbums.size}\nlocationAlbums: ${locationAlbums.size}\n")

            // 更新适配器
            customAdapter.updateAlbums(customAlbums)
            timeAdapter.updateAlbums(timeAlbums)
            locationAdapter.updateAlbums(locationAlbums)

            // 更新分组标题计数
            (rootView.findViewById<TextView>(R.id.custom_count)).text = customAlbums.size.toString()
            (rootView.findViewById<TextView>(R.id.time_count)).text = timeAlbums.size.toString()
            (rootView.findViewById<TextView>(R.id.location_count)).text = locationAlbums.size.toString()

            // 如果没有自动生成的相册，隐藏对应分组
            timeSection.visibility = if (timeAlbums.isEmpty()) View.GONE else View.VISIBLE
            locationSection.visibility = if (locationAlbums.isEmpty()) View.GONE else View.VISIBLE
        }

        // 设置点击事件
        addIcon.setOnClickListener { showInputLayer() }
        manageIcon.setOnClickListener { toggleManageMode() }
//        setIcon.setOnClickListener { onSetClicked() }
        cancel.setOnClickListener { onCancelClicked(requireView()) }
        confirm.setOnClickListener { onConfirmClicked(requireView()) }

        // 分组折叠/展开事件
        customHeader.setOnClickListener { toggleSection(customRecyclerView, customArrow) }
        timeHeader.setOnClickListener { toggleSection(timeRecyclerView, timeArrow) }
        locationHeader.setOnClickListener { toggleSection(locationRecyclerView, locationArrow) }

        return rootView
    }

    // 切换管理模式（所有分组同时进入/退出管理模式）
    private fun toggleManageMode() {
        val newMode = !customAdapter.getManageMode()
        customAdapter.setManageMode(newMode)
        timeAdapter.setManageMode(newMode)
        locationAdapter.setManageMode(newMode)
    }

    // 分组折叠/展开
    private fun toggleSection(recyclerView: RecyclerView, arrow: ImageView) {
        Log.d("Album", "Toggling section...")
        if (recyclerView.visibility == View.VISIBLE) {
            recyclerView.visibility = View.GONE
            arrow.rotation = 180f // 箭头向上
        } else {
            recyclerView.visibility = View.VISIBLE
            arrow.rotation = 0f // 箭头向下
        }
    }

    /**
     * AI-generated-content
     * tool: DeepSeek
     * version: R1
     * usage: I asked how to create a local folder, and
     * directly copy the code from its response.
     */
    // 直接检查权限是否已授予
    private fun checkPermissions(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
            else -> true // Android 5.1 及以下默认授予权限
        }
    }

    private fun showInputLayer() {
        // 显示遮罩层和输入框
        maskLayer.visibility = View.VISIBLE
        inputContainer.visibility = View.VISIBLE
    }

    // 提交输入的内容
    fun onConfirmClicked(view: View) {
        val inputText = (view.findViewById<EditText>(R.id.editText)).text.toString()
        // 处理输入内容，做相应的操作
        if (checkPermissions()) {
            albumViewModel.addAlbum(inputText, 1, false, false, "private")
        }
        hideKeyboard()
        // 隐藏遮罩层和输入框
        hideInputLayer()
    }

    // 取消按钮的点击事件
    fun onCancelClicked(view: View) {
        hideKeyboard()
        hideInputLayer() // 关闭输入框和遮罩层
    }

    private fun hideInputLayer() {
        // 隐藏遮罩层和输入框
        maskLayer.visibility = View.GONE
        inputContainer.visibility = View.GONE
    }

    private fun hideKeyboard() {
        val imm = context?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm != null && activity?.currentFocus != null) {
            imm.hideSoftInputFromWindow(activity!!.currentFocus!!.windowToken, 0)
        }
    }

    /**
     * AI-generated-content
     * tool: ChatGPT
     * version: 4o
     * usage: I asked it how to implement interface jumps.
     * Directly copy the code from its response.
     */
    override fun onAlbumClick(album: Album) {
        val intent = Intent(activity, PhotoinAlbumActivity::class.java)
        intent.putExtra("album_name", album.name)
        intent.putExtra("album_type", album.isAutoGenerated)
        startActivity(intent)

        // 添加Activity过渡动画（可选）
        activity?.overridePendingTransition(
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
    }

    override fun onDeleteAlbum(album: Album) {
        albumViewModel.deleteAlbum(album.id, album.name) // 调用 ViewModel 删除相册
    }

    // 相册类型枚举
    enum class AlbumType {
        CUSTOM, TIME, LOCATION
    }
}
