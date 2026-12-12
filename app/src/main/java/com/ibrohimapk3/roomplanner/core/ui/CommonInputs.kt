package com.ibrohimapk3.roomplanner.core.ui

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale

fun formatMeters(value: Double): String = String.format(Locale.US, "%.2f", value)

fun parseDecimalOrNull(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()

/**
 * Поле для ввода числовых величин в метрах/градусах без сбоев при редактировании промежуточных значений (например "2.").
 */
@Composable
fun DecimalInputField(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String = "м",
    decimals: Int = 2,
    minValue: Double = -1000.0,
    maxValue: Double = 1000.0
) {
    val formatted = remember(value, decimals) {
        String.format(Locale.US, "%.${decimals}f", value)
    }
    var text by remember { mutableStateOf(formatted) }
    var isFocused by remember { mutableStateOf(false) }

    LaunchedEffect(formatted, isFocused) {
        if (!isFocused) {
            text = formatted
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val sanitized = raw.replace(',', '.')
            text = sanitized
            val parsed = sanitized.toDoubleOrNull()
            if (parsed != null && parsed in minValue..maxValue) {
                onValueChange(parsed)
            }
        },
        label = { Text(label) },
        suffix = if (suffix.isNotEmpty()) {
            { Text(suffix) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.onFocusChanged { focusState ->
            isFocused = focusState.isFocused
            if (!focusState.isFocused) {
                val parsed = text.toDoubleOrNull()
                if (parsed != null) {
                    val clamped = parsed.coerceIn(minValue, maxValue)
                    onValueChange(clamped)
                    text = String.format(Locale.US, "%.${decimals}f", clamped)
                } else {
                    text = formatted
                }
            }
        }
    )
}
