package com.example.math

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class ScannerTarget {
    HOME_TO_STUDIO,
    ACTIVE_STUDIO_CURVE,
}

@Immutable
data class ScannedEquationCandidate(
    val id: String,
    val rawOcrLine: String,
    val expression: String,
    val confidencePercent: Int,
)

/**
 * Extracts, cleans, normalizes, and ranks mathematical equations from noisy book-page OCR text.
 * Designed for printed textbooks, worksheets, and handwritten math problems.
 */
object EquationScannerEngine {

    private val leadingNoiseRegex = Regex(
        "^(?:(?:problem|example|exercise|question|eq\\.|eq|equation|find|plot|graph|solve|given)(?![a-zA-Z(=])" +
            // an optional label such as "3.1", but never the start of the expression
            "(?:\\s*[0-9]+(?:\\.[0-9]+)*(?=\\s*[:.)]|\\s+[a-zA-Z(]))?\\s*[:.)]?\\s*|" +
            "\\(?[0-9]{1,3}\\)?[.)]\\s+|" +
            "\\(?[a-zA-Z]\\)[.)]?\\s+)",
        RegexOption.IGNORE_CASE,
    )

    private val functionDisplayPrefixRegex = Regex(
        "^(?:y|f\\s*\\(\\s*x\\s*\\)|g\\s*\\(\\s*x\\s*\\)|h\\s*\\(\\s*x\\s*\\))\\s*=\\s*",
        RegexOption.IGNORE_CASE,
    )

    private val proseLeadEquationRegex = Regex(
        "(?:[a-zA-Z]{4,}\\s+)+((?:[fgh]\\s*\\(\\s*x\\s*\\)|[xyz])\\s*(?:<=|>=|<|>|=).+)$",
        RegexOption.IGNORE_CASE,
    )

    private val superscriptMap = mapOf(
        '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
        '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9',
        '⁺' to '+', '⁻' to '-', 'ˣ' to 'x', 'ʸ' to 'y', 'ᵃ' to 'a',
        'ᵇ' to 'b', 'ⁿ' to 'n',
    )

    fun convertUnicodeSuperscripts(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val mapped = superscriptMap[input[i]]
            if (mapped != null) {
                val start = i
                val sup = StringBuilder()
                while (i < input.length) {
                    val ch = input[i]
                    val m = superscriptMap[ch]
                    if (m != null) {
                        sup.append(m)
                        i++
                    } else if (ch == '·' && sup.isNotEmpty() && i + 1 < input.length && superscriptMap.containsKey(input[i + 1])) {
                        sup.append('.')
                        i++
                    } else {
                        break
                    }
                }
                val content = sup.toString()
                if (content.length == 1 && (content[0].isDigit() || content[0].isLetter())) {
                    sb.append('^').append(content)
                } else {
                    sb.append("^(").append(content).append(')')
                }
                if (start == i) i++
            } else {
                sb.append(input[i])
                i++
            }
        }
        return sb.toString()
    }

    fun normalizeOcrMathLine(rawLine: String, stripExplicitYPrefix: Boolean = true): String {
        var s = rawLine.trim()
        if (s.isEmpty()) return ""

        // If prose precedes a clear equation (e.g., "Find the curve y = x^2 - 2x"), isolate the equation
        proseLeadEquationRegex.find(s)?.let { match ->
            s = match.groupValues[1].trim()
        }

        // Strip common problem numbering ("1)", "2.", "(a)", "Eq. 3:")
        s = s.replace(leadingNoiseRegex, "").trim()

        // Strip trailing punctuation often found in textbook sentences
        s = s.trimEnd('.', ',', ';', ':')

        // Convert unicode math symbols & fractions
        s = convertUnicodeSuperscripts(s)
            .replace("−", "-")
            .replace("–", "-")
            .replace("—", "-")
            .replace("×", "*")
            .replace("·", "*")
            .replace("•", "*")
            .replace("÷", "/")
            .replace("≤", "<=")
            .replace("≥", ">=")
            .replace("π", "pi")
            .replace("θ", "theta")
            .replace("½", "0.5")
            .replace("¼", "0.25")
            .replace("¾", "0.75")
            .replace("⅓", "(1/3)")
            .replace("⅔", "(2/3)")
            .replace("√(", "sqrt(")
            .replace(Regex("√([a-zA-Z0-9_.]+)"), "sqrt($1)")

        // Normalize common OCR function-name misreads
        s = s
            .replace(Regex("\\b[sS][iIl1][nN]\\s*\\("), "sin(")
            .replace(Regex("\\b[cC][o0][sS]\\s*\\("), "cos(")
            .replace(Regex("\\b[tT][aA][nN]\\s*\\("), "tan(")
            .replace(Regex("\\b[lL][o0][gG]\\s*\\("), "log(")
            .replace(Regex("\\b[lI][nN]\\s*\\("), "ln(")
            .replace(Regex("\\b[eE][xX][pP]\\s*\\("), "exp(")
            .replace(Regex("\\b[sS][qQ][rR][tT]\\s*\\("), "sqrt(")
            .replace(Regex("\\b[aA][bB][sS]\\s*\\("), "abs(")

        // Collapse excess whitespace around operators and expressions
        s = s.replace(Regex("\\s+"), " ").trim()

        if (stripExplicitYPrefix) {
            s = s.replace(functionDisplayPrefixRegex, "").trim()
        }

        // Convert spacing between tokens cleanly into explicit operators where helpful
        s = s
            .replace(Regex("\\s*([+\\-*/^=])\\s*"), "$1")
            .replace(Regex("\\)\\s+\\("), ")*(")
            .replace(Regex("([0-9.])\\s+([a-zA-Z(])"), "$1*$2")
            .replace(Regex("([xyab])\\s+(sin|cos|tan|ln|log|exp|sqrt|abs)\\b", RegexOption.IGNORE_CASE), "$1*$2")

        return s.trim()
    }

    fun extractCandidates(rawText: String, maxCandidates: Int = 8): List<ScannedEquationCandidate> {
        if (rawText.isBlank()) return emptyList()

        val rawLines = rawText
            .split('\n', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val candidateInputs = linkedSetOf<String>()
        rawLines.forEach { line ->
            candidateInputs.add(line)
            // Also try splitting by ';' or '  ' in case two equations sit side by side on a book page
            if (line.contains(';')) {
                line.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { candidateInputs.add(it) }
            }
        }

        val seenNormalized = mutableSetOf<String>()
        val scored = mutableListOf<Pair<Double, ScannedEquationCandidate>>()

        for (raw in candidateInputs) {
            if (raw.length > 90) continue
            val normalized = normalizeOcrMathLine(raw, stripExplicitYPrefix = true)
            if (normalized.isEmpty()) continue
            if (!seenNormalized.add(normalized.lowercase())) continue

            val relationResult = ExpressionEngine.parseRelation(normalized)
            if (relationResult !is RelationParseResult.Success) continue

            val hasVar = Regex("\\b(x|y|t|v0|theta)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) ||
                Regex("[0-9)]x|[xy][0-9^]").containsMatchIn(normalized) ||
                normalized.contains('x', ignoreCase = true) ||
                normalized.contains('y', ignoreCase = true)

            val hasMathOpOrFn = normalized.any { it in "+-*/^=" } ||
                Regex("\\b(sin|cos|tan|ln|log|sqrt|exp|abs)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)

            // Reject standalone plain numbers (page numbers, problem indices) or lone single letters
            if (!hasVar && !hasMathOpOrFn) continue
            if (!hasVar && normalized.toDoubleOrNull() != null) continue
            if (normalized.length == 1 && !hasMathOpOrFn) continue

            var score = 45.0
            if (hasVar) score += 22.0
            if (raw.contains('=')) score += 12.0
            if (Regex("\\b(sin|cos|tan|ln|log|sqrt|exp|abs)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized)) {
                score += 14.0
            }
            if (normalized.any { it in "+-*/^" }) score += 8.0
            if (raw.contains("y =", ignoreCase = true) || raw.contains("f(x)", ignoreCase = true)) score += 6.0

            // Penalize lines with lots of long non-math words (prose fragments that happened to match)
            val proseWordCount = Regex("\\b[a-zA-Z]{5,}\\b").findAll(raw)
                .count { m ->
                    val w = m.value.lowercase()
                    w !in setOf("theta", "floor", "round", "arcsin", "arccos", "arctan")
                }
            score -= proseWordCount * 10.0

            if (score < 40.0) continue

            val confidence = score.coerceIn(62.0, 99.0).roundToInt()
            scored.add(
                score to ScannedEquationCandidate(
                    id = "scan_${seenNormalized.size}",
                    rawOcrLine = raw,
                    expression = normalized,
                    confidencePercent = confidence,
                )
            )
        }

        return scored
            .sortedByDescending { it.first }
            .take(maxCandidates)
            .map { it.second }
    }
}
