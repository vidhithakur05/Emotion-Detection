package com.example.emotion_detection

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class MainActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var btnGallery: Button
    private lateinit var btnCamera: Button
    private lateinit var btnPredict: Button

    private lateinit var txtEmotion: TextView
    private lateinit var txtConfidence: TextView

    private lateinit var classifier: EmotionClassifier

    private var selectedBitmap: Bitmap? = null

    private val galleryLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            uri?.let {
                val bitmap = loadBitmapFromUri(it)
                if (bitmap != null) {
                    selectedBitmap = bitmap
                    imageView.setImageBitmap(bitmap)
                    resetResultText()
                } else {
                    Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
                }
            }
        }

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicturePreview()
        ) { bitmap ->
            bitmap?.let {
                selectedBitmap = it
                imageView.setImageBitmap(it)
                resetResultText()
            }
        }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                cameraLauncher.launch(null)
            } else {
                Toast.makeText(
                    this,
                    "Camera Permission Denied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imageView = findViewById(R.id.imageView)
        btnGallery = findViewById(R.id.btnGallery)
        btnCamera = findViewById(R.id.btnCamera)
        btnPredict = findViewById(R.id.btnPredict)

        txtEmotion = findViewById(R.id.txtEmotion)
        txtConfidence = findViewById(R.id.txtConfidence)

        classifier = EmotionClassifier(this)

        btnGallery.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        btnCamera.setOnClickListener {
            checkCameraPermission()
        }

        btnPredict.setOnClickListener {
            if (selectedBitmap == null) {
                Toast.makeText(
                    this,
                    "Please Select an Image First",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                predictEmotion()
            }
        }
    }

    private fun resetResultText() {
        txtEmotion.text = "Ready"
        txtConfidence.text = "0%"
    }

    private fun checkCameraPermission() {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            cameraLauncher.launch(null)
        } else {
            permissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return null
            val exif = ExifInterface(inputStream)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(contentResolver, uri)
            }

            val rotationAngle = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            if (rotationAngle != 0f) {
                val matrix = Matrix()
                matrix.postRotate(rotationAngle)
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun predictEmotion() {
        val bitmap = selectedBitmap ?: return

        btnPredict.isEnabled = false
        txtEmotion.text = "Detecting Face..."
        txtConfidence.text = "..."

        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build()

        val faceDetector = FaceDetection.getClient(options)
        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                btnPredict.isEnabled = true
                val faceBitmap = if (faces.isNotEmpty()) {
                    val face = faces[0]
                    val bounds = face.boundingBox

                    // 20% margin around detected face bounding box
                    val marginX = (bounds.width() * 0.2f).toInt()
                    val marginY = (bounds.height() * 0.2f).toInt()

                    val left = (bounds.left - marginX).coerceAtLeast(0)
                    val top = (bounds.top - marginY).coerceAtLeast(0)
                    val right = (bounds.right + marginX).coerceAtMost(bitmap.width)
                    val bottom = (bounds.bottom + marginY).coerceAtMost(bitmap.height)

                    val width = right - left
                    val height = bottom - top

                    if (width > 0 && height > 0) {
                        Toast.makeText(this, "Face detected & cropped!", Toast.LENGTH_SHORT).show()
                        Bitmap.createBitmap(bitmap, left, top, width, height)
                    } else {
                        bitmap
                    }
                } else {
                    Toast.makeText(this, "No face detected, using full image", Toast.LENGTH_SHORT).show()
                    bitmap
                }

                val result = classifier.classify(faceBitmap)
                val emotion = result.first
                val confidence = result.second

                txtEmotion.text = emotion
                txtConfidence.text = String.format(java.util.Locale.US, "%.2f %%", confidence * 100f)
            }
            .addOnFailureListener {
                btnPredict.isEnabled = true
                Toast.makeText(this, "Face detection failed, using full image", Toast.LENGTH_SHORT).show()
                val result = classifier.classify(bitmap)
                txtEmotion.text = result.first
                txtConfidence.text = String.format(java.util.Locale.US, "%.2f %%", result.second * 100f)
            }
    }

    override fun onDestroy() {
        classifier.close()
        super.onDestroy()
    }
}
