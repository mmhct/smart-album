package com.example.pa.ui.photo

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.example.pa.MyApplication
import com.example.pa.R
import com.example.pa.data.cloudRepository.GroupRepository
import com.example.pa.data.model.UploadResponse
import com.example.pa.util.UriToPathHelper
import java.io.IOException
import java.io.InputStream
import java.util.ArrayList

// 点击图片之后能够看到的视图
class PhotoDetailActivity : AppCompatActivity() {
    private lateinit var ivDetail: android.widget.ImageView // 整个大图的背景板和格式
    private lateinit var btnBack: ImageButton // 左上角返回键
    private lateinit var toolbar: LinearLayout // 底部工具栏
    private var isToolbarVisible = true // 工具栏和返回键是否可见
    private lateinit var photoViewModel: PhotoViewModel
    private var pendingDeleteUris: List<Uri>? = null

    // 验证 Uri 有效性
    private fun isUriValid(uri: Uri): Boolean {
        return try {
            val resolver: ContentResolver = contentResolver
            val stream: InputStream? = resolver.openInputStream(uri)
            if (stream != null) {
                stream.close()
                true
            } else false
        } catch (e: IOException) {
            Log.e("UriCheck", "URI验证失败: ${e.message}")
            false
        }
    }

    // 点击图片之后展现大图
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_detail)

        // 初始化 ViewModel
        photoViewModel = ViewModelProvider(this).get(PhotoViewModel::class.java)
        photoViewModel.initPhotoDao(this)

        // 全屏设置
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        // 以下内容存储在 res.layout.photo_detail_activity.xml里
        ivDetail = findViewById(R.id.iv_detail) // 整个大图的背景板和格式
        btnBack = findViewById(R.id.btn_back) // 左上角返回键
        toolbar = findViewById(R.id.toolbar) // 底部工具栏

        // 正确获取 Uri 对象
        val imageUri: Uri? = intent.getParcelableExtra("Uri")
        val albumName = intent.getStringExtra("albumName")
        val imagePath = UriToPathHelper.getPathFromUri(applicationContext, imageUri)

        // 添加 Uri 有效性检查
        if (imageUri != null && isUriValid(imageUri)) {
            Glide.with(this)
                .load(imageUri)
                .error(R.drawable.error_image) // 添加错误占位图
                .into(ivDetail)
        } else {
            Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show()
            finish() // 关闭当前 Activity
        }

        val btnEdit: Button = findViewById(R.id.btn_edit)
        btnEdit.setOnClickListener {
            // 创建跳转意图
            val intent = Intent(this@PhotoDetailActivity, PhotoEditActivity::class.java)
            intent.putExtra("Uri", imageUri)
            startActivity(intent)

            // 添加过渡动画
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        //TODO: 新加delete按钮
        val btnDelete: Button = findViewById(R.id.btn_delete)
        btnDelete.setOnClickListener {
            // 获取当前图片路径
            val imageUris = ArrayList<Uri>()
            imageUris.add(imageUri!!)
            photoViewModel.deletePhotos(imageUris, albumName)
        }

        //TODO: 实现share按钮
        val btnShare: Button = findViewById(R.id.btn_share)
        btnShare.setOnClickListener {
            // 创建 GroupRepository 实例
            val groupRepository = GroupRepository()

            // 获取公开群组
            groupRepository.getAvailableGroups(0, 10, object : GroupRepository.GroupCallback<List<com.example.pa.data.model.group.GroupInfo>> {
                override fun onSuccess(groups: List<com.example.pa.data.model.group.GroupInfo>) {
                    if (groups.isEmpty()) {
                        Toast.makeText(this@PhotoDetailActivity, "暂无公开群组", Toast.LENGTH_SHORT).show()
                        return
                    }

                    // 创建群组选择对话框
                    val groupNames = groups.map { it.name }.toTypedArray()

                    AlertDialog.Builder(this@PhotoDetailActivity)
                        .setTitle("选择要分享到的群组")
                        .setItems(groupNames) { _, which ->
                            val selectedGroup = groups[which]
                            // 上传照片到选中的群组
                            groupRepository.uploadGroupPhoto(
                                selectedGroup.id,
                                imageUri,
                                this@PhotoDetailActivity,
                                object : GroupRepository.GroupCallback<UploadResponse> {
                                    override fun onSuccess(response: UploadResponse) {
                                        Toast.makeText(
                                            this@PhotoDetailActivity,
                                            "照片已成功分享到群组: ${selectedGroup.name}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }

                                    override fun onError(errorMessage: String) {
                                        Toast.makeText(
                                            this@PhotoDetailActivity,
                                            "分享失败: $errorMessage",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                        .setNegativeButton("取消", null)
                        .show()
                }

                override fun onError(errorMessage: String) {
                    Toast.makeText(
                        this@PhotoDetailActivity,
                        "获取群组列表失败: $errorMessage",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
        }

        // 点击图片切换工具栏可见性
        ivDetail.setOnClickListener { toggleToolbar() }

        // 返回按钮点击事件
        btnBack.setOnClickListener { finish() }

        // 初始显示工具栏
        showToolbar(true)
        observeViewModel()
    }

    private fun toggleToolbar() {
        isToolbarVisible = !isToolbarVisible
        showToolbar(isToolbarVisible)
    }

    private fun showToolbar(show: Boolean) {
        val toolbarAlpha = if (show) 1.0f else 0.0f
        val btnBackAlpha = if (show) 1.0f else 0.0f

        toolbar.animate()
            .alpha(toolbarAlpha) // 设置目标透明度（0.0 完全透明 ~ 1.0 完全不透明）
            .setDuration(300)
            .withStartAction { toolbar.visibility = View.VISIBLE }
            .withEndAction {
                if (!show) toolbar.visibility = View.GONE
            }

        btnBack.animate()
            .alpha(btnBackAlpha)
            .setDuration(300)
            .withStartAction { btnBack.visibility = View.VISIBLE }
            .withEndAction {
                if (!show) btnBack.visibility = View.GONE
            }
    }

    private fun observeViewModel() {
        photoViewModel.getDeleteEvent().observe(this) { event ->
            if (event != null) {
                Log.d("Delete", "成功观察")
                handleDeleteEvent(event.uris)
            }
        }
    }

    private fun handleDeleteEvent(uris: List<Uri>) {
        pendingDeleteUris = uris
        MyApplication.getInstance().fileRepository.deletePhotos(uris) { deleteIntent ->
            // 创建自定义Intent携带数据
            val fillInIntent = Intent()
            fillInIntent.putParcelableArrayListExtra("DELETE_URIS", ArrayList(uris))

            // 构建请求
            val request = IntentSenderRequest.Builder(deleteIntent.intentSender)
                .setFillInIntent(fillInIntent) // 附加数据
                .build()

            deleteLauncher.launch(request)
        }
    }

    private val deleteLauncher: ActivityResultLauncher<IntentSenderRequest> =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                Log.d("Delete", "成功返回 ")
                val uris = UriToPathHelper.uriToString(pendingDeleteUris)
                MyApplication.getInstance().mainRepository.deletePhotosByUri(uris)
                MyApplication.getInstance().mainRepository.cleanEmptyAlbums()
                finish()
            }
        }
}
