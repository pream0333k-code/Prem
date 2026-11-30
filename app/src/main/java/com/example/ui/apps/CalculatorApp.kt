package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MathExpressionEngine
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

@Composable
fun CalculatorApp(viewModel: ProEduViewModel) {
    val historyState by viewModel.calcHistoryState.collectAsStateWithLifecycle()
    val history = (historyState as? UiState.Success)?.data
        ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
        .orEmpty()

    var expression by rememberSaveable { mutableStateOf("") }
    var lastError by rememberSaveable { mutableStateOf<String?>(null) }
    var scientificMode by rememberSaveable { mutableStateOf(false) }
    var isDegreeMode by rememberSaveable { mutableStateOf(true) }
    var showHistory by rememberSaveable { mutableStateOf(false) }

    val livePreview = remember(expression, isDegreeMode) {
        if (expression.isBlank()) ""
        else when (val res = MathExpressionEngine.evaluate(expression, isDegreeMode)) {
            is MathExpressionEngine.EvalResult.Success -> res.formatted
            is MathExpressionEngine.EvalResult.Error -> ""
        }
    }

    fun appendToken(tok: String) {
        lastError = null
        expression += tok
    }

    fun evaluateNow() {
        if (expression.isBlank()) return
        when (val res = MathExpressionEngine.evaluate(expression, isDegreeMode)) {
            is MathExpressionEngine.EvalResult.Success -> {
                val exprSnapshot = expression
                viewModel.saveCalcHistory(exprSnapshot, res.formatted, scientificMode)
                expression = res.formatted
                lastError = null
            }
            is MathExpressionEngine.EvalResult.Error -> {
                lastError = res.message
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = !scientificMode,
                    onClick = { scientificMode = false },
                    label = { Text("Standard") },
                    modifier = Modifier.testTag("calc_standard_mode")
                )
                FilterChip(
                    selected = scientificMode,
                    onClick = { scientificMode = true },
                    leadingIcon = { Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Scientific") },
                    modifier = Modifier.testTag("calc_scientific_mode")
                )
                if (scientificMode) {
                    FilterChip(
                        selected = true,
                        onClick = { isDegreeMode = !isDegreeMode },
                        label = { Text(if (isDegreeMode) "DEG" else "RAD") },
                        modifier = Modifier.testTag("calc_deg_rad_toggle")
                    )
                }
            }
            IconButton(
                onClick = { showHistory = !showHistory },
                modifier = Modifier.testTag("calc_history_button")
            ) {
                Icon(
                    imageVector = if (showHistory) Icons.Default.Close else Icons.Default.History,
                    contentDescription = "Calculation History"
                )
            }
        }

        if (showHistory) {
            Text(
                text = "Cloud Calculation History (${history.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            if (history.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No calculations saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expression = item.expression
                                    showHistory = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.expression} =",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = MonoFontFamily
                                    )
                                    Text(
                                        text = item.result,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontFamily = MonoFontFamily
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCalcHistory(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete history entry")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Expression & Result Display
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.32f)
                    .padding(vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = expression.ifEmpty { "0" },
                        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_expression_display")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = lastError ?: if (livePreview.isNotEmpty() && livePreview != expression) "= $livePreview" else "",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        color = if (lastError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_preview_display")
                    )
                }
            }

            // Scrollable Scientific Strip when enabled
            if (scientificMode) {
                val sciRows = listOf(
                    listOf("sin" to "sin(", "cos" to "cos(", "tan" to "tan(", "asin" to "asin(", "acos" to "acos(", "atan" to "atan("),
                    listOf("log" to "log(", "ln" to "ln(", "√" to "√(", "x^y" to "^", "x²" to "^2", "e^x" to "exp(", "n!" to "!", "π" to "π", "e" to "e", "1/x" to "inv(", "|x|" to "abs(")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    sciRows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { (label, token) ->
                                Surface(
                                    onClick = { appendToken(token) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontFamily = MonoFontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }

            // Standard 5x4 Touch Keypad
            val rows = listOf(
                listOf("AC", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("±", "0", ".", "%")
            )

            Column(
                modifier = Modifier
                    .weight(0.68f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isOp = key in listOf("÷", "×", "−", "+")
                            val isUtil = key in listOf("AC", "(", ")", "%", "±")
                            CalcKeyButton(
                                label = key,
                                containerColor = when {
                                    key == "AC" -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                                    isOp -> MaterialTheme.colorScheme.primaryContainer
                                    isUtil -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                contentColor = when {
                                    key == "AC" -> MaterialTheme.colorScheme.error
                                    isOp -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                onClick = {
                                    when (key) {
                                        "AC" -> {
                                            expression = ""
                                            lastError = null
                                        }
                                        "±" -> {
                                            expression = if (expression.startsWith("-")) expression.drop(1) else "-$expression"
                                        }
                                        else -> appendToken(key)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("calc_key_$key")
                            )
                        }
                    }
                }

                // Bottom Action Row: Backspace & Equals
                Row(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            if (expression.isNotEmpty()) {
                                expression = expression.dropLast(1)
                                lastError = null
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .testTag("calc_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                        }
                    }

                    Surface(
                        onClick = { evaluateNow() },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxSize()
                            .testTag("calc_equals")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "=",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                fontFamily = MonoFontFamily
            )
        }
    }
}
