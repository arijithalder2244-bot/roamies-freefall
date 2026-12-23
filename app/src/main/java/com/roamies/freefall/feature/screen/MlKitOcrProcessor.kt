package com.roamies.freefall.feature.screen

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device ML Kit Text Recognition wrapper.
 * Processes only short-lived in-memory bitmaps and never uploads images.
 */
class MlKitOcrProcessor {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun recognize(bitmap: Bitmap): OcrResult = suspendCancellableCoroutine { cont ->
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val lines = visionText.textBlocks.flatMap { block ->
                    block.lines.map { line ->
                        val rect = line.boundingBox
                        OcrLine(
                            text = line.text,
                            box = rect?.let { OcrBox(it.left, it.top, it.right, it.bottom) }
                        )
                    }
                }
                if (cont.isActive) {
                    cont.resume(
                        OcrResult(
                            lines = lines,
                            capturedAtMs = System.currentTimeMillis(),
                            frameWidth = bitmap.width,
                            frameHeight = bitmap.height
                        )
                    )
                }
            }
            .addOnFailureListener { e ->
                if (cont.isActive) {
                    cont.resumeWithException(e)
                }
            }
    }

    fun close() {
        try {
            recognizer.close()
        } catch (_: Exception) {
            // Safe close
        }
    }
}
