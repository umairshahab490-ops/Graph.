package com.example.math

/**
 * Result of classifying and optionally mapping a scanned physics formula
 * onto Graph Lab's plottable variables (x, y, a, b, v0, theta, g).
 */
data class PhysicsFormulaResolution(
    val plottableExpression: String,
    val displayExpression: String,
    val category: String?,
    val mappingNote: String?,
    val isPhysics: Boolean,
)

/**
 * Recognizes textbook physics formulas across Mechanics, Thermo, E&M, and Modern Physics,
 * converting common notations into clean plottable expressions with explicit variable mapping hints.
 */
object PhysicsFormulaMapper {

    private data class CanonicalPhysicsRule(
        val category: String,
        val pattern: Regex,
        val plottable: String,
        val mappingNote: String,
    )

    private val canonicalRules = listOf(
        // Mechanics
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^v0\\*?sin\\(?theta\\)?\\*?[tx]-0\\.5\\*?g\\*?[tx]\\^2$", RegexOption.IGNORE_CASE),
            plottable = "v0*sin(theta)*x-0.5*g*x^2",
            mappingNote = "t → x (uses v₀, θ, g)",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^v0\\*?sin\\(?theta\\)?\\*?t\\+?-0\\.5\\*?g\\*?t\\^2$", RegexOption.IGNORE_CASE),
            plottable = "v0*sin(theta)*x-0.5*g*x^2",
            mappingNote = "t → x (uses v₀, θ, g)",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^0\\.5\\*?m\\*?v\\^2$|^\\(?1/2\\)?\\*?m\\*?v\\^2$|^m\\*?v\\^2/2$", RegexOption.IGNORE_CASE),
            plottable = "0.5*a*x^2",
            mappingNote = "v → x, m → a",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^m\\*?g\\*?h$"),
            plottable = "a*g*x",
            mappingNote = "h → x, m → a",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^m\\*?a$"),
            plottable = "b*x",
            mappingNote = "a → x, m → b",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^-?k\\*?x$"),
            plottable = "-a*x",
            mappingNote = "k → a",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^0\\.5\\*?k\\*?x\\^2$|^\\(?1/2\\)?\\*?k\\*?x\\^2$"),
            plottable = "0.5*a*x^2",
            mappingNote = "k → a",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^0\\.5\\*?k\\*?\\(x\\^2\\+y\\^2\\)$|^\\(?1/2\\)?\\*?k\\*?\\(x\\^2\\+y\\^2\\)$"),
            plottable = "0.5*a*(x^2+y^2)",
            mappingNote = "k → a",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^v0\\+?a\\*?t$"),
            plottable = "v0+a*x",
            mappingNote = "t → x (uses v₀, a)",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^v0\\*?t\\+0\\.5\\*?a\\*?t\\^2$|^v0\\*?t\\+\\(?1/2\\)?\\*?a\\*?t\\^2$"),
            plottable = "v0*x+0.5*a*x^2",
            mappingNote = "t → x (uses v₀, a)",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^2\\*?pi\\*?sqrt\\(L/g\\)$", RegexOption.IGNORE_CASE),
            plottable = "2*pi*sqrt(abs(x)/g)",
            mappingNote = "L → x (uses g)",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^-G\\*?M/r$", RegexOption.IGNORE_CASE),
            plottable = "-4/abs(x)",
            mappingNote = "r → x, GM → 4",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^A\\*?cos\\(omega\\*?t(?:\\+phi)?\\)$", RegexOption.IGNORE_CASE),
            plottable = "a*cos(b*x)",
            mappingNote = "t → x, A → a, ω → b",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^A\\*?sin\\(k\\*?x\\)\\*?cos\\(omega\\*?t\\)$", RegexOption.IGNORE_CASE),
            plottable = "a*sin(b*x)*cos(y)",
            mappingNote = "t → y, A → a, k → b",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^A\\*?(?:e\\^\\(-gamma\\*?t\\)|exp\\(-gamma\\*?t\\))\\*?cos\\(omega\\*?t\\)$", RegexOption.IGNORE_CASE),
            plottable = "a*exp(-0.25*x)*cos(b*x)",
            mappingNote = "t → x, A → a, ω → b, γ → 0.25",
        ),
        CanonicalPhysicsRule(
            category = "Mechanics",
            pattern = Regex("^G\\*?m1?\\*?m2?/r\\^2$", RegexOption.IGNORE_CASE),
            plottable = "a/(x^2)",
            mappingNote = "r → x, Gm₁m₂ → a",
        ),

        // Thermodynamics
        CanonicalPhysicsRule(
            category = "Thermo",
            pattern = Regex("^n\\*?R\\*?T/V$", RegexOption.IGNORE_CASE),
            plottable = "(8.314*a)/x",
            mappingNote = "V → x, nT → a, R = 8.314",
        ),
        CanonicalPhysicsRule(
            category = "Thermo",
            pattern = Regex("^epsilon\\*?sigma\\*?A\\*?T\\^4$|^sigma\\*?A\\*?T\\^4$", RegexOption.IGNORE_CASE),
            plottable = "0.05*a*x^4",
            mappingNote = "T → x, εσA → 0.05a",
        ),
        CanonicalPhysicsRule(
            category = "Thermo",
            pattern = Regex("^1-T_?c/T_?h$|^1-Tc/Th$", RegexOption.IGNORE_CASE),
            plottable = "1-x/(abs(x)+a)",
            mappingNote = "Tc → x, Th → |x|+a",
        ),
        CanonicalPhysicsRule(
            category = "Thermo",
            pattern = Regex("^(?:exp|e\\^)\\(-?E/\\(?k\\*?T\\)?\\)$", RegexOption.IGNORE_CASE),
            plottable = "exp(-abs(x)/(b+0.5))",
            mappingNote = "E → x, kT → b+0.5",
        ),

        // E&M
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^k\\*?q1?\\*?q2?/r\\^2$", RegexOption.IGNORE_CASE),
            plottable = "a/x^2",
            mappingNote = "r → x, kq₁q₂ → a",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^I\\*?R$", RegexOption.IGNORE_CASE),
            plottable = "a*x",
            mappingNote = "I → x, R → a",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^I\\^2\\*?R$", RegexOption.IGNORE_CASE),
            plottable = "a*x^2",
            mappingNote = "I → x, R → a",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^I\\*?V$", RegexOption.IGNORE_CASE),
            plottable = "a*x",
            mappingNote = "V → x, I → a",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^V0\\*?\\(1-(?:exp|e\\^)\\(-t/\\(?R\\*?C\\)?\\)\\)$", RegexOption.IGNORE_CASE),
            plottable = "v0*(1-exp(-x/a))",
            mappingNote = "t → x, RC → a (uses v₀)",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^mu0\\*?I/\\(2\\*?pi\\*?r\\)$|^mu0\\*?I/2\\*?pi\\*?r$", RegexOption.IGNORE_CASE),
            plottable = "a/(2*pi*x)",
            mappingNote = "r → x, μ₀I → a",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^1/\\(2\\*?pi\\*?sqrt\\(L\\*?C\\)\\)$", RegexOption.IGNORE_CASE),
            plottable = "1/(2*pi*sqrt(abs(x)))",
            mappingNote = "LC → x",
        ),
        CanonicalPhysicsRule(
            category = "E&M",
            pattern = Regex("^E0\\*?sin\\(k\\*?x-omega\\*?t\\)$", RegexOption.IGNORE_CASE),
            plottable = "a*sin(b*x-y)",
            mappingNote = "E₀ → a, k → b, ωt → y",
        ),

        // Modern Physics
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^m\\*?c\\^2$", RegexOption.IGNORE_CASE),
            plottable = "a*x^2",
            mappingNote = "m → a, c → x (scaled)",
        ),
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^h\\*?nu$|^h\\*?f$", RegexOption.IGNORE_CASE),
            plottable = "a*x",
            mappingNote = "ν/f → x, h → a",
        ),
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^h/p$", RegexOption.IGNORE_CASE),
            plottable = "a/x",
            mappingNote = "p → x, h → a",
        ),
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^1/sqrt\\(1-v\\^2/c\\^2\\)$", RegexOption.IGNORE_CASE),
            plottable = "1/sqrt(1-(x/3)^2)",
            mappingNote = "v → x, c → 3 (scaled)",
        ),
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^N0\\*?(?:exp|e\\^)\\(-lambda\\*?t\\)$", RegexOption.IGNORE_CASE),
            plottable = "a*exp(-b*x)",
            mappingNote = "t → x, N₀ → a, λ → b",
        ),
        CanonicalPhysicsRule(
            category = "Modern",
            pattern = Regex("^sin\\^2\\(n\\*?pi\\*?x/L\\)$|^\\(sin\\(n\\*?pi\\*?x/L\\)\\)\\^2$", RegexOption.IGNORE_CASE),
            plottable = "(sin(b*pi*x))^2",
            mappingNote = "n/L → b",
        ),
    )

    private val physicsLhsRegex = Regex(
        "^(KE|PE|U|K|F|E|P|W|Q|B|I|V|T|N|S|H|L|R|s|d|v|a|h|p|eta|gamma|omega|lambda|Phi|psi|Psi|\\|psi(?:_?n)?\\|\\^2)" +
            "(?:\\s*\\(\\s*([a-zA-Z0-9_]+(?:\\s*,\\s*[a-zA-Z0-9_]+)?)\\s*\\))?\\s*=\\s*(.+)$",
        RegexOption.IGNORE_CASE,
    )

    private val physicsKeywords = setOf(
        "v0", "theta", "omega", "gamma", "lambda", "alpha", "beta", "mu", "mu0",
        "nu", "rho", "sigma", "tau", "phi", "eta", "epsilon", "kappa", "psi",
    )

    private val functionNames = setOf(
        "sin", "cos", "tan", "csc", "sec", "cot",
        "asin", "acos", "atan", "arcsin", "arccos", "arctan",
        "sinh", "cosh", "tanh", "sqrt", "cbrt", "abs",
        "ln", "log", "exp", "floor", "ceil", "round", "sign",
        "min", "max", "pow", "mod",
    )

    private val reservedConstants = setOf("pi", "e", "tau", "phi", "ans")

    private val knownPhysicsVarsByCategory = mapOf(
        "Mechanics" to setOf("v0", "theta", "omega", "gamma", "ke", "pe", "gm", "ma", "mgh"),
        "Thermo" to setOf("nrt", "epsilon", "sigma", "eta", "tc", "th"),
        "E&M" to setOf("mu0", "kq", "rc", "lc", "e0", "i0"),
        "Modern" to setOf("lambda", "nu", "psi", "n0", "mc", "planck"),
    )

    fun detectCategory(normalized: String, rawLhs: String = ""): String? {
        val combined = "$rawLhs $normalized".lowercase()
        for ((cat, keys) in knownPhysicsVarsByCategory) {
            if (keys.any { k ->
                    Regex("\\b${Regex.escape(k)}\\b").containsMatchIn(combined)
                }
            ) {
                return cat
            }
        }
        return when {
            combined.contains("v0") && combined.contains("g") -> "Mechanics"
            combined.contains("omega") || combined.contains("gamma") -> "Mechanics"
            combined.contains("mu0") || combined.contains("kq") || combined.contains("rc") -> "E&M"
            combined.contains("lambda") || combined.contains("psi") || combined.contains("n0") -> "Modern"
            combined.contains("nrt") || combined.contains("eta") || combined.contains("sigma") -> "Thermo"
            else -> null
        }
    }

    /**
     * Resolves a normalized formula line (possibly containing physics LHS labels,
     * Greek words, or extra physics symbols) into a Graph Lab-plottable expression.
     */
    fun resolve(normalized: String, rawDisplay: String): PhysicsFormulaResolution {
        val lhsMatch = physicsLhsRegex.matchEntire(normalized)
        val rawLhs = lhsMatch?.groupValues?.get(1).orEmpty()
        val lhsArgRaw = lhsMatch?.groupValues?.get(2).orEmpty()
        val rhs = lhsMatch?.groupValues?.get(3)?.trim()
            ?: normalized.replace(Regex("^(?:y|f\\s*\\(\\s*x\\s*\\)|h\\s*\\(\\s*t\\s*\\)|x\\s*\\(\\s*t\\s*\\)|y\\s*\\(\\s*t\\s*\\))\\s*=\\s*", RegexOption.IGNORE_CASE), "").trim()

        val lhsArgs = lhsArgRaw
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val rhsCompact = rhs.replace(" ", "")

        // Check iconic Coulomb special case (k*q/r vs k*q1*q2/r^2) before general rules
        if (Regex("^k\\*?q/r$", RegexOption.IGNORE_CASE).matches(rhsCompact)) {
            return PhysicsFormulaResolution(
                plottableExpression = "a/x",
                displayExpression = rawDisplay,
                category = "E&M",
                mappingNote = "r → x, kq → a",
                isPhysics = true,
            )
        }

        // 1. Canonical physics formula patterns
        for (rule in canonicalRules) {
            if (rule.pattern.matches(rhsCompact)) {
                return PhysicsFormulaResolution(
                    plottableExpression = rule.plottable,
                    displayExpression = rawDisplay,
                    category = rule.category,
                    mappingNote = rule.mappingNote,
                    isPhysics = true,
                )
            }
        }

        // 2. If it already parses cleanly as-is (native Graph Lab vars), tag physics if applicable
        val directParsed = ExpressionEngine.parseRelation(normalized)
        val hasPhysicsSignal = lhsMatch != null && rawLhs.length <= 6 &&
            rawLhs.lowercase() !in setOf("x", "y", "z", "f", "g", "h") ||
            physicsKeywords.any { kw -> Regex("\\b$kw\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) } ||
            (rawLhs.equals("v", true) && lhsArgs.isNotEmpty()) ||
            (Regex("\\b(v0|theta)\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized))

        if (directParsed is RelationParseResult.Success) {
            val cat = if (hasPhysicsSignal) detectCategory(normalized, rawLhs) ?: "Physics" else null
            return PhysicsFormulaResolution(
                plottableExpression = normalized,
                displayExpression = rawDisplay,
                category = cat,
                mappingNote = null,
                isPhysics = hasPhysicsSignal,
            )
        }

        // 3. If RHS parses cleanly after stripping a physics LHS label (e.g., "s(t) = 5t^2 + 2t")
        if (lhsMatch != null) {
            val rhsParsed = ExpressionEngine.parseRelation(rhs)
            if (rhsParsed is RelationParseResult.Success) {
                val cat = detectCategory(rhs, rawLhs) ?: "Mechanics"
                val mappingHint = when {
                    lhsArgs.firstOrNull() == "t" && rhs.contains('t') -> "t → x"
                    else -> "$rawLhs → y"
                }
                return PhysicsFormulaResolution(
                    plottableExpression = rhs,
                    displayExpression = rawDisplay,
                    category = cat,
                    mappingNote = mappingHint,
                    isPhysics = true,
                )
            }
        }

        // 4. Universal variable mapping for arbitrary physics formulas (e.g., "F = k*q/r^2 + 2")
        val mapped = attemptUniversalMapping(rhs, lhsArgs, rawLhs)
        if (mapped != null) {
            val (plottable, note) = mapped
            if (ExpressionEngine.parseRelation(plottable) is RelationParseResult.Success) {
                val cat = detectCategory(normalized, rawLhs) ?: "Physics"
                return PhysicsFormulaResolution(
                    plottableExpression = plottable,
                    displayExpression = rawDisplay,
                    category = cat,
                    mappingNote = note,
                    isPhysics = true,
                )
            }
        }

        return PhysicsFormulaResolution(
            plottableExpression = normalized,
            displayExpression = rawDisplay,
            category = detectCategory(normalized, rawLhs),
            mappingNote = null,
            isPhysics = hasPhysicsSignal,
        )
    }

    private fun attemptUniversalMapping(
        rhs: String,
        lhsArgs: List<String>,
        rawLhs: String,
    ): Pair<String, String>? {
        val rawIdents = Regex("[a-zA-Z][a-zA-Z0-9]*")
            .findAll(rhs)
            .map { it.value }
            .filter { token ->
                val lower = token.lowercase()
                lower !in functionNames && lower !in reservedConstants
            }
            .distinct()
            .toList()

        if (rawIdents.isEmpty()) return null
        // Skip prose lines that contain long non-math words
        if (rawIdents.any { it.length >= 6 && it.lowercase() !in physicsKeywords }) return null

        val mapping = linkedMapOf<String, String>()
        val nativeVars = setOf("x", "y", "t", "a", "b", "g", "v0", "theta")
        val unknownVars = rawIdents.filter { it.lowercase() !in nativeVars }
        if (unknownVars.isEmpty()) return null

        // Only allow universal physics mapping when there's a clear formula structure (LHS or <= 4 unknowns)
        if (rawLhs.isEmpty() && unknownVars.size > 3) return null

        val preferredIndependent = listOf("t", "r", "x", "v", "omega", "nu", "V", "T", "L", "s", "h", "p", "E", "theta")
        val xVar = lhsArgs.firstOrNull { a -> rawIdents.any { it.equals(a, ignoreCase = true) } }
            ?: if (rawIdents.any { it.equals("x", ignoreCase = true) }) "x"
            else preferredIndependent.firstOrNull { p -> rawIdents.any { it == p } }
            ?: unknownVars.first()

        var usedA = rawIdents.any { it.equals("a", ignoreCase = true) }
        var usedB = rawIdents.any { it.equals("b", ignoreCase = true) }

        if (!xVar.equals("x", ignoreCase = true) && !xVar.equals("t", ignoreCase = true)) {
            mapping[xVar] = "x"
        }

        val yVar = lhsArgs.getOrNull(1)?.takeIf { a ->
            !a.equals(xVar, ignoreCase = true) && rawIdents.any { it.equals(a, ignoreCase = true) }
        }
        if (yVar != null && !yVar.equals("y", ignoreCase = true)) {
            mapping[yVar] = "y"
        }

        for (ident in unknownVars) {
            if (mapping.containsKey(ident) || ident.equals(xVar, ignoreCase = true) || ident.equals(yVar, ignoreCase = true)) {
                continue
            }
            val replacement = when {
                !usedA -> {
                    usedA = true
                    "a"
                }
                !usedB -> {
                    usedB = true
                    "b"
                }
                else -> "1"
            }
            mapping[ident] = replacement
        }

        if (mapping.isEmpty()) return null

        var expr = rhs
        // Replace longest tokens first so e.g. "mu0" matches before "m"
        mapping.entries
            .sortedByDescending { it.key.length }
            .forEach { (from, to) ->
                expr = expr.replace(Regex("\\b${Regex.escape(from)}\\b"), to)
            }

        val note = mapping.entries.joinToString(", ") { (from, to) -> "$from → $to" }
        return expr to note
    }
}
