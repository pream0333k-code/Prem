package com.example

import com.example.core.ErrorMonitor
import com.example.core.LogCategory
import com.example.core.MathExpressionEngine
import com.example.core.RegionFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProEduCoreTests {

    @Test
    fun calculator_standardArithmeticAndPrecedence() {
        val r1 = MathExpressionEngine.evaluate("2 + 3 * 4") as MathExpressionEngine.EvalResult.Success
        assertEquals("14", r1.formatted)

        val r2 = MathExpressionEngine.evaluate("(2 + 3) * 4") as MathExpressionEngine.EvalResult.Success
        assertEquals("20", r2.formatted)

        val r3 = MathExpressionEngine.evaluate("0.1 + 0.2") as MathExpressionEngine.EvalResult.Success
        assertEquals("0.3", r3.formatted)

        val r4 = MathExpressionEngine.evaluate("50% * 200") as MathExpressionEngine.EvalResult.Success
        assertEquals("100", r4.formatted)

        val r5 = MathExpressionEngine.evaluate("-12 + 5 * (2 - 6)") as MathExpressionEngine.EvalResult.Success
        assertEquals("-32", r5.formatted)
    }

    @Test
    fun calculator_scientificDegAndRadFunctions() {
        val sin30 = MathExpressionEngine.evaluate("sin(30)", isDegreeMode = true) as MathExpressionEngine.EvalResult.Success
        assertEquals("0.5", sin30.formatted)

        val asinHalf = MathExpressionEngine.evaluate("asin(0.5)", isDegreeMode = true) as MathExpressionEngine.EvalResult.Success
        assertEquals("30", asinHalf.formatted)

        val sinPi2 = MathExpressionEngine.evaluate("sin(pi / 2)", isDegreeMode = false) as MathExpressionEngine.EvalResult.Success
        assertEquals("1", sinPi2.formatted)

        val log1000 = MathExpressionEngine.evaluate("log(1000)") as MathExpressionEngine.EvalResult.Success
        assertEquals("3", log1000.formatted)

        val lnE = MathExpressionEngine.evaluate("ln(e)") as MathExpressionEngine.EvalResult.Success
        assertEquals("1", lnE.formatted)

        val fact5 = MathExpressionEngine.evaluate("5!") as MathExpressionEngine.EvalResult.Success
        assertEquals("120", fact5.formatted)

        val powRight = MathExpressionEngine.evaluate("2^3^2") as MathExpressionEngine.EvalResult.Success
        assertEquals("512", powRight.formatted)

        val sq = MathExpressionEngine.evaluate("√(144)") as MathExpressionEngine.EvalResult.Success
        assertEquals("12", sq.formatted)
    }

    @Test
    fun calculator_errorHandling() {
        assertTrue(MathExpressionEngine.evaluate("10 / 0") is MathExpressionEngine.EvalResult.Error)
        assertTrue(MathExpressionEngine.evaluate("sqrt(-4)") is MathExpressionEngine.EvalResult.Error)
        assertTrue(MathExpressionEngine.evaluate("log(0)") is MathExpressionEngine.EvalResult.Error)
        assertTrue(MathExpressionEngine.evaluate("asin(2)") is MathExpressionEngine.EvalResult.Error)
    }

    @Test
    fun regionFormatter_presetsAndFormats() {
        assertEquals("$1,234.56", RegionFormatter.formatCurrencyPreview(1234.56, "USD", "1,234.56"))
        assertEquals("€1.234,56", RegionFormatter.formatCurrencyPreview(1234.56, "EUR", "1.234,56"))
        assertEquals("71°F", RegionFormatter.formatTempFromCelsius(22.0, "Fahrenheit"))
        assertEquals("22°C", RegionFormatter.formatTempFromCelsius(22.0, "Celsius"))
    }

    @Test
    fun errorMonitor_recordsAndClearsEvents() {
        ErrorMonitor.clearLogs()
        ErrorMonitor.logError(LogCategory.NETWORK, "TestNet", "Simulated timeout")
        ErrorMonitor.recordNetworkRequest("GET", "https://example.com", 200, 42L)
        assertEquals(1, ErrorMonitor.logs.value.size)
        assertEquals(1, ErrorMonitor.networkRequests.value.size)
        ErrorMonitor.clearLogs()
        assertEquals(0, ErrorMonitor.logs.value.size)
    }
}
