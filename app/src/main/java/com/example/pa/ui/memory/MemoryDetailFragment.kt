package com.example.pa.ui.memory

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.media3.ui.PlayerView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pa.R
import com.example.pa.ui.photo.PhotoDetailActivity
import com.example.pa.ui.select.PhotoSelectActivity
import com.example.pa.util.VideoPlayerManager

class MemoryDetailFragment : Fragment(), MemoryPhotoAdapter.OnPhotoClickListener {

    companion object {
        private const val TAG = "MemoryDetailFragment"

        fun newInstance(memoryName: String?): MemoryDetailFragment {
            val fragment = MemoryDetailFragment()
            val args = Bundle()
            args.putString("memory_name", memoryName)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MemoryPhotoAdapter
    private lateinit var viewModel: MemoryDetailViewModel
    private lateinit var addPhotosLauncher: ActivityResultLauncher<Intent>
    private lateinit var customizeVideoLauncher: ActivityResultLauncher<Intent> // 添加启动器
    private lateinit var btnBack: ImageButton
    private lateinit var btnAdd: ImageButton
    private lateinit var btnExport: ImageButton

    // 播放器使用的组件
    private lateinit var videoPlayerManager: VideoPlayerManager
    private var playerView: PlayerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        videoPlayerManager = VideoPlayerManager(requireContext())
        // ViewModel 的创建应该在这里，但不应该直接初始化 FFmpegVideoCreationService
        // FFmpegVideoCreationService 应该由 ViewModel 自身管理
        // 初始化用于添加照片的 ActivityResultLauncher
        addPhotosLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK && result.data != null) {
                val data = result.data!!
                val selectedPhotos = data.getParcelableArrayListExtra<Uri>("selected_photos")

                if (!selectedPhotos.isNullOrEmpty()) {
                    // 调用 ViewModel 处理添加照片的逻辑
                    viewModel.addPhotosToCurrentMemory(selectedPhotos)
                    Log.d(TAG, "Received ${selectedPhotos.size} photos to add.")
                }
            } else {
                Log.d(TAG, "Photo selection cancelled or failed.")
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_memory_detail, container, false)
        initToolbar(view)

        // 视频预览区
        playerView = view.findViewById(R.id.player_view)

        // 图片展示区
        recyclerView = view.findViewById(R.id.photo_recycler_view)
        recyclerView.layoutManager = GridLayoutManager(context, 3)

        customizeVideoLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == AppCompatActivity.RESULT_OK && result.data != null) {
                handleCustomizeResult(result.data!!)
            } else {
                // 用户取消或返回，可以显示提示或不做任何事
                Log.d(TAG, "Video customization cancelled or failed.")
            }
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(this).get(MemoryDetailViewModel::class.java)

        var memoryName: String? = null
        if (arguments != null) {
            memoryName = arguments!!.getString("memory_name")
        }

        // 初始化视频播放器
        videoPlayerManager.initialize(playerView)

        viewModel.getPhotoUris().observe(viewLifecycleOwner) { uris ->
            adapter = MemoryPhotoAdapter(uris, this)
            recyclerView.adapter = adapter
        }

        // 观察 ViewModel 中的 Toast 消息
        viewModel.toastMessage.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                // 确保 Toast 在主线程显示 (LiveData.observe 默认就在主线程)
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }

        // 观察视频生成状态，可以用来控制按钮的可用性或显示进度条
        viewModel.isCreatingVideo.observe(viewLifecycleOwner) { isCreating ->
            btnExport.isEnabled = !isCreating // 如果正在生成，禁用导出按钮
            // 可以在这里显示/隐藏一个进度指示器
        }

        // 观察视频 Uri变化并调用 Manager
        viewModel.currentVideoUri.observe(viewLifecycleOwner) { uri ->
            // 如果 URI 为 null，确保播放器停止并清除旧的媒体项
            if (uri == null && videoPlayerManager.player != null && videoPlayerManager.player!!.mediaItemCount > 0) {
                videoPlayerManager.release() // 或者 videoPlayerManager.loadVideo(null);
            } else if (uri != null) {
                videoPlayerManager.loadVideo(uri)
            }
        }

        // 加载数据
        if (!memoryName.isNullOrEmpty()) {
            viewModel.loadMemoryDetails(memoryName)
        } else {
            Log.e(TAG, "Memory name is null or empty, cannot load details.")
            // 可以显示一个错误提示或者一个空状态
            if (context != null) {
                Toast.makeText(context, "无法加载相册详情", Toast.LENGTH_SHORT).show()
            }
            // 清理播放器（如果 viewModel.currentVideoUri 已经是 null，上面的 observe 会处理）
            if (viewModel.currentVideoUri.value == null) {
                videoPlayerManager.loadVideo(null)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.getCurrentMemoryIdentifier() != null) {
            viewModel.loadPhotos(viewModel.getCurrentMemoryIdentifier()!!)
        }
    }

    private fun initToolbar(rootView: View) {
        btnBack = rootView.findViewById(R.id.btn_back)
        btnAdd = rootView.findViewById(R.id.btn_add)
        btnExport = rootView.findViewById(R.id.btn_export)

        btnBack.setOnClickListener { onBackPressed() }
        btnAdd.setOnClickListener {
            val intent = Intent(context, PhotoSelectActivity::class.java)
            addPhotosLauncher.launch(intent)
        }
        // Fragment 触发 ViewModel 的导出逻辑
        btnExport.setOnClickListener {
            // 启动 CustomizeVideoActivity
            val intent = Intent(context, CustomizeVideoActivity::class.java)
            customizeVideoLauncher.launch(intent)
        }
    }

    fun onBackPressed() {
        requireActivity().finish()
    }

    override fun onPhotoClick(uri: Uri) {
        val context: Context? = context
        if (context != null) {
            val intent = Intent(context, PhotoDetailActivity::class.java)
            intent.putExtra("Uri", uri)

            startActivity(intent)

            // 添加Activity过渡动画
            activity?.overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        }
    }

    // ======== Fragment 生命周期管理 =========
    override fun onStart() {
        super.onStart()
        val currentVideoFromViewModel = viewModel.currentVideoUri.value
        if (currentVideoFromViewModel != null && playerView != null) {
            Log.d(TAG, "onStart: URI from ViewModel is $currentVideoFromViewModel. Reloading video.")
            videoPlayerManager.loadVideo(currentVideoFromViewModel)
        } else if (playerView == null) {
            Log.w(TAG, "onStart: playerView is null.")
        } else {
            Log.d(TAG, "onStart: No current video URI in ViewModel or playerView not ready.")
            videoPlayerManager.loadVideo(null) // 确保清除旧视频
        }
    }

    override fun onPause() {
        super.onPause()
        videoPlayerManager.pause()
    }

    override fun onStop() {
        super.onStop()
        videoPlayerManager.release()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // 确保在 View 销毁时也释放，以防 onStop 未被充分调用（例如 Fragment 被替换但未停止）
        videoPlayerManager.release()
        playerView = null // 清除对 View 的引用
    }
    // ======== Fragment 生命周期管理 ========

    // 加载从CustomizeVideoActivity里面获取的定制视频参数
    private fun handleCustomizeResult(data: Intent) {
        try {
            val width = data.getIntExtra(CustomizeVideoActivity.EXTRA_WIDTH, 1280)
            val height = data.getIntExtra(CustomizeVideoActivity.EXTRA_HEIGHT, 720)
            val durationMs = data.getIntExtra(CustomizeVideoActivity.EXTRA_DURATION_MS, 3000)
            val transitionName = data.getStringExtra(CustomizeVideoActivity.EXTRA_TRANSITION_TYPE)
            val transitionType = TransitionType.valueOf(transitionName ?: TransitionType.FADE.name)
            val frameRate = data.getIntExtra(CustomizeVideoActivity.EXTRA_FRAME_RATE, 30)
            val musicUriString = data.getStringExtra(CustomizeVideoActivity.EXTRA_MUSIC_URI)
            val musicUri = if (musicUriString != null) Uri.parse(musicUriString) else null
            val musicVolume = data.getFloatExtra(CustomizeVideoActivity.EXTRA_MUSIC_VOLUME, 1.0f) // 默认 1.0

            Log.d(TAG, "Received custom options: ${width}x${height}" +
                    ", Duration=${durationMs}ms" +
                    ", Transition=${transitionType.name}" +
                    ", FrameRate=$frameRate" +
                    ", Music=${musicUri?.toString() ?: "None"}")

            // 调用 ViewModel 的导出方法，并传递参数
            viewModel.exportVideo(width, height, durationMs, transitionType, frameRate, musicUri, musicVolume)

        } catch (e: Exception) {
            Log.e(TAG, "Error processing customization result", e)
            Toast.makeText(context, "处理定制参数时出错", Toast.LENGTH_SHORT).show()
        }
    }
}
