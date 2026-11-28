package com.fishingpoints.presentation.screens.main

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.fishingpoints.domain.permissions.LocationPermissionScreen
import com.fishingpoints.domain.permissions.rememberLocationPermissionState
import com.fishingpoints.domain.recommendation.adviceToDay.ForecastConfidence
import com.fishingpoints.domain.recommendation.adviceToDay.ForecastConfidenceLevel
import com.fishingpoints.presentation.screens.main.cards.AdditionalInformationCard
import com.fishingpoints.presentation.screens.main.cards.BestTimesCard
import com.fishingpoints.presentation.screens.main.cards.CombinedFishingForecastCard
import com.fishingpoints.presentation.screens.main.cards.FishRecommendationCard
import com.fishingpoints.presentation.screens.main.cards.FishingConditionsCard
import com.fishingpoints.presentation.screens.main.cards.FishingForecastCard
import com.fishingpoints.presentation.screens.main.cards.PersonalizedTipCard
import com.fishingpoints.presentation.screens.main.cards.WeatherCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavController,
    drawerState: DrawerState,
    scope: CoroutineScope,
    viewModel: MainViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val temperatureUnit by viewModel.temperatureUnit.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTemperatureUnit()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }

    }

    // Получение разрешение на локацию.
    val permissionState = rememberLocationPermissionState(
        onPermissionGranted = { viewModel.start() },
        onPermissionDenied = { viewModel.onPermissionDenied() }
    )

    val forecast = uiState.fishingForecast

    val isLoading = when (uiState.appState) {
        AppState.LoadingLocation,
        AppState.LoadingWeather -> true

        else -> false
    }

    val errorMessage = (uiState.appState as? AppState.Error)?.message

    val locationText = remember(
        uiState.locationName,
        uiState.regionName
    ) {
        listOfNotNull(
            uiState.locationName,
            uiState.regionName
        ).joinToString(", ")
    }


    Box(modifier = Modifier.fillMaxSize()) {
        val canShowMainScreen =
            permissionState.hasPermission ||
                    uiState.isUsingDefaultLocation

        if (!canShowMainScreen) {
            LocationPermissionScreen(
                permissionState = permissionState,
                onUseDefaultLocation = {
                    viewModel.useDefaultLocation()
                }
            )
        } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Рыболовный гид",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                if (locationText.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )

                                        Text(
                                            text = locationText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        drawerState.open()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Открыть меню"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

            ) { paddingValues ->
                if (!isLoading ) {

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        // 1. Текущая погода
                        uiState.weather?.let { weather ->
                            item(key = "current_weather") {
                                WeatherCard(
                                    weather = weather,
                                    isLoading = false,
                                    onRefresh = viewModel::refreshForecast,
                                    temperatureUnit = temperatureUnit,
                                    onUseRealWaterChanged = viewModel::setUseRealWaterTemperature
                                )
                            }
                        }
                        // Объединённый прогноз клёва
                        uiState.combinedFishingForecast?.let { combinedForecast ->

                            item(key = "combined_fishing_forecast") {
                                CombinedFishingForecastCard(
                                    forecast = combinedForecast
                                )
                            }
                        }


                        // 2. Прогноз на 5 дней
                        item(key = "daily_forecast") {
                            FishingForecastCard(
                                forecasts = uiState.dailyFishingForecast,
                                temperatureUnit = temperatureUnit
                            )
                        }

                        // 3. Характеристика сегодняшнего дня
                        forecast?.let { fishingForecast ->
                            item(key = "fishing_conditions") {
                                FishingConditionsCard(
                                    forecast = fishingForecast
                                )
                            }
                        }

                        // 4. Лучшее время для рыбалки
                        forecast?.bestTimes
                            ?.takeIf { it.isNotEmpty() }
                            ?.let { bestTimes ->
                                item(key = "best_times") {
                                    BestTimesCard(
                                        bestTimes = bestTimes
                                    )
                                }
                            }

                        // 5. Рекомендуемые рыбы
                        if (uiState.recommendedFish.isNotEmpty()) {

                            item(key = "recommended_fish_header") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Рекомендуемые рыбы",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        text = "Виды, на которые стоит обратить внимание",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(
                                items = uiState.recommendedFish,
                                key = { fish -> "fish_${fish.id}" },
                                contentType = { "fish_recommendation" }
                            ) { fish ->
                                FishRecommendationCard(
                                    fish = fish,
                                    onClick = {
                                        navController.navigate(
                                            "fish_forecast/${fish.id}"
                                        )
                                    }
                                )
                            }
                        }

                        // 6. Персонализированный совет
                        uiState.dailyTips.personalizedTip
                            .takeIf { it.isNotBlank() }
                            ?.let { tip ->

                                item(key = "personalized_tip") {
                                    PersonalizedTipCard(
                                        tip = tip
                                    )
                                }
                            }

                        // 7. Дополнительная информация
                        item(key = "additional_information") {
                            AdditionalInformationCard(
                                uiState = uiState
                            )
                        }

                    }

                }
            }


            // LOADING OVERLAY
            if (isLoading) {
                LoadingOverlay(
                    state = uiState.appState
                )
            }

            //  ERROR OVERLAY
            errorMessage?.let { message ->
                ErrorOverlay(
                    message = message,
                    onRetry = viewModel::refreshForecast
                )
            }
        }
    }

}


@Composable
fun ActivityIndicator(level: Int) {

    val (containerColor, contentColor, description) = when {
        level >= 8 -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            "Отлично"
        )

        level >= 5 -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.secondary,
            "Хорошо"
        )

        level >= 3 -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            "Слабо"
        )

        else -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            "Очень слабо"
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(32.dp)
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$level/10",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }

        Text(
            text = description,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
fun LoadingOverlay(state: AppState) {
    val text = when (state) {
        is AppState.LoadingLocation -> "Определяем местоположение"
        is AppState.LoadingWeather -> "Получаем погоду и \nанализируем клёв"
        else -> "Загрузка..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()

            Spacer(Modifier.height(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state is AppState.LoadingWeather) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "🐟 Подготавливаем прогноз",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

        }
    }
}


@Composable
fun ErrorOverlay(
    message: String,
    onRetry: () -> Unit
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.error
                )

                Text(
                    text = "Не удалось загрузить прогноз",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )


                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text("Попробовать ещё раз")
                }
            }
        }
    }
}


@Composable
fun ForecastConfidenceCard(
    confidence: ForecastConfidence
) {

    val color = when (confidence.level) {
        ForecastConfidenceLevel.VERY_HIGH -> Color(0xFF2E7D32)
        ForecastConfidenceLevel.HIGH -> Color(0xFF66BB6A)
        ForecastConfidenceLevel.MEDIUM -> Color(0xFFFFA726)
        ForecastConfidenceLevel.LOW -> Color(0xFFEF6C00)
        ForecastConfidenceLevel.VERY_LOW -> Color(0xFFC62828)
    }

    val title = when (confidence.level) {
        ForecastConfidenceLevel.VERY_HIGH -> "Очень высокая"
        ForecastConfidenceLevel.HIGH -> "Высокая"
        ForecastConfidenceLevel.MEDIUM -> "Средняя"
        ForecastConfidenceLevel.LOW -> "Низкая"
        ForecastConfidenceLevel.VERY_LOW -> "Очень низкая"
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text("Достоверность прогноза")

            Spacer(Modifier.height(8.dp))

            Text(
                text = "$title — ${confidence.score}%",
                color = color
            )

            LinearProgressIndicator(
                progress = {
                    confidence.score / 100f
                },
                modifier = Modifier.fillMaxWidth(),
                color = color
            )

            confidence.reasons.forEach { reason ->
                Text(
                    text = "• $reason",
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
