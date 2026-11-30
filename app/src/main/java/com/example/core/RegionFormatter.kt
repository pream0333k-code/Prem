package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class RegionPreset(
    val label: String,
    val country: String,
    val locale: String,
    val language: String,
    val timeZoneId: String,
    val dateFormat: String,
    val use24Hour: Boolean,
    val currencyCode: String,
    val tempUnit: String,
    val measurementSystem: String,
    val numberFormat: String
)

object RegionFormatter {

    val presets: List<RegionPreset> = listOf(
        RegionPreset(
            label = "Sydney - Australia (Default)",
            country = "Australia",
            locale = "Sydney - AUS",
            language = "English (United States)",
            timeZoneId = "Australia/Sydney",
            dateFormat = "MM/DD/YYYY",
            use24Hour = false,
            currencyCode = "USD",
            tempUnit = "Fahrenheit",
            measurementSystem = "AUS customary units",
            numberFormat = "1,234.56"
        ),
        RegionPreset(
            label = "United States (New York)",
            country = "United States",
            locale = "en-US",
            language = "English (United States)",
            timeZoneId = "America/New_York",
            dateFormat = "MM/DD/YYYY",
            use24Hour = false,
            currencyCode = "USD",
            tempUnit = "Fahrenheit",
            measurementSystem = "US customary units",
            numberFormat = "1,234.56"
        ),
        RegionPreset(
            label = "United States (Los Angeles)",
            country = "United States",
            locale = "en-US",
            language = "English (United States)",
            timeZoneId = "America/Los_Angeles",
            dateFormat = "MM/DD/YYYY",
            use24Hour = false,
            currencyCode = "USD",
            tempUnit = "Fahrenheit",
            measurementSystem = "US customary units",
            numberFormat = "1,234.56"
        ),
        RegionPreset(
            label = "United Kingdom (London)",
            country = "United Kingdom",
            locale = "en-GB",
            language = "English (United Kingdom)",
            timeZoneId = "Europe/London",
            dateFormat = "DD/MM/YYYY",
            use24Hour = true,
            currencyCode = "GBP",
            tempUnit = "Celsius",
            measurementSystem = "Metric (SI)",
            numberFormat = "1,234.56"
        ),
        RegionPreset(
            label = "Japan (Tokyo)",
            country = "Japan",
            locale = "ja-JP",
            language = "Japanese / English",
            timeZoneId = "Asia/Tokyo",
            dateFormat = "YYYY-MM-DD",
            use24Hour = true,
            currencyCode = "JPY",
            tempUnit = "Celsius",
            measurementSystem = "Metric (SI)",
            numberFormat = "1,234.56"
        ),
        RegionPreset(
            label = "Germany (Berlin)",
            country = "Germany",
            locale = "de-DE",
            language = "German / English",
            timeZoneId = "Europe/Berlin",
            dateFormat = "DD/MM/YYYY",
            use24Hour = true,
            currencyCode = "EUR",
            tempUnit = "Celsius",
            measurementSystem = "Metric (SI)",
            numberFormat = "1.234,56"
        )
    )

    val supportedCountries = listOf(
        "Australia", "United States", "United Kingdom", "Canada", "Germany", "Japan", "India", "Singapore"
    )

    val supportedLanguages = listOf(
        "English (United States)", "English (Australia)", "English (United Kingdom)",
        "Spanish (ES)", "French (FR)", "German (DE)", "Japanese (JP)"
    )

    val supportedTimeZones = listOf(
        "Australia/Sydney", "America/New_York", "America/Chicago", "America/Los_Angeles",
        "Europe/London", "Europe/Berlin", "Asia/Tokyo", "Asia/Singapore", "Asia/Kolkata", "UTC"
    )

    val supportedCurrencies = listOf("USD", "AUD", "GBP", "EUR", "JPY", "CAD", "INR", "SGD")

    val supportedDateFormats = listOf("MM/DD/YYYY", "DD/MM/YYYY", "YYYY-MM-DD")

    val supportedNumberFormats = listOf("1,234.56", "1.234,56", "1 234.56")

    fun formatTime(epochMs: Long, timeZoneId: String, use24Hour: Boolean, includeSeconds: Boolean = false): String {
        val pattern = when {
            use24Hour && includeSeconds -> "HH:mm:ss"
            use24Hour -> "HH:mm"
            includeSeconds -> "hh:mm:ss a"
            else -> "h:mm a"
        }
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(epochMs))
    }

    fun formatDate(epochMs: Long, timeZoneId: String, dateFormat: String): String {
        val pattern = when (dateFormat) {
            "DD/MM/YYYY" -> "dd/MM/yyyy"
            "YYYY-MM-DD" -> "yyyy-MM-dd"
            else -> "MM/dd/yyyy"
        }
        val sdf = SimpleDateFormat(pattern, Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(epochMs))
    }

    fun formatDayHeader(epochMs: Long, timeZoneId: String): String {
        val sdf = SimpleDateFormat("EEE, MMM d", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(epochMs))
    }

    fun formatCurrencyPreview(amount: Double, currencyCode: String, numberFormat: String): String {
        val symbol = when (currencyCode) {
            "USD" -> "$"
            "AUD" -> "A$"
            "GBP" -> "£"
            "EUR" -> "€"
            "JPY" -> "¥"
            "CAD" -> "C$"
            "INR" -> "₹"
            "SGD" -> "S$"
            else -> "$currencyCode "
        }
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            when (numberFormat) {
                "1.234,56" -> {
                    groupingSeparator = '.'
                    decimalSeparator = ','
                }
                "1 234.56" -> {
                    groupingSeparator = ' '
                    decimalSeparator = '.'
                }
                else -> {
                    groupingSeparator = ','
                    decimalSeparator = '.'
                }
            }
        }
        val df = DecimalFormat("#,##0.00", symbols)
        return "$symbol${df.format(amount)}"
    }

    fun formatTempFromCelsius(celsius: Double, tempUnit: String): String {
        return if (tempUnit == "Fahrenheit") {
            val f = (celsius * 9.0 / 5.0) + 32.0
            "${f.toInt()}°F"
        } else {
            "${celsius.toInt()}°C"
        }
    }
}
