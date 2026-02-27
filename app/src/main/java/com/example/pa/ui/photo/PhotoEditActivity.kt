package com.example.pa.ui.photo

import android.content.ContentResolver
import android.content.ContentValues
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import android.app.ProgressDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.pa.R
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

class PhotoEditActivity : AppCompatActivity() {
    private lateinit var editImageView: ImageView
    private lateinit var adjustmentLayout: LinearLayout
    private lateinit var adjustmentLabel: TextView
    private lateinit var adjustmentSeekBar: SeekBar
    private lateinit var btnRotate: Button
    private lateinit var btnBrightness: Button
    private lateinit var btnContrast: Button
    private lateinit var btnCancel: Button
    private lateinit var btnSave: Button
    private lateinit var btnUndo: Button
    private lateinit var btnRedo: Button

    //裁剪相关
    private lateinit var btnCrop: Button
    private lateinit var cropOverlay: FrameLayout
    private lateinit var cropView: CropView
    private lateinit var cropControlsLayout: LinearLayout
    private lateinit var btnCropCancel: Button
    private lateinit var btnCropApply: Button

    private var currentBitmap: Bitmap? = null //current photo after edit
    private var originalBitmap: Bitmap? = null //origin photo
    private var brightness = 0f
    private var contrast = 1f
    private var currentRotation = 0f

    // 用于存储编辑历史的数据结构
    private val editHistory = mutableListOf<EditState>()
    private var currentIndex = -1

    // 内部类用于存储每个编辑状态
    private class EditState(bitmap: Bitmap, val brightness: Float, val contrast: Float, val rotation: Float) {
        val bitmap: Bitmap = bitmap.copy(bitmap.config, true)
    }

    private lateinit var btnRemoveBg: Button

    companion object {
        private const val REMOVE_BG_API_KEY = "qoEzXEJ75R9se3ReMsenyWWo" // 请替换为您的API密钥
        private const val REMOVE_BG_API_URL = "https://api.remove.bg/v1.0/"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_edit)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        initViews()
        loadImage()
        setupListeners()

        // 初始设置ImageView预留空间
        adjustImageViewForRotation()
    }

    private fun initViews() {
        editImageView = findViewById(R.id.editImageView)
        btnRotate = findViewById(R.id.btnRotate)
        btnBrightness = findViewById(R.id.btnBrightness)
        btnContrast = findViewById(R.id.btnContrast)
        btnCancel = findViewById(R.id.btnCancel)
        btnSave = findViewById(R.id.btnSave)

        btnUndo = findViewById(R.id.btnUndo)
        btnRedo = findViewById(R.id.btnRedo)

        adjustmentLayout = findViewById(R.id.adjustmentLayout)
        adjustmentLabel = findViewById(R.id.adjustmentLabel)
        adjustmentSeekBar = findViewById(R.id.adjustmentSeekBar)

        btnCrop = findViewById(R.id.btnCrop) // 新增的裁剪按钮，需要在布局中添加
        cropOverlay = findViewById(R.id.cropOverlay)
        cropView = findViewById(R.id.cropView)
        cropControlsLayout = findViewById(R.id.cropControlsLayout)

        btnCropCancel = findViewById(R.id.btnCropCancel)
        btnCropApply = findViewById(R.id.btnCropApply)

        btnRemoveBg = findViewById(R.id.btnRemoveBg)
    }

    private fun loadImage() {
        // 从 Intent 获取 Uri 对象（键名统一为 "Uri"）
        val imageUri: Uri? = intent.getParcelableExtra("Uri")

        if (imageUri == null) {
            Toast.makeText(this, "图片地址无效", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        try {
            // 通过 ContentResolver 加载图片
            val resolver: ContentResolver = contentResolver
            val `is`: InputStream? = resolver.openInputStream(imageUri)

            // 保持原有解码逻辑
            originalBitmap = BitmapFactory.decodeStream(`is`)
            `is`?.close() // 确保关闭流

            if (originalBitmap == null) {
                Toast.makeText(this, "图片加载失败", Toast.LENGTH_SHORT).show()
                finish()
                return
            }

            currentBitmap = originalBitmap!!.copy(originalBitmap!!.config, true)  // 使用copy而不是直接赋值

            // 确保图像适应视图区域
            adjustImageViewForRotation()

            // 初始化编辑历史，保存初始状态
            addNewState()
            updateUndoRedoButtons()

        } catch (e: Exception) {
            Toast.makeText(this, "未知错误: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    //   /storage/emulated/0/DCIM/
    private fun setupListeners() {
        btnRotate.setOnClickListener {
            rotateImage()
            addNewState() // 添加新状态到历史记录
        }

        btnBrightness.setOnClickListener { setupAdjustment("Brightness") }
        btnContrast.setOnClickListener { setupAdjustment("Contrast") }

        btnCancel.setOnClickListener { finish() }
        btnSave.setOnClickListener { saveImage() }

        // 撤销按钮监听器
        btnUndo.setOnClickListener { undo() }

        // 重做按钮监听器
        btnRedo.setOnClickListener { redo() }

        // 裁剪按钮监听器
        btnCrop.setOnClickListener { showCropMode() }

        // 裁剪取消和应用按钮
        btnCropCancel.setOnClickListener { hideCropMode() }
        btnCropApply.setOnClickListener {
            applyCrop()
            hideCropMode()
            addNewState() // 将裁剪操作添加到历史记录
        }

        adjustmentSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (adjustmentLabel.text.toString().contains("Brightness")) {
                    brightness = (progress - 100) / 100f * 255
                } else if (adjustmentLabel.text.toString().contains("Contrast")) {
                    contrast = progress / 100f
                }
                applyImageAdjustments()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {}

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                addNewState()
//              adjustmentLayout.setVisibility(View.GONE); // 隐藏调整布局
            }
        })

        btnRemoveBg.setOnClickListener { removeBackground() }
    }

    private fun render() {
        if (originalBitmap == null) return

        /* ① 先做旋转 */
        val matrix = Matrix()
        matrix.postRotate(currentRotation)
        val rotated = Bitmap.createBitmap(
            originalBitmap!!, 0, 0,
            originalBitmap!!.width, originalBitmap!!.height,
            matrix, true
        )

        /* ② 再做亮度/对比度 */
        val cm = ColorMatrix()
        // 对比度
        val scale = contrast
        val translate = (-.5f * scale + .5f) * 255f
        cm.set(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        // 亮度
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, brightness,
                    0f, 1f, 0f, 0f, brightness,
                    0f, 0f, 1f, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )

        val paint = Paint()
        paint.colorFilter = ColorMatrixColorFilter(cm)

        val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(rotated, 0f, 0f, paint)

        if (currentBitmap !== originalBitmap && currentBitmap != null) {
            currentBitmap!!.recycle()
        }
        currentBitmap = out

        // 确保图像适应视图区域，不遮挡顶部和底部的控件
        adjustImageViewForRotation()
    }

    /**
     * 根据图像旋转调整ImageView的显示方式，确保不会遮挡顶部和底部控件
     */
    private fun adjustImageViewForRotation() {
        if (currentBitmap == null) return

        // 设置适当的ScaleType以确保图像完全可见
        editImageView.scaleType = ImageView.ScaleType.FIT_CENTER

        // 计算基础的顶部和底部控制区域预留空间
        var topReservedSpace = 180 // 基础顶部控件的预留空间(像素)
        val bottomReservedSpace = 200 // 基础底部控件的高度(像素)

        // 根据图片比例动态调整padding
        var imageRatio = currentBitmap!!.width.toFloat() / currentBitmap!!.height
        if (currentRotation == 90f || currentRotation == 270f) {
            // 旋转后宽高对调
            imageRatio = 1.0f / imageRatio
        }

        // 对于特别宽的图片旋转后需要更多顶部空间
        topReservedSpace = when {
            (currentRotation == 90f || currentRotation == 270f) && imageRatio > 1.5f ->
                maxOf(topReservedSpace, 220)
            imageRatio > 2.0f ->
                // 对于超宽图片可能需要更多空间
                maxOf(topReservedSpace, 250)
            else ->
                // 正常图片使用标准值
                180
        }

        // 设置ImageView的padding以保留空间
        editImageView.setPadding(0, topReservedSpace, 0, bottomReservedSpace)

        // 显示图像
        editImageView.setImageBitmap(currentBitmap)
    }

    private fun rotateImage() {
        currentRotation = (currentRotation + 90) % 360
        render()

        // 将旋转后的状态添加到历史记录
        addNewState()
    }

    private fun applyImageAdjustments() {
        render()
    }

    private fun setupAdjustment(type: String) {
        adjustmentLabel.text = "$type Adjustment"
        adjustmentLayout.visibility = View.VISIBLE
        // 不重置进度条，保持当前值
        if (type == "Brightness") {
            adjustmentSeekBar.progress = (brightness / 255f * 100f + 100).toInt()
        } else if (type == "Contrast") {
            adjustmentSeekBar.progress = (contrast * 100f).toInt()
        }
    }

    /**
     * 撤销与重做，状态管理
     */
    //将当前状态添加到历史记录中
    private fun addNewState() {
        // 移除当前索引之后的所有历史记录
        while (editHistory.size > currentIndex + 1) {
            editHistory.removeAt(editHistory.size - 1)
        }

        // 添加新状态
        val newState = EditState(currentBitmap!!, brightness, contrast, currentRotation)
        editHistory.add(newState)
        currentIndex = editHistory.size - 1

        // 更新撤销/重做按钮状态
        updateUndoRedoButtons()
    }

    /**
     * 撤销操作
     */
    private fun undo() {
        if (currentIndex > 0) {
            currentIndex--
            restoreState(editHistory[currentIndex])
            updateUndoRedoButtons()
        }
    }

    /**
     * 重做操作
     */
    private fun redo() {
        if (currentIndex < editHistory.size - 1) {
            currentIndex++
            restoreState(editHistory[currentIndex])
            updateUndoRedoButtons()
        }
    }

    /**
     * 恢复到指定的编辑状态
     */
    private fun restoreState(state: EditState) {
        brightness = state.brightness
        contrast = state.contrast
        currentRotation = state.rotation

        // 直接使用保存的位图，不需要重新渲染
        currentBitmap = state.bitmap.copy(state.bitmap.config, true)
        editImageView.setImageBitmap(currentBitmap)
    }

    /**
     * 更新撤销/重做按钮的可用状态，调整透明度
     */
    private fun updateUndoRedoButtons() {
        btnUndo.isEnabled = currentIndex > 0
        btnUndo.alpha = if (currentIndex > 0) 1.0f else 0.3f

        btnRedo.isEnabled = currentIndex < editHistory.size - 1
        btnRedo.alpha = if (currentIndex < editHistory.size - 1) 1.0f else 0.3f
    }

    /**
     * 计算ImageView中图像的实际显示区域
     * @param imageView 图像视图
     * @return float[4] 数组，包含 {offsetX, offsetY, displayWidth, displayHeight}
     */
    private fun getImageDisplayInfo(imageView: ImageView): FloatArray {
        if (imageView.drawable == null) {
            return floatArrayOf(0f, 0f, 0f, 0f)
        }

        // 获取图像实际尺寸（考虑旋转）
        val imageWidth = currentBitmap!!.width
        val imageHeight = currentBitmap!!.height

        // 对于旋转后的图像，需要调整宽高
        val effectiveImageWidth = if (currentRotation == 90f || currentRotation == 270f) imageHeight else imageWidth
        val effectiveImageHeight = if (currentRotation == 90f || currentRotation == 270f) imageWidth else imageHeight

        // 获取ImageView尺寸（需要考虑内边距）
        val paddingLeft = imageView.paddingLeft
        val paddingTop = imageView.paddingTop
        val paddingRight = imageView.paddingRight
        val paddingBottom = imageView.paddingBottom

        // 计算内容区域的尺寸（减去padding）
        val contentWidth = imageView.width - paddingLeft - paddingRight
        val contentHeight = imageView.height - paddingTop - paddingBottom

        // 计算图像在视图中的缩放比例
        val scaleX = contentWidth.toFloat() / effectiveImageWidth
        val scaleY = contentHeight.toFloat() / effectiveImageHeight

        // 使用FIT_CENTER类似的计算
        val scale = minOf(scaleX, scaleY)

        // 计算缩放后图像大小
        val displayWidth = effectiveImageWidth * scale
        val displayHeight = effectiveImageHeight * scale

        // 计算居中偏移，需要考虑ImageView的padding和内容居中
        val offsetX = paddingLeft + (contentWidth - displayWidth) / 2f
        val offsetY = paddingTop + (contentHeight - displayHeight) / 2f

        // 添加日志输出用于调试
        Log.d("PhotoEditActivity", "ImageInfo: content=($contentWidth,$contentHeight), image=($imageWidth,$imageHeight), effective=($effectiveImageWidth,$effectiveImageHeight), scaled=($displayWidth,$displayHeight), offset=($offsetX,$offsetY)")

        return floatArrayOf(offsetX, offsetY, displayWidth, displayHeight)
    }

    /**
     * 显示裁剪界面
     */
    private fun showCropMode() {
        if (currentBitmap == null) {
            Toast.makeText(this, "当前图像不可用", Toast.LENGTH_SHORT).show()
            return
        }

        // 隐藏其他调整界面
        adjustmentLayout.visibility = View.GONE

        // 移除所有padding，让图像完全显示
        editImageView.setPadding(0, 0, 0, 0)
        editImageView.scaleType = ImageView.ScaleType.FIT_CENTER

        // 重新设置图像，应用新的scale type和padding
        editImageView.setImageBitmap(currentBitmap)

        try {
            // 获取ImageView的位置信息
            val imageViewLocation = IntArray(2)
            editImageView.getLocationOnScreen(imageViewLocation)

            Log.d("PhotoEdit", "ImageView位置: (${imageViewLocation[0]},${imageViewLocation[1]}), 大小: ${editImageView.width}x${editImageView.height}")

            // 直接使用图像原始尺寸初始化裁剪视图
            cropView.setImageDimensions(currentBitmap!!.width, currentBitmap!!.height)

            // 显示裁剪界面
            cropOverlay.visibility = View.VISIBLE
            cropControlsLayout.visibility = View.VISIBLE

            // 使用用户可视化的方法快速修复
            // 添加一个小延迟，确保UI更新完成后重新调整裁剪视图位置
            cropView.postDelayed({
                // 获取图像在ImageView中的实际显示位置和大小
                val imageRatio = currentBitmap!!.width.toFloat() / currentBitmap!!.height
                val viewWidth = editImageView.width
                val viewHeight = editImageView.height
                val displayWidth: Int
                val displayHeight: Int
                var topOffset = 0

                if (imageRatio > viewWidth.toFloat() / viewHeight) {
                    // 图像按宽度缩放
                    displayWidth = viewWidth
                    displayHeight = (viewWidth / imageRatio).toInt()
                    topOffset = (viewHeight - displayHeight) / 2
                } else {
                    // 图像按高度缩放
                    displayHeight = viewHeight
                    displayWidth = (viewHeight * imageRatio).toInt()
                }

                // 手动调整裁剪框位置以匹配图像
                // 向上移动裁剪框，使其更接近图像中心
                val adjustedTopOffset = maxOf(0, topOffset - 200)
                cropView.setImageDisplayManual(0, adjustedTopOffset, displayWidth, displayHeight)

                Log.d("PhotoEdit", "裁剪框手动调整: offset=(0,$adjustedTopOffset), size=${displayWidth}x${displayHeight}")
            }, 100)

        } catch (e: Exception) {
            Log.e("PhotoEdit", "初始化裁剪区域失败", e)
            Toast.makeText(this, "初始化裁剪失败", Toast.LENGTH_SHORT).show()
            hideCropMode()
        }
    }

    /**
     * 隐藏裁剪模式
     */
    private fun hideCropMode() {
        // 隐藏裁剪相关UI
        cropOverlay.visibility = View.GONE
        cropControlsLayout.visibility = View.GONE

        // 恢复正常的图像显示和padding
        adjustImageViewForRotation()
    }

    // 应用裁剪
    private fun applyCrop() {
        try {
            if (currentBitmap == null) {
                Toast.makeText(this, "图像或裁剪视图不可用", Toast.LENGTH_SHORT).show()
                return
            }

            // 获取裁剪区域
            val cropRect: RectF = cropView.getCropRect()

            // 创建裁剪后的位图
            val x = maxOf(0, cropRect.left.toInt())
            val y = maxOf(0, cropRect.top.toInt())
            val width = minOf(currentBitmap!!.width - x, cropRect.width().toInt())
            val height = minOf(currentBitmap!!.height - y, cropRect.height().toInt())

            // 检查裁剪区域是否有效
            if (width <= 0 || height <= 0 || x >= currentBitmap!!.width || y >= currentBitmap!!.height) {
                Toast.makeText(this, "无效的裁剪区域", Toast.LENGTH_SHORT).show()
                return
            }

            // 记录裁剪参数以便调试
            Log.d("PhotoEdit", "应用裁剪: x=$x, y=$y, width=$width, height=$height, 原图尺寸=${currentBitmap!!.width}x${currentBitmap!!.height}")

            // 应用裁剪
            val croppedBitmap = Bitmap.createBitmap(currentBitmap!!, x, y, width, height)

            // 更新当前位图和视图
            if (currentBitmap !== originalBitmap) {
                currentBitmap!!.recycle() // 回收旧位图
            }
            currentBitmap = croppedBitmap

            // 确保图像适应视图区域
            editImageView.setImageBitmap(currentBitmap)

            // 注意：裁剪会改变图像尺寸，需要更新原始位图以使其他效果基于新尺寸
            originalBitmap = currentBitmap!!.copy(currentBitmap!!.config, true)

            // 重置亮度、对比度等设置，因为这些效果将应用于裁剪后的图像
            brightness = 0f
            contrast = 1f
            currentRotation = 0f

            // 确保调整视图区域
            adjustImageViewForRotation()

            // 添加新状态到历史记录
            addNewState()

            Toast.makeText(this, "裁剪成功", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("PhotoEdit", "裁剪失败", e)
            Toast.makeText(this, "裁剪失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 保存当前图像到本地
     */
    private fun saveImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "没有可保存的图像", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            // 获取原始图片Uri（使用Parcelable获取）
            val originalUri: Uri = intent.getParcelableExtra("Uri") ?: throw IOException("原始图片Uri为空")

            // 获取原始文件信息
            val mimeType = contentResolver.getType(originalUri)
            val fileExtension = getFileExtension(mimeType) // 根据MIME类型获取扩展名
            val originalName = getOriginalFileName(originalUri) // 获取原始文件名（不带扩展名）

            // 生成新文件名（原始文件名_edited）
            val displayName = "${originalName}_edited$fileExtension"
            val relativePath = "${Environment.DIRECTORY_DCIM}/Edits"

            // 创建媒体库记录
            val values = ContentValues()
            values.put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            values.put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            values.put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)

            // Android 10+ 需要临时文件标记
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            // 插入新记录并获取Uri
            val newUri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw IOException("创建媒体库记录失败")

            // 写入图片数据
            contentResolver.openOutputStream(newUri).use { os ->
                val format = getCompressFormat(mimeType)
                if (!currentBitmap!!.compress(format, 95, os)) {
                    throw IOException("图片压缩失败")
                }
            }

            // 更新媒体库状态（Android 10+）
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(newUri, values, null, null)
            } else {
                // 触发媒体库扫描（Android 9及以下）
                MediaScannerConnection.scanFile(
                    this,
                    arrayOf(getPathFromUri(newUri)),
                    arrayOf(mimeType),
                    null
                )
            }

            Toast.makeText(this, "已保存至相册/Edits目录", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "保存失败：${e.message}", Toast.LENGTH_LONG).show()
            Log.e("PhotoEdit", "保存错误", e)
        }
    }

    private fun removeBackground() {
        if (currentBitmap == null) {
            Toast.makeText(this, "没有可处理的图片", Toast.LENGTH_SHORT).show()
            return
        }

        // 显示加载对话框
        val progressDialog = ProgressDialog(this)
        progressDialog.setMessage("正在移除背景...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        // 将Bitmap转换为字节数组
        val stream = ByteArrayOutputStream()
        currentBitmap!!.compress(Bitmap.CompressFormat.JPEG, 100, stream)
        val imageBytes = stream.toByteArray()

        // 创建Retrofit实例
        val retrofit = Retrofit.Builder()
            .baseUrl(REMOVE_BG_API_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(RemoveBgService::class.java)

        // 创建请求体
        val requestFile = RequestBody.create(MediaType.parse("image/jpeg"), imageBytes)
        val body = MultipartBody.Part.createFormData("image_file", "image.jpg", requestFile)

        // 发送请求
        val call = service.removeBackground(REMOVE_BG_API_KEY, body)
        call.enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                progressDialog.dismiss()
                if (response.isSuccessful && response.body() != null) {
                    try {
                        // 将响应转换为Bitmap
                        val responseBytes = response.body()!!.bytes()
                        val resultBitmap = BitmapFactory.decodeByteArray(responseBytes, 0, responseBytes.size)

                        // 更新UI
                        currentBitmap = resultBitmap
                        editImageView.setImageBitmap(currentBitmap)

                        // 添加到历史记录
                        addNewState()

                        Toast.makeText(this@PhotoEditActivity, "背景移除成功", Toast.LENGTH_SHORT).show()
                    } catch (e: IOException) {
                        Toast.makeText(this@PhotoEditActivity, "处理图片失败: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@PhotoEditActivity, "移除背景失败: ${response.message()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                progressDialog.dismiss()
                Toast.makeText(this@PhotoEditActivity, "网络请求失败: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        // 清理位图资源
        clearBitmaps()
    }

    /**
     * 释放所有位图资源
     */
    private fun clearBitmaps() {
        for (state in editHistory) {
            if (!state.bitmap.isRecycled) {
                state.bitmap.recycle()
            }
        }
        editHistory.clear()

        if (originalBitmap != null && !originalBitmap!!.isRecycled) {
            originalBitmap!!.recycle()
        }

        if (currentBitmap != null && !currentBitmap!!.isRecycled) {
            currentBitmap!!.recycle()
        }
    }

    // 辅助方法：根据MIME类型获取文件扩展名
    private fun getFileExtension(mimeType: String?): String {
        return when (mimeType) {
            "image/png" -> ".png"
            "image/jpeg" -> ".jpg"
            else -> ".jpg" // 默认保存为jpg
        }
    }

    // 辅助方法：获取原始文件名（不带扩展名）
    private fun getOriginalFileName(uri: Uri): String {
        var fileName = ""
        val cursor: Cursor? = contentResolver.query(
            uri,
            arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
            null, null, null
        )

        if (cursor != null && cursor.moveToFirst()) {
            fileName = cursor.getString(0)
            // 去除扩展名
            val dotIndex = fileName.lastIndexOf(".")
            if (dotIndex > 0) {
                fileName = fileName.substring(0, dotIndex)
            }
            cursor.close()
        }
        return if (fileName.isEmpty()) "image" else fileName
    }

    // 辅助方法：获取压缩格式
    private fun getCompressFormat(mimeType: String?): Bitmap.CompressFormat {
        return if (mimeType == "image/png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
    }

    // 辅助方法：从Uri获取实际路径（仅用于Android 9及以下）
    private fun getPathFromUri(uri: Uri?): String? {
        if (uri == null) return null
        if (ContentResolver.SCHEME_FILE == uri.scheme) {
            return uri.path
        }

        val projection = arrayOf(MediaStore.Images.Media.DATA)
        contentResolver.query(uri, projection, null, null, null).use { cursor ->
            if (cursor != null && cursor.moveToFirst()) {
                val columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                return cursor.getString(columnIndex)
            }
        }
        return null
    }
}

// Remove.bg API接口定义
interface RemoveBgService {
    @Multipart
    @POST("removebg")
    fun removeBackground(
        @Header("X-Api-Key") apiKey: String,
        @Part image: MultipartBody.Part
    ): Call<ResponseBody>
}
