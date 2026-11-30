package com.example.core

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin recursive-descent scientific mathematical expression parser.
 * Supports standard arithmetic, parentheses, implicit multiplication, unary +/-,
 * right-associative exponentiation, percentage, factorial, constants (pi, e),
 * and scientific/inverse trig/log functions in both DEG and RAD modes.
 * Never uses unsafe eval().
 */
object MathExpressionEngine {

    sealed interface EvalResult {
        data class Success(val value: Double, val formatted: String) : EvalResult
        data class Error(val message: String) : EvalResult
    }

    fun evaluate(rawExpression: String, isDegreeMode: Boolean = true): EvalResult {
        val cleaned = rawExpression
            .trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("√", "sqrt")

        if (cleaned.isEmpty()) return EvalResult.Error("Enter an expression")

        return try {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, isDegreeMode)
            val value = parser.parseExpression()
            if (parser.hasRemaining()) {
                return EvalResult.Error("Unexpected token near '${parser.peekRaw()}'")
            }
            if (value.isNaN() || value.isInfinite()) {
                return EvalResult.Error("Undefined or infinite result")
            }
            val normalized = if (abs(value) < 1e-13) 0.0 else value
            EvalResult.Success(normalized, formatNumber(normalized))
        } catch (e: IllegalArgumentException) {
            EvalResult.Error(e.message ?: "Syntax error")
        } catch (e: ArithmeticException) {
            EvalResult.Error(e.message ?: "Math error")
        } catch (e: Exception) {
            EvalResult.Error("Invalid expression")
        }
    }

    fun formatNumber(value: Double): String {
        if (value == 0.0) return "0"
        val absVal = abs(value)
        if (absVal >= 1e12 || (absVal > 0 && absVal < 1e-9)) {
            return String.format(java.util.Locale.US, "%.8E", value)
                .replace(Regex("0+E"), "E")
                .replace(".E", "E")
        }
        val bd = BigDecimal(value, MathContext(12, RoundingMode.HALF_UP))
            .stripTrailingZeros()
        return bd.toPlainString()
    }

    private sealed interface Token {
        data class Num(val value: Double) : Token
        data class Ident(val name: String) : Token
        data class Op(val symbol: Char) : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(input: String): List<Token> {
        val raw = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var seenDot = (c == '.')
                    i++
                    while (i < input.length && (input[i].isDigit() || (input[i] == '.' && !seenDot))) {
                        if (input[i] == '.') seenDot = true
                        i++
                    }
                    // Handle scientific notation like 1.5E-3 or 2e5
                    if (i < input.length && (input[i] == 'E' || input[i] == 'e')) {
                        val nextIdx = i + 1
                        val hasSign = nextIdx < input.length && (input[nextIdx] == '+' || input[nextIdx] == '-')
                        val digitIdx = if (hasSign) nextIdx + 1 else nextIdx
                        if (digitIdx < input.length && input[digitIdx].isDigit()) {
                            i = digitIdx
                            while (i < input.length && input[i].isDigit()) i++
                        }
                    }
                    val numStr = input.substring(start, i)
                    val num = numStr.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number '$numStr'")
                    raw.add(Token.Num(num))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < input.length && input[i].isLetter()) i++
                    raw.add(Token.Ident(input.substring(start, i).lowercase()))
                }
                c == '(' -> { raw.add(Token.LParen); i++ }
                c == ')' -> { raw.add(Token.RParen); i++ }
                c in charArrayOf('+', '-', '*', '/', '^', '%', '!') -> {
                    raw.add(Token.Op(c)); i++
                }
                else -> throw IllegalArgumentException("Unsupported character '$c'")
            }
        }

        // Insert implicit multiplication: e.g. 2pi, 2(3+4), (2)(3), pi(2), 5sin(30), 3!2
        val result = mutableListOf<Token>()
        for (idx in raw.indices) {
            val cur = raw[idx]
            if (idx > 0) {
                val prev = raw[idx - 1]
                val prevEndsValue = prev is Token.Num ||
                    prev is Token.RParen ||
                    (prev is Token.Op && (prev.symbol == '!' || prev.symbol == '%')) ||
                    (prev is Token.Ident && (prev.name == "pi" || prev.name == "e"))
                val curStartsValue = cur is Token.LParen || cur is Token.Ident || cur is Token.Num
                if (prevEndsValue && curStartsValue) {
                    result.add(Token.Op('*'))
                }
            }
            result.add(cur)
        }
        return result
    }

    private class Parser(
        private val tokens: List<Token>,
        private val isDegreeMode: Boolean
    ) {
        private var pos = 0

        fun hasRemaining(): Boolean = pos < tokens.size

        fun peekRaw(): String = tokens.getOrNull(pos)?.toString() ?: "EOF"

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                    consume()
                    val right = parseTerm()
                    left = if (tok.symbol == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '*' || tok.symbol == '/')) {
                    consume()
                    val right = parsePower()
                    if (tok.symbol == '*') {
                        left *= right
                    } else {
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                } else {
                    break
                }
            }
            return left
        }

        // Right-associative exponentiation: 2^3^2 = 2^(3^2) = 512
        private fun parsePower(): Double {
            val base = parseUnary()
            val tok = peek()
            return if (tok is Token.Op && tok.symbol == '^') {
                consume()
                val exponent = parsePower()
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            val tok = peek()
            if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                consume()
                val value = parseUnary()
                return if (tok.symbol == '-') -value else value
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                val tok = peek()
                when {
                    tok is Token.Op && tok.symbol == '!' -> {
                        consume()
                        value = factorial(value)
                    }
                    tok is Token.Op && tok.symbol == '%' -> {
                        consume()
                        value /= 100.0
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val tok = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            return when (tok) {
                is Token.Num -> {
                    consume()
                    tok.value
                }
                is Token.LParen -> {
                    consume()
                    val inside = parseExpression()
                    val closing = peek()
                    if (closing !is Token.RParen) {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    consume()
                    inside
                }
                is Token.Ident -> {
                    consume()
                    when (tok.name) {
                        "pi" -> PI
                        "e" -> Math.E
                        else -> {
                            val arg = if (peek() is Token.LParen) {
                                consume()
                                val expr = parseExpression()
                                if (peek() !is Token.RParen) {
                                    throw IllegalArgumentException("Missing ')' after ${tok.name}")
                                }
                                consume()
                                expr
                            } else {
                                parseUnary()
                            }
                            applyFunction(tok.name, arg)
                        }
                    }
                }
                else -> throw IllegalArgumentException("Unexpected token")
            }
        }

        private fun applyFunction(name: String, arg: Double): Double {
            fun toRad(x: Double) = if (isDegreeMode) Math.toRadians(x) else x
            fun fromRad(x: Double) = if (isDegreeMode) Math.toDegrees(x) else x

            return when (name) {
                "sin" -> sin(toRad(arg))
                "cos" -> cos(toRad(arg))
                "tan" -> {
                    val rad = toRad(arg)
                    if (abs(cos(rad)) < 1e-12) throw ArithmeticException("tan undefined at 90°")
                    tan(rad)
                }
                "asin", "arcsin" -> {
                    if (arg < -1.0 || arg > 1.0) throw ArithmeticException("asin domain is [-1, 1]")
                    fromRad(asin(arg))
                }
                "acos", "arccos" -> {
                    if (arg < -1.0 || arg > 1.0) throw ArithmeticException("acos domain is [-1, 1]")
                    fromRad(acos(arg))
                }
                "atan", "arctan" -> fromRad(atan(arg))
                "log" -> {
                    if (arg <= 0.0) throw ArithmeticException("log domain is (0, ∞)")
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0.0) throw ArithmeticException("ln domain is (0, ∞)")
                    ln(arg)
                }
                "sqrt" -> {
                    if (arg < 0.0) throw ArithmeticException("sqrt of negative number")
                    sqrt(arg)
                }
                "exp" -> exp(arg)
                "abs" -> abs(arg)
                "inv" -> {
                    if (arg == 0.0) throw ArithmeticException("Division by zero")
                    1.0 / arg
                }
                else -> throw IllegalArgumentException("Unknown function '$name'")
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n != kotlin.math.floor(n)) {
                throw ArithmeticException("Factorial requires non-negative integer")
            }
            if (n > 170) throw ArithmeticException("Factorial overflow (>170!)")
            var acc = 1.0
            for (k in 2..n.toInt()) acc *= k
            return acc
        }
    }
}
