package com.fishingpoints.presentation.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.fishingpoints.presentation.formatting.formatTemperature
import com.fishingpoints.presentation.utils.maxTemperature
import com.fishingpoints.presentation.utils.minTemperature
import com.fishingpoints.presentation.utils.symbol
import com.fishingpoints.presentation.utils.toCelsius
import com.fishingpoints.presentation.utils.toDisplayTemperature
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterTemperatureSettingsScreen(
    navController: NavController,
    viewModel: WeatherSettingsViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val useRealWaterTemp by viewModel.useRealWaterTemp.collectAsState()
    val realWaterTemp by viewModel.realWaterTemp.collectAsState()
    val temperatureUnit by settingsViewModel.temperatureUnit.collectAsState()
    var showTempDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = {
                    Text("🌡️ Настройки температуры воды")
                },
                navigationIcon = {
                    IconButton(onClick = navController::navigateUp) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            item {
                WaterTemperatureModeCard(
                    useRealWaterTemp = useRealWaterTemp,
                    onModeSelected = viewModel::setUseRealWaterTemp
                )
            }

            if (useRealWaterTemp) {
                item {
                    RealWaterTemperatureCard(
                        temperature = realWaterTemp,
                        unit = temperatureUnit,
                        onEdit = { showTempDialog = true }
                    )
                }
            }

            item {
                WaterTemperatureInfoCard(
                    temperatureUnit = temperatureUnit
                )
            }

            item {
                ApplySettingsCard(
                    onDone = navController::navigateUp
                )
            }
        }
    }

    if (showTempDialog) {
        TemperatureInputDialog(
            currentTemp = realWaterTemp,
            temperatureUnit = temperatureUnit,
            onDismiss = { showTempDialog = false },
            onSave = { newTemp ->
                viewModel.saveRealWaterTemp(newTemp)
                showTempDialog = false
            }
        )
    }

}


@Composable
private fun WaterTemperatureModeCard(
    useRealWaterTemp: Boolean,
    onModeSelected: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Режим измерения температуры воды",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            listOf(
                false to "📊 Расчетная (по температуре воздуха)",
                true to "🌡️ Реальная (измеренная термометром)"
            ).forEach { (realMode, title) ->

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = useRealWaterTemp == realMode,
                        onClick = { onModeSelected(realMode) }
                    )

                    Text(
                        text = title,
                        modifier = Modifier.clickable {
                            onModeSelected(realMode)
                        }
                    )
                }
            }
        }
    }


}

@Composable
private
fun RealWaterTemperatureCard(
    temperature: Double,
    unit: TemperatureUnit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Измеренная температура воды",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = formatTemperature(temperature, unit),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Button(
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Изменить температуру")
            }

            Text(
                text = "Измерьте температуру воды термометром на глубине 0.5–1 м",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }


}

@Composable
private fun WaterTemperatureInfoCard(
    temperatureUnit: TemperatureUnit
) {
    val unit = temperatureUnit.symbol()

    val temperatureInfo = """
    • Оптимальная температура для клева: ${if (temperatureUnit == TemperatureUnit.CELSIUS) "+10...+20" else "+50...+68"}$unit
    • При температуре ниже ${if (temperatureUnit == TemperatureUnit.CELSIUS) "+8" else "+46.4"}$unit рыба малоактивна
    • При температуре выше ${if (temperatureUnit == TemperatureUnit.CELSIUS) "+22" else "+71.6"}$unit рыба уходит в глубину
    • Резкие перепады температуры снижают клев
""".trimIndent()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ℹ️ О влиянии температуры воды",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = temperatureInfo,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }


}

@Composable
private fun ApplySettingsCard(onDone: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "🔄 Применить настройки",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "После изменения настроек вернитесь на главный экран и нажмите кнопку обновления",
                style = MaterialTheme.typography.bodySmall
            )

            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Done, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Готово")
            }
        }
    }


}

@Composable
fun TemperatureInputDialog(
    currentTemp: Double,
    temperatureUnit: TemperatureUnit,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val symbol = temperatureUnit.symbol()
    val displayTemp = remember(currentTemp, temperatureUnit) {
        currentTemp.toDisplayTemperature(temperatureUnit)
    }

    var temp by remember(displayTemp) {
        mutableStateOf(String.format(Locale.US, "%.1f", displayTemp))
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Введите температуру воды")
        },

        text = {
            OutlinedTextField(
                value = temp,
                onValueChange = {
                    temp = it.replace(',', '.')
                    errorMessage = null
                },
                label = {                    Text("Температура воды ($symbol)")                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                singleLine = true,
                isError = errorMessage != null,
                supportingText = {
                    errorMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },

        confirmButton = {
            TextButton(
                onClick = {
                    val inputTemp = temp.toDoubleOrNull()

                    when {
                        inputTemp == null || !inputTemp.isFinite() -> {
                            errorMessage = "Введите корректное число"
                        }

                        inputTemp !in temperatureUnit.minTemperature()..
                                temperatureUnit.maxTemperature() -> {
                            errorMessage = "Допустимый диапазон: " +
                                    "${temperatureUnit.minTemperature()}–" +
                                    "${temperatureUnit.maxTemperature()} $symbol"
                        }

                        else -> {
                            onSave(inputTemp.toCelsius(temperatureUnit))
                        }
                    }
                }
            ) {
                Text("Сохранить")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )


}