package com.example.math

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

enum class AngleMode(val label: String) {
    RAD("RAD"),
    DEG("DEG"),
}

enum class InequalityOp(val symbol: String) {
    LT("<"),
    LE("<="),
    GT(">"),
    GE(">="),
}

sealed interface ParseResult {
    data class Success(val expression: CompiledExpression) : ParseResult
    data class Error(val message: String) : ParseResult
}

sealed interface ParsedRelation {
    data class YOfX(val expression: CompiledExpression) : ParsedRelation
    data class XOfY(val expression: CompiledExpression) : ParsedRelation
    data class ZOfXY(val expression: CompiledExpression) : ParsedRelation
    data class Implicit(val diffExpression: CompiledExpression) : ParsedRelation
    data class Inequality(val op: InequalityOp, val diffExpression: CompiledExpression) : ParsedRelation
}

sealed interface RelationParseResult {
    data class Success(val relation: ParsedRelation) : RelationParseResult
    data class Error(val message: String) : RelationParseResult
}

class CompiledExpression internal constructor(
    private val root: ExprNode,
) {
    fun evaluate(
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
        ans: Double = 0.0,
        a: Double = 1.0,
        b: Double = 1.0,
        y: Double = 0.0,
        v0: Double = 20.0,
        theta: Double = Math.PI / 4.0,
        g: Double = 9.81,
    ): Double {
        return try {
            val result = root.eval(x, y, angleMode, ans, a, b, v0, theta, g)
            if (result.isFinite()) result else Double.NaN
        } catch (_: Exception) {
            Double.NaN
        }
    }

    fun derivativeAt(
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
        a: Double = 1.0,
        b: Double = 1.0,
        y: Double = 0.0,
        v0: Double = 20.0,
        theta: Double = Math.PI / 4.0,
        g: Double = 9.81,
    ): Double {
        val h = 1e-5
        val yPlus = evaluate(x + h, angleMode, 0.0, a, b, y, v0, theta, g)
        val yMinus = evaluate(x - h, angleMode, 0.0, a, b, y, v0, theta, g)
        return if (yPlus.isFinite() && yMinus.isFinite()) {
            (yPlus - yMinus) / (2.0 * h)
        } else {
            Double.NaN
        }
    }

    fun secondDerivativeAt(
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
        a: Double = 1.0,
        b: Double = 1.0,
        y: Double = 0.0,
        v0: Double = 20.0,
        theta: Double = Math.PI / 4.0,
        g: Double = 9.81,
    ): Double {
        val h = 1e-4
        val yPlus = evaluate(x + h, angleMode, 0.0, a, b, y, v0, theta, g)
        val yCenter = evaluate(x, angleMode, 0.0, a, b, y, v0, theta, g)
        val yMinus = evaluate(x - h, angleMode, 0.0, a, b, y, v0, theta, g)
        return if (yPlus.isFinite() && yCenter.isFinite() && yMinus.isFinite()) {
            (yPlus - 2.0 * yCenter + yMinus) / (h * h)
        } else {
            Double.NaN
        }
    }
}

internal sealed interface ExprNode {
    fun eval(
        x: Double,
        y: Double,
        angleMode: AngleMode,
        ans: Double,
        a: Double,
        b: Double,
        v0: Double,
        theta: Double,
        g: Double,
    ): Double
}

private data class NumberNode(val value: Double) : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = value
}

private data object VariableXNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = x
}

private data object VariableYNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = y
}

private data object ParamANode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = a
}

private data object ParamBNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = b
}

private data object PhysicsV0Node : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = v0
}

private data object PhysicsThetaNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = theta
}

private data object PhysicsGNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = g
}

private data object AnsNode : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ) = ans
}

private data class UnaryNode(val op: Char, val operand: ExprNode) : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ): Double {
        val v = operand.eval(x, y, angleMode, ans, a, b, v0, theta, g)
        return when (op) {
            '+' -> v
            '-' -> -v
            else -> Double.NaN
        }
    }
}

private data class FactorialNode(val operand: ExprNode) : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ): Double {
        val v = operand.eval(x, y, angleMode, ans, a, b, v0, theta, g)
        if (!v.isFinite() || v < 0.0 || v > 170.0 || v != floor(v)) return Double.NaN
        var acc = 1.0
        var i = 2
        val n = v.toInt()
        while (i <= n) {
            acc *= i
            i++
        }
        return acc
    }
}

private data class BinaryNode(val op: Char, val left: ExprNode, val right: ExprNode) : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ): Double {
        val l = left.eval(x, y, angleMode, ans, a, b, v0, theta, g)
        val r = right.eval(x, y, angleMode, ans, a, b, v0, theta, g)
        return when (op) {
            '+' -> l + r
            '-' -> l - r
            '*' -> l * r
            '/' -> if (abs(r) < 1e-15) Double.NaN else l / r
            '^' -> l.pow(r)
            '%' -> if (abs(r) < 1e-15) Double.NaN else l % r
            else -> Double.NaN
        }
    }
}

private data class FunctionNode(val name: String, val args: List<ExprNode>) : ExprNode {
    override fun eval(
        x: Double, y: Double, angleMode: AngleMode, ans: Double,
        a: Double, b: Double, v0: Double, theta: Double, g: Double,
    ): Double {
        if (args.isEmpty()) return Double.NaN
        val v = args[0].eval(x, y, angleMode, ans, a, b, v0, theta, g)
        val v2 = if (args.size >= 2) args[1].eval(x, y, angleMode, ans, a, b, v0, theta, g) else Double.NaN
        val toRad = if (angleMode == AngleMode.DEG) Math.PI / 180.0 else 1.0
        val fromRad = if (angleMode == AngleMode.DEG) 180.0 / Math.PI else 1.0
        return when (name) {
            "sin" -> sin(v * toRad)
            "cos" -> cos(v * toRad)
            "tan" -> {
                val c = cos(v * toRad)
                if (abs(c) < 1e-9) Double.NaN else sin(v * toRad) / c
            }
            "csc" -> {
                val s = sin(v * toRad)
                if (abs(s) < 1e-9) Double.NaN else 1.0 / s
            }
            "sec" -> {
                val c = cos(v * toRad)
                if (abs(c) < 1e-9) Double.NaN else 1.0 / c
            }
            "cot" -> {
                val s = sin(v * toRad)
                if (abs(s) < 1e-9) Double.NaN else cos(v * toRad) / s
            }
            "asin", "arcsin" -> if (v < -1.0 || v > 1.0) Double.NaN else asin(v) * fromRad
            "acos", "arccos" -> if (v < -1.0 || v > 1.0) Double.NaN else acos(v) * fromRad
            "atan", "arctan" -> atan(v) * fromRad
            "sinh" -> sinh(v)
            "cosh" -> cosh(v)
            "tanh" -> tanh(v)
            "sqrt", "√" -> if (v < 0.0) Double.NaN else sqrt(v)
            "cbrt" -> cbrt(v)
            "abs" -> abs(v)
            "ln" -> if (v <= 0.0) Double.NaN else ln(v)
            "log" -> if (v <= 0.0) Double.NaN else log10(v)
            "exp" -> exp(v)
            "floor" -> floor(v)
            "ceil" -> ceil(v)
            "round" -> round(v)
            "sign" -> sign(v)
            "min" -> if (v2.isFinite()) min(v, v2) else v
            "max" -> if (v2.isFinite()) max(v, v2) else v
            "pow" -> if (v2.isFinite()) v.pow(v2) else Double.NaN
            "mod" -> if (!v2.isFinite() || abs(v2) < 1e-15) Double.NaN else v % v2
            else -> Double.NaN
        }
    }
}

object ExpressionEngine {

    private val functions = setOf(
        "sin", "cos", "tan", "csc", "sec", "cot",
        "asin", "acos", "atan", "arcsin", "arccos", "arctan",
        "sinh", "cosh", "tanh",
        "sqrt", "cbrt", "abs", "ln", "log", "exp",
        "floor", "ceil", "round", "sign",
        "min", "max", "pow", "mod",
    )

    private val sortedFunctions = functions.sortedByDescending { it.length }

    private val constants = mapOf(
        "pi" to Math.PI,
        "e" to Math.E,
        "tau" to (2.0 * Math.PI),
        "phi" to ((1.0 + sqrt(5.0)) / 2.0),
    )

    private const val MAX_LENGTH = 500

    private val sortedConstants = constants.keys.sortedByDescending { it.length }

    private val multiVariables = listOf("theta", "ans", "v0")

    private val singleVariables = setOf("x", "y", "t", "a", "b", "g")

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Ident(val name: String) : Token
        data class Op(val char: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Comma : Token
    }

    private fun normalizeTrigPowers(input: String): String {
        var s = input
        // Inverse trig powers: sin^-1(x), sin^(-1)(x) -> asin(x)
        s = s.replace(
            Regex("\\b(sin|cos|tan)\\s*\\^\\s*\\(?\\s*-\\s*1\\s*\\)?\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE),
        ) { m -> "a${m.groupValues[1].lowercase()}(${m.groupValues[2]})" }
        // Standard trig/hyperbolic positive integer powers: sin^2(x) -> (sin(x))^2, sin^2 x -> (sin(x))^2
        s = s.replace(
            Regex("\\b(sin|cos|tan|csc|sec|cot|sinh|cosh|tanh)\\s*\\^\\s*\\(?([0-9]+)\\)?\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE),
        ) { m -> "(${m.groupValues[1].lowercase()}(${m.groupValues[3]}))^${m.groupValues[2]}" }
        s = s.replace(
            Regex("\\b(sin|cos|tan|csc|sec|cot|sinh|cosh|tanh)\\s*\\^\\s*\\(?([0-9]+)\\)?\\s*([a-zA-Z])\\b", RegexOption.IGNORE_CASE),
        ) { m -> "(${m.groupValues[1].lowercase()}(${m.groupValues[3]}))^${m.groupValues[2]}" }
        return s
    }

    private fun normalizeSymbols(raw: String): String {
        val base = raw.trim()
            .replace("×", "*")
            .replace("·", "*")
            .replace("•", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("—", "-")
            .replace("≤", "<=")
            .replace("≦", "<=")
            .replace("⩽", "<=")
            .replace("≥", ">=")
            .replace("≧", ">=")
            .replace("⩾", ">=")
            .replace("＜", "<")
            .replace("＞", ">")
            .replace("π", "pi")
            .replace("θ", "theta")
            .replace("v₀", "v0")
            .replace("V₀", "v0")
            .replace("½", "0.5")
            .replace("¼", "0.25")
            .replace("¾", "0.75")
            .replace("∛(", "cbrt(")
            .replace(Regex("∛([a-zA-Z0-9_.]+)"), "cbrt($1)")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("⁴", "^4")
        return normalizeTrigPowers(base)
    }

    fun normalizeInput(raw: String): String {
        var s = normalizeSymbols(raw)
        // Strip leading "y =", "y <=", "f(x) =", "z =", etc.
        s = s.replace(
            Regex("^(y|z|f\\(x(?:,y)?\\)|g\\(x(?:,y)?\\)|h\\(x\\))\\s*(<=|>=|<|>|=)\\s*", RegexOption.IGNORE_CASE),
            "",
        )

        val eqIdx = s.indexOf('=')
        if (eqIdx > 0 && !s.contains("<=") && !s.contains(">=")) {
            val lhs = s.substring(0, eqIdx).trim()
            val rhs = s.substring(eqIdx + 1).trim()
            if (lhs.isNotEmpty() && rhs.isNotEmpty()) {
                s = "($lhs)-($rhs)"
            }
        } else {
            val compMatch = Regex("^(.+?)\\s*(<=|>=|<|>)\\s*(.+)$").matchEntire(s)
            if (compMatch != null) {
                val lhs = compMatch.groupValues[1].trim()
                val rhs = compMatch.groupValues[3].trim()
                if (lhs.isNotEmpty() && rhs.isNotEmpty()) {
                    s = if (lhs.equals("0", true)) rhs else "($lhs)-($rhs)"
                }
            }
        }
        return s
    }

    fun parse(raw: String): ParseResult {
        val cleaned = normalizeInput(raw)
        if (cleaned.isBlank()) {
            return ParseResult.Error("Enter an expression")
        }
        return parsePureExpression(cleaned)
    }

    fun parseRelation(raw: String): RelationParseResult {
        val s = normalizeSymbols(raw)
        if (s.isBlank()) {
            return RelationParseResult.Error("Enter an expression")
        }

        val ineqMatch = Regex("^(.*?)(<=|>=|<|>)(.*)$").matchEntire(s)
        if (ineqMatch != null) {
            var lhs = ineqMatch.groupValues[1].trim()
            val opStr = ineqMatch.groupValues[2]
            val rhs = ineqMatch.groupValues[3].trim()
            if (lhs.isEmpty() || rhs.isEmpty()) {
                return RelationParseResult.Error("Incomplete inequality")
            }
            // Reject chained inequalities here; EquationScannerEngine splits them cleanly.
            if (rhs.contains("<") || rhs.contains(">")) {
                return RelationParseResult.Error("Enter one inequality per curve")
            }
            // Support f(x) <= ..., g(x) >= ..., h(x) < ..., p(x) > ... as y-inequalities
            // and z / f(x,y) / g(x,y) inequalities as 3D surface relations.
            if (Regex("^[fghpqr]\\s*\\(\\s*x\\s*\\)$", RegexOption.IGNORE_CASE).matches(lhs)) {
                lhs = "y"
            } else if (Regex("^(z|[fg]\\s*\\(\\s*x\\s*,\\s*y\\s*\\))$", RegexOption.IGNORE_CASE).matches(lhs)) {
                return when (val compiled = parsePureExpression(rhs)) {
                    is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.ZOfXY(compiled.expression))
                    is ParseResult.Error -> RelationParseResult.Error(compiled.message)
                }
            }
            val op = when (opStr) {
                "<" -> InequalityOp.LT
                "<=" -> InequalityOp.LE
                ">" -> InequalityOp.GT
                else -> InequalityOp.GE
            }
            return when (val compiled = parsePureExpression("($lhs)-($rhs)")) {
                is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.Inequality(op, compiled.expression))
                is ParseResult.Error -> RelationParseResult.Error(compiled.message)
            }
        }

        val eqIdx = s.indexOf('=')
        if (eqIdx != -1) {
            val lhsRaw = s.substring(0, eqIdx).trim()
            val rhsRaw = s.substring(eqIdx + 1).trim()
            if (rhsRaw.isEmpty()) return RelationParseResult.Error("Incomplete equation")

            if (Regex("^(z|f\\s*\\(\\s*x\\s*,\\s*y\\s*\\)|g\\s*\\(\\s*x\\s*,\\s*y\\s*\\))$", RegexOption.IGNORE_CASE).matches(lhsRaw)) {
                return when (val compiled = parsePureExpression(rhsRaw)) {
                    is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.ZOfXY(compiled.expression))
                    is ParseResult.Error -> RelationParseResult.Error(compiled.message)
                }
            }
            if (Regex("^(y|f\\s*\\(\\s*x\\s*\\)|g\\s*\\(\\s*x\\s*\\)|h\\s*\\(\\s*x\\s*\\)|p\\s*\\(\\s*x\\s*\\)|q\\s*\\(\\s*x\\s*\\)|r\\s*\\(\\s*x\\s*\\))$", RegexOption.IGNORE_CASE).matches(lhsRaw)) {
                return when (val compiled = parsePureExpression(rhsRaw)) {
                    is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.YOfX(compiled.expression))
                    is ParseResult.Error -> RelationParseResult.Error(compiled.message)
                }
            }
            if (lhsRaw.equals("x", ignoreCase = true)) {
                return when (val compiled = parsePureExpression(rhsRaw)) {
                    is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.XOfY(compiled.expression))
                    is ParseResult.Error -> RelationParseResult.Error(compiled.message)
                }
            }
            if (lhsRaw.isEmpty()) return RelationParseResult.Error("Incomplete equation")
            return when (val compiled = parsePureExpression("($lhsRaw)-($rhsRaw)")) {
                is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.Implicit(compiled.expression))
                is ParseResult.Error -> RelationParseResult.Error(compiled.message)
            }
        }

        return when (val compiled = parsePureExpression(s)) {
            is ParseResult.Success -> RelationParseResult.Success(ParsedRelation.YOfX(compiled.expression))
            is ParseResult.Error -> RelationParseResult.Error(compiled.message)
        }
    }

    private fun parsePureExpression(expr: String): ParseResult {
        if (expr.isBlank()) return ParseResult.Error("Enter an expression")
        if (expr.length > MAX_LENGTH) return ParseResult.Error("Expression is too long")
        return try {
            val tokens = insertImplicitMultiplication(tokenize(expr))
            val parser = Parser(tokens)
            val root = parser.parseExpression()
            if (!parser.isAtEnd()) {
                ParseResult.Error("Unexpected token near end")
            } else {
                ParseResult.Success(CompiledExpression(root))
            }
        } catch (e: ParseException) {
            ParseResult.Error(e.message ?: "Invalid expression")
        }
    }

    fun evaluateScalar(
        raw: String,
        angleMode: AngleMode = AngleMode.RAD,
        ans: Double = 0.0,
        a: Double = 1.0,
        b: Double = 1.0,
    ): Result<Double> {
        return when (val parsed = parse(raw)) {
            is ParseResult.Error -> Result.failure(IllegalArgumentException(parsed.message))
            is ParseResult.Success -> {
                val value = parsed.expression.evaluate(0.0, angleMode, ans, a, b)
                if (value.isFinite()) Result.success(value)
                else Result.failure(ArithmeticException("Undefined result"))
            }
        }
    }

    fun formatNumber(value: Double, maxDecimals: Int = 4): String {
        if (!value.isFinite()) return "undefined"
        val rounded = if (abs(value) < 1e-10) 0.0 else value
        if (abs(rounded) >= 1e7 || (abs(rounded) > 0 && abs(rounded) < 1e-4)) {
            return String.format(java.util.Locale.US, "%.3e", rounded)
        }
        val formatted = String.format(java.util.Locale.US, "%.${maxDecimals}f", rounded)
        return formatted.trimEnd('0').trimEnd('.').ifEmpty { "0" }
    }

    fun formatValue(
        value: Double,
        formatMode: NumberFormatMode,
        decimals: Int = 4,
        fixedDecimals: Boolean = true,
        allowPi: Boolean = false,
        angleMode: AngleMode = AngleMode.RAD,
        maxDenominator: Int = 20,
        maxError: Double = 0.002,
        piTolerance: Double = 0.001,
    ): String {
        if (!value.isFinite()) return "undefined"
        val clean = if (abs(value) < 1e-10) 0.0 else value
        if (formatMode == NumberFormatMode.FRAC) {
            if (abs(clean) < 1e-6) return "0"
            if (allowPi && angleMode == AngleMode.RAD) {
                for (d in intArrayOf(1, 2, 3, 4, 6)) {
                    val k = round((clean * d) / Math.PI).toInt()
                    if (k != 0 && abs(clean - (k * Math.PI) / d) < piTolerance) {
                        val sign = if (k < 0) "-" else ""
                        val ak = abs(k)
                        val numStr = if (ak == 1) "π" else "${ak}π"
                        val mark = if (abs(clean - (k * Math.PI) / d) > 1e-9) "≈" else ""
                        return if (d == 1) "$mark$sign$numStr" else "$mark$sign$numStr/$d"
                    }
                }
            }
            val sign = if (clean < 0) "-" else ""
            val absVal = abs(clean)
            val intTol = if (maxDenominator >= 64) 1e-9 else 1e-4
            val roundedInt = round(absVal)
            if (abs(absVal - roundedInt) < intTol) {
                return "$sign${roundedInt.toLong()}"
            }
            var bestP = 1L
            var bestQ = 1L
            var bestErr = Double.POSITIVE_INFINITY
            for (q in 2..maxDenominator) {
                val p = round(absVal * q).toLong()
                val err = abs(absVal - p.toDouble() / q)
                if (err < bestErr) {
                    bestErr = err
                    bestP = p
                    bestQ = q.toLong()
                }
            }
            if (bestErr < maxError && bestP > 0L) {
                val g = gcd(bestP, bestQ)
                val p = bestP / g
                val q = bestQ / g
                val mark = if (abs(absVal - p.toDouble() / q) > 1e-9) "≈" else ""
                return if (q == 1L) "$mark$sign$p" else "$mark$sign$p/$q"
            }
        }
        return if (fixedDecimals) {
            if (abs(clean) >= 1e7) {
                String.format(java.util.Locale.US, "%.3e", clean)
            } else {
                val rawStr = String.format(java.util.Locale.US, "%.${decimals}f", clean)
                if (rawStr == "-0.${"0".repeat(decimals)}" || rawStr == "-0") {
                    rawStr.removePrefix("-")
                } else {
                    rawStr
                }
            }
        } else {
            formatNumber(clean, decimals)
        }
    }

    /** Full-precision text of a result, safe to put back into the input and reuse. */
    fun toInputString(value: Double): String {
        if (value == 0.0) return "0"
        val magnitude = abs(value)
        return if (magnitude >= 1e-9 && magnitude < 1e15) {
            java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        } else {
            value.toString()
        }
    }

    private fun gcd(x: Long, y: Long): Long {
        var a = abs(x)
        var b = abs(y)
        while (b != 0L) {
            val t = b
            b = a % b
            a = t
        }
        return if (a == 0L) 1L else a
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var openBars = 0
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var hasDot = c == '.'
                    i++
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !hasDot))) {
                        if (input[i] == '.') hasDot = true
                        i++
                    }
                    // Scientific notation: 2e3, 1.5E-2. A bare "2e" or "2e^x" still means 2 * e.
                    if (i < input.length && (input[i] == 'e' || input[i] == 'E')) {
                        var j = i + 1
                        if (j < input.length && (input[j] == '+' || input[j] == '-')) j++
                        if (j < input.length && input[j].isDigit()) {
                            while (j < input.length && input[j].isDigit()) j++
                            i = j
                        }
                    }
                    val numStr = input.substring(start, i)
                    val num = numStr.toDoubleOrNull() ?: throw ParseException("Invalid number: $numStr")
                    tokens.add(Token.Number(num))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    // Capture physics velocity identifier `v0` (letter followed by single digit '0')
                    if (i - start == 1 && input[start].lowercaseChar() == 'v' && i < input.length && input[i] == '0') {
                        i++
                        tokens.add(Token.Ident("v0"))
                        continue
                    }
                    val word = input.substring(start, i).lowercase()
                    if (word in functions || word in constants || word in multiVariables || word in singleVariables) {
                        tokens.add(Token.Ident(word))
                    } else {
                        splitIdentifier(word, tokens)
                    }
                }
                c in "+-*/^!%" -> {
                    tokens.add(Token.Op(c))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == ',' -> {
                    tokens.add(Token.Comma)
                    i++
                }
                c == '|' -> {
                    val prev = tokens.lastOrNull()
                    // A bar after a value closes the open one; with none open, "2|x|" starts a new one.
                    val opens = openBars == 0 || prev == null || (prev is Token.Op && prev.char != '!') ||
                        prev == Token.LParen || prev == Token.Comma ||
                        (prev is Token.Ident && prev.name in functions)
                    if (opens) {
                        openBars++
                        tokens.add(Token.Ident("abs"))
                        tokens.add(Token.LParen)
                    } else {
                        openBars--
                        tokens.add(Token.RParen)
                    }
                    i++
                }
                else -> throw ParseException("Unexpected symbol '$c'")
            }
        }
        return tokens
    }

    private fun splitIdentifier(word: String, out: MutableList<Token>) {
        var remaining = word
        while (remaining.isNotEmpty()) {
            val matchedFn = sortedFunctions.firstOrNull { remaining.startsWith(it) }
            if (matchedFn != null) {
                out.add(Token.Ident(matchedFn))
                remaining = remaining.removePrefix(matchedFn)
                continue
            }
            val matchedMulti = multiVariables.firstOrNull { remaining.startsWith(it) }
            if (matchedMulti != null) {
                out.add(Token.Ident(matchedMulti))
                remaining = remaining.removePrefix(matchedMulti)
                continue
            }
            val matchedConst = sortedConstants.firstOrNull { remaining.startsWith(it) }
            if (matchedConst != null) {
                out.add(Token.Ident(matchedConst))
                remaining = remaining.removePrefix(matchedConst)
                continue
            }
            val ch = remaining.first().toString()
            if (ch in singleVariables) {
                out.add(Token.Ident(ch))
                remaining = remaining.removePrefix(ch)
                continue
            }
            throw ParseException("Unknown identifier '$word'")
        }
    }

    private fun insertImplicitMultiplication(raw: List<Token>): List<Token> {
        if (raw.size <= 1) return raw
        val result = mutableListOf<Token>()
        for (i in raw.indices) {
            val current = raw[i]
            result.add(current)
            if (i + 1 < raw.size) {
                val next = raw[i + 1]
                val currentEndsValue = current is Token.Number ||
                    current is Token.RParen ||
                    (current is Token.Op && current.char == '!') ||
                    (current is Token.Ident && current.name !in functions)
                val nextStartsValue = next is Token.Number ||
                    next is Token.LParen ||
                    next is Token.Ident
                if (currentEndsValue && nextStartsValue) {
                    result.add(Token.Op('*'))
                }
            }
        }
        return result
    }

    private class ParseException(message: String) : RuntimeException(message)

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun isAtEnd() = pos >= tokens.size

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): ExprNode = parseAddSub()

        private fun parseAddSub(): ExprNode {
            var left = parseMulDiv()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.char == '+' || t.char == '-')) {
                    consume()
                    val right = parseMulDiv()
                    left = BinaryNode(t.char, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMulDiv(): ExprNode {
            var left = parseUnary()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.char == '*' || t.char == '/' || t.char == '%')) {
                    consume()
                    val right = parseUnary()
                    left = BinaryNode(t.char, left, right)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): ExprNode {
            val t = peek()
            if (t is Token.Op && (t.char == '+' || t.char == '-')) {
                consume()
                return UnaryNode(t.char, parseUnary())
            }
            return parsePower()
        }

        private fun parsePower(): ExprNode {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.char == '^') {
                consume()
                val exponent = parseUnary()
                return BinaryNode('^', base, exponent)
            }
            return base
        }

        private fun parsePostfix(): ExprNode {
            var node = parsePrimary()
            while (true) {
                val t = peek()
                if (t is Token.Op && t.char == '!') {
                    consume()
                    node = FactorialNode(node)
                } else {
                    break
                }
            }
            return node
        }

        private fun parsePrimary(): ExprNode {
            val t = peek() ?: throw ParseException("Incomplete expression")
            return when (t) {
                is Token.Number -> {
                    consume()
                    NumberNode(t.value)
                }
                is Token.LParen -> {
                    consume()
                    val inner = parseExpression()
                    if (peek() !is Token.RParen) {
                        throw ParseException("Missing closing ')'")
                    }
                    consume()
                    inner
                }
                is Token.Ident -> {
                    consume()
                    when {
                        t.name == "x" || t.name == "t" -> VariableXNode
                        t.name == "y" -> VariableYNode
                        t.name == "a" -> ParamANode
                        t.name == "b" -> ParamBNode
                        t.name == "v0" -> PhysicsV0Node
                        t.name == "theta" -> PhysicsThetaNode
                        t.name == "g" -> PhysicsGNode
                        t.name == "ans" -> AnsNode
                        t.name in constants -> NumberNode(constants.getValue(t.name))
                        t.name in functions -> {
                            val args = mutableListOf<ExprNode>()
                            if (peek() is Token.LParen) {
                                consume()
                                args.add(parseExpression())
                                while (peek() is Token.Comma) {
                                    consume()
                                    args.add(parseExpression())
                                }
                                if (peek() !is Token.RParen) {
                                    throw ParseException("Missing ')' after ${t.name}(...")
                                }
                                consume()
                            } else {
                                args.add(parseUnary())
                            }
                            FunctionNode(t.name, args)
                        }
                        else -> throw ParseException("Unknown '${t.name}'")
                    }
                }
                else -> throw ParseException("Invalid syntax")
            }
        }
    }
}
