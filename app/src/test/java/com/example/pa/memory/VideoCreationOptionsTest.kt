package com.example.pa.memory

import android.net.Uri
import com.example.pa.ui.memory.TransitionType
import com.example.pa.ui.memory.VideoCreationOptions
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import java.util.Arrays

class VideoCreationOptionsTest {

    private lateinit var mockImageUris: MutableList<Uri>
    private lateinit var testOutputFilePath: String

    @Before
    fun setUp() {
        mockImageUris = mutableListOf(mock(Uri::class.java), mock(Uri::class.java))
        testOutputFilePath = "/test/output/path/video.mp4"
    }

    // --- Builder Constructor Tests ---

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenImageUrisIsNull() {
        VideoCreationOptions.Builder(null, testOutputFilePath).build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenImageUrisIsEmpty() {
        VideoCreationOptions.Builder(ArrayList(), testOutputFilePath).build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenOutputFilePathIsNull() {
        VideoCreationOptions.Builder(mockImageUris, null).build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenOutputFilePathIsEmpty() {
        VideoCreationOptions.Builder(mockImageUris, "").build()
    }

    @Test
    fun builder_shouldSetRequiredFieldsAndDefaultOptionalFields() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath).build()

        assertEquals(mockImageUris, options.imageUris)
        assertEquals(testOutputFilePath, options.outputFilePath)

        // Check default values
        assertNull(options.musicUri)
        assertEquals(1.0f, options.musicVolume, 0.001f)
        assertEquals(TransitionType.FADE, options.transitionType)
        assertEquals(3000, options.imageDisplayDurationMs)
        assertEquals(1000, options.transitionDurationMs)
        assertEquals("1280x720", options.videoResolution)
        assertEquals(4000 * 1000, options.videoBitrate)
        assertEquals(128 * 1000, options.audioBitrate)
        assertEquals(25, options.frameRate)
    }

    // --- Setter Tests ---

    @Test
    fun builder_shouldSetMusicUri() {
        val mockMusicUri = mock(Uri::class.java)
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setMusicUri(mockMusicUri)
            .build()
        assertEquals(mockMusicUri, options.musicUri)
    }

    @Test
    fun builder_shouldSetMusicVolume() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setMusicVolume(0.75f)
            .build()
        assertEquals(0.75f, options.musicVolume, 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenMusicVolumeIsTooLow() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setMusicVolume(-0.1f)
            .build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenMusicVolumeIsTooHigh() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setMusicVolume(1.1f)
            .build()
    }

    @Test
    fun builder_shouldSetTransitionType() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setTransitionType(TransitionType.SLIDE_RIGHT)
            .build()
        assertEquals(TransitionType.SLIDE_RIGHT, options.transitionType)
    }

    @Test
    fun builder_shouldSetImageDisplayDurationMs() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setImageDisplayDurationMs(5000)
            .build()
        assertEquals(5000, options.imageDisplayDurationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenImageDisplayDurationMsIsZero() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setImageDisplayDurationMs(0)
            .build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenImageDisplayDurationMsIsNegative() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setImageDisplayDurationMs(-100)
            .build()
    }

    @Test
    fun builder_shouldSetTransitionDurationMs() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setTransitionDurationMs(1500)
            .build()
        assertEquals(1500, options.transitionDurationMs)
    }

    @Test
    fun builder_shouldAllowZeroTransitionDurationMs() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setTransitionDurationMs(0)
            .build()
        assertEquals(0, options.transitionDurationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenTransitionDurationMsIsNegative() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setTransitionDurationMs(-100)
            .build()
    }

    @Test
    fun builder_shouldSetVideoResolution() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setVideoResolution("1920x1080")
            .build()
        assertEquals("1920x1080", options.videoResolution)
    }

    @Test
    fun builder_shouldSetVideoBitrate() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setVideoBitrate(8000 * 1000)
            .build()
        assertEquals(8000 * 1000, options.videoBitrate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenVideoBitrateIsZero() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setVideoBitrate(0)
            .build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenVideoBitrateIsNegative() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setVideoBitrate(-1000)
            .build()
    }

    @Test
    fun builder_shouldSetAudioBitrate() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setAudioBitrate(256 * 1000)
            .build()
        assertEquals(256 * 1000, options.audioBitrate)
    }

    @Test
    fun builder_shouldAllowZeroAudioBitrate() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setAudioBitrate(0)
            .build()
        assertEquals(0, options.audioBitrate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenAudioBitrateIsNegative() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setAudioBitrate(-100)
            .build()
    }

    @Test
    fun builder_shouldSetFrameRate() {
        val options = VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setFrameRate(30)
            .build()
        assertEquals(30, options.frameRate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenFrameRateIsZero() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setFrameRate(0)
            .build()
    }

    @Test(expected = IllegalArgumentException::class)
    fun builder_shouldThrowException_whenFrameRateIsNegative() {
        VideoCreationOptions.Builder(mockImageUris, testOutputFilePath)
            .setFrameRate(-10)
            .build()
    }

    @Test
    fun builder_shouldCreateOptionsWithAllCustomValues() {
        val customMusicUri = mock(Uri::class.java)
        val customImageUris = listOf(mock(Uri::class.java))
        val customOutputFilePath = "/custom/path/video.mp4"

        val options = VideoCreationOptions.Builder(customImageUris, customOutputFilePath)
            .setMusicUri(customMusicUri)
            .setMusicVolume(0.8f)
            .setTransitionType(TransitionType.WIPE_LEFT)
            .setImageDisplayDurationMs(4000)
            .setTransitionDurationMs(800)
            .setVideoResolution("1024x768")
            .setVideoBitrate(6000 * 1000)
            .setAudioBitrate(160 * 1000)
            .setFrameRate(20)
            .build()

        assertEquals(customImageUris, options.imageUris)
        assertEquals(customOutputFilePath, options.outputFilePath)
        assertEquals(customMusicUri, options.musicUri)
        assertEquals(0.8f, options.musicVolume, 0.001f)
        assertEquals(TransitionType.WIPE_LEFT, options.transitionType)
        assertEquals(4000, options.imageDisplayDurationMs)
        assertEquals(800, options.transitionDurationMs)
        assertEquals("1024x768", options.videoResolution)
        assertEquals(6000 * 1000, options.videoBitrate)
        assertEquals(160 * 1000, options.audioBitrate)
        assertEquals(20, options.frameRate)
    }
}
