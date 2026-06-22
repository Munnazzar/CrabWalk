package com.example.crabwalk

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class AutoActivity : AppCompatActivity() {

    private lateinit var objectDetector: ObjectDetector
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var previewView: PreviewView
    private lateinit var overlayView: OverlayView

    private var lastUdpTime = 0L
    private val udpThrottle = 100L
    private var lastCommand = ""

    private val targetLabel = "teddy bear"
    private val centerDeadzone = 0.33f

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) startCamera()
            else Toast.makeText(this, "Camera permission required.", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auto)

        previewView = findViewById(R.id.preview_view)
        overlayView = findViewById(R.id.overlay_view)
        cameraExecutor = Executors.newSingleThreadExecutor()

        setupObjectDetector()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun sendUdpCommand(command: String) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastUdpTime < udpThrottle) return
        lastUdpTime = currentTime
        UdpSender.send(this, command)
    }

    private fun setupObjectDetector() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("efficientdet_lite0.tflite")
            .build()

        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setMaxResults(5)
            .setScoreThreshold(0.5f)
            .setResultListener { result, mpImage ->
                val bearDetection = result.detections().firstOrNull { detection ->
                    detection.categories().any { category ->
                        category.categoryName().equals(targetLabel, ignoreCase = true)
                    }
                }

                if (bearDetection != null) {
                    val frameWidth = mpImage.width.toFloat()
                    val bbox = bearDetection.boundingBox()
                    val bearCenterX = (bbox.left + bbox.right) / 2f
                    val normalizedX = bearCenterX / frameWidth

                    val command = when {
                        normalizedX < (0.5f - centerDeadzone / 2f) -> "LEFT"
                        normalizedX > (0.5f + centerDeadzone / 2f) -> "RIGHT"
                        else -> "FORWARD"
                    }

                    sendCommandIfChanged(command)

                    runOnUiThread {
                        if (::overlayView.isInitialized) overlayView.setResults(result)
                    }
                } else {
                    sendCommandIfChanged("STOP")
                    runOnUiThread {
                        if (::overlayView.isInitialized) overlayView.setResults(result)
                    }
                }
            }
            .build()

        objectDetector = ObjectDetector.createFromOptions(this, options)
    }

    private fun sendCommandIfChanged(command: String) {
        lastCommand = command
        sendUdpCommand(command)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy -> processImageProxy(imageProxy) }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
            } catch (exc: Exception) {
                Log.e("VisionTracker", "Camera setup failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun processImageProxy(imageProxy: ImageProxy) {
        val bitmapBuffer = Bitmap.createBitmap(imageProxy.width, imageProxy.height, Bitmap.Config.ARGB_8888)
        imageProxy.planes[0].buffer.rewind()
        bitmapBuffer.copyPixelsFromBuffer(imageProxy.planes[0].buffer)

        val matrix = Matrix().apply { postRotate(imageProxy.imageInfo.rotationDegrees.toFloat()) }
        val rotatedBitmap = Bitmap.createBitmap(bitmapBuffer, 0, 0, bitmapBuffer.width, bitmapBuffer.height, matrix, true)

        val mpImage = BitmapImageBuilder(rotatedBitmap).build()
        objectDetector.detectAsync(mpImage, System.currentTimeMillis())

        imageProxy.close()
    }

    override fun onPause() {
        super.onPause()
        UdpSender.send(this, "STOP")
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        objectDetector.close()
    }
}