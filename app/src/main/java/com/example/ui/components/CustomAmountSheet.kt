package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DrinkType
import com.example.data.model.VolumeUnit
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomAmountSheet(
    volumeUnit: VolumeUnit,
    onDismiss: () -> Unit,
    onConfirm: (amountMl: Int, drinkType: DrinkType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialMl = 350
    var selectedMl by remember { mutableFloatStateOf(initialMl.toFloat()) }
    var textValue by remember(volumeUnit) {
        val displayVal = when (volumeUnit) {
            VolumeUnit.ML -> initialMl.toString()
            VolumeUnit.FL_OZ -> String.format(Locale.US, "%.1f", VolumeUnit.mlToFlOz(initialMl))
        }
        mutableStateOf(displayVal)
    }
    var selectedDrinkType by remember { mutableStateOf(DrinkType.WATER) }

    val minMl = 50f
    val maxMl = 1500f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.custom_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Beverage type selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.drink_type_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrinkType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedDrinkType == type,
                            onClick = { selectedDrinkType = type },
                            label = { Text(type.displayName) },
                            modifier = Modifier.testTag("drink_type_${type.name.lowercase()}")
                        )
                    }
                }
            }

            // Amount input + slider
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.amount_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = VolumeUnit.formatWithUnit(selectedMl.roundToInt(), volumeUnit),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = selectedMl.coerceIn(minMl, maxMl),
                    onValueChange = { newVal ->
                        val stepped = (newVal / 25f).roundToInt() * 25f
                        selectedMl = stepped.coerceIn(minMl, maxMl)
                        textValue = when (volumeUnit) {
                            VolumeUnit.ML -> selectedMl.roundToInt().toString()
                            VolumeUnit.FL_OZ -> String.format(
                                Locale.US,
                                "%.1f",
                                VolumeUnit.mlToFlOz(selectedMl.roundToInt())
                            )
                        }
                    },
                    valueRange = minMl..maxMl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_slider")
                )

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { input ->
                        textValue = input
                        val parsed = input.toFloatOrNull()
                        if (parsed != null && parsed > 0f) {
                            val ml = when (volumeUnit) {
                                VolumeUnit.ML -> parsed.roundToInt()
                                VolumeUnit.FL_OZ -> VolumeUnit.flOzToMl(parsed)
                            }
                            selectedMl = ml.coerceIn(10, 3000).toFloat()
                        }
                    },
                    label = { Text("${stringResource(R.string.amount_label)} (${volumeUnit.shortLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (volumeUnit == VolumeUnit.ML) KeyboardType.Number else KeyboardType.Decimal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("custom_cancel_button")
                ) {
                    Text(stringResource(R.string.cancel_button))
                }
                Button(
                    onClick = {
                        val parsed = textValue.toFloatOrNull()
                        val finalMl = if (parsed != null && parsed > 0f) {
                            when (volumeUnit) {
                                VolumeUnit.ML -> parsed.roundToInt()
                                VolumeUnit.FL_OZ -> VolumeUnit.flOzToMl(parsed)
                            }
                        } else {
                            selectedMl.roundToInt()
                        }
                        onConfirm(finalMl.coerceIn(10, 3000), selectedDrinkType)
                    },
                    enabled = (textValue.toFloatOrNull() ?: selectedMl) > 0f,
                    modifier = Modifier.testTag("custom_confirm_button")
                ) {
                    Text(stringResource(R.string.add_drink_button))
                }
            }
        }
    }
}
