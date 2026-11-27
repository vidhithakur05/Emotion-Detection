package com.example.emotion_detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EmotionClassifier(context: Context) {

    private val interpreter: Interpreter
    private val labels: List<String>

    companion object {
        private const val TAG = "EmotionClassifier"
    }

    init {
        interpreter = Interpreter(
            FileUtil.loadModelFile(context, "emotion_detection.tflite")
        )

        labels = FileUtil.loadLabels(context, "labels.txt")

        val inputTensor = interpreter.getInputTensor(0)
        val outputTensor = interpreter.getOutputTensor(0)

        Log.d(TAG, "Input Tensor Shape: ${inputTensor.shape().contentToString()}, DataType: ${inputTensor.dataType()}")
        Log.d(TAG, "Output Tensor Shape: ${outputTensor.shape().contentToString()}, DataType: ${outputTensor.dataType()}")
        Log.d(TAG, "Loaded Labels (${labels.size}): $labels")
    }

    fun classify(bitmap: Bitmap): Pair<String, Float> {

        val resizedBitmap =
            Bitmap.createScaledBitmap(bitmap, 48, 48, true)

        val inputBuffer = convertBitmapToByteBuffer(resizedBitmap)

        val output = Array(1) { FloatArray(labels.size) }

        interpreter.run(inputBuffer, output)

        val rawOutput = output[0]
        Log.d(TAG, "Raw Model Outputs: ${rawOutput.contentToString()}")

        val probabilities = applySoftmax(rawOutput)
        Log.d(TAG, "Softmax Probabilities: ${probabilities.contentToString()}")

        var maxIndex = 0

        for (i in probabilities.indices) {
            if (probabilities[i] > probabilities[maxIndex]) {
                maxIndex = i
            }
        }

        val detectedEmotion = if (maxIndex in labels.indices) labels[maxIndex] else "Unknown"
        Log.d(TAG, "Top Predicted Emotion: $detectedEmotion (${probabilities[maxIndex] * 100f}%)")

        return Pair(detectedEmotion, probabilities[maxIndex])
    }

    private fun applySoftmax(logits: FloatArray): FloatArray {
        val sum = logits.sum()
        val allPositive = logits.all { it >= 0f }
        if (allPositive && Math.abs(sum - 1.0f) < 0.05f) {
            return logits
        }

        val maxLogit = logits.maxOrNull() ?: 0f
        val exp = FloatArray(logits.size) { i ->
            Math.exp((logits[i] - maxLogit).toDouble()).toFloat()
        }
        val expSum = exp.sum()
        return if (expSum != 0f) {
            FloatArray(logits.size) { i -> exp[i] / expSum }
        } else {
            logits
        }
    }

    private fun convertBitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {

        val byteBuffer =
            ByteBuffer.allocateDirect(4 * 48 * 48)

        byteBuffer.order(ByteOrder.nativeOrder())

        val pixels = IntArray(48 * 48)

        bitmap.getPixels(
            pixels,
            0,
            48,
            0,
            0,
            48,
            48
        )

        var index = 0

        while (index < pixels.size) {

            val pixel = pixels[index]

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            val gray =
                (0.299f * r +
                        0.587f * g +
                        0.114f * b) / 255f

            byteBuffer.putFloat(gray)

            index++
        }

        return byteBuffer
    }

    fun close() {
        interpreter.close()
    }
}
