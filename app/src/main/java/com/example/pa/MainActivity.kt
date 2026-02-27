package com.example.pa

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.Navigation
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import com.example.pa.auth.LoginActivity
import com.example.pa.data.Daos.TagDao
import com.example.pa.data.Daos.UserDao
import com.example.pa.data.FileRepository
import com.example.pa.data.cloudRepository.UserRepository
import com.example.pa.databinding.ActivityMainBinding
import com.example.pa.ui.album.AlbumViewModel
import com.example.pa.ui.group.myGroup.MyGroupActivity
import com.example.pa.ui.help.HelpActivity
import com.example.pa.util.PasswordUtil
import com.example.pa.util.UriToPathHelper
import com.example.pa.util.checkLogin.checkLoginStatus
import com.example.pa.util.removeLogin
import java.io.File
import java.security.NoSuchAlgorithmException

class MainActivity : AppCompatActivity(), FileRepository.DeleteCallback {
    private lateinit var binding: ActivityMainBinding
    private lateinit var requestPermissionLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var fileRepository: FileRepository
    private lateinit var viewModel: AlbumViewModel
    //检查是否处于登录状态
    private var isLoggedIn = false
    private var pendingDeleteUris: List<Uri>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        isLoggedIn = checkLoginStatus(this)
        // 设置导航菜单
        setupNavigationDrawerMenu()
        setupNavHeader()

        // 1. 设置Toolbar前确保没有默认ActionBar
        supportActionBar?.hide() // 或者使用 getSupportActionBar().setDisplayShowTitleEnabled(false);

        // 2. 设置Toolbar
        setSupportActionBar(binding.toolbar)

        // 3. 初始化导航控制器
        val navController: NavController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main)

        // 4. 配置AppBarConfiguration
        appBarConfiguration = AppBarConfiguration.Builder(
            R.id.navigation_search,
            R.id.navigation_photo,
            R.id.navigation_album,
            R.id.navigation_memory,
            R.id.navigation_social
        )
            .setOpenableLayout(binding.drawerLayout)
            .build()

        // 5. 设置Toolbar与导航控制器
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration)

        // 6. 绑定底部导航
        NavigationUI.setupWithNavController(binding.navView, navController)

        // 7. 绑定抽屉导航 使用检查登录的形式，取消这种固定形式
        //NavigationUI.setupWithNavController(binding.navigationDrawer, navController);

        // 8. 动态显示/隐藏底部导航
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val isTopLevelDestination = destination.id == R.id.navigation_search ||
                    destination.id == R.id.navigation_photo ||
                    destination.id == R.id.navigation_album ||
                    destination.id == R.id.navigation_memory ||
                    destination.id == R.id.navigation_social
            binding.navView.visibility = if (isTopLevelDestination) View.VISIBLE else View.GONE
        }

        // 初始化权限请求
        requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            // 检查权限是否全部授予
            val allGranted = permissions.values.all { it }

            if (allGranted) {
                performInitialMediaScan { fileRepository.triggerIncrementalSync() }
                Toast.makeText(this, "权限已授予", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "部分权限被拒绝", Toast.LENGTH_SHORT).show()
                // 可选：跳转到设置引导用户手动开启
            }
        }

        viewModel = ViewModelProvider(this).get(AlbumViewModel::class.java)
        fileRepository = MyApplication.getInstance().fileRepository
        fileRepository.setDeleteCallback(this)

        initialDao()

        // 首次启动时请求权限
        requestNecessaryPermissions()

        observeViewModel()
        // 设置底部导航
        //setupBottomNavigation();
    }

    private fun initialDao() {
        // 测试用户
        val pwdHash1: String? = try {
            PasswordUtil.sha256("123456")
        } catch (e: NoSuchAlgorithmException) {
            throw RuntimeException(e)
        }

        val userDao: UserDao = MyApplication.getInstance().getUserDao()
        userDao.addUser("张三", "zhangsan@example.com", pwdHash1)

        // 测试标签
        val tagDao: TagDao = MyApplication.getInstance().getTagDao()
        tagDao.addTag("apple", false)
        tagDao.addTag("mouse", false)
        tagDao.addTag("house", false)
        tagDao.addTag("sky", false)
        tagDao.addTag("rose", false)
    }

    private fun observeViewModel() {
        viewModel.getDeleteEvent().observe(this) { event ->
            if (event != null) {
                Log.d("Delete", "成功观察")
                handleDeleteEvent(event.uris)
            }
        }
    }

    private fun handleDeleteEvent(uris: List<Uri>) {
        pendingDeleteUris = uris
        fileRepository.deletePhotos(uris) { deleteIntent ->
            // 创建自定义Intent携带数据
            val fillInIntent = Intent()
            fillInIntent.putParcelableArrayListExtra("DELETE_URIS", ArrayList(uris))

            // 构建请求
            val request = IntentSenderRequest.Builder(deleteIntent.intentSender)
                .setFillInIntent(fillInIntent) // 附加数据
                .build()

            Log.d("Delete", "准备启动 deleteLauncher")
            try {
                deleteLauncher.launch(request)
            } catch (e: Exception) {
                Log.e("Delete", "启动 deleteLauncher 失败", e)
            }
        }
    }

    private val deleteLauncher: ActivityResultLauncher<IntentSenderRequest> =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                Log.d("Delete", "成功返回 ")
                val uris = UriToPathHelper.uriToString(pendingDeleteUris)
                MyApplication.getInstance().mainRepository.deletePhotosByUri(uris)
                MyApplication.getInstance().mainRepository.cleanEmptyAlbums()
            }
            viewModel.loadAlbums()
        }

    private fun setupNavHeader() {
        if (!isLoggedIn) return // 如果未登录，不设置头部信息

        val headerView: View = binding.navigationDrawer.getHeaderView(0)
        val imageView: ImageView = headerView.findViewById(R.id.imageView)
        val usernameTextView: TextView = headerView.findViewById(R.id.username)

        // 使用Glide加载头像,由于Url未实现，头像部分注释
//        Glide.with(this)
//                .load(getProfileImageUrl())
//                .placeholder(R.drawable.ic_default_profile)
//                .error(R.drawable.ic_default_profile)
//                .apply(RequestOptions.bitmapTransform(new CircleCrop()))
//                .into(imageView);

        // 设置用户名和邮箱
        usernameTextView.text = UserRepository.getUsername()
    }

    private fun setupNavigationDrawerMenu() {
        // 根据登录状态加载不同的菜单
        binding.navigationDrawer.menu.clear()
        binding.navigationDrawer.inflateMenu(if (isLoggedIn) R.menu.menu_nav_logged_in else R.menu.menu_nav_logged_out)

        // 设置导航项点击监听器
        binding.navigationDrawer.setNavigationItemSelectedListener { item ->
            val id = item.itemId

            if (id == R.id.nav_login) {
                // 处理登录/注册
                startActivity(Intent(this, LoginActivity::class.java))
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                return@setNavigationItemSelectedListener true
            }

            if (id == R.id.nav_logout) {
                // 处理退出登录
                performLogout()
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                return@setNavigationItemSelectedListener true
            }
            if (id == R.id.nav_help) {
                // 处理帮助
                startActivity(Intent(this, HelpActivity::class.java))
                return@setNavigationItemSelectedListener true
            }

            if (id == R.id.nav_group) {
                startActivity(Intent(this, MyGroupActivity::class.java))
                return@setNavigationItemSelectedListener true
            }

            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun performLogout() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.logout_title))
            .setMessage(getString(R.string.logout_message))
            .setPositiveButton(getString(R.string.positive_button)) { _, _ ->
                // 清除登录状态
                val prefs: SharedPreferences = getSharedPreferences("auth_prefs", MODE_PRIVATE)
                prefs.edit().putBoolean("is_logged_in", false).apply()

                // 更新登录状态并刷新菜单
                isLoggedIn = false
                setupNavigationDrawerMenu()

                // 可选：跳转到登录页面
                recreate()
            }
            .setNegativeButton(getString(R.string.negative_button), null)
            .show()
    }

    private fun performInitialMediaScan(onScanComplete: Runnable?) {
        Log.d("MediaScan", "开始初始化扫描...")
        try {
            val dcimDir: File = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
            Log.d("MediaScan", "扫描路径: ${dcimDir.absolutePath}")
            Log.d("MediaScan", "路径是否存在: ${dcimDir.exists()}")

            fileRepository.triggerMediaScanForDirectory(dcimDir, object : FileRepository.MediaScanCallback {
                override fun onScanCompleted(uri: Uri) {
                    Log.i("MediaScan", "扫描完成: $uri")
                    onScanComplete?.run()
                }

                override fun onScanFailed(error: String) {
                    Log.e("MediaScan", "扫描失败: $error")
                    onScanComplete?.run()
                }
            })
        } catch (e: SecurityException) {
            Log.e("MediaScan", "权限异常: ${e.message}")
        } catch (e: Exception) {
            Log.e("MediaScan", "未知异常: $e")
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController: NavController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main)
        return NavigationUI.navigateUp(navController, appBarConfiguration) || super.onSupportNavigateUp()
    }

    /**
     * AI-generated-content
     * tool: DeepSeek
     * version: R1
     * usage: I asked how to get permissions, and
     * directly copy the code from its response.
     */
    // 请求所需权限
    private fun requestNecessaryPermissions() {
        Log.d("Permission", "开始检查权限...")
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasReadMediaImages = ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
            Log.d("Permission", "READ_MEDIA_IMAGES 权限状态: $hasReadMediaImages")

            if (!hasReadMediaImages) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val hasWriteStorage = ContextCompat.checkSelfPermission(
                this, Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            Log.d("Permission", "WRITE_EXTERNAL_STORAGE 权限状态: $hasWriteStorage")

            if (!hasWriteStorage) {
                permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            Log.d("Permission", "需要请求权限: $permissionsToRequest")
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            Log.d("Permission", "所有权限已授予")
            performInitialMediaScan { fileRepository.triggerIncrementalSync() }
        }
    }

    override fun onResume() {
        super.onResume()
        // 每次返回时重新检查登录状态
        isLoggedIn = checkLoginStatus(this)
        setupNavigationDrawerMenu()
        setupNavHeader()
    }

    override fun onDestroy() {
        removeLogin.removeLoginStatus(this)
        super.onDestroy()
    }

    override fun onComplete() {
        viewModel.loadAlbums() // 删除成功后刷新列表
        Toast.makeText(this, "删除成功", Toast.LENGTH_SHORT).show()
    }

    override fun onError(error: String) {
        Toast.makeText(this, error, Toast.LENGTH_LONG).show()
    }
}
