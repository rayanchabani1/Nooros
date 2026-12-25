package com.example.tools

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.pow

data class CalcResult(
    val expression: String,
    val formattedResult: String,
    val numericValue: Double
)

/**
 * Pure Kotlin safe recursive-descent arithmetic evaluator for the launcher search bar.
 * Supports +, -, *, /, ×, ÷, %, ^, decimals, unary signs, and parentheses.
 * Zero dynamic code execution, zero network dependency.
 */
object InstantCalculator {

    private val numberFormat = DecimalFormat("0.######", DecimalFormatSymbols(Locale.US))

    fun tryEvaluate(rawInput: String): CalcResult? {
        val cleaned = rawInput
            .trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace(" ", "")

        if (cleaned.length < 3) return null
        if (!cleaned.any { it in "+-*/^%" }) return null
        if (!cleaned.all { it.isDigit() || it in ".+-*/^%()" }) return null

        // Avoid evaluating plain phone numbers or single trailing operators
        if (cleaned.endsWith("+") || cleaned.endsWith("-") || cleaned.endsWith("*") || cleaned.endsWith("/") || cleaned.endsWith("^")) {
            return null
        }

        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (!parser.isAtEnd() || result.isNaN() || result.isInfinite()) return null
            CalcResult(
                expression = rawInput.trim(),
                formattedResult = numberFormat.format(result),
                numericValue = result
            )
        } catch (_: Exception) {
            null
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        private fun peek(): Char = if (pos < input.length) input[pos] else '\u0000'

        private fun consume(): Char = input[pos++]

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        consume()
                        value += parseTerm()
                    }
                    '-' -> {
                        consume()
                        value -= parseTerm()
                    }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parsePower()
            while (true) {
                when (peek()) {
                    '*' -> {
                        consume()
                        value *= parsePower()
                    }
                    '/' -> {
                        consume()
                        val denom = parsePower()
                        if (denom == 0.0) throw ArithmeticException("Division by zero")
                        value /= denom
                    }
                    '%' -> {
                        consume()
                        val next = peek()
                        value = if (next.isDigit() || next == '(' || next == '.') {
                            value % parsePower()
                        } else {
                            value / 100.0
                        }
                    }
                    else -> return value
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (peek() == '^') {
                consume()
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> {
                    consume()
                    parseUnary()
                }
                '-' -> {
                    consume()
                    -parseUnary()
                }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            return if (peek() == '(') {
                consume()
                val inner = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Unclosed parenthesis")
                consume()
                inner
            } else {
                val start = pos
                while (!isAtEnd() && (peek().isDigit() || peek() == '.')) {
                    consume()
                }
                if (start == pos) throw IllegalArgumentException("Expected number")
                input.substring(start, pos).toDouble()
            }
        }
    }
}
