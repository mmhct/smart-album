package com.example.pa.ui.memory

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pa.R
import com.example.pa.data.MusicRepository
import com.example.pa.data.model.MusicItem
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Arrays
import java.util.Objects
import java.util.stream.Collectors

class CustomizeVideoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WIDTH = "EXTRA_WIDTH"
        const val EXTRA_HEIGHT = "EXTRA_HEIGHT"
        const val EXTRA_DURATION_MS = "EXTRA_DURATION_MS"
        const val EXTRA_TRANSITION_TYPE = "EXTRA_TRANSITION_TYPE"
        const val EXTRA_FRAME_RATE = "EXTRA_FRAME_RATE"
        const val EXTRA_MUSIC_URI = "EXTRA_MUSIC_URI"
        const val EXTRA_MUSIC_VOLUME = "EXTRA_MUSIC_VOLUME" // 新增 Key
    }

    private lateinit var layoutWidth: TextInputLayout
    private lateinit var layoutHeight: TextInputLayout
    private lateinit var layoutDuration: TextInputLayout
    private lateinit var editWidth: TextInputEditText
    private lateinit var editHeight: TextInputEditText
    private lateinit var editDuration: TextInputEditText
    private lateinit var dropdownTransition: AutoCompleteTextView
    private lateinit var dropdownFramerate: AutoCompleteTextView
    private lateinit var dropdownMusic: AutoCompleteTextView
    private lateinit var btnGenerate: Button
    private lateinit var btnCancel: Button

    private lateinit var musicItems: List<MusicItem>
    private lateinit var seekbarVolume: SeekBar
    private lateinit var textVolumeValue: TextView
    private var transitionMap: Map<String, TransitionType> = emptyMap() // 用于从显示名称映射回枚举

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customize_video)

        findViews()
        populateTransitionDropdown()
        populateFrameRateDropdown()
        populateMusicDropdown()
        setupListeners()
    }

    private fun findViews() {
        layoutWidth = findViewById(R.id.layout_width)
        editWidth = findViewById(R.id.edit_width)
        layoutHeight = findViewById(R.id.layout_height)
        editHeight = findViewById(R.id.edit_height)
        layoutDuration = findViewById(R.id.layout_duration)
        editDuration = findViewById(R.id.edit_duration)
        dropdownTransition = findViewById(R.id.dropdown_transition)
        dropdownFramerate = findViewById(R.id.dropdown_framerate)
        dropdownMusic = findViewById(R.id.dropdown_music)
        btnGenerate = findViewById(R.id.btn_generate)
        seekbarVolume = findViewById(R.id.seekbar_volume)
        textVolumeValue = findViewById(R.id.text_volume_value)
        btnGenerate = findViewById(R.id.btn_generate)
        btnCancel = findViewById(R.id.btn_cancel)
    }

    private fun getStringIdForTransition(type: TransitionType): Int {
        return when (type) {
            TransitionType.FADE -> R.string.transition_fade
            TransitionType.SLIDE_LEFT -> R.string.transition_slide_left
            TransitionType.SLIDE_RIGHT -> R.string.transition_slide_right
            TransitionType.SLIDE_UP -> R.string.transition_slide_up
            TransitionType.SLIDE_DOWN -> R.string.transition_slide_down
            TransitionType.WIPE_LEFT -> R.string.transition_wipe_left
            TransitionType.WIPE_RIGHT -> R.string.transition_wipe_right
            TransitionType.Distance -> R.string.transition_distance
            TransitionType.DISSOLVE -> R.string.transition_dissolve
            TransitionType.PIXELIZE -> R.string.transition_pixelize
            else -> R.string.transition_fade // Fallback
        }
    }

    private fun populateTransitionDropdown() {
        val types = TransitionType.values()
        // 创建一个 Map<String, TransitionType>
        transitionMap = types.associate { type ->
            getString(getStringIdForTransition(type)) to type
        }

        // 获取显示名称列表
        val transitionNames = ArrayList(transitionMap.keys)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            transitionNames
        )
        dropdownTransition.setAdapter(adapter)

        // 设置默认值 (例如 FADE)
        dropdownTransition.setText(getString(R.string.transition_fade), false)
    }

    private fun populateFrameRateDropdown() {
        val frameRates = arrayOf("30", "60", "90") // FFmpeg 可能不支持所有值，需确认
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            frameRates
        )
        dropdownFramerate.setAdapter(adapter)
        dropdownFramerate.setText("30", false) // 默认值
    }

    private fun populateMusicDropdown() {
        val repository = MusicRepository()
        musicItems = repository.getMusicList(this) // 使用 this 作为 Context

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            musicItems
        )
        dropdownMusic.setAdapter(adapter)
        // 设置默认值 (例如 "无音乐")
        if (musicItems.isNotEmpty()) {
            dropdownMusic.setText(musicItems[0].name, false)
        }
    }

    private fun setupListeners() {
        btnGenerate.setOnClickListener { generateVideo() }
        btnCancel.setOnClickListener {
            setResult(RESULT_CANCELED) // 设置结果为取消
            finish() // 关闭 Activity
        }

        seekbarVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                // 更新 TextView 显示百分比
                textVolumeValue.text = getString(R.string.text_volume_percentage, progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun validateInput(): Boolean {
        var isValid = true

        // 清除旧错误
        layoutWidth.error = null
        layoutHeight.error = null
        layoutDuration.error = null

        // 验证宽度
        val widthStr = editWidth.text.toString()
        var width = 0
        if (TextUtils.isEmpty(widthStr)) {
            layoutWidth.error = getString(R.string.error_must_be_number)
            isValid = false
        } else {
            try {
                width = widthStr.toInt()
                if (width < 360 || width > 1280 || (width % 2 == 1)) {
                    layoutWidth.error = getString(R.string.error_width_range)
                    isValid = false
                }
            } catch (e: NumberFormatException) {
                layoutWidth.error = getString(R.string.error_must_be_number)
                isValid = false
            }
        }

        // 验证高度
        val heightStr = editHeight.text.toString()
        var height = 0
        if (TextUtils.isEmpty(heightStr)) {
            layoutHeight.error = getString(R.string.error_must_be_number)
            isValid = false
        } else {
            try {
                height = heightStr.toInt()
                if (height < 360 || height > 1280 || (height % 2 == 1)) {
                    layoutHeight.error = getString(R.string.error_height_range)
                    isValid = false
                }
            } catch (e: NumberFormatException) {
                layoutHeight.error = getString(R.string.error_must_be_number)
                isValid = false
            }
        }

        // 验证时长
        val durationStr = editDuration.text.toString()
        var durationMs = 0
        if (TextUtils.isEmpty(durationStr)) {
            layoutDuration.error = getString(R.string.error_must_be_number)
            isValid = false
        } else {
            try {
                // 用户输入的是秒，我们转换为毫秒
                val durationSec = durationStr.toDouble()
                durationMs = (durationSec * 1000).toInt()
                if (durationMs < 2000 || durationMs > 10000) {
                    layoutDuration.error = getString(R.string.error_duration_range)
                    isValid = false
                }
            } catch (e: NumberFormatException) {
                layoutDuration.error = getString(R.string.error_must_be_number)
                isValid = false
            }
        }

        // 验证下拉菜单 (简单检查是否为空)
        if (TextUtils.isEmpty(dropdownTransition.text.toString())) {
            Toast.makeText(this, R.string.error_select_transition, Toast.LENGTH_SHORT).show()
            isValid = false
        }
        if (TextUtils.isEmpty(dropdownFramerate.text.toString())) {
            Toast.makeText(this, R.string.error_select_framerate, Toast.LENGTH_SHORT).show()
            isValid = false
        }
        if (TextUtils.isEmpty(dropdownMusic.text.toString())) {
            Toast.makeText(this, R.string.error_select_music, Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun generateVideo() {
        if (!validateInput()) {
            return // 输入不合法，不继续
        }

        // 获取值
        val width = editWidth.text.toString().toInt()
        val height = editHeight.text.toString().toInt()
        val durationMs = (editDuration.text.toString().toDouble() * 1000).toInt()
        val selectedTransitionName = dropdownTransition.text.toString()
        var transitionType = transitionMap[selectedTransitionName]
        transitionType = transitionType ?: TransitionType.FADE
        val frameRate = dropdownFramerate.text.toString().toInt()
        val musicVolume = seekbarVolume.progress / 100.0f // 转换为 0.0 - 1.0

        // 获取选择的音乐 Uri
        val selectedMusicName = dropdownMusic.text.toString()
        var musicUri: Uri? = null
        for (item in musicItems) {
            if (item.name == selectedMusicName) {
                musicUri = item.uri
                // **** 警告: 如果音乐 Uri 是 placeholder_uri_x，这里会传回这个无效 Uri ****
                // **** 你需要确保 MusicRepository 返回的是真实的 Uri 或 null ****
                break
            }
        }

        // 创建 Intent 并放入结果
        val resultIntent = Intent()
        resultIntent.putExtra(EXTRA_WIDTH, width)
        resultIntent.putExtra(EXTRA_HEIGHT, height)
        resultIntent.putExtra(EXTRA_DURATION_MS, durationMs)
        resultIntent.putExtra(EXTRA_TRANSITION_TYPE, transitionType.name) // 传递枚举名称
        resultIntent.putExtra(EXTRA_FRAME_RATE, frameRate)
        resultIntent.putExtra(EXTRA_MUSIC_VOLUME, musicVolume)
        if (musicUri != null) {
            resultIntent.putExtra(EXTRA_MUSIC_URI, musicUri.toString())
        }

        setResult(RESULT_OK, resultIntent)
        finish() // 关闭当前 Activity 并返回结果
    }
}
