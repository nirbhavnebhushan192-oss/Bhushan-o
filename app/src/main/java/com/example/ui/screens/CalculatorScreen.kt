package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private data class CalcHistoryEntry(val expression: String, val result: String)

@Composable
fun CalculatorScreen(
    viewModel: KaveriViewModel,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf<CalcHistoryEntry>() }

    fun evaluateNow(saveToHistory: Boolean) {
        if (expression.isBlank()) {
            resultText = "0"
            errorText = null
            return
        }
        try {
            val value = SafeMathParser(expression).parse()
            val formatted = formatCalcNumber(value)
            resultText = formatted
            errorText = null
            if (saveToHistory) {
                history.add(0, CalcHistoryEntry(expression, formatted))
                if (history.size > 20) history.removeAt(history.lastIndex)
            }
        } catch (e: IllegalArgumentException) {
            errorText = e.message ?: "Invalid expression"
        }
    }

    val buttonRows = listOf(
        listOf("sin(", "cos(", "tan(", "sqrt("),
        listOf("(", ")", "^", "C"),
        listOf("7", "8", "9", "/"),
        listOf("4", "5", "6", "*"),
        listOf("1", "2", "3", "-"),
        listOf("0", ".", "=", "+")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Scientific Calculator", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(resultText))
                }
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy result", tint = ElectricBlue)
            }
            IconButton(
                onClick = { viewModel.shareText("Calculation", "$expression = $resultText") }
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share calculation", tint = LavenderGlow)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Neon display card
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.5f)) {
                Text(
                    text = expression.ifBlank { "Enter expression" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorText ?: resultText,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (errorText != null) RoseWarmth else ElectricBlue,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_result")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Safe recursive-descent parser (degrees)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = {
                            if (expression.isNotEmpty()) {
                                expression = expression.dropLast(1)
                                evaluateNow(saveToHistory = false)
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.size(20.dp),
                            tint = LavenderGlow
                        )
                    }
                }
            }

            // Keypad
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                buttonRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { token ->
                            val isEquals = token == "="
                            val isClear = token == "C"
                            val isOp = token in listOf("+", "-", "*", "/", "^")
                            val isFunc = token.endsWith("(") || token == "(" || token == ")"

                            val bg = when {
                                isEquals -> ElectricBlue
                                isClear -> RoseWarmth.copy(alpha = 0.2f)
                                isOp -> LavenderContainer
                                isFunc -> CyanContainer.copy(alpha = 0.7f)
                                else -> DeepSlateSurface
                            }
                            val fg = when {
                                isEquals -> DeepNavyVoid
                                isClear -> RoseWarmth
                                isOp -> LavenderGlow
                                isFunc -> ElectricBlue
                                else -> Color.White
                            }
                            val border = when {
                                isEquals -> ElectricBlue
                                isOp -> NeonPurple.copy(alpha = 0.45f)
                                isClear -> RoseWarmth.copy(alpha = 0.5f)
                                else -> GlassBorder
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clickable {
                                        when (token) {
                                            "C" -> {
                                                expression = ""
                                                resultText = "0"
                                                errorText = null
                                            }
                                            "=" -> evaluateNow(saveToHistory = true)
                                            else -> {
                                                expression += token
                                                errorText = null
                                            }
                                        }
                                    }
                                    .testTag("calc_btn_${token.replace("(", "")}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = when (token) {
                                            "sqrt(" -> "√"
                                            "*" -> "×"
                                            "/" -> "÷"
                                            else -> token.removeSuffix("(")
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent History
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History (${history.size})", style = MaterialTheme.typography.titleMedium)
                if (history.isNotEmpty()) {
                    IconButton(onClick = { history.clear() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear history")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(history) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepSlateSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expression = item.expression
                                resultText = item.result
                                errorText = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.expression,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "= ${item.result}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatCalcNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) throw IllegalArgumentException("Math error")
    val asLong = value.toLong()
    return if (value == asLong.toDouble() && kotlin.math.abs(value) < 1e12) {
        asLong.toString()
    } else {
        "%.8f".format(value).trimEnd('0').trimEnd('.')
    }
}

/**
 * Pure Kotlin recursive-descent arithmetic & trig parser.
 * Uses no script engines, reflection, or dynamic code loading.
 */
private class SafeMathParser(private val raw: String) {
    private val input = raw.replace(" ", "").replace("×", "*").replace("÷", "/")
    private var pos = -1
    private var ch = -1

    private fun nextChar() {
        ch = if (++pos < input.length) input[pos].code else -1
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
        if (pos < input.length) throw IllegalArgumentException("Unexpected '${input[pos]}'")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            x = when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            x = when {
                eat('*'.code) -> x * parseFactor()
                eat('/'.code) -> {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw IllegalArgumentException("Cannot divide by 0")
                    x / divisor
                }
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()

        var x: Double
        val startPos = pos
        when {
            eat('('.code) -> {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            }
            (ch in '0'.code..'9'.code) || ch == '.'.code -> {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number")
            }
            ch in 'a'.code..'z'.code -> {
                while (ch in 'a'.code..'z'.code) nextChar()
                val func = input.substring(startPos, pos)
                val arg = parseFactor()
                x = when (func) {
                    "sqrt" -> {
                        if (arg < 0.0) throw IllegalArgumentException("Negative sqrt")
                        sqrt(arg)
                    }
                    "sin" -> sin(Math.toRadians(arg))
                    "cos" -> cos(Math.toRadians(arg))
                    "tan" -> tan(Math.toRadians(arg))
                    else -> throw IllegalArgumentException("Unknown function: $func")
                }
            }
            else -> throw IllegalArgumentException("Incomplete expression")
        }

        if (eat('^'.code)) {
            x = x.pow(parseFactor())
        }
        return x
    }
}
