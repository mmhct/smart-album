package com.example.pa

import android.content.Context
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pa.data.FileRepository
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import java.io.File
import java.util.HashMap

@RunWith(AndroidJUnit4::class)
class FileRepositoryUnitTest {

    private lateinit var fileRepository: FileRepository
    @Mock private lateinit var mockContext: Context
    @Mock private lateinit var mockApplication: MyApplication
    @Mock private lateinit var mockPrefs: SharedPreferences
    @Mock private lateinit var mockEditor: SharedPreferences.Editor
    @Mock private lateinit var mockDeleteCallback: FileRepository.DeleteCallback

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        `when`(mockContext.applicationContext).thenReturn(mockApplication)
        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putLong(anyString(), anyLong())).thenReturn(mockEditor)

        fileRepository = FileRepository(mockContext)
    }

    @Test
    fun testGenerateUniqueFileName() {
        // 测试带扩展名的文件名
        val original1 = "photo.jpg"
        val result1 = fileRepository.generateUniqueFileName(original1)
        assertTrue(result1.startsWith("photo_"))
        assertTrue(result1.endsWith(".jpg"))
        assertNotEquals(original1, result1)

        // 测试不带扩展名的文件名
        val original2 = "document"
        val result2 = fileRepository.generateUniqueFileName(original2)
        assertTrue(result2.startsWith("document_"))
        assertTrue(result2.endsWith(".jpg"))

        // 测试空输入
        val result3 = fileRepository.generateUniqueFileName(null)
        assertNotNull(result3)
        assertTrue(result3.endsWith(".jpg"))
    }

//    @Test
//    public void testSyncLockManagement() {
//        ReentrantLock lock = new ReentrantLock(true);
//        fileRepository = new FileRepository(mockContext) {
//            @Override
//            protected void performIncrementalSync() {
//                assertTrue(lock.isLocked());
//            }
//        };
//
//        // 测试锁获取和释放
//        fileRepository.triggerIncrementalSync();
//    }
//
//    @Test
//    public void testDebounceLogic() {
//        AtomicBoolean syncCalled = new AtomicBoolean(false);
//        fileRepository = new FileRepository(mockContext) {
//            @Override
//            protected void performIncrementalSync() {
//                syncCalled.set(true);
//            }
//        };
//
//        // 第一次调用应该触发同步
//        fileRepository.triggerIncrementalSync();
//        assertTrue(syncCalled.get());
//
//        // 重置状态
//        syncCalled.set(false);
//
//        // 快速连续调用应该被防抖
//        fileRepository.triggerIncrementalSync();
//        fileRepository.triggerIncrementalSync();
//        assertFalse(syncCalled.get());
//    }

    @Test
    fun testGetLastSyncTime() {
        `when`(mockPrefs.getLong(eq("last_sync_time"), eq(0L))).thenReturn(123456789L)
        val result = fileRepository.getLastSyncTime()
        assertEquals(123456789L, result)
    }

    @Test
    fun testSaveLastSyncTime() {
        fileRepository.saveLastSyncTime(987654321L)
        verify(mockEditor).putLong("last_sync_time", 987654321L)
        verify(mockEditor).apply()
    }

    @Test
    fun testAlbumDirCaching() {
        val cache = HashMap<String, File>()
        fileRepository.setAlbumDirCache(cache)

        // 第一次获取应该创建新条目
        fileRepository.getAlbumDir("testAlbum")
        assertEquals(1, cache.size)

        // 第二次获取应该使用缓存
        fileRepository.getAlbumDir("testAlbum")
        assertEquals(1, cache.size)
    }

//    @Test
//    public void testUpdateLocalDatabase() {
//        // 创建测试数据
//        List<Photo> changedPhotos = new ArrayList<>();
//        changedPhotos.add(new Photo(1, 1, "type", "path1", null, null, null, 0, 0, null, null, null));
//        changedPhotos.add(new Photo(2, 1, "type", "path2", null, null, null, 0, 0, null, null, null));
//
//        List<String> deletedUris = Arrays.asList("deleted1", "deleted2");
//
//        // 调用方法
//        fileRepository.updateLocalDatabase(changedPhotos, deletedUris, 1);
//
//        // 验证回调和状态（实际实现中应有更多验证点）
//        assertNotNull(fileRepository);
//    }
}
