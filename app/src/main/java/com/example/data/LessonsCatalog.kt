package com.example.data

import com.example.math.LessonItem

object LessonsCatalog {
    val lessons: List<LessonItem> = listOf(
        LessonItem(
            id = "trig_phase",
            category = "TRIGONOMETRY",
            title = "Sine, Cosine & Phase Shift",
            summary = "Understand how shifting the input translates periodic waves horizontally without changing amplitude or frequency.",
            keyConcept = "y = A·sin(B(x − φ)) has amplitude |A|, period 2π/|B|, and horizontal phase shift φ.",
            workedExample = "Compare sin(x) with cos(x) = sin(x + π/2). At x = 0, sin(0) = 0 while cos(0) = 1.",
            curves = listOf(
                "sin(x)" to 0,
                "cos(x)" to 1,
            ),
            xSpan = 12.56,
            ySpan = 4.0,
        ),
        LessonItem(
            id = "quadratic_vertex",
            category = "ALGEBRA",
            title = "Quadratic Curves & Intercepts",
            summary = "Explore how coefficients stretch, flip, and translate parabolic trajectories across the Cartesian plane.",
            keyConcept = "In f(x) = a(x − h)² + k, the vertex sits at (h, k) and opens upward when a > 0.",
            workedExample = "Plot x² beside 0.5x² − 2. The scaled parabola widens and crosses the x-axis at x = ±2.",
            curves = listOf(
                "x^2" to 0,
                "0.5*x^2 - 2" to 2,
            ),
            xSpan = 10.0,
            ySpan = 8.0,
        ),
        LessonItem(
            id = "rational_asymptotes",
            category = "PRECALCULUS",
            title = "Hyperbolas & Asymptotes",
            summary = "Observe vertical and horizontal asymptotes where rational denominators approach zero or infinity.",
            keyConcept = "For f(x) = 1/x, neither x = 0 nor y = 0 belongs to the curve, creating two symmetric branches.",
            workedExample = "Notice how x = 0 creates a vertical discontinuity while f(x) → 0 as |x| grows large.",
            curves = listOf(
                "1/x" to 1,
                "1/(x-2)" to 3,
            ),
            xSpan = 10.0,
            ySpan = 8.0,
        ),
        LessonItem(
            id = "calculus_derivative",
            category = "CALCULUS",
            title = "Function vs. Derivative Slope",
            summary = "Connect local extrema of a cubic curve directly to the zeros of its quadratic derivative.",
            keyConcept = "Wherever f′(x) = 0, the tangent line to f(x) is horizontal—marking peaks, troughs, or saddles.",
            workedExample = "For f(x) = 0.25x³ − x, the derivative f′(x) = 0.75x² − 1 vanishes at x ≈ ±1.155.",
            curves = listOf(
                "0.25*x^3 - x" to 0,
                "0.75*x^2 - 1" to 4,
            ),
            xSpan = 8.0,
            ySpan = 6.0,
        ),
        LessonItem(
            id = "damped_envelope",
            category = "PHYSICS",
            title = "Exponential Decay Envelopes",
            summary = "See how multiplying a sinusoid by an exponential factor models friction and energy dissipation.",
            keyConcept = "x(t) = e^(−γt)·sin(ωt) stays bounded cleanly between ±e^(−γt) at every instant.",
            workedExample = "At x = 0 the oscillation starts at full envelope 1.0, decaying to 37% after x = 1/γ.",
            curves = listOf(
                "exp(-0.2*x)*sin(3*x)" to 0,
                "exp(-0.2*x)" to 2,
                "-exp(-0.2*x)" to 2,
            ),
            xSpan = 12.0,
            ySpan = 4.0,
        ),
    )
}
