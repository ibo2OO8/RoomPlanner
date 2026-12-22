package com.ibrohimapk3.roomplanner.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary
import java.util.Locale

@Composable
fun archTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = ArchSurface,
    unfocusedContainerColor = ArchSurface,
    focusedBorderColor = ArchSelection,
    unfocusedBorderColor = ArchDivider,
    focusedLabelColor = ArchSelection,
    unfocusedLabelColor = ArchTextSecondary,
    focusedTextColor = ArchTextPrimary,
    unfocusedTextColor = ArchTextPrimary,
    cursorColor = ArchSelection
)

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
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        suffix = if (suffix.isNotEmpty()) {
            { Text(suffix, style = MaterialTheme.typography.labelMedium, color = ArchTextSecondary) }
        } else null,
        textStyle = TextStyle(fontFeatureSettings = "tnum"),
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        colors = archTextFieldColors(),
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
