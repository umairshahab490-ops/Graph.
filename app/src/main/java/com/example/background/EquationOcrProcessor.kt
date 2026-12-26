package com.example.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import androidx.camera.core.ImageProxy
import com.example.math.EquationScannerEngine
import com.example.math.ScannedEquationCandidate
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min

data class EquationScanOutcome(
    val candidates: List<ScannedEquationCandidate>,
    val rawRecognizedText: String,
    val errorMessage: String? = null,
)

/**
 * Background OCR processor built on bundled ML Kit Text Recognition + EquationScannerEngine.
 * Runs image decoding, center-frame ROI cropping, OCR inference, and equation parsing off the UI thread.
 */
object EquationOcrProcessor {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromBitmap(
        bitmap: Bitmap,
        cropCenterRoi: Boolean = true,
    ): EquationScanOutcome = withContext(Dispatchers.Default) {
        try {
            val targetBitmap = if (cropCenterRoi) cropToScannerFrame(bitmap) else scaleDownIfNeeded(bitmap)
            val inputImage = InputImage.fromBitmap(targetBitmap, 0)
            val text = awaitText(inputImage)
            buildOutcome(text)
        } catch (e: Exception) {
            EquationScanOutcome(
                candidates = emptyList(),
                rawRecognizedText = "",
                errorMessage = e.message ?: "Unable to scan image",
            )
        }
    }

    suspend fun recognizeFromUri(
        context: Context,
        uri: Uri,
    ): EquationScanOutcome = withContext(Dispatchers.IO) {
        try {
            val inputImage = InputImage.fromFilePath(context, uri)
            val text = withContext(Dispatchers.Default) {
                awaitText(inputImage)
            }
            withContext(Dispatchers.Default) {
                buildOutcome(text)
            }
        } catch (e: Exception) {
            EquationScanOutcome(
                candidates = emptyList(),
                rawRecognizedText = "",
                errorMessage = e.message ?: "Could not read selected photo",
            )
        }
    }

    suspend fun recognizeLiveHint(imageProxy: ImageProxy): String? {
        return try {
            val bitmap = withContext(Dispatchers.Default) {
                imageProxyToUprightBitmap(imageProxy)
            } ?: return null
            val outcome = recognizeFromBitmap(bitmap, cropCenterRoi = true)
            outcome.candidates.firstOrNull()?.expression
        } catch (_: Exception) {
            null
        }
    }

    fun imageProxyToUprightBitmap(imageProxy: ImageProxy): Bitmap? {
        val rawBitmap = when (imageProxy.format) {
            ImageFormat.JPEG -> {
                val buffer = imageProxy.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
            ImageFormat.YUV_420_888 -> {
                yuv420ToBitmap(imageProxy)
            }
            else -> {
                runCatching { imageProxy.toBitmap() }.getOrNull()
            }
        } ?: return null

        val rotation = imageProxy.imageInfo.rotationDegrees
        if (rotation == 0) return rawBitmap
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        return Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
    }

    private fun yuv420ToBitmap(image: ImageProxy): Bitmap? {
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 85, out)
        val bytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun cropToScannerFrame(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 64 || h < 64) return source

        // Crop center region corresponding to the 4:3 viewfinder framing box
        val cropW = (w * 0.88f).toInt().coerceIn(64, w)
        val cropH = min((h * 0.65f).toInt(), (cropW * 0.80f).toInt()).coerceIn(64, h)
        val left = ((w - cropW) / 2).coerceIn(0, w - cropW)
        val top = ((h - cropH) / 2).coerceIn(0, h - cropH)
        val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH)
        return scaleDownIfNeeded(cropped)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int = 1600): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun buildOutcome(visionText: Text): EquationScanOutcome {
        val blockAndLines = buildString {
            for (block in visionText.textBlocks) {
                for (line in block.lines) {
                    appendLine(line.text)
                }
            }
            if (isEmpty() && visionText.text.isNotBlank()) {
                append(visionText.text)
            }
        }
        val candidates = EquationScannerEngine.extractCandidates(blockAndLines)
        return EquationScanOutcome(
            candidates = candidates,
            rawRecognizedText = blockAndLines.trim(),
            errorMessage = if (candidates.isEmpty()) {
                if (blockAndLines.isBlank()) {
                    "No text detected in frame. Center the equation and retry."
                } else {
                    "Text found, but no valid math equation matched. Retake closer or pick a photo."
                }
            } else {
                null
            },
        )
    }

    private suspend fun awaitText(inputImage: InputImage): Text =
        suspendCancellableCoroutine { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { exc ->
                    if (cont.isActive) cont.resumeWithException(exc)
                }
        }
}
