package com.example.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import androidx.camera.core.ImageProxy
import com.example.math.EquationScannerEngine
import com.example.math.OcrTextFragment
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
 * Background OCR processor built on bundled ML Kit Text Recognition + SpatialOcrReconstructor
 * + EquationScannerEngine. Runs image cropping, optional contrast enhancement, spatial layout
 * reconstruction (stacked fractions, superscripts, subscripts), and equation/inequality/physics
 * extraction off the UI thread.
 */
object EquationOcrProcessor {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeFromBitmap(
        bitmap: Bitmap,
        cropCenterRoi: Boolean = true,
        allowFallbackPasses: Boolean = true,
    ): EquationScanOutcome = withContext(Dispatchers.Default) {
        try {
            val roiBitmap = if (cropCenterRoi) cropToScannerFrame(bitmap) else scaleDownIfNeeded(bitmap)
            val pass1Outcome = buildOutcome(awaitText(InputImage.fromBitmap(roiBitmap, 0)))
            if (pass1Outcome.candidates.isNotEmpty() || !allowFallbackPasses) {
                return@withContext pass1Outcome
            }

            // Pass 2: high-contrast grayscale enhancement for dim, glossy, or low-contrast book pages
            val enhancedRoi = enhanceForMathOcr(roiBitmap)
            val pass2Outcome = try {
                buildOutcome(awaitText(InputImage.fromBitmap(enhancedRoi, 0)))
            } finally {
                if (enhancedRoi !== roiBitmap) enhancedRoi.recycle()
            }
            if (pass2Outcome.candidates.isNotEmpty()) {
                return@withContext pass2Outcome
            }

            // Pass 3: full-frame scan if center ROI cropped out an equation near the edge
            if (cropCenterRoi) {
                val fullBitmap = scaleDownIfNeeded(bitmap)
                val pass3Outcome = buildOutcome(awaitText(InputImage.fromBitmap(fullBitmap, 0)))
                if (pass3Outcome.candidates.isNotEmpty()) {
                    return@withContext pass3Outcome
                }
                val bestRaw = listOf(pass3Outcome.rawRecognizedText, pass2Outcome.rawRecognizedText, pass1Outcome.rawRecognizedText)
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                return@withContext pass3Outcome.copy(rawRecognizedText = bestRaw)
            }

            val bestRaw = pass2Outcome.rawRecognizedText.ifBlank { pass1Outcome.rawRecognizedText }
            pass2Outcome.copy(rawRecognizedText = bestRaw)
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
            val pass1Text = withContext(Dispatchers.Default) {
                awaitText(inputImage)
            }
            val pass1Outcome = withContext(Dispatchers.Default) {
                buildOutcome(pass1Text)
            }
            if (pass1Outcome.candidates.isNotEmpty()) {
                return@withContext pass1Outcome
            }

            // Fallback pass: decode bitmap and run contrast-enhanced OCR for shadowed/faded photos
            val decoded = decodeScaledBitmapFromUri(context, uri) ?: return@withContext pass1Outcome
            try {
                val enhanced = withContext(Dispatchers.Default) { enhanceForMathOcr(decoded) }
                try {
                    val pass2Outcome = withContext(Dispatchers.Default) {
                        buildOutcome(awaitText(InputImage.fromBitmap(enhanced, 0)))
                    }
                    if (pass2Outcome.candidates.isNotEmpty()) {
                        pass2Outcome
                    } else {
                        val bestRaw = pass2Outcome.rawRecognizedText.ifBlank { pass1Outcome.rawRecognizedText }
                        pass1Outcome.copy(rawRecognizedText = bestRaw)
                    }
                } finally {
                    if (enhanced !== decoded) enhanced.recycle()
                }
            } finally {
                decoded.recycle()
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
            // Single fast pass on center ROI to keep live camera hint responsive
            val outcome = recognizeFromBitmap(
                bitmap = bitmap,
                cropCenterRoi = true,
                allowFallbackPasses = false,
            )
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

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        if (longest <= 0) return null
        var sampleSize = 1
        while (longest / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null
        val scaled = scaleDownIfNeeded(decoded, maxDim)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    /**
     * Converts the frame to high-contrast grayscale to help ML Kit separate faint print,
     * fraction bars, inequality strokes, and superscripts from warm or shadowed paper.
     */
    private fun enhanceForMathOcr(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val grayscale = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.65f
        val brightness = -75f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        grayscale.postConcat(contrastMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayscale)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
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
        val lineFragments = mutableListOf<OcrTextFragment>()
        val elementFragments = mutableListOf<OcrTextFragment>()
        var hasHeightVariation = false

        val blockAndLines = buildString {
            for (block in visionText.textBlocks) {
                for (line in block.lines) {
                    appendLine(line.text)
                    val lineBox = line.boundingBox
                    if (lineBox != null && line.text.isNotBlank()) {
                        lineFragments += OcrTextFragment(
                            text = line.text,
                            left = lineBox.left,
                            top = lineBox.top,
                            right = lineBox.right,
                            bottom = lineBox.bottom,
                        )
                    }
                    val elements = line.elements
                    if (elements.size >= 2) {
                        val heights = elements.mapNotNull { el ->
                            el.boundingBox?.height()?.takeIf { it > 0 }
                        }
                        if (heights.size >= 2) {
                            val minH = heights.minOrNull() ?: 0
                            val maxH = heights.maxOrNull() ?: 0
                            if (maxH > 0 && minH.toFloat() / maxH.toFloat() < 0.78f) {
                                hasHeightVariation = true
                            }
                        }
                    }
                    for (element in elements) {
                        val box = element.boundingBox
                        if (box != null && element.text.isNotBlank()) {
                            elementFragments += OcrTextFragment(
                                text = element.text,
                                left = box.left,
                                top = box.top,
                                right = box.right,
                                bottom = box.bottom,
                            )
                        }
                    }
                }
            }
            if (isEmpty() && visionText.text.isNotBlank()) {
                append(visionText.text)
            }
        }

        val rawCandidates = EquationScannerEngine.extractCandidates(blockAndLines)
        val lineSpatialCandidates = if (lineFragments.isNotEmpty()) {
            EquationScannerEngine.extractCandidatesFromFragments(lineFragments)
        } else {
            emptyList()
        }
        val elementSpatialCandidates = if (hasHeightVariation && elementFragments.isNotEmpty()) {
            EquationScannerEngine.extractCandidatesFromFragments(elementFragments)
        } else {
            emptyList()
        }

        // Merge spatial reconstructions (stacked fractions & inline superscripts) with raw lines
        val candidates = mergeCandidates(
            primary = elementSpatialCandidates + lineSpatialCandidates,
            fallback = rawCandidates,
        )

        return EquationScanOutcome(
            candidates = candidates,
            rawRecognizedText = blockAndLines.trim(),
            errorMessage = if (candidates.isEmpty()) {
                if (blockAndLines.isBlank()) {
                    "No text detected in frame. Center the equation, inequality, or physics formula and retry."
                } else {
                    "Text detected, but no valid equation, inequality, or physics formula matched. Retake closer, improve lighting, or pick a clearer photo."
                }
            } else {
                null
            },
        )
    }

    private fun mergeCandidates(
        primary: List<ScannedEquationCandidate>,
        fallback: List<ScannedEquationCandidate>,
        maxCandidates: Int = 8,
    ): List<ScannedEquationCandidate> {
        val seen = linkedMapOf<String, ScannedEquationCandidate>()
        for (candidate in primary + fallback) {
            val key = candidate.expression.replace(" ", "").lowercase()
            val existing = seen[key]
            if (existing == null || candidate.confidencePercent > existing.confidencePercent) {
                seen[key] = candidate
            }
        }
        return seen.values
            .sortedByDescending { it.confidencePercent }
            .take(maxCandidates)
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
