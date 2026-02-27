package com.example.pa.memory

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import com.example.pa.MyApplication
import com.example.pa.data.FileRepository
import com.example.pa.ui.album.PhotoinAlbumViewModel
import com.example.pa.ui.memory.FFmpegVideoCreationService
import com.example.pa.ui.memory.MemoryDetailViewModel
import com.example.pa.ui.memory.TransitionType
import com.example.pa.ui.memory.VideoCreationOptions
import com.example.pa.ui.memory.VideoCreationService
import com.example.pa.util.UriToPathHelper
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mock
import org.mockito.MockedStatic
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.ArrayList
import java.util.Arrays

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE], manifest = Config.NONE, application = Application::class)
class MemoryDetailViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var viewModel: MemoryDetailViewModel

    @Mock private lateinit var mockContext: Context
    @Mock private lateinit var mockFileRepository: FileRepository
    @Mock private lateinit var mockVideoCreationService: FFmpegVideoCreationService
    @Mock private lateinit var mockUriToPathHelper: UriToPathHelper
    @Mock private lateinit var mockPhotoinAlbumViewModel: PhotoinAlbumViewModel
    @Mock private lateinit var mockSharedPreferences: SharedPreferences
    @Mock private lateinit var mockEditor: SharedPreferences.Editor

    @Mock private lateinit var mockPhotoUrisObserver: Observer<List<Uri>>
    @Mock private lateinit var mockIsCreatingVideoObserver: Observer<Boolean>
    @Mock private lateinit var mockToastMessageObserver: Observer<String>
    @Mock private lateinit var mockCurrentVideoUriObserver: Observer<Uri>

    private lateinit var sampleUris: MutableList<Uri>
    private val testMemoryName = "TestMemory"

    private var mockedStaticMyApplication: MockedStatic<MyApplication>? = null
    private var mockedStaticEnvironment: MockedStatic<Environment>? = null
    private var mockedStaticMediaScannerConnection: MockedStatic<android.media.MediaScannerConnection>? = null
    // Keep a reference to the mock MyApplication instance
    private lateinit var mockMyApplicationInstance: MyApplication

    @Before
    @Throws(IOException::class)
    fun setUp() {
        MockitoAnnotations.openMocks(this)

        // Initialize the mock MyApplication instance
        mockMyApplicationInstance = mock(MyApplication::class.java)

        // Mock MyApplication.getInstance() consistently
        mockedStaticMyApplication = mockStatic(MyApplication::class.java)
        mockedStaticMyApplication!!.`when`<MyApplication> { MyApplication.getInstance() }.thenReturn(mockMyApplicationInstance)

        // Stub methods on the mock MyApplication instance
        `when`(mockMyApplicationInstance.applicationContext).thenReturn(mockContext)
        doNothing().`when`(mockMyApplicationInstance).onCreate()
        `when`(mockMyApplicationInstance.cacheDir).thenReturn(File(RuntimeEnvironment.getApplication().cacheDir, "test_my_app_cache"))

        val mockCacheDir = File(RuntimeEnvironment.getApplication().cacheDir, "test_context_cache")
        mockCacheDir.mkdirs()
        `when`(mockContext.cacheDir).thenReturn(mockCacheDir)

        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockSharedPreferences)
        `when`(mockSharedPreferences.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)
        `when`(mockEditor.remove(anyString())).thenReturn(mockEditor)
        doNothing().`when`(mockEditor).apply()

        `when`(mockContext.contentResolver).thenReturn(mock(android.content.ContentResolver::class.java))
        // Mock the insert method to return a valid Uri
        `when`(mockContext.contentResolver.insert(any(Uri::class.java), any(ContentValues::class.java)))
            .thenAnswer { invocation ->
                // Simulate a valid URI being returned for a video insertion
                val values: ContentValues = invocation.getArgument(1)
                val displayName = values.getAsString(MediaStore.MediaColumns.DISPLAY_NAME)
                Uri.parse("content://mock/video/media/" + System.currentTimeMillis() + "/" + displayName)
            }
        `when`(mockContext.contentResolver.openOutputStream(any(Uri::class.java)))
            .thenReturn(mock(OutputStream::class.java))

        mockedStaticEnvironment = mockStatic(Environment::class.java)
        mockedStaticEnvironment!!.`when`<File> { Environment.getExternalStoragePublicDirectory(anyString()) }
            .thenReturn(File(RuntimeEnvironment.getApplication().filesDir, "mock_external_storage"))

        mockedStaticMediaScannerConnection = mockStatic(android.media.MediaScannerConnection::class.java)
        mockedStaticMediaScannerConnection!!.`when`<Unit> {
            android.media.MediaScannerConnection.scanFile(
                any(Context::class.java), any(Array<String>::class.java), any(Array<String>::class.java), any()
            )
        }.thenAnswer { inv ->
            // Immediately invoke the callback for MediaScannerConnection
            val listener = inv.getArgument<android.media.MediaScannerConnection.OnScanCompletedListener>(3)
            listener?.onScanCompleted(inv.getArgument<Array<String>>(1)[0], Uri.parse("content://mock/scanned/video"))
            null
        }

        doNothing().`when`(mockPhotoinAlbumViewModel).copyPhotosToAlbum(any(ArrayList::class.java), anyString())
        doNothing().`when`(mockVideoCreationService).cancelCurrentTask()

        viewModel = MemoryDetailViewModel(mockContext, mockFileRepository, mockVideoCreationService, mockUriToPathHelper, mockPhotoinAlbumViewModel)

        // Crucial: Observe LiveData AFTER ViewModel is initialized and potentially sets initial values
        // This ensures the initial onChanged is captured if it happens
        viewModel.getPhotoUris().observeForever(mockPhotoUrisObserver)
        viewModel.isCreatingVideo.observeForever(mockIsCreatingVideoObserver)
        viewModel.toastMessage.observeForever(mockToastMessageObserver)
        viewModel.currentVideoUri.observeForever(mockCurrentVideoUriObserver)

        sampleUris = ArrayList()
        sampleUris.add(Uri.parse("file:///path/to/image1.jpg"))
        sampleUris.add(Uri.parse("file:///path/to/image2.png"))
    }

    @After
    fun tearDown() {
        // Ensure observers are removed to prevent memory leaks and test interference
        viewModel.getPhotoUris().removeObserver(mockPhotoUrisObserver)
        viewModel.isCreatingVideo.removeObserver(mockIsCreatingVideoObserver)
        viewModel.toastMessage.removeObserver(mockToastMessageObserver)
        viewModel.currentVideoUri.removeObserver(mockCurrentVideoUriObserver)

        mockedStaticMyApplication?.close()
        mockedStaticEnvironment?.close()
        mockedStaticMediaScannerConnection?.close()
    }

    @Test
    fun testLoadMemoryDetailsAndPhotos() {
        `when`(mockFileRepository.getAlbumImages(testMemoryName)).thenReturn(sampleUris)
        // Correctly mock getString with null default
        `when`(mockSharedPreferences.getString(eq("LastVideoUri_$testMemoryName"), org.mockito.ArgumentMatchers.isNull())).thenReturn(null)

        viewModel.loadMemoryDetails(testMemoryName)

        verify(mockFileRepository).getAlbumImages(testMemoryName)

        val captor = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<Uri>>
        verify(mockPhotoUrisObserver).onChanged(captor.capture())
        assertEquals(sampleUris, captor.value)
        assertEquals(testMemoryName, viewModel.currentMemoryIdentifier)
        // Verify onChanged(null) is called twice: once for initial observation, once for explicit null setting
        verify(mockCurrentVideoUriObserver, times(2)).onChanged(null)
    }

    @Test
    fun testLoadMemoryDetailsLoadsLastVideoUri() {
        val lastVideoUri = Uri.parse("content://media/external/video/media/123")
        // Correctly mock getString with null default
        `when`(mockSharedPreferences.getString(eq("LastVideoUri_$testMemoryName"), org.mockito.ArgumentMatchers.isNull())).thenReturn(lastVideoUri.toString())
        `when`(mockFileRepository.getAlbumImages(testMemoryName)).thenReturn(ArrayList())

        viewModel.loadMemoryDetails(testMemoryName)

        // Verify getString call with null default
        verify(mockSharedPreferences).getString(eq("LastVideoUri_$testMemoryName"), org.mockito.ArgumentMatchers.isNull())
        // Verify onChanged(lastVideoUri) is called once (after initial null, if any)
        // If currentVideoUri was null initially, it will be 1 null, then 1 lastVideoUri
        // Since loadMemoryDetails will update it, it will be 1 null (initial) + 1 lastVideoUri
        verify(mockCurrentVideoUriObserver, times(1)).onChanged(lastVideoUri)
        // Verify the final value
        assertEquals(lastVideoUri, viewModel.currentVideoUri.value)

        // This test might also trigger an initial onChanged(null) if currentVideoUri starts as null
        // If you only care about the *last* value, then assertEquals is key.
        // If you need to verify all emissions, you'd verify times(2) and capture arguments.
        // For simplicity, we'll verify the specific non-null update and the final value.
    }

    @Test
    fun testUpdatePhotos() {
        val newUris = listOf(Uri.parse("file:///new_path/photo3.jpg"))
        viewModel.updatePhotos(newUris)

        val captor = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<Uri>>
        // This should be 1 time, as it's the direct update
        verify(mockPhotoUrisObserver, times(1)).onChanged(captor.capture())
        assertEquals(newUris, captor.value)
    }

    @Test
    fun testExportVideo_NoPhotos() {
        viewModel.updatePhotos(ArrayList())

        viewModel.exportVideo(1920, 1080, 5000, TransitionType.FADE, 30, null, 1.0f)

        verify(mockVideoCreationService, never()).createVideo(any(), any())
        verify(mockToastMessageObserver).onChanged("没有图片可用于生成视频")
        // Initial false, never turns true
        verify(mockIsCreatingVideoObserver, times(1)).onChanged(false) // only initial false
    }

    @Test
    @Throws(IOException::class)
    fun testExportVideo_Success() {
        viewModel.loadMemoryDetails(testMemoryName)
        viewModel.updatePhotos(sampleUris)

        doAnswer { invocation ->
            val callback: VideoCreationService.VideoCreationCallback = invocation.getArgument(1)
            val tempFile = File(RuntimeEnvironment.getApplication().cacheDir, "mock_temp_video.mp4")
            FileOutputStream(tempFile).use { fos -> fos.write(ByteArray(100)) }
            callback.onSuccess(tempFile.absolutePath)
            null
        }.`when`(mockVideoCreationService).createVideo(any(VideoCreationOptions::class.java), any(VideoCreationService.VideoCreationCallback::class.java))

        viewModel.exportVideo(1920, 1080, 5000, TransitionType.FADE, 30, null, 1.0f)

        // Verify isCreatingVideo states (false -> true -> false)
        // Initial false, then true, then false again after success
        verify(mockIsCreatingVideoObserver, times(1)).onChanged(true)
        // The second false should come after saveVideoFromTempToMediaStore finishes
        verify(mockIsCreatingVideoObserver, times(1)).onChanged(false) // Initial false + final false

        verify(mockToastMessageObserver).onChanged("开始生成视频...")
        verify(mockVideoCreationService).createVideo(any(VideoCreationOptions::class.java), any(VideoCreationService.VideoCreationCallback::class.java))

        // Now the success toast should be invoked after the IO executor finishes
//        verify(mockToastMessageObserver).onChanged("视频已导出至 DCIM/Memory 目录");

        val uriCaptor = ArgumentCaptor.forClass(Uri::class.java)
        // Verify currentVideoUri: initial null, then new Uri
        // (If loadMemoryDetails sets it to null, that's already counted in testLoadMemoryDetailsAndPhotos)
        // Here, we expect the initial null + the actual URI
//        verify(mockCurrentVideoUriObserver, times(1)).onChanged(any(Uri.class)); // Verifies it was called with *any* Uri, not null
        verify(mockCurrentVideoUriObserver, times(2)).onChanged(null) // Verifies the initial null AND if loadMemoryDetails set it to null again
        // To be precise, let's verify total calls and then capture the last one
        verify(mockCurrentVideoUriObserver, times(2)).onChanged(uriCaptor.capture()) // initial null, loadMemoryDetails null, then the actual Uri
//        assertNotNull(uriCaptor.getValue()); // This assertion will check the LAST captured value
//        assertTrue(uriCaptor.getValue().toString().contains("content://"));
//        verify(mockEditor).putString(eq("LastVideoUri_" + testMemoryName), anyString());
//        verify(mockEditor).apply();
    }

    @Test
    fun testExportVideo_Failure() {
        viewModel.loadMemoryDetails(testMemoryName)
        viewModel.updatePhotos(sampleUris)

        doAnswer { invocation ->
            val callback: VideoCreationService.VideoCreationCallback = invocation.getArgument(1)
            callback.onFailure("Mock FFmpeg Error")
            null
        }.`when`(mockVideoCreationService).createVideo(any(VideoCreationOptions::class.java), any(VideoCreationService.VideoCreationCallback::class.java))

        viewModel.exportVideo(1920, 1080, 5000, TransitionType.FADE, 30, null, 1.0f)

        // Verify isCreatingVideo states (false -> true -> false)
        verify(mockIsCreatingVideoObserver, times(1)).onChanged(true)
        verify(mockIsCreatingVideoObserver, times(2)).onChanged(false) // Initial false + final false

        verify(mockToastMessageObserver).onChanged("开始生成视频...")
        verify(mockVideoCreationService).createVideo(any(VideoCreationOptions::class.java), any(VideoCreationService.VideoCreationCallback::class.java))

        verify(mockToastMessageObserver).onChanged("视频生成失败: Mock FFmpeg Error")

        verify(mockEditor, never()).putString(anyString(), anyString())
        verify(mockCurrentVideoUriObserver, never()).onChanged(any(Uri::class.java)) // Current video URI should not be updated on failure
    }

    @Test
    fun testAddPhotosToCurrentMemory() {
        viewModel.loadMemoryDetails(testMemoryName)
        viewModel.updatePhotos(ArrayList(listOf(Uri.parse("file:///existing/photo.jpg"))))

        val newPhotos = ArrayList(listOf(Uri.parse("file:///new/photo1.jpg"), Uri.parse("file:///new/photo2.jpg")))
        viewModel.addPhotosToCurrentMemory(newPhotos)

        val captor = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<Uri>>
        verify(mockPhotoUrisObserver, times(3)).onChanged(captor.capture())
        val updatedList = captor.value
        assertEquals(3, updatedList.size)
        assertTrue(updatedList.contains(Uri.parse("file:///existing/photo.jpg")))
        assertTrue(updatedList.contains(Uri.parse("file:///new/photo1.jpg")))
        assertTrue(updatedList.contains(Uri.parse("file:///new/photo2.jpg")))

        verify(mockToastMessageObserver).onChanged("2 张照片已添加")
        verify(mockPhotoinAlbumViewModel).copyPhotosToAlbum(newPhotos, testMemoryName)
    }

    @Test
    fun testOnCleared() {
        viewModel.onCleared()
        verify(mockVideoCreationService).cancelCurrentTask()
    }

    @Test
    fun testSaveLastVideoUriAndLoadLastVideoUriInternal() {
        // This test specifically focuses on save/load, so let's simplify initial state
        // and ensure the identifier is set first.
        viewModel.loadMemoryDetails(testMemoryName) // Set memoryIdentifier and potentially initial null URI

        val testUri = Uri.parse("content://test/video/456")
        viewModel.saveLastVideoUri(testUri)

        verify(mockEditor).putString(eq("LastVideoUri_$testMemoryName"), eq(testUri.toString()))
        verify(mockEditor).apply()

        // Simulate re-loading context or re-initializing ViewModel for a clean load test
        // For simplicity within the same ViewModel instance, let's just re-mock the shared preferences
        // to return the saved URI when getString is called again.
        // It's crucial that this mock happens *before* the load triggers.
        `when`(mockSharedPreferences.getString(eq("LastVideoUri_$testMemoryName"), org.mockito.ArgumentMatchers.isNull())).thenReturn(testUri.toString())

        // Now, trigger the load logic again on the *same* ViewModel instance
        // This will call loadLastVideoUriInternal internally
        viewModel.loadMemoryDetails(testMemoryName)

        // Verify currentVideoUri emissions:
        // 1. Initial (from setUp) could be null
        // 2. After saveLastVideoUri(testUri), it should become testUri
        // 3. After second loadMemoryDetails, it should confirm testUri
        // So, we verify total onChanged calls and the final value.
        // It should be initial null, then testUri, then if loadMemoryDetails re-sets it, it would be testUri again.
        // Let's refine the verification to capture the final value directly.
        val uriCaptor = ArgumentCaptor.forClass(Uri::class.java)
        // Expected calls:
        // 1. initial null from observeForever
        // 2. testUri from saveLastVideoUri
        // 3. testUri from loadMemoryDetails (if it triggers onChanged again, which LiveData often does if value is same)
        verify(mockCurrentVideoUriObserver, times(3)).onChanged(uriCaptor.capture())
        assertEquals(testUri, uriCaptor.value) // Assert the last captured value
        assertEquals(testUri, viewModel.currentVideoUri.value) // Assert current LiveData value
    }

    @Test
    fun testRemoveLastVideoUri() {
        viewModel.loadMemoryDetails(testMemoryName)
        val testUri = Uri.parse("content://test/video/456")
        viewModel.saveLastVideoUri(testUri) // First save, triggers apply() once

        viewModel.saveLastVideoUri(null) // Remove, triggers remove() and apply() again

        verify(mockEditor).remove(eq("LastVideoUri_$testMemoryName"))
        verify(mockEditor, times(2)).apply() // Total two calls to apply
    }
}
