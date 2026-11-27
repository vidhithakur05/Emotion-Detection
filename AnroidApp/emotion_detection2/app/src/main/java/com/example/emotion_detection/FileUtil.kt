package com.example.emotion_detection

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

object FileUtil {

    fun loadModelFile(
        context: Context,
        modelName: String
    ): MappedByteBuffer {

        val fileDescriptor =
            context.assets.openFd(modelName)

        val inputStream =
            fileDescriptor.createInputStream()

        val fileChannel =
            inputStream.channel

        val startOffset =
            fileDescriptor.startOffset

        val declaredLength =
            fileDescriptor.declaredLength

        return fileChannel.map(
            FileChannel.MapMode.READ_ONLY,
            startOffset,
            declaredLength
        )
    }

    fun loadLabels(
        context: Context,
        fileName: String
    ): List<String> {

        val labels = mutableListOf<String>()

        val reader = BufferedReader(
            InputStreamReader(
                context.assets.open(fileName)
            )
        )

        reader.forEachLine {

            labels.add(it)
        }

        reader.close()

        return labels
    }
}
