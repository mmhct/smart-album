package com.example.pa.ui.photo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class CropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var cropRect = RectF()
    private val borderPaint: Paint
    private val dimPaint: Paint
    private val handlePaint: Paint

    private var touchStartX = 0f
    private var touchStartY = 0f
    private var isMoving = false
    private var touchHandle = -1 // -1表示没有，0-7表示8个控制点

    private val HANDLE_SIZE = 40f

    // 图像的实际尺寸
    private var imageWidth = 0
    private var imageHeight = 0

    // 比例控制
    private var aspectRatio = 0f // 0表示自由比例

    // 图像在视图中的实际显示区域
    private var displayOffsetX = 0f
    private var displayOffsetY = 0f
    private var displayWidth = 0f
    private var displayHeight = 0f

    // 添加视图尺寸和偏移量属性
    private var viewScale = 1.0f
    private var offsetX = 0f
    private var offsetY = 0f

    // 标记是否已初始化裁剪区域
    private var initialized = false

    init {
        borderPaint = Paint().apply {
            color = Color.WHITE
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }

        handlePaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        dimPaint = Paint().apply {
            color = Color.parseColor("#80000000") // 半透明黑色
            style = Paint.Style.FILL
        }
    }

    /**
     * 设置图像显示信息
     * @param origWidth 原始图像宽度
     * @param origHeight 原始图像高度
     * @param dispOffsetX 图像显示偏移X
     * @param dispOffsetY 图像显示偏移Y
     * @param dispWidth 图像显示宽度
     * @param dispHeight 图像显示高度
     */
    fun setImageDisplay(
        origWidth: Int, origHeight: Int,
        dispOffsetX: Float, dispOffsetY: Float,
        dispWidth: Float, dispHeight: Float
    ) {
        this.imageWidth = origWidth
        this.imageHeight = origHeight
        this.displayOffsetX = dispOffsetX
        this.displayOffsetY = dispOffsetY
        this.displayWidth = dispWidth
        this.displayHeight = dispHeight

        // 计算视图到原图的缩放比例
        this.viewScale = dispWidth / origWidth

        // 使用实际图像显示区域设置裁剪框
        cropRect.set(
            displayOffsetX,
            displayOffsetY,
            displayOffsetX + displayWidth,
            displayOffsetY + displayHeight
        )

        // 添加日志输出帮助调试
        Log.d("CropView", "setImageDisplay: offset=($dispOffsetX,$dispOffsetY), size=($dispWidth,$dispHeight), scale=$viewScale")
        Log.d("CropView", "cropRect: (${cropRect.left},${cropRect.top},${cropRect.right},${cropRect.bottom})")

        // 确保使用自由比例模式 (0)
        this.aspectRatio = 0f

        initialized = true
        invalidate()
    }

    // 原有setImageDimensions方法保留，但现在优先使用新方法
    fun setImageDimensions(width: Int, height: Int) {
        this.imageWidth = width
        this.imageHeight = height

        // 保存原始图像尺寸
        Log.d("CropView", "setImageDimensions: width=$width, height=$height")

        // 等待视图测量完成后再初始化裁剪框
        post {
            // 计算图片在视图中的实际显示比例和位置
            calculateImageLayout()

            // 初始化裁剪框，设置为图像实际显示区域的95%，确保覆盖大部分图像区域
            val cropWidth = displayWidth * 0.95f
            val cropHeight = displayHeight * 0.95f

            // 计算裁剪框的中心点位置，确保在图像中心
            val centerX = displayOffsetX + displayWidth / 2
            val centerY = displayOffsetY + displayHeight / 2

            // 设置裁剪矩形，确保对齐到显示的图像
            cropRect.set(
                centerX - cropWidth / 2,
                centerY - cropHeight / 2,
                centerX + cropWidth / 2,
                centerY + cropHeight / 2
            )

            Log.d("CropView", "初始化裁剪框:")
            Log.d("CropView", "  - 显示区: x=$displayOffsetX, y=$displayOffsetY, w=$displayWidth, h=$displayHeight")
            Log.d("CropView", "  - 中心点: ($centerX, $centerY)")
            Log.d("CropView", "  - 裁剪框: (${cropRect.left}, ${cropRect.top}, ${cropRect.right}, ${cropRect.bottom})")

            // 设置自由比例模式
            aspectRatio = 0f

            initialized = true
            invalidate()
        }
    }

    // 计算图片在视图中的实际布局
    private fun calculateImageLayout() {
        if (width <= 0 || height <= 0 || imageWidth <= 0 || imageHeight <= 0) {
            Log.e("CropView", "calculateImageLayout: 无效尺寸")
            return
        }

        try {
            // 获取视图属性
            val viewWidth = width
            val viewHeight = height

            // 计算图像大小调整以适应视图
            val scaleX = viewWidth.toFloat() / imageWidth
            val scaleY = viewHeight.toFloat() / imageHeight
            viewScale = min(scaleX, scaleY)  // 保持宽高比

            // 计算图像实际显示尺寸
            displayWidth = imageWidth * viewScale
            displayHeight = imageHeight * viewScale

            // 图像会居中显示，计算居中显示的偏移量
            displayOffsetX = (viewWidth - displayWidth) / 2
            displayOffsetY = (viewHeight - displayHeight) / 2

            // 更新便于引用的变量
            offsetX = displayOffsetX
            offsetY = displayOffsetY

            Log.d("CropView", "视图布局计算:")
            Log.d("CropView", "  - 视图尺寸: $viewWidth x $viewHeight")
            Log.d("CropView", "  - 图像原始尺寸: $imageWidth x $imageHeight")
            Log.d("CropView", "  - 计算比例: $viewScale")
            Log.d("CropView", "  - 图像显示尺寸: $displayWidth x $displayHeight")
            Log.d("CropView", "  - 图像偏移: ($displayOffsetX, $displayOffsetY)")
        } catch (e: Exception) {
            Log.e("CropView", "计算布局错误", e)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!initialized && imageWidth > 0 && imageHeight > 0) {
            // 视图大小变化时重新计算裁剪框
            calculateImageLayout()
            cropRect.set(
                offsetX, offsetY,
                offsetX + imageWidth * viewScale,
                offsetY + imageHeight * viewScale
            )
        }
    }

    fun setAspectRatio(ratio: Float) {
        this.aspectRatio = ratio
        if (ratio > 0 && !cropRect.isEmpty) {
            // 调整当前裁剪框以匹配新比例
            val width = cropRect.width()
            val newHeight = width / ratio

            // 保持中心点不变
            val centerY = cropRect.centerY()
            cropRect.top = centerY - newHeight / 2
            cropRect.bottom = centerY + newHeight / 2

            // 确保不超出边界
            constrainRect()
            invalidate()
        }
    }

    // 转换视图坐标为图像坐标
    fun getCropRect(): RectF {
        if (!initialized || viewScale <= 0) {
            Log.e("CropView", "getCropRect: 视图未初始化或缩放比例无效")
            return RectF(0f, 0f, imageWidth.toFloat(), imageHeight.toFloat())
        }

        val imageRect = RectF()

        // 计算相对于显示区域的偏移
        val relLeft = cropRect.left - displayOffsetX
        val relTop = cropRect.top - displayOffsetY
        val relRight = cropRect.right - displayOffsetX
        val relBottom = cropRect.bottom - displayOffsetY

        // 转换为原始图像坐标
        imageRect.left = relLeft / viewScale
        imageRect.top = relTop / viewScale
        imageRect.right = relRight / viewScale
        imageRect.bottom = relBottom / viewScale

        // 确保坐标在图像范围内
        imageRect.left = max(0f, min(imageRect.left, imageWidth.toFloat()))
        imageRect.top = max(0f, min(imageRect.top, imageHeight.toFloat()))
        imageRect.right = max(0f, min(imageRect.right, imageWidth.toFloat()))
        imageRect.bottom = max(0f, min(imageRect.bottom, imageHeight.toFloat()))

        // 记录日志以便调试
        Log.d("CropView", "转换裁剪框坐标:")
        Log.d("CropView", "  - 视图裁剪框: (${cropRect.left}, ${cropRect.top}, ${cropRect.right}, ${cropRect.bottom})")
        Log.d("CropView", "  - 图像偏移: ($displayOffsetX, $displayOffsetY)")
        Log.d("CropView", "  - 相对位置: ($relLeft, $relTop, $relRight, $relBottom)")
        Log.d("CropView", "  - 转换后图像裁剪区: (${imageRect.left}, ${imageRect.top}, ${imageRect.right}, ${imageRect.bottom})")

        return imageRect
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (!initialized) {
            return
        }

        // 输出绘制前的关键信息
        Log.d("CropView", "绘制: 视图尺寸=${width}x${height}, 裁剪框=(${cropRect.left},${cropRect.top},${cropRect.right},${cropRect.bottom})")

        // 绘制四周暗色区域
        canvas.drawRect(0f, 0f, width.toFloat(), cropRect.top, dimPaint)
        canvas.drawRect(0f, cropRect.top, cropRect.left, cropRect.bottom, dimPaint)
        canvas.drawRect(cropRect.right, cropRect.top, width.toFloat(), cropRect.bottom, dimPaint)
        canvas.drawRect(0f, cropRect.bottom, width.toFloat(), height.toFloat(), dimPaint)

        // 绘制裁剪框边界
        canvas.drawRect(cropRect, borderPaint)

        // 绘制四角控制点
        drawHandle(canvas, cropRect.left, cropRect.top, 0)
        drawHandle(canvas, cropRect.right, cropRect.top, 1)
        drawHandle(canvas, cropRect.right, cropRect.bottom, 2)
        drawHandle(canvas, cropRect.left, cropRect.bottom, 3)

        // 绘制中间控制点
        drawHandle(canvas, cropRect.centerX(), cropRect.top, 4)
        drawHandle(canvas, cropRect.right, cropRect.centerY(), 5)
        drawHandle(canvas, cropRect.centerX(), cropRect.bottom, 6)
        drawHandle(canvas, cropRect.left, cropRect.centerY(), 7)
    }

    private fun drawHandle(canvas: Canvas, x: Float, y: Float, handleId: Int) {
        canvas.drawCircle(x, y, HANDLE_SIZE / 2, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        // 确保触摸事件可以被处理，即使在裁剪框外部
        try {
            parent.requestDisallowInterceptTouchEvent(true)

            val x = event.x
            val y = event.y

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    touchStartX = x
                    touchStartY = y

                    // 检测是否触摸到控制点
                    touchHandle = getTouchedHandle(x, y)
                    if (touchHandle >= 0) {
                        return true
                    }

                    // 检测是否在裁剪框内部
                    if (cropRect.contains(x, y)) {
                        isMoving = true
                        return true
                    }
                    // 即使点击在裁剪框外部，仍然返回true以便我们能处理后续事件
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!initialized) {
                        return true
                    }

                    val dx = x - touchStartX
                    val dy = y - touchStartY

                    if (isMoving) {
                        // 移动整个裁剪框
                        cropRect.offset(dx, dy)
                        constrainRect()
                        invalidate()
                    } else if (touchHandle >= 0) {
                        // 调整裁剪框大小
                        resizeRect(touchHandle, dx, dy)
                        constrainRect()
                        invalidate()
                    }

                    touchStartX = x
                    touchStartY = y
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isMoving = false
                    touchHandle = -1
                    parent.requestDisallowInterceptTouchEvent(false)
                    return true
                }
            }

            return true
        } catch (e: Exception) {
            Log.e("CropView", "触摸事件处理错误", e)
            return false
        }
    }

    private fun getTouchedHandle(x: Float, y: Float): Int {
        // 检测四角控制点
        if (distance(x, y, cropRect.left, cropRect.top) < HANDLE_SIZE) return 0
        if (distance(x, y, cropRect.right, cropRect.top) < HANDLE_SIZE) return 1
        if (distance(x, y, cropRect.right, cropRect.bottom) < HANDLE_SIZE) return 2
        if (distance(x, y, cropRect.left, cropRect.bottom) < HANDLE_SIZE) return 3

        // 检测中间控制点
        if (distance(x, y, cropRect.centerX(), cropRect.top) < HANDLE_SIZE) return 4
        if (distance(x, y, cropRect.right, cropRect.centerY()) < HANDLE_SIZE) return 5
        if (distance(x, y, cropRect.centerX(), cropRect.bottom) < HANDLE_SIZE) return 6
        if (distance(x, y, cropRect.left, cropRect.centerY()) < HANDLE_SIZE) return 7

        return -1
    }

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    private fun resizeRect(handle: Int, dx: Float, dy: Float) {
        var left = cropRect.left
        var top = cropRect.top
        var right = cropRect.right
        var bottom = cropRect.bottom

        when (handle) {
            0 -> { // 左上角
                left += dx
                top += dy
                if (aspectRatio > 0) {
                    // 固定右下角
                    val width = right - left
                    val height = width / aspectRatio
                    top = bottom - height
                }
            }
            1 -> { // 右上角
                right += dx
                top += dy
                if (aspectRatio > 0) {
                    // 固定左下角
                    val width = right - left
                    val height = width / aspectRatio
                    top = bottom - height
                }
            }
            2 -> { // 右下角
                right += dx
                bottom += dy
                if (aspectRatio > 0) {
                    // 固定左上角
                    val width = right - left
                    val height = width / aspectRatio
                    bottom = top + height
                }
            }
            3 -> { // 左下角
                left += dx
                bottom += dy
                if (aspectRatio > 0) {
                    // 固定右上角
                    val width = right - left
                    val height = width / aspectRatio
                    bottom = top + height
                }
            }
            4 -> { // 上中
                top += dy
                if (aspectRatio > 0) {
                    val width = right - left
                    val height = width / aspectRatio
                    top = bottom - height
                }
            }
            5 -> { // 右中
                right += dx
                if (aspectRatio > 0) {
                    val height = bottom - top
                    val width = height * aspectRatio
                    right = left + width
                }
            }
            6 -> { // 下中
                bottom += dy
                if (aspectRatio > 0) {
                    val width = right - left
                    val height = width / aspectRatio
                    bottom = top + height
                }
            }
            7 -> { // 左中
                left += dx
                if (aspectRatio > 0) {
                    val height = bottom - top
                    val width = height * aspectRatio
                    left = right - width
                }
            }
        }

        // 设置新的裁剪矩形
        cropRect.set(left, top, right, bottom)
    }

    private fun constrainRect() {
        // 防止裁剪框超出图像边界(使用视图坐标系)
        val minLeft = displayOffsetX
        val minTop = displayOffsetY
        val maxRight = displayOffsetX + displayWidth
        val maxBottom = displayOffsetY + displayHeight

        // 限制左边界
        if (cropRect.left < minLeft) {
            cropRect.left = minLeft
        }

        // 限制上边界
        if (cropRect.top < minTop) {
            cropRect.top = minTop
        }

        // 限制右边界
        if (cropRect.right > maxRight) {
            cropRect.right = maxRight
        }

        // 限制下边界
        if (cropRect.bottom > maxBottom) {
            cropRect.bottom = maxBottom
        }

        // 最小尺寸限制(视图坐标系)
        val minSize = 50 * viewScale

        // 宽度最小值限制
        if (cropRect.width() < minSize) {
            // 根据当前边界情况决定调整哪一边
            if (cropRect.right >= maxRight) {
                cropRect.left = cropRect.right - minSize
            } else {
                cropRect.right = cropRect.left + minSize
            }
        }

        // 高度最小值限制
        if (cropRect.height() < minSize) {
            if (cropRect.bottom >= maxBottom) {
                cropRect.top = cropRect.bottom - minSize
            } else {
                cropRect.bottom = cropRect.top + minSize
            }
        }
    }

    /**
     * 手动设置图像显示区域
     * 此方法允许外部直接指定图像的显示位置和大小
     * @param x 图像显示左上角的X坐标
     * @param y 图像显示左上角的Y坐标
     * @param width 图像显示宽度
     * @param height 图像显示高度
     */
    fun setImageDisplayManual(x: Int, y: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) {
            Log.e("CropView", "setImageDisplayManual: 无效的尺寸参数")
            return
        }

        Log.d("CropView", "手动设置图像区域: ($x,$y) ${width}x${height}")

        // 直接设置显示区域
        this.displayOffsetX = x.toFloat()
        this.displayOffsetY = y.toFloat()
        this.displayWidth = width.toFloat()
        this.displayHeight = height.toFloat()

        // 更新引用变量
        this.offsetX = x.toFloat()
        this.offsetY = y.toFloat()

        // 计算显示比例
        this.viewScale = width.toFloat() / imageWidth

        // 重新初始化裁剪框
        val cropWidth = width * 0.95f
        val cropHeight = height * 0.95f
        val centerX = x + width / 2f
        val centerY = y + height / 2f

        cropRect.set(
            centerX - cropWidth / 2f,
            centerY - cropHeight / 2f,
            centerX + cropWidth / 2f,
            centerY + cropHeight / 2f
        )

        Log.d("CropView", "手动调整后的裁剪框:")
        Log.d("CropView", "  - 中心点: ($centerX, $centerY)")
        Log.d("CropView", "  - 裁剪框: (${cropRect.left}, ${cropRect.top}, ${cropRect.right}, ${cropRect.bottom})")

        initialized = true
        invalidate()
    }
}
