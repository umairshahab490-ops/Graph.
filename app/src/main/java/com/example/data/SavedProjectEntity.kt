package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.math.AngleMode
import com.example.math.GraphViewport
import com.example.math.PlotCurve
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "saved_projects")
data class SavedProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val curvesJson: String,
    val centerX: Double = 0.0,
    val centerY: Double = 0.0,
    val xSpan: Double = 12.0,
    val ySpan: Double = 10.0,
    val angleMode: String = AngleMode.RAD.name,
    val analysisSummary: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val paramA: Double = 1.0,
    val paramB: Double = 1.0,
)

fun List<PlotCurve>.toCurvesJson(): String {
    val array = JSONArray()
    forEach { curve ->
        val obj = JSONObject()
        obj.put("id", curve.id)
        obj.put("label", curve.label)
        obj.put("expression", curve.expression)
        obj.put("colorIndex", curve.colorIndex)
        obj.put("isVisible", curve.isVisible)
        array.put(obj)
    }
    return array.toString()
}

fun String.toPlotCurves(): List<PlotCurve> {
    return try {
        val array = JSONArray(this)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    PlotCurve(
                        id = obj.optString("id", "c_${i + 1}"),
                        label = obj.optString("label", "f${i + 1}(x)"),
                        expression = obj.optString("expression", ""),
                        colorIndex = obj.optInt("colorIndex", i),
                        isVisible = obj.optBoolean("isVisible", true),
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun SavedProjectEntity.toPlotCurves(): List<PlotCurve> = curvesJson.toPlotCurves()

fun SavedProjectEntity.toViewport(): GraphViewport = GraphViewport(
    centerX = centerX,
    centerY = centerY,
    xSpan = xSpan,
    ySpan = ySpan,
)

fun SavedProjectEntity.toAngleMode(): AngleMode =
    if (angleMode == AngleMode.DEG.name) AngleMode.DEG else AngleMode.RAD

fun SavedProjectEntity.inferCategory(): com.example.math.ProjectCategory {
    val text = "$title $note $curvesJson".lowercase()
    return if (
        text.contains("projectile") ||
        text.contains("gravity") ||
        text.contains("mars") ||
        text.contains("oscillator") ||
        text.contains("harmonic") ||
        text.contains("damped") ||
        text.contains("pendulum") ||
        text.contains("velocity")
    ) {
        com.example.math.ProjectCategory.PHYSICS
    } else {
        com.example.math.ProjectCategory.CALCULUS
    }
}
