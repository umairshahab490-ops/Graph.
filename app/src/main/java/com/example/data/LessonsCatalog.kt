package com.example.data

import com.example.math.LessonItem

object LessonsCatalog {
    val lessons: List<LessonItem> = listOf(
        LessonItem(
            id = "trig_waves",
            category = "TRIGONOMETRY",
            title = "Trigonometric Waves",
            summary = "Amplitude, frequency & phase shifts across periodic sine and cosine waveforms.",
            keyConcept = "y = a·sin(b·x) has amplitude |a| and period 2π/|b|.",
            workedExample = "Adjusting parameter a scales wave height while b compresses or stretches wavelength.",
            curves = listOf(
                "a*sin(b*x)" to 0,
                "cos(x)" to 1,
            ),
            xSpan = 12.56,
            ySpan = 4.5,
        ),
        LessonItem(
            id = "derivatives_extrema",
            category = "CALCULUS",
            title = "Derivatives & Extrema",
            summary = "Critical points & concavity connecting local peaks and troughs to zeros of f′(x).",
            keyConcept = "Wherever f′(x) = 0, the tangent line is horizontal; f″(x) < 0 marks a peak.",
            workedExample = "Plot f(x) = x² − 2x − 3 alongside its derivative f′(x) = 2x − 2.",
            curves = listOf(
                "x^2 - 2*x - 3" to 0,
                "2*x - 2" to 1,
            ),
            xSpan = 8.0,
            ySpan = 10.0,
        ),
        LessonItem(
            id = "projectile_kinematics",
            category = "PHYSICS",
            title = "Projectile Kinematics",
            summary = "Parabolic trajectories & gravity under constant vertical acceleration g.",
            keyConcept = "y(t) = v₀·sin(θ)·t − ½·g·t² yields range R = v₀²·sin(2θ)/g.",
            workedExample = "Explore Earth, Moon, and Mars trajectories interactively in Physics Lab.",
            curves = listOf(
                "x - 0.025*x^2" to 1,
            ),
            xSpan = 44.0,
            ySpan = 16.0,
            openPhysicsLab = true,
        ),
        LessonItem(
            id = "limits_asymptotes",
            category = "PRECALCULUS",
            title = "Limits & Asymptotes",
            summary = "Rational poles & discontinuities where denominators approach zero.",
            keyConcept = "For f(x) = 1/x, a vertical asymptote forms at x = 0 and y → 0 as |x| → ∞.",
            workedExample = "Compare 1/x and 1/(x − 2) to observe horizontal pole shifts.",
            curves = listOf(
                "1/x" to 0,
                "1/(x-2)" to 2,
            ),
            xSpan = 10.0,
            ySpan = 8.0,
        ),
    )
}
