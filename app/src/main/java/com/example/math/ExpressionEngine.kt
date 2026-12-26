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

sealed interface ParseResult {
    data class Success(val expression: CompiledExpression) : ParseResult
    data class Error(val message: String) : ParseResult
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
    ): Double {
        return try {
            val result = root.eval(x, angleMode, ans, a, b)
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
    ): Double {
        val h = 1e-5
        val yPlus = evaluate(x + h, angleMode, 0.0, a, b)
        val yMinus = evaluate(x - h, angleMode, 0.0, a, b)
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
    ): Double {
        val h = 1e-4
        val yPlus = evaluate(x + h, angleMode, 0.0, a, b)
        val yCenter = evaluate(x, angleMode, 0.0, a, b)
        val yMinus = evaluate(x - h, angleMode, 0.0, a, b)
        return if (yPlus.isFinite() && yCenter.isFinite() && yMinus.isFinite()) {
            (yPlus - 2.0 * yCenter + yMinus) / (h * h)
        } else {
            Double.NaN
        }
    }
}

internal sealed interface ExprNode {
    fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double): Double
}

private data class NumberNode(val value: Double) : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double) = value
}

private data object VariableXNode : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double) = x
}

private data object ParamANode : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double) = a
}

private data object ParamBNode : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double) = b
}

private data object AnsNode : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double) = ans
}

private data class UnaryNode(val op: Char, val operand: ExprNode) : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double): Double {
        val v = operand.eval(x, angleMode, ans, a, b)
        return when (op) {
            '+' -> v
            '-' -> -v
            else -> Double.NaN
        }
    }
}

private data class FactorialNode(val operand: ExprNode) : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double): Double {
        val v = operand.eval(x, angleMode, ans, a, b)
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
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double): Double {
        val l = left.eval(x, angleMode, ans, a, b)
        val r = right.eval(x, angleMode, ans, a, b)
        return when (op) {
            '+' -> l + r
            '-' -> l - r
            '*' -> l * r
            '/' -> if (abs(r) < 1e-12) Double.NaN else l / r
            '^' -> l.pow(r)
            '%' -> if (abs(r) < 1e-12) Double.NaN else l % r
            else -> Double.NaN
        }
    }
}

private data class FunctionNode(val name: String, val args: List<ExprNode>) : ExprNode {
    override fun eval(x: Double, angleMode: AngleMode, ans: Double, a: Double, b: Double): Double {
        if (args.isEmpty()) return Double.NaN
        val v = args[0].eval(x, angleMode, ans, a, b)
        val v2 = if (args.size >= 2) args[1].eval(x, angleMode, ans, a, b) else Double.NaN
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
            "mod" -> if (!v2.isFinite() || abs(v2) < 1e-12) Double.NaN else v % v2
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

    private val sortedConstants = constants.keys.sortedByDescending { it.length }

    private sealed interface Token {
        data class Number(val value: Double) : Token
        data class Ident(val name: String) : Token
        data class Op(val char: Char) : Token
        data object LParen : Token
        data object RParen : Token
        data object Comma : Token
    }

    fun normalizeInput(raw: String): String {
        var s = raw.trim()
        // Strip leading "y =", "y <=", "f(x) =", etc. if user types/pastes relation syntax
        s = s.replace(
            Regex("^(y|f\\(x\\)|g\\(x\\)|h\\(x\\))\\s*(<=|>=|≤|≥|<|>|=)\\s*", RegexOption.IGNORE_CASE),
            "",
        )
        s = s
            .replace("×", "*")
            .replace("·", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("–", "-")
            .replace("≤", "<=")
            .replace("≥", ">=")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")
            .replace("²", "^2")
            .replace("³", "^3")

        // If the remaining expression contains '=' (e.g. "x^2 = 4"), rewrite as "(lhs)-(rhs)"
        val eqIdx = s.indexOf('=')
        if (eqIdx > 0 && !s.contains("<=") && !s.contains(">=")) {
            val lhs = s.substring(0, eqIdx).trim()
            val rhs = s.substring(eqIdx + 1).trim()
            if (lhs.isNotEmpty() && rhs.isNotEmpty()) {
                s = "($lhs)-($rhs)"
            }
        } else {
            // For standalone inequalities like "sin(x) <= 0.5", plot boundary difference or strip comparator cleanly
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
        return try {
            val tokens = insertImplicitMultiplication(tokenize(cleaned))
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

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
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
                    val numStr = input.substring(start, i)
                    val num = numStr.toDoubleOrNull() ?: throw ParseException("Invalid number: $numStr")
                    tokens.add(Token.Number(num))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    val word = input.substring(start, i).lowercase()
                    if (word in functions || word in constants || word == "x" || word == "t" || word == "a" || word == "b" || word == "ans") {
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
                    throw ParseException("Use abs(...) for absolute value")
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
            if (remaining.startsWith("ans")) {
                out.add(Token.Ident("ans"))
                remaining = remaining.removePrefix("ans")
                continue
            }
            val matchedConst = sortedConstants.firstOrNull { remaining.startsWith(it) }
            if (matchedConst != null) {
                out.add(Token.Ident(matchedConst))
                remaining = remaining.removePrefix(matchedConst)
                continue
            }
            val singleVar = when {
                remaining.startsWith("x") -> "x"
                remaining.startsWith("t") -> "t"
                remaining.startsWith("a") -> "a"
                remaining.startsWith("b") -> "b"
                else -> null
            }
            if (singleVar != null) {
                out.add(Token.Ident(singleVar))
                remaining = remaining.removePrefix(singleVar)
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
                        t.name == "a" -> ParamANode
                        t.name == "b" -> ParamBNode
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
