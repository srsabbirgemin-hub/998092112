package com.example.skills

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import java.util.Locale

object MathSandboxSkill {

    /**
     * Evaluates a clean mathematical expression if the prompt looks like a pure calculation,
     * returning a verified numerical result string to eliminate arithmetic hallucinations.
     */
    fun tryEvaluateExpression(input: String): String? {
        val candidate = input.trim()
            .removePrefix("=")
            .removeSuffix("?")
            .trim()
        if (candidate.isEmpty() || candidate.length > 100) return null
        // Must contain at least one digit and one math operator or function
        if (!candidate.any { it.isDigit() }) return null
        if (!candidate.contains(Regex("[+\\-*/^()]|sqrt|sin|cos|tan|log|ln|abs"))) return null
        // Reject prose sentences (multiple spaces with ordinary words)
        val cleaned = candidate.lowercase()
            .replace("pi", PI.toString())
            .replace(Regex("\\be\\b"), kotlin.math.E.toString())
        val allowedChars = Regex("^[0-9.+\\-*/^()%\\s,a-z]+$")
        if (!allowedChars.matches(cleaned)) return null

        return try {
            val parser = ExpressionParser(cleaned)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) return null
            if (value % 1.0 == 0.0 && abs(value) < 1e15) {
                value.toLong().toString()
            } else {
                String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
            }
        } catch (_: Exception) {
            null
        }
    }

    private class ExpressionParser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
            if (pos < str.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val denom = parseFactor()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        x /= denom
                    }
                    eat('%'.code) -> x %= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return +parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val func = str.substring(startPos, pos)
                x = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(x)
                    "sin" -> sin(Math.toRadians(x))
                    "cos" -> cos(Math.toRadians(x))
                    "tan" -> tan(Math.toRadians(x))
                    "log" -> log10(x)
                    "ln" -> ln(x)
                    "abs" -> abs(x)
                    else -> throw IllegalArgumentException("Unknown function: $func")
                }
            } else {
                throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            }

            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
