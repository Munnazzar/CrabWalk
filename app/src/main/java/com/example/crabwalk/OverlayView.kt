package com.example.crabwalk

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private var results: ObjectDetectorResult? = null
    private val paint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }
    private val textPaint = Paint().apply {
        color = Color.GREEN
        textSize = 50f
        style = Paint.Style.FILL
    }

    fun setResults(detectionResults: ObjectDetectorResult) {
        results = detectionResults
        invalidate() // Redraw the view
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        results?.detections()?.forEach { detection ->
            val box = detection.boundingBox()

            // 1. Calculate the scale factors
            // 'box' coordinates are based on the image sent to MediaPipe
            // we need to map them to the Canvas width/height
            val scaleX = width.toFloat() / 640f  // EfficientDet uses 640x640 internally
            val scaleY = height.toFloat() / 640f

            // 2. Adjust the coordinates
            val left = box.left * scaleX
            val top = box.top * scaleY
            val right = box.right * scaleX
            val bottom = box.bottom * scaleY

            // 3. Draw the scaled box
            canvas.drawRect(left, top, right, bottom, paint)

            // 4. Draw the label
            val label = detection.categories().firstOrNull()?.categoryName() ?: "Unknown"
            val confidence = detection.categories().firstOrNull()?.score() ?: 0f
            canvas.drawText("$label ${(confidence * 100).toInt()}%", left, top - 10f, textPaint)
        }
    }
}