package com.example.math

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class ScannerTarget {
    HOME_TO_STUDIO,
    ACTIVE_STUDIO_CURVE,
}

enum class ScannedEquationKind(val label: String, val badge: String) {
    FUNCTION("Function", "f(x)"),
    INEQUALITY("Inequality", "≤ / ≥"),
    IMPLICIT("Implicit", "Implicit"),
    SURFACE_3D("3D Surface", "3D"),
    PHYSICS("Physics", "Physics"),
    DERIVATIVE("Derivative", "d/dx"),
    FORMULA("Formula", "Formula"),
}

@Immutable
data class ScannedEquationCandidate(
    val id: String,
    val rawOcrLine: String,
    val expression: String,
    val confidencePercent: Int,
    val kind: ScannedEquationKind = ScannedEquationKind.FUNCTION,
    val displayExpression: String = expression,
    val variableMappingNote: String? = null,
    val category: String? = null,
    val isPlottable: Boolean = true,
)

/**
 * Extracts, cleans, normalizes, classifies, and ranks mathematical equations, inequalities,
 * implicit relations, 3D surfaces, derivatives, and physics formulas from noisy book-page OCR text.
 */
object EquationScannerEngine {

    private val leadingNoiseRegex = Regex(
        "^(?:(?:problem|example|exercise|question|eq\\.|eq|equation|formula|find|plot|graph|sketch|solve|evaluate|compare|given|where)(?![a-zA-Z(=])" +
            // optional numbering such as "3.1", never the start of an expression
            "(?:\\s*[0-9]+(?:\\.[0-9]+)*(?=\\s*[:.)]|\\s+[a-zA-Z(]))?\\s*[:.)]?\\s*|" +
            "\\(?[0-9]{1,3}\\)?[.)]\\s+|" +
            "\\(?[a-zA-Z]\\)[.)]?\\s+)",
        RegexOption.IGNORE_CASE,
    )

    private val functionDisplayPrefixRegex = Regex(
        "^(?:y|f\\s*\\(\\s*x\\s*\\)|g\\s*\\(\\s*x\\s*\\)|h\\s*\\(\\s*x\\s*\\)|p\\s*\\(\\s*x\\s*\\)|q\\s*\\(\\s*x\\s*\\)|r\\s*\\(\\s*x\\s*\\))\\s*=\\s*",
        RegexOption.IGNORE_CASE,
    )

    private val derivativePrefixRegex = Regex(
        "^(?:d[yzf]\\s*/\\s*dx|d\\s*/\\s*dx\\s*\\(?|[fghy]'\\s*\\(\\s*x\\s*\\)|y')\\s*=\\s*",
        RegexOption.IGNORE_CASE,
    )

    private val proseLeadEquationRegex = Regex(
        "(?:[a-zA-Z]{4,}\\s+)+((?:[fgh]\\s*\\(\\s*x(?:\\s*,\\s*y)?\\s*\\)|[xyz]|KE|PE|v\\s*\\(\\s*t\\s*\\)|x\\s*\\(\\s*t\\s*\\)|s\\s*\\(\\s*t\\s*\\)|V\\s*\\(\\s*[rt]\\s*\\)|P\\s*\\(\\s*V\\s*,\\s*T\\s*\\)|B\\s*\\(\\s*r\\s*\\)|N\\s*\\(\\s*t\\s*\\)|Φ\\s*\\(\\s*r\\s*\\)|γ\\s*\\(\\s*v\\s*\\))\\s*(?:<=|>=|≤|≥|≦|≧|⩽|⩾|<|>|≠|∝|=).+)$",
        RegexOption.IGNORE_CASE,
    )

    private val superscriptMap = mapOf(
        '⁰' to '0', '¹' to '1', '²' to '2', '³' to '3', '⁴' to '4',
        '⁵' to '5', '⁶' to '6', '⁷' to '7', '⁸' to '8', '⁹' to '9',
        '⁺' to '+', '⁻' to '-', '⁽' to '(', '⁾' to ')',
        'ˣ' to 'x', 'ʸ' to 'y', 'ᵗ' to 't', 'ᵃ' to 'a',
        'ᵇ' to 'b', 'ⁿ' to 'n', 'ᶜ' to 'c', 'ᵐ' to 'm', 'ᵏ' to 'k',
    )

    private val subscriptMap = mapOf(
        '₀' to '0', '₁' to '1', '₂' to '2', '₃' to '3', '₄' to '4',
        '₅' to '5', '₆' to '6', '₇' to '7', '₈' to '8', '₉' to '9',
        '₊' to '+', '₋' to '-', '₌' to '=', '₍' to '(', '₎' to ')',
        'ₐ' to 'a', 'ₑ' to 'e', 'ₒ' to 'o', 'ₓ' to 'x', 'ₜ' to 't',
        'ₙ' to 'n', 'ₖ' to 'k', 'ₘ' to 'm', 'ₚ' to 'p', 'ₛ' to 's',
        'ᵢ' to 'i', 'ᵣ' to 'r',
    )

    private val unicodeFractionMap = mapOf(
        '½' to "0.5",
        '¼' to "0.25",
        '¾' to "0.75",
        '⅓' to "(1/3)",
        '⅔' to "(2/3)",
        '⅕' to "0.2",
        '⅖' to "0.4",
        '⅗' to "0.6",
        '⅘' to "0.8",
        '⅙' to "(1/6)",
        '⅚' to "(5/6)",
        '⅛' to "0.125",
        '⅜' to "0.375",
        '⅝' to "0.625",
        '⅞' to "0.875",
    )

    private val greekSymbolMap = listOf(
        "π" to "pi",
        "θ" to "theta",
        "ω" to "omega",
        "Ω" to "omega",
        "α" to "alpha",
        "β" to "beta",
        "γ" to "gamma",
        "λ" to "lambda",
        "μ" to "mu",
        "ν" to "nu",
        "ρ" to "rho",
        "σ" to "sigma",
        "τ" to "tau",
        "φ" to "phi",
        "ϕ" to "phi",
        "Φ" to "Phi",
        "ψ" to "psi",
        "Ψ" to "psi",
        "η" to "eta",
        "ε" to "epsilon",
        "ϵ" to "epsilon",
        "κ" to "kappa",
    )

    private val knownMathWords = setOf(
        "theta", "omega", "alpha", "beta", "gamma", "lambda", "sigma", "epsilon", "kappa",
        "floor", "round", "arcsin", "arccos", "arctan", "delta",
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

    private fun convertUnicodeSubscripts(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(subscriptMap[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun replaceUnicodeFractions(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val frac = unicodeFractionMap[ch]
            if (frac != null) sb.append(frac) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun repairOcrTypos(input: String): String {
        var s = input
        // Common function misreads from printed / handwritten OCR
        s = s
            .replace(Regex("\\b[sS5][iIl1][nN]\\s*\\("), "sin(")
            .replace(Regex("\\b[sS][lI]n\\s*\\("), "sin(")
            .replace(Regex("\\b[cC][o0O][sS5]\\s*\\("), "cos(")
            .replace(Regex("\\b[tT][aA4][nN]\\s*\\("), "tan(")
            .replace(Regex("\\b[cC][sS5][cC]\\s*\\("), "csc(")
            .replace(Regex("\\b[sS][eE3][cC]\\s*\\("), "sec(")
            .replace(Regex("\\b[cC][o0O][tT]\\s*\\("), "cot(")
            .replace(Regex("\\b[lL1I][o0O][gG]\\s*\\("), "log(")
            .replace(Regex("\\b[lI1|][nN]\\s*\\("), "ln(")
            .replace(Regex("\\b[eE3][xX×][pP]\\s*\\("), "exp(")
            .replace(Regex("\\b[sS5][qQ][rR]?[tT]\\s*\\("), "sqrt(")
            .replace(Regex("\\b[aA][bB6][sS]\\s*\\("), "abs(")
            .replace(Regex("\\b[cC][bB][rR][tT]\\s*\\("), "cbrt(")

        // Spaced or reversed inequality operators produced by OCR
        s = s
            .replace(Regex("<\\s*="), "<=")
            .replace(Regex(">\\s*="), ">=")
            .replace(Regex("=\\s*<"), "<=")
            .replace(Regex("=\\s*>"), ">=")
            .replace(Regex("≤\\s*="), "<=")
            .replace(Regex("≥\\s*="), ">=")
            .replace("<>", "!=")
            .replace(Regex("!\\s*="), "!=")

        // Fix O/o misread as 0 adjacent to digits or decimals
        s = s
            .replace(Regex("(?<=\\d)[Oo]"), "0")
            .replace(Regex("[Oo](?=\\.\\d)"), "0")
            .replace(Regex("(?<=\\.)[Oo](?=\\d?)"), "0")

        // Fix l/I misread as 1 directly inside numeric tokens (never touching ln/log/lambda)
        s = s
            .replace(Regex("(?<=\\d)[lI](?=\\d|\\.)"), "1")
            .replace(Regex("(?<=\\.)[lI](?=\\d?)"), "1")
            .replace(Regex("\\b[lI](?=0\\b|0\\.)"), "1")
            .replace(Regex("\\^\\s*[lI]\\b"), "^1")

        // Fix uppercase multiplication 'X' between digits/expressions (e.g. "2 X 3" or "6.67 X 10^8")
        s = s.replace(Regex("(?<=\\d)\\s+X\\s+(?=\\d)"), "*")

        // Split physics coefficients from immediately-following trig/exp before wrapping args: "v0sinθ" -> "v0*sinθ"
        s = s
            .replace(Regex("\\b(v0)(sin|cos|tan|exp)", RegexOption.IGNORE_CASE), "$1*$2")
            .replace(Regex("\\b(N0|V0|E0|I0)(e\\^|exp|sin|cos)", RegexOption.IGNORE_CASE), "$1*$2")
            .replace(Regex("(?<![a-zA-Z])A(e\\^|exp\\(|sin\\(|cos\\()"), "A*$1")
            .replace(Regex("(\\))(t|x|y|theta|omega)(?![a-zA-Z])"), "$1*$2")

        // Wrap unparenthesized simple trig/log arguments: "sin x" -> "sin(x)", "cos 2x" -> "cos(2x)", "sin2x" -> "sin(2x)"
        s = s.replace(
            Regex("\\b(sin|cos|tan|csc|sec|cot|ln|log)\\s+(-?[0-9]*\\.?[0-9]*(?:pi|theta|omega|[xyt]))(?![a-zA-Z0-9_(])", RegexOption.IGNORE_CASE),
        ) { m -> "${m.groupValues[1].lowercase()}(${m.groupValues[2]})" }
        s = s.replace(
            Regex("\\b(sin|cos|tan|ln|log)([0-9]+[xyt]|theta|pi)(?![a-zA-Z0-9_(])", RegexOption.IGNORE_CASE),
        ) { m -> "${m.groupValues[1].lowercase()}(${m.groupValues[2]})" }

        // Trig & hyperbolic powers/inverses: "sin^2(x)" -> "(sin(x))^2", "sin^-1(x)" -> "asin(x)"
        s = s.replace(
            Regex("\\b(sin|cos|tan)\\s*\\^\\s*\\(?\\s*-\\s*1\\s*\\)?\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE),
        ) { m -> "a${m.groupValues[1].lowercase()}(${m.groupValues[2]})" }
        s = s.replace(
            Regex("\\b(sin|cos|tan|csc|sec|cot|sinh|cosh|tanh)\\s*\\^\\s*\\(?([0-9]+)\\)?\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE),
        ) { m -> "(${m.groupValues[1].lowercase()}(${m.groupValues[3]}))^${m.groupValues[2]}" }
        s = s.replace(
            Regex("\\b(sin|cos|tan|csc|sec|cot|sinh|cosh|tanh)\\s*\\^\\s*\\(?([0-9]+)\\)?\\s*([a-zA-Z])\\b", RegexOption.IGNORE_CASE),
        ) { m -> "(${m.groupValues[1].lowercase()}(${m.groupValues[3]}))^${m.groupValues[2]}" }

        return s
    }

    fun normalizeOcrMathLine(rawLine: String, stripExplicitYPrefix: Boolean = true): String {
        var s = rawLine.trim()
        if (s.isEmpty()) return ""

        // Strip trailing OCR artifact glyphs often picked up from textbook margins
        s = s.replace(Regex("[■□●▸›»¶†‡]+$"), "").trim()

        // If prose precedes a clear equation (e.g., "Find the curve y = x^2 - 2x"), isolate the equation
        proseLeadEquationRegex.find(s)?.let { match ->
            s = match.groupValues[1].trim()
        }

        // Strip common problem numbering ("1)", "2.", "(a)", "Eq. 3:")
        s = s.replace(leadingNoiseRegex, "").trim()

        // Strip trailing punctuation often found in textbook sentences
        s = s.trimEnd('.', ',', ';', ':', '?')

        // Normalize brackets, smart bars, dashes, operators, fractions, Greek symbols & scripts
        s = convertUnicodeSuperscripts(s)
        s = convertUnicodeSubscripts(s)
        s = replaceUnicodeFractions(s)

        s = s
            .replace("[", "(")
            .replace("]", ")")
            .replace("{", "(")
            .replace("}", ")")
            .replace("‖", "|")
            .replace("│", "|")
            .replace("┃", "|")
            .replace("¦", "|")
            .replace("−", "-")
            .replace("–", "-")
            .replace("—", "-")
            .replace("‐", "-")
            .replace("‑", "-")
            .replace("×", "*")
            .replace("·", "*")
            .replace("•", "*")
            .replace("∗", "*")
            .replace("✕", "*")
            .replace("✖", "*")
            .replace("÷", "/")
            .replace("∕", "/")
            .replace("⁄", "/")
            .replace("≤", "<=")
            .replace("≦", "<=")
            .replace("⩽", "<=")
            .replace("≥", ">=")
            .replace("≧", ">=")
            .replace("⩾", ">=")
            .replace("＜", "<")
            .replace("＞", ">")
            .replace("≠", "!=")
            .replace("≈", "=")
            .replace("∛(", "cbrt(")
            .replace(Regex("∛([a-zA-Z0-9_.]+)"), "cbrt($1)")
            .replace("³√(", "cbrt(")
            .replace(Regex("³√([a-zA-Z0-9_.]+)"), "cbrt($1)")
            .replace("√(", "sqrt(")
            .replace(Regex("√([a-zA-Z0-9_.]+)"), "sqrt($1)")

        for ((greek, word) in greekSymbolMap) {
            s = s.replace(greek, word)
        }

        // Convert paired absolute-value / norm bars |expr| into abs(expr)
        s = s.replace(Regex("\\|([^|]+)\\|")) { m -> "abs(${m.groupValues[1].trim()})" }

        s = repairOcrTypos(s)

        // Collapse excess whitespace around operators and expressions
        s = s.replace(Regex("\\s+"), " ").trim()

        if (stripExplicitYPrefix) {
            s = s.replace(functionDisplayPrefixRegex, "").trim()
        }

        // Strip spaces around all operators AND inequalities cleanly
        s = s
            .replace(Regex("\\s*(<=|>=|!=|∝)\\s*"), "$1")
            .replace(Regex("\\s*([+\\-*/^=<>])\\s*"), "$1")
            .replace(Regex("\\)\\s+\\("), ")*(")
            .replace(Regex("([0-9.])\\s+([a-zA-Z(])"), "$1*$2")
            .replace(Regex("([xyab])\\s+(sin|cos|tan|csc|sec|cot|ln|log|exp|sqrt|cbrt|abs)\\b", RegexOption.IGNORE_CASE), "$1*$2")

        return s.trim()
    }

    /**
     * Convenience entry point for positioned OCR fragments (from ML Kit bounding boxes).
     * Reconstructs stacked fractions, superscripts/subscripts, and split rows before parsing.
     */
    fun extractCandidatesFromFragments(
        fragments: List<OcrTextFragment>,
        maxCandidates: Int = 10,
    ): List<ScannedEquationCandidate> {
        val lines = SpatialOcrReconstructor.reconstruct(fragments)
        return extractCandidates(lines.joinToString("\n"), maxCandidates = maxCandidates)
    }

    fun extractCandidates(rawText: String, maxCandidates: Int = 10): List<ScannedEquationCandidate> {
        if (rawText.isBlank()) return emptyList()

        val rawLines = rawText
            .split('\n', '\r')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val candidateInputs = linkedSetOf<String>()
        rawLines.forEach { line ->
            candidateInputs.add(line)
            // Split side-by-side equations separated by ';', ' and ', ' & ', or comma-separated relations
            if (line.contains(';')) {
                line.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { candidateInputs.add(it) }
            }
            if (Regex("\\s+(?:and|&)\\s+", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                line.split(Regex("\\s+(?:and|&)\\s+", RegexOption.IGNORE_CASE))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { candidateInputs.add(it) }
            }
            if (line.contains(',')) {
                val commaParts = line.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (commaParts.size >= 2 && commaParts.count {
                        it.contains('=') || it.contains('<') || it.contains('>') ||
                            it.contains('≤') || it.contains('≥') || it.contains('≠') || it.contains("!=")
                    } >= 2
                ) {
                    commaParts.forEach { candidateInputs.add(it) }
                }
            }
        }

        val seenNormalized = mutableSetOf<String>()
        val scored = mutableListOf<Pair<Double, ScannedEquationCandidate>>()

        for (raw in candidateInputs) {
            if (raw.length > 110) continue

            // Expand `±` into both '+' and '-' equation branches
            if (raw.contains('±')) {
                val plusBranch = raw.replace("±", "+")
                val minusBranch = raw.replace("±", "-")
                processSingleLine(plusBranch, raw, seenNormalized, scored)
                processSingleLine(minusBranch, raw, seenNormalized, scored)
                continue
            }

            // Expand chained inequalities like "-2 <= x < 5" or "0 < y <= x^2" into individual plottable relations
            val expandedIneqs = expandChainedInequality(raw)
            if (expandedIneqs.size > 1) {
                expandedIneqs.forEach { part ->
                    processSingleLine(part, raw, seenNormalized, scored)
                }
                continue
            }

            processSingleLine(raw, raw, seenNormalized, scored)
        }

        return scored
            .sortedByDescending { it.first }
            .take(maxCandidates)
            .map { it.second }
    }

    private fun expandChainedInequality(raw: String): List<String> {
        val norm = normalizeOcrMathLine(raw, stripExplicitYPrefix = false)
        val matches = Regex("(<=|>=|<|>)").findAll(norm).toList()
        if (matches.size != 2) return listOf(raw)

        val firstOp = matches[0]
        val secondOp = matches[1]
        val left = norm.substring(0, firstOp.range.first).trim()
        val middle = norm.substring(firstOp.range.last + 1, secondOp.range.first).trim()
        val right = norm.substring(secondOp.range.last + 1).trim()
        if (left.isEmpty() || middle.isEmpty() || right.isEmpty()) return listOf(raw)

        val flippedFirstOp = when (firstOp.value) {
            "<" -> ">"
            "<=" -> ">="
            ">" -> "<"
            ">=" -> "<="
            else -> firstOp.value
        }
        return listOf("$middle$flippedFirstOp$left", "$middle${secondOp.value}$right")
    }

    private fun processSingleLine(
        workingRaw: String,
        originalRaw: String,
        seenNormalized: MutableSet<String>,
        scored: MutableList<Pair<Double, ScannedEquationCandidate>>,
    ) {
        // Count long prose words early so pure textbook sentences are never force-mapped into formulas
        val proseWordCount = Regex("\\b[a-zA-Z]{5,}\\b").findAll(workingRaw)
            .count { m -> m.value.lowercase() !in knownMathWords }

        // Detect derivative prefix (e.g. "dy/dx = 3x^2 - 2x", "f'(x) = 2x + 1")
        val cleanedNoNoise = workingRaw.trim()
            .replace(leadingNoiseRegex, "")
            .trimEnd('.', ',', ';', ':', '?')
        val isDerivative = derivativePrefixRegex.containsMatchIn(cleanedNoNoise)
        val preNormalizedRaw = if (isDerivative) {
            cleanedNoNoise.replace(derivativePrefixRegex, "").trim()
        } else {
            workingRaw
        }

        // Handle "≠" (boundary exclusion) and "∝" (proportionality) universally
        val hasNotEqual = preNormalizedRaw.contains("≠") || preNormalizedRaw.contains("!=")
        val hasProportional = preNormalizedRaw.contains("∝")

        val normalizedRaw = normalizeOcrMathLine(preNormalizedRaw, stripExplicitYPrefix = true)
        if (normalizedRaw.isEmpty()) return

        // Handle proportional physics relations like "f(v) ∝ v^2 * exp(-v^2)"
        val effectiveInput = when {
            hasProportional && normalizedRaw.contains("∝") -> {
                val rhsPart = normalizedRaw.substringAfter("∝").trim()
                if (rhsPart.isNotEmpty()) "a*($rhsPart)" else normalizedRaw
            }
            hasNotEqual && normalizedRaw.contains("!=") -> {
                normalizedRaw.replace("!=", "=")
            }
            else -> normalizedRaw
        }

        // Resolve physics formulas and universal variable mappings
        val fullNoStrip = normalizeOcrMathLine(preNormalizedRaw, stripExplicitYPrefix = false)
        // Check relation presence BEFORE stripping explicit y=/f(x)= prefix
        val hasRelationOp = fullNoStrip.any { it in "=<>!" } || hasProportional || hasNotEqual
        if (proseWordCount >= 2 && !hasRelationOp) return

        val physicsRes = PhysicsFormulaMapper.resolve(
            normalized = if (hasProportional || hasNotEqual) effectiveInput else fullNoStrip,
            rawDisplay = workingRaw.trim().replace(leadingNoiseRegex, "").trimEnd('.', ',', ';', ':', '?'),
        )

        val candidateExpr = when {
            physicsRes.isPhysics && ExpressionEngine.parseRelation(physicsRes.plottableExpression) is RelationParseResult.Success -> {
                physicsRes.plottableExpression
            }
            ExpressionEngine.parseRelation(effectiveInput) is RelationParseResult.Success -> {
                effectiveInput
            }
            ExpressionEngine.parseRelation(fullNoStrip) is RelationParseResult.Success -> {
                fullNoStrip
            }
            else -> ""
        }

        if (candidateExpr.isEmpty()) return

        // Strip redundant leading "y=" / "f(x)=" on non-physics explicit functions while keeping "z=", implicit, and inequalities
        val finalExpr = if (!physicsRes.isPhysics) {
            candidateExpr.replace(functionDisplayPrefixRegex, "").trim()
        } else {
            candidateExpr
        }

        if (!seenNormalized.add(finalExpr.lowercase())) return

        val relationResult = ExpressionEngine.parseRelation(finalExpr)
        if (relationResult !is RelationParseResult.Success) return

        val hasVar = Regex("\\b(x|y|t|v0|theta)\\b", RegexOption.IGNORE_CASE).containsMatchIn(finalExpr) ||
            Regex("[0-9)]x|[xy][0-9^]").containsMatchIn(finalExpr) ||
            finalExpr.contains('x', ignoreCase = true) ||
            finalExpr.contains('y', ignoreCase = true)

        val hasMathOpOrFn = finalExpr.any { it in "+-*/^=<>" } ||
            Regex("\\b(sin|cos|tan|csc|sec|cot|asin|acos|atan|sinh|cosh|tanh|ln|log|sqrt|cbrt|exp|abs|floor|ceil|round)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(finalExpr)

        // Reject standalone plain numbers (page numbers, problem indices) or lone single letters
        if (!hasVar && !hasMathOpOrFn) return
        if (!hasVar && finalExpr.toDoubleOrNull() != null) return
        if (finalExpr.length == 1 && !hasMathOpOrFn) return

        // Classify kind accurately
        val kind = when {
            isDerivative -> ScannedEquationKind.DERIVATIVE
            relationResult.relation is ParsedRelation.Inequality -> ScannedEquationKind.INEQUALITY
            hasNotEqual -> ScannedEquationKind.INEQUALITY
            physicsRes.isPhysics -> ScannedEquationKind.PHYSICS
            relationResult.relation is ParsedRelation.ZOfXY -> ScannedEquationKind.SURFACE_3D
            relationResult.relation is ParsedRelation.Implicit -> ScannedEquationKind.IMPLICIT
            else -> ScannedEquationKind.FUNCTION
        }

        var score = 45.0
        if (hasVar) score += 20.0
        if (originalRaw.contains('=') || originalRaw.contains('≤') || originalRaw.contains('≥') ||
            originalRaw.contains('<') || originalRaw.contains('>') || originalRaw.contains("∝")
        ) {
            score += 12.0
        }
        if (kind == ScannedEquationKind.INEQUALITY) score += 10.0
        if (kind == ScannedEquationKind.PHYSICS) score += 14.0
        if (kind == ScannedEquationKind.SURFACE_3D) score += 12.0
        if (kind == ScannedEquationKind.IMPLICIT) score += 10.0
        if (kind == ScannedEquationKind.DERIVATIVE) score += 12.0
        if (Regex("\\b(sin|cos|tan|csc|sec|cot|asin|acos|atan|ln|log|sqrt|cbrt|exp|abs)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(finalExpr)
        ) {
            score += 14.0
        }
        if (finalExpr.any { it in "+-*/^" }) score += 8.0
        if (originalRaw.contains("y =", ignoreCase = true) || originalRaw.contains("f(x)", ignoreCase = true)) {
            score += 6.0
        }

        score -= proseWordCount * 10.0
        if (score < 40.0) return

        val mappingNote = when {
            hasNotEqual -> "Boundary excluded (≠)"
            hasProportional -> listOfNotNull("∝ → a·", physicsRes.mappingNote).joinToString(" · ")
            else -> physicsRes.mappingNote
        }

        val cleanDisplay = workingRaw.trim()
            .replace(leadingNoiseRegex, "")
            .trimEnd('.', ',', ';', ':', '?')
            .ifEmpty { finalExpr }

        val confidence = score.coerceIn(64.0, 99.0).roundToInt()
        scored.add(
            score to ScannedEquationCandidate(
                id = "scan_${seenNormalized.size}",
                rawOcrLine = originalRaw,
                expression = finalExpr,
                confidencePercent = confidence,
                kind = kind,
                displayExpression = cleanDisplay,
                variableMappingNote = mappingNote,
                category = physicsRes.category,
                isPlottable = true,
            )
        )
    }
}
