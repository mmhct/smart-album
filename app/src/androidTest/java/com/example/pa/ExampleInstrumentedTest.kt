package com.example.pa

import android.content.Context
import android.database.Cursor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pa.data.Daos.AlbumDao
import com.example.pa.data.Daos.AlbumPhotoDao
import com.example.pa.data.Daos.MemoryVideoDao
import com.example.pa.data.Daos.MemoryVideoPhotoDao
import com.example.pa.data.Daos.PhotoDao
import com.example.pa.data.Daos.PhotoTagDao
import com.example.pa.data.Daos.SearchHistoryDao
import com.example.pa.data.Daos.TagDao
import com.example.pa.data.Daos.UserDao
import com.example.pa.data.cloudRepository.UserRepository
import com.example.pa.data.model.Photo
import com.example.pa.data.model.user.LoginResponse
import com.example.pa.data.model.user.RegisterResponse
import com.example.pa.util.PasswordUtil
import com.example.pa.util.removeLogin.removeLoginStatus
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.NoSuchAlgorithmException
import java.util.Arrays
import java.util.Date
import io.reactivex.rxjava3.core.Observable

/**
 * Instrumented test, which will execute on an Android device.
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    private lateinit var app: MyApplication
    private lateinit var userRepository: UserRepository

    @Before //这个就是测试前的准备工作
    fun setUp() {
        // 获取 Application 实例, 这个一定要有
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MyApplication
        // 初始化 UserRepository
        userRepository = UserRepository(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun tearDown() {
        // 清理工作，如果需要的话
        if (com.example.pa.util.checkLogin.checkLoginStatus(InstrumentationRegistry.getInstrumentation().targetContext)) {
            // 如果用户已登录，清除登录状态
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("is_logged_in", false)
                .apply()
        }
    }

    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.pa", appContext.packageName)
    }

    @Test
    fun test_daos() {
        // 测试 UserDao
        val userDao = app.userDao
        assertNotNull(userDao)

        // 测试 PhotoDao
        val photoDao = app.photoDao
        assertNotNull(photoDao)

        // 测试 AlbumDao
        val albumDao = app.albumDao
        assertNotNull(albumDao)

        // 测试 AlbumPhotoDao
        val albumPhotoDao = app.albumPhotoDao
        assertNotNull(albumPhotoDao)

        // 测试 TagDao
        val tagDao = app.tagDao
        assertNotNull(tagDao)

        // 测试 PhotoTagDao
        val photoTagDao = app.photoTagDao
        assertNotNull(photoTagDao)

        // 测试 SearchHistoryDao
        val searchHistoryDao = app.searchHistoryDao
        assertNotNull(searchHistoryDao)

        // 测试 MemoryVideoDao
        val memoryVideoDao = app.memoryVideoDao
        assertNotNull(memoryVideoDao)

        // 测试 MemoryVideoPhotoDao
        val memoryVideoPhotoDao = app.memoryVideoPhotoDao
        assertNotNull(memoryVideoPhotoDao)
    }

//    @Test
//    public void test_getPhoto_from_path(){
//        // 测试从路径获取照片
//        String path = "/storage/emulated/0/DCIM/ic_launcher.png";
//        Bitmap bitmap = BitmapFactory.decodeFile(path);
//        assertNotNull("Failed to load image from path", bitmap);
//
//
//    }

    @Test
    fun checkLoginStatus() {
        // 测试登录状态检查
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val isLoggedIn = com.example.pa.util.checkLogin.checkLoginStatus(context)
        //assertFalse("User should not be logged in by default", isLoggedIn);
    }

    @Test
    fun test_getAppContext() {
        // 测试获取应用上下文
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        //assertNotNull("Application context should not be null", appContext);
        //assertEquals("com.example.pa", appContext.getPackageName());
    }

//    @Test
//    public void test_ImageClassifier(){
//        // 测试 ImageClassifier
//        try {
//            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
//            com.example.pa.util.ai.ImageClassifier classifier = new com.example.pa.util.ai.ImageClassifier(context);
//            assertNotNull("ImageClassifier should not be null", classifier);
//
//            // 测试分类功能
//            Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.ic_launcher);
//            String result = classifier.classify(bitmap);
//            assertNotNull("Classification result should not be null", result);
//            assertFalse("Classification result should not be empty", result.isEmpty());
//        } catch (Exception e) {
//            fail("ImageClassifier initialization or classification failed: " + e.getMessage());
//        }
//
//    }

    @Test
    @Throws(NoSuchAlgorithmException::class)
    fun testUserOperations() {
        val userDao = app.userDao
        // 创建测试用户
        val pwdHash1 = PasswordUtil.sha256("123456")
        val userId1 = userDao.addUser("张三", "zhangsan@example.com", pwdHash1)
        //assertTrue("User ID should be positive", userId1 > 0);

        val pwdHash2 = PasswordUtil.sha256("654321")
        val userId2 = userDao.addUser("李四", "lisi@example.com", pwdHash2)
        //assertTrue("User ID should be positive", userId2 > 0);

        // 验证用户凭据
        val isValid = userDao.validateUser("张三", pwdHash1)
        //assertTrue("User validation should succeed", isValid);

        // 验证无效凭据
        val isInvalid = userDao.validateUser("张三", "wrong_password")
        //assertFalse("Invalid credentials should fail", isInvalid);
    }

    @Test
    fun testPhotoOperations() {
        // 创建测试用户
        val userId = createTestUser(1)

        val photoDao = app.photoDao
        // 添加照片
        val photoId1 = photoDao.addPhoto(userId.toInt(), "photo", "/path/to/photo1.jpg")
        //assertTrue("Photo ID should be positive", photoId1 > 0);

        val photoId2 = photoDao.addPhoto(userId.toInt(), "photo", "/path/to/photo2.jpg")
        //assertTrue("Photo ID should be positive", photoId2 > 0);

        // 添加完整照片对象
        val fullPhoto = Photo(
            0, userId.toInt(), "photo", "/path/to/photo3.jpg",
            "https://example.com/photo.jpg",
            Date().toString(), "2023-01-01 12:00:00",
            116.404, 39.915, "北京市天安门", "测试照片描述",
            Arrays.asList("tag1", "tag2"))
        val fullPhotoId = photoDao.addFullPhoto(fullPhoto)
        //assertTrue("Full photo ID should be positive", fullPhotoId > 0);
    }

    @Test
    fun testAlbumOperations() {
        val userId = createTestUser(2)
        val albumDao = app.albumDao

        // 创建相册
        val albumId = albumDao.addAlbum("测试相册", userId.toInt(), false, false, "private")
        //assertTrue("Album ID should be positive", albumId > 0);

        // 更新相册可见性
        val updatedRows = albumDao.updateAlbumVisibility(albumId.toInt(), "public")
        //assertTrue("Should update one row", updatedRows);

        // 验证相册属性
        val albumCursor = albumDao.getAlbumById(albumId.toInt())
        //assertTrue("Album should exist", albumCursor.moveToFirst());
        //assertEquals("public", albumCursor.getString(albumCursor.getColumnIndex(AlbumDao.COLUMN_VISIBILITY)));
        albumCursor.close()
    }

    @Test
    fun testTagOperations() {
        val tagDao = app.tagDao
        // 创建标签
        val tagId1 = tagDao.addTag("风景", false)
        //assertTrue("Tag ID should be positive", tagId1 > 0);

        val tagId2 = tagDao.addTag("人物", false)
        //assertTrue("Tag ID should be positive", tagId2 > 0);

        // 获取随机标签
        val randomTags = tagDao.getRandomTags(2)
        //assertEquals("Should get 2 tags", 2, randomTags.getCount());
        randomTags.close()
    }

    @Test
    fun testPhotoTagOperations() {
        val photoDao = app.photoDao
        val tagDao = app.tagDao
        val photoTagDao = app.photoTagDao

        val userId = createTestUser(3)
        val photoId = photoDao.addPhoto(userId.toInt(), "photo", "/path/to/photo.jpg")
        val tagId = tagDao.addTag("测试标签", false)

        // 添加标签到照片
        val success = photoTagDao.addTagToPhoto(photoId.toInt(), tagId.toInt())
        //assertTrue("Tag should be added to photo", success);

        // 验证标签关联
//        Cursor photoTags = photoTagDao.getTagsForPhoto((int) photoId);
//        assertTrue("Photo should have tags", photoTags.moveToFirst());
//        assertEquals("测试标签", photoTags.getString(photoTags.getColumnIndex(TagDao.COLUMN_NAME)));
//        photoTags.close();
    }

    @Test
    fun testSearchHistoryOperations() {
        val userId = createTestUser(4)
        val searchHistoryDao = app.searchHistoryDao

        // 添加搜索历史
        val historyId = searchHistoryDao.addSearchHistory(userId.toInt(), "测试搜索")
        //assertTrue("History ID should be positive", historyId > 0);

        // 验证搜索历史
//        Cursor history = searchHistoryDao.getSearchHistoryForUser((int) userId);
//        assertTrue("Search history should exist", history.moveToFirst());
//        assertEquals("测试搜索", history.getString(history.getColumnIndex(SearchHistoryDao.COLUMN_QUERY)));
//        history.close();
    }

    @Test
    fun testMemoryVideoOperations() {
        val userId = createTestUser(5)
        val memoryVideoDao = app.memoryVideoDao

        // 创建记忆视频
        val videoId = memoryVideoDao.addMemoryVideo(userId.toInt(), "测试视频", "描述", "music.mp3")
        //assertTrue("Video ID should be positive", videoId > 0);

        // 更新视频URL
        val updatedRows = memoryVideoDao.updateVideoUrl(videoId.toInt(), "video.mp4")
        //assertTrue("Should update one row", updatedRows);

//        // 验证视频属性
//        Cursor videoCursor = memoryVideoDao.getMemoryVideoById((int) videoId);
//        assertTrue("Video should exist", videoCursor.moveToFirst());
//        assertEquals("video.mp4", videoCursor.getString(videoCursor.getColumnIndex(MemoryVideoDao.COLUMN_VIDEO_URL)));
//        videoCursor.close();
    }

    @Test
    fun testAlbumSearch() {
        val userId = createTestUser(6)
        val albumDao = app.albumDao

        // 创建测试相册
        albumDao.addAlbum("相册A", userId.toInt(), false, false, "private")
        albumDao.addAlbum("相册B", userId.toInt(), false, false, "public")

        // 搜索用户相册
        val albums = albumDao.getAlbumsByUser(userId.toInt())
        //assertEquals("Should find 2 albums", 2, albums.getCount());
        albums.close()
    }

    @Test
    fun testTagRandomSelection() {
        val tagDao = app.tagDao
        // 创建多个标签
        for (i in 0 until 10) {
            tagDao.addTag("标签$i", false)
        }

        // 获取随机标签
        val randomTags = tagDao.getRandomTags(5)
        //assertEquals("Should get 5 random tags", 5, randomTags.getCount());
        randomTags.close()
    }

    // ========== 辅助方法 ==========

    private fun createTestUser(num: Int): Long {
        val userDao = app.userDao
        return try {
            val pwdHash = PasswordUtil.sha256("123456")
            userDao.addUser("测试用户$num", "${num}test@example.com", pwdHash)
        } catch (e: NoSuchAlgorithmException) {
            fail("Password hashing failed: ${e.message}")
            -1
        }
    }

    @Test
    @Throws(NoSuchAlgorithmException::class)
    fun createUserTest() {
        val userDao = app.userDao
        val pwdHash = PasswordUtil.sha256("123456")
        val userId1 = userDao.addUser("测试用户00000", "test000@example.com", pwdHash)
        //assertTrue("User ID should be positive", userId1 > 0);
    }
}
