package com.example.math

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin bounding-box fragment emitted by OCR engines (e.g., ML Kit Text).
 * Kept free of Android framework types so spatial layout reconstruction is JVM-testable.
 */
data class OcrTextFragment(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = max(1, right - left)
    val height: Int get() = max(1, bottom - top)
    val centerX: Double get() = (left + right) / 2.0
    val centerY: Double get() = (top + bottom) / 2.0
}

/**
 * Reconstructs mathematical structure from positioned OCR fragments:
 * 1. Detects vertical stacked fractions (numerator / bar / denominator) -> ((num)/(den))
 * 2. Detects baseline-shifted inline superscripts/subscripts -> ^(exp) / _sub
 * 3. Merges horizontally split fragments belonging to the same equation line.
 */
object SpatialOcrReconstructor {

    private val fractionBarRegex = Regex("^[\\-—–−_─━=]{2,}$")

    private val digitToSubscript = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    )

    fun reconstruct(fragments: List<OcrTextFragment>): List<String> {
        val cleaned = fragments
            .mapNotNull { frag ->
                val t = frag.text.trim()
                if (t.isEmpty() || frag.right <= frag.left || frag.bottom <= frag.top) null
                else frag.copy(text = t)
            }
        if (cleaned.isEmpty()) return emptyList()

        // Step 1: Collapse stacked fractions first so numerator/bar/denominator become one fragment
        val afterFractions = collapseStackedFractions(cleaned)

        // Step 2: Estimate typical character/line height from non-bar fragments
        val heights = afterFractions.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2].coerceAtLeast(10).toDouble()

        // Step 3: Cluster fragments into baseline-aligned rows
        val rows = clusterIntoRows(afterFractions, medianHeight)

        // Step 4: Within each row, merge fragments left-to-right with superscript/subscript detection
        return rows.mapNotNull { row ->
            val sorted = row.sortedBy { it.left }
            if (sorted.isEmpty()) return@mapNotNull null
            mergeRowWithScripts(sorted).trim().takeIf { it.isNotEmpty() }
        }
    }

    private fun isFractionBar(fragment: OcrTextFragment): Boolean {
        if (!fractionBarRegex.matches(fragment.text)) return false
        // Reject equals signs unless they are notably wide/flat relative to height
        if (fragment.text.all { it == '=' }) return false
        return fragment.width >= fragment.height * 1.1 || fragment.text.length >= 2
    }

    private fun horizontalOverlapRatio(a: OcrTextFragment, b: OcrTextFragment): Double {
        val overlap = (min(a.right, b.right) - max(a.left, b.left)).coerceAtLeast(0)
        val minWidth = min(a.width, b.width).coerceAtLeast(1)
        return overlap.toDouble() / minWidth.toDouble()
    }

    private fun collapseStackedFractions(input: List<OcrTextFragment>): List<OcrTextFragment> {
        val used = BooleanArray(input.size)
        val result = mutableListOf<OcrTextFragment>()

        for (i in input.indices) {
            if (used[i]) continue
            val bar = input[i]
            if (!isFractionBar(bar)) continue

            val barCenterX = bar.centerX
            val maxGap = max(bar.width * 0.9, 60.0)

            var bestNumIdx = -1
            var bestNumDist = Double.POSITIVE_INFINITY
            var bestDenIdx = -1
            var bestDenDist = Double.POSITIVE_INFINITY

            for (j in input.indices) {
                if (j == i || used[j]) continue
                val cand = input[j]
                if (isFractionBar(cand)) continue
                val overlap = horizontalOverlapRatio(bar, cand)
                val xAligned = abs(cand.centerX - barCenterX) <= max(bar.width, cand.width) * 0.7
                if (overlap < 0.25 && !xAligned) continue

                if (cand.bottom <= bar.centerY + cand.height * 0.35) {
                    val gap = (bar.top - cand.bottom).toDouble().coerceAtLeast(0.0)
                    if (gap <= maxGap && gap < bestNumDist) {
                        bestNumDist = gap
                        bestNumIdx = j
                    }
                } else if (cand.top >= bar.centerY - cand.height * 0.35) {
                    val gap = (cand.top - bar.bottom).toDouble().coerceAtLeast(0.0)
                    if (gap <= maxGap && gap < bestDenDist) {
                        bestDenDist = gap
                        bestDenIdx = j
                    }
                }
            }

            if (bestNumIdx != -1 && bestDenIdx != -1) {
                val num = input[bestNumIdx]
                val den = input[bestDenIdx]
                used[i] = true
                used[bestNumIdx] = true
                used[bestDenIdx] = true
                val combinedText = "(${num.text})/(${den.text})"
                result.add(
                    OcrTextFragment(
                        text = combinedText,
                        left = minOf(bar.left, num.left, den.left),
                        top = minOf(bar.top, num.top, den.top),
                        right = maxOf(bar.right, num.right, den.right),
                        bottom = maxOf(bar.bottom, num.bottom, den.bottom),
                    )
                )
            }
        }

        for (i in input.indices) {
            if (!used[i]) result.add(input[i])
        }
        return result
    }

    private fun clusterIntoRows(
        fragments: List<OcrTextFragment>,
        medianHeight: Double,
    ): List<List<OcrTextFragment>> {
        val sortedByY = fragments.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<OcrTextFragment>>()
        val rowCenters = mutableListOf<Double>()

        for (frag in sortedByY) {
            var targetIdx = -1
            var bestDist = Double.POSITIVE_INFINITY
            for (rIdx in rows.indices) {
                val dist = abs(frag.centerY - rowCenters[rIdx])
                val rowHeight = rows[rIdx].maxOf { it.height }.toDouble()
                val threshold = max(medianHeight, rowHeight) * 0.62
                if (dist <= threshold && dist < bestDist) {
                    bestDist = dist
                    targetIdx = rIdx
                }
            }
            if (targetIdx == -1) {
                rows.add(mutableListOf(frag))
                rowCenters.add(frag.centerY)
            } else {
                val row = rows[targetIdx]
                row.add(frag)
                rowCenters[targetIdx] = row.map { it.centerY }.average()
            }
        }
        return rows
    }

    private fun mergeRowWithScripts(sorted: List<OcrTextFragment>): String {
        if (sorted.size == 1) return sorted[0].text
        val sb = StringBuilder(sorted[0].text)
        var base = sorted[0]

        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val cur = sorted[i]
            val horizontalGap = cur.left - prev.right

            val isSmaller = cur.height <= base.height * 0.78
            val closeHorizontally = horizontalGap <= max(base.height * 0.75, 18.0).toInt()
            val prevEndsMathToken = prev.text.lastOrNull()?.let { it.isLetterOrDigit() || it == ')' || it == ']' || it == '|' } == true

            val centerShift = cur.centerY - base.centerY
            val looksSuperscript = isSmaller && closeHorizontally && prevEndsMathToken &&
                centerShift <= -base.height * 0.22 &&
                cur.text.length <= 8 &&
                !cur.text.startsWith("=") &&
                !cur.text.startsWith("<") &&
                !cur.text.startsWith(">")

            val looksSubscript = isSmaller && closeHorizontally && prevEndsMathToken &&
                centerShift >= base.height * 0.22 &&
                cur.text.length <= 4 &&
                cur.text.all { it.isDigit() || it.isLetter() }

            when {
                looksSuperscript -> {
                    val cleanExp = cur.text.trim()
                    if (cleanExp.length == 1 && cleanExp[0].isLetterOrDigit()) {
                        sb.append('^').append(cleanExp)
                    } else {
                        sb.append("^(").append(cleanExp).append(')')
                    }
                    // Keep `base` unchanged so consecutive script tokens align against the base line
                }
                looksSubscript -> {
                    val mapped = cur.text.map { digitToSubscript[it] ?: it }.joinToString("")
                    sb.append(mapped)
                }
                else -> {
                    // Add a space when horizontally separated; skip unnecessary space inside tight tokens
                    if (horizontalGap > max(base.height * 0.12, 2.0).toInt() ||
                        (sb.isNotEmpty() && sb.last() == ' ')
                    ) {
                        if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
                    }
                    sb.append(cur.text)
                    base = cur
                }
            }
        }
        return sb.toString()
    }
}
