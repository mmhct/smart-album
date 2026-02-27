package com.example.pa.util.ai

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.label.TensorLabel
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.io.IOException
import java.util.Collections

class ImageClassifier @Throws(IOException::class) constructor(context: Context) {
    private val tflite: Interpreter
    private var inputImageBuffer: TensorImage
    private val imageSizeX: Int
    private val imageSizeY: Int
    private val outputProbabilityBuffer: TensorBuffer
    private val labels: List<String>
    val imageProcessor: ImageProcessor

    init {
        // 加载模型
        tflite = Interpreter(FileUtil.loadMappedFile(context, "mobilenet_v1_1.0_224_quant.tflite"))

        // 读取标签
        labels = FileUtil.loadLabels(context, "labels_mobilenet_quant_v1_224.txt")
        //TODO:优化方向，将labels只读一次

        // 获取输入输出张量信息
        val imageTensorIndex = 0
        val imageShape = tflite.getInputTensor(imageTensorIndex).shape()
        imageSizeX = imageShape[1]
        imageSizeY = imageShape[2]

        val probabilityTensorIndex = 0
        val probabilityShape = tflite.getOutputTensor(probabilityTensorIndex).shape()

        // 准备输入输出缓冲区
        inputImageBuffer = TensorImage(tflite.getInputTensor(imageTensorIndex).dataType())
        outputProbabilityBuffer = TensorBuffer.createFixedSize(
            probabilityShape, tflite.getOutputTensor(probabilityTensorIndex).dataType()
        )

        // 创建图像处理器
        imageProcessor = ImageProcessor.Builder()
            .add(ResizeOp(imageSizeX, imageSizeY, ResizeOp.ResizeMethod.BILINEAR))
            //.add(NormalizeOp(0.0f, 255.0f))  // 根据模型需求调整
            .build()
    }

    fun classify(bitmap: Bitmap): String {
        // 预处理图像
        inputImageBuffer.load(bitmap)
        inputImageBuffer = imageProcessor.process(inputImageBuffer)

        // 运行推理
        tflite.run(inputImageBuffer.buffer, outputProbabilityBuffer.buffer.rewind())

        // 获取结果
        val labeledProbability = TensorLabel(labels, outputProbabilityBuffer).mapWithFloatValue

        // 返回最高概率的标签
        return Collections.max(labeledProbability.entries, Map.Entry.comparingByValue()).key
    }

    fun close() {
        tflite.close()
    }
}
