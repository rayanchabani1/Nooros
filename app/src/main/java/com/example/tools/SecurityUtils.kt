package com.example.tools

import java.security.SecureRandom

/**
 * Local offline security & text utilities for NoorOS v0.0.8:
 * - Strong random password generator using SecureRandom (/pass)
 * - Quick text word/char counter (/count <text>)
 */
object SecurityUtils {

    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#$%&*-_=+"
    private const val ALL = UPPER + LOWER + DIGITS + SYMBOLS

    private val secureRandom = SecureRandom()

    fun generatePassword(length: Int = 16): String {
        val safeLen = length.coerceIn(10, 48)
        val chars = CharArray(safeLen)
        // Guarantee at least one of each class
        chars[0] = UPPER[secureRandom.nextInt(UPPER.length)]
        chars[1] = LOWER[secureRandom.nextInt(LOWER.length)]
        chars[2] = DIGITS[secureRandom.nextInt(DIGITS.length)]
        chars[3] = SYMBOLS[secureRandom.nextInt(SYMBOLS.length)]
        for (i in 4 until safeLen) {
            chars[i] = ALL[secureRandom.nextInt(ALL.length)]
        }
        // Fisher-Yates shuffle
        for (i in safeLen - 1 downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    data class TextCountResult(val chars: Int, val words: Int, val lines: Int)

    fun countText(input: String): TextCountResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return TextCountResult(0, 0, 0)
        val words = trimmed.split(Regex("\\s+")).count { it.isNotEmpty() }
        val lines = input.lines().size
        return TextCountResult(input.length, words, lines)
    }
}
