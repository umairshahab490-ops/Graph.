package com.example.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.toPlotCurves
import com.example.math.AngleMode
import com.example.math.ExportFormat
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.ParseResult
import com.example.math.PlotCurve
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

class GraphExportWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            val curvesJson = inputData.getString(KEY_CURVES_JSON).orEmpty()
            val curves = curvesJson.toPlotCurves().filter { it.isVisible && it.expression.isNotBlank() }
            if (curves.isEmpty()) {
                return@withContext Result.failure(workDataOf(KEY_ERROR to "No active curves to export"))
            }

            val viewport = GraphViewport(
                centerX = inputData.getDouble(KEY_CENTER_X, 0.0),
                centerY = inputData.getDouble(KEY_CENTER_Y, 0.0),
                xSpan = inputData.getDouble(KEY_X_SPAN, 12.0),
                ySpan = inputData.getDouble(KEY_Y_SPAN, 8.0),
            )
            val angleMode = if (inputData.getString(KEY_ANGLE_MODE) == AngleMode.DEG.name) {
                AngleMode.DEG
            } else {
                AngleMode.RAD
            }
            val format = if (inputData.getString(KEY_FORMAT) == ExportFormat.CSV.name) {
                ExportFormat.CSV
            } else {
                ExportFormat.PNG
            }
            val isDark = inputData.getBoolean(KEY_IS_DARK, false)
            val title = inputData.getString(KEY_TITLE)?.takeIf { it.isNotBlank() } ?: "Graph Lab Plot"
            val paramA = inputData.getDouble(KEY_PARAM_A, 1.0)
            val paramB = inputData.getDouble(KEY_PARAM_B, 1.0)

            val exportsDir = File(applicationContext.filesDir, "exports").apply { mkdirs() }
            val timestamp = System.currentTimeMillis()
            val fileName = "graph_lab_${timestamp}.${format.extension}"
            val outFile = File(exportsDir, fileName)

            when (format) {
                ExportFormat.PNG -> renderPngToFile(outFile, title, curves, viewport, angleMode, isDark, paramA, paramB)
                ExportFormat.CSV -> writeCsvToFile(outFile, curves, viewport, angleMode, paramA, paramB)
            }

            Result.success(
                workDataOf(
                    KEY_FILE_PATH to outFile.absolutePath,
                    KEY_FILE_NAME to fileName,
                    KEY_MIME_TYPE to format.mimeType,
                    KEY_FORMAT to format.name,
                )
            )
        } catch (e: Exception) {
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Export failed")))
        }
    }

    private suspend fun renderPngToFile(
        outFile: File,
        title: String,
        curves: List<PlotCurve>,
        viewport: GraphViewport,
        angleMode: AngleMode,
        isDark: Boolean,
        paramA: Double,
        paramB: Double,
    ) {
        val width = 1600
        val height = 1000
        val pad = 72f
        val footerHeight = 96f
        val plotTop = pad
        val plotBottom = height - footerHeight
        val plotLeft = pad
        val plotRight = width - pad
        val plotW = plotRight - plotLeft
        val plotH = plotBottom - plotTop

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (isDark) Color.parseColor("#10131A") else Color.parseColor("#F9F9FF")
        val cardColor = if (isDark) Color.parseColor("#191C22") else Color.parseColor("#FFFFFF")
        val gridColor = if (isDark) Color.parseColor("#282D38") else Color.parseColor("#DEE2F1")
        val axisColor = if (isDark) Color.parseColor("#8B919E") else Color.parseColor("#727784")
        val textColor = if (isDark) Color.parseColor("#E1E2EB") else Color.parseColor("#191C22")
        val subTextColor = if (isDark) Color.parseColor("#C1C6D5") else Color.parseColor("#414753")
        val borderColor = if (isDark) Color.parseColor("#414753") else Color.parseColor("#C1C6D5")

        val palette = if (isDark) {
            intArrayOf(
                Color.parseColor("#7AB3FF"),
                Color.parseColor("#FFA570"),
                Color.parseColor("#5EEAD4"),
                Color.parseColor("#C4B5FD"),
                Color.parseColor("#FDA4AF"),
                Color.parseColor("#B0C7F5"),
            )
        } else {
            intArrayOf(
                Color.parseColor("#004E9F"),
                Color.parseColor("#AF4900"),
                Color.parseColor("#0F766E"),
                Color.parseColor("#7C3AED"),
                Color.parseColor("#BE123C"),
                Color.parseColor("#495F87"),
            )
        }

        canvas.drawColor(bgColor)

        val plotBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        canvas.drawRoundRect(plotLeft, plotTop, plotRight, plotBottom, 24f, 24f, plotBgPaint)

        canvas.save()
        val clipPath = Path().apply {
            addRoundRect(plotLeft, plotTop, plotRight, plotBottom, 24f, 24f, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            strokeWidth = 2f
        }
        val xStep = niceStep(viewport.xSpan, 8)
        val yStep = niceStep(viewport.ySpan, 6)

        var gx = ceil(viewport.xMin / xStep) * xStep
        while (gx <= viewport.xMax) {
            val px = plotLeft + ((gx - viewport.xMin) / viewport.xSpan * plotW).toFloat()
            canvas.drawLine(px, plotTop, px, plotBottom, gridPaint)
            gx += xStep
        }
        var gy = ceil(viewport.yMin / yStep) * yStep
        while (gy <= viewport.yMax) {
            val py = plotTop + ((viewport.yMax - gy) / viewport.ySpan * plotH).toFloat()
            canvas.drawLine(plotLeft, py, plotRight, py, gridPaint)
            gy += yStep
        }

        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = axisColor
            strokeWidth = 3f
        }
        val yAxisPx = plotLeft + (((0.0 - viewport.xMin) / viewport.xSpan) * plotW).toFloat()
        val xAxisPx = plotTop + (((viewport.yMax - 0.0) / viewport.ySpan) * plotH).toFloat()
        if (xAxisPx in plotTop..plotBottom) {
            canvas.drawLine(plotLeft, xAxisPx, plotRight, xAxisPx, axisPaint)
        }
        if (yAxisPx in plotLeft..plotRight) {
            canvas.drawLine(yAxisPx, plotTop, yAxisPx, plotBottom, axisPaint)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subTextColor
            textSize = 24f
            typeface = Typeface.MONOSPACE
        }
        val xTickY = (xAxisPx + 30f).coerceIn(plotTop + 32f, plotBottom - 14f)
        var lx = ceil(viewport.xMin / xStep) * xStep
        while (lx <= viewport.xMax) {
            if (abs(lx) > xStep * 0.01) {
                val px = plotLeft + ((lx - viewport.xMin) / viewport.xSpan * plotW).toFloat()
                if (px in (plotLeft + 24f)..(plotRight - 48f)) {
                    canvas.drawText(ExpressionEngine.formatNumber(lx, 2), px - 14f, xTickY, labelPaint)
                }
            }
            lx += xStep
        }

        val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        curves.forEach { curve ->
            val parsed = ExpressionEngine.parse(curve.expression)
            if (parsed !is ParseResult.Success) return@forEach
            curvePaint.color = palette[curve.colorIndex.mod(palette.size)]
            val path = Path()
            var hasPrev = false
            var prevPy = 0f
            var px = 0f
            while (px <= plotW) {
                val x = viewport.xMin + (px / plotW) * viewport.xSpan
                val y = parsed.expression.evaluate(x, angleMode, 0.0, paramA, paramB)
                if (y.isFinite()) {
                    val py = plotTop + ((viewport.yMax - y) / viewport.ySpan * plotH).toFloat()
                    val jumpTooLarge = hasPrev && abs(py - prevPy) > plotH * 0.9f
                    val screenX = plotLeft + px
                    val clampedY = py.coerceIn(plotTop - plotH, plotBottom + plotH)
                    if (!hasPrev || jumpTooLarge) {
                        path.moveTo(screenX, clampedY)
                    } else {
                        path.lineTo(screenX, clampedY)
                    }
                    prevPy = py
                    hasPrev = true
                } else {
                    hasPrev = false
                }
                px += 2f
            }
            canvas.drawPath(path, curvePaint)
        }
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(plotLeft, plotTop, plotRight, plotBottom, 24f, 24f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val legendText = curves.joinToString("   ") { "${it.label} = ${it.expression}" }
        canvas.drawText("$title · ${angleMode.label}", plotLeft, height - 48f, titlePaint)
        canvas.drawText(legendText, plotLeft, height - 18f, labelPaint)

        withContext(Dispatchers.IO) {
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
        }
    }

    private suspend fun writeCsvToFile(
        outFile: File,
        curves: List<PlotCurve>,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double,
        paramB: Double,
    ) {
        val compiled = curves.mapNotNull { curve ->
            val parsed = ExpressionEngine.parse(curve.expression)
            if (parsed is ParseResult.Success) curve to parsed.expression else null
        }

        val sb = StringBuilder()
        sb.append("x")
        compiled.forEach { (curve, _) ->
            sb.append(",${curve.label} (${curve.expression}),d/dx ${curve.label}")
        }
        sb.append('\n')

        val rows = 200
        for (i in 0..rows) {
            val x = viewport.xMin + (i.toDouble() / rows) * viewport.xSpan
            sb.append(ExpressionEngine.formatNumber(x, 6))
            compiled.forEach { (_, expr) ->
                val y = expr.evaluate(x, angleMode, 0.0, paramA, paramB)
                val m = expr.derivativeAt(x, angleMode, paramA, paramB)
                sb.append(',')
                sb.append(if (y.isFinite()) ExpressionEngine.formatNumber(y, 6) else "")
                sb.append(',')
                sb.append(if (m.isFinite()) ExpressionEngine.formatNumber(m, 6) else "")
            }
            sb.append('\n')
        }

        withContext(Dispatchers.IO) {
            outFile.writeText(sb.toString())
        }
    }

    private fun niceStep(span: Double, targetLines: Int): Double {
        if (!span.isFinite() || span <= 0.0) return 1.0
        val raw = span / targetLines
        val mag = 10.0.pow(floor(log10(raw)))
        val norm = raw / mag
        val nice = when {
            norm <= 1.5 -> 1.0
            norm <= 3.0 -> 2.0
            norm <= 7.0 -> 5.0
            else -> 10.0
        }
        return nice * mag
    }

    companion object {
        const val KEY_CURVES_JSON = "curves_json"
        const val KEY_CENTER_X = "center_x"
        const val KEY_CENTER_Y = "center_y"
        const val KEY_X_SPAN = "x_span"
        const val KEY_Y_SPAN = "y_span"
        const val KEY_ANGLE_MODE = "angle_mode"
        const val KEY_FORMAT = "format"
        const val KEY_IS_DARK = "is_dark"
        const val KEY_TITLE = "title"
        const val KEY_FILE_PATH = "file_path"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_MIME_TYPE = "mime_type"
        const val KEY_ERROR = "error"
        const val KEY_PARAM_A = "param_a"
        const val KEY_PARAM_B = "param_b"

        fun enqueueExport(
            context: Context,
            curvesJson: String,
            viewport: GraphViewport,
            angleMode: AngleMode,
            format: ExportFormat,
            isDark: Boolean,
            title: String,
            paramA: Double = 1.0,
            paramB: Double = 1.0,
        ): OneTimeWorkRequest {
            val data = Data.Builder()
                .putString(KEY_CURVES_JSON, curvesJson)
                .putDouble(KEY_CENTER_X, viewport.centerX)
                .putDouble(KEY_CENTER_Y, viewport.centerY)
                .putDouble(KEY_X_SPAN, viewport.xSpan)
                .putDouble(KEY_Y_SPAN, viewport.ySpan)
                .putString(KEY_ANGLE_MODE, angleMode.name)
                .putString(KEY_FORMAT, format.name)
                .putBoolean(KEY_IS_DARK, isDark)
                .putString(KEY_TITLE, title)
                .putDouble(KEY_PARAM_A, paramA)
                .putDouble(KEY_PARAM_B, paramB)
                .build()

            val request = OneTimeWorkRequestBuilder<GraphExportWorker>()
                .setInputData(data)
                .build()

            WorkManager.getInstance(context).enqueue(request)
            return request
        }
    }
}
