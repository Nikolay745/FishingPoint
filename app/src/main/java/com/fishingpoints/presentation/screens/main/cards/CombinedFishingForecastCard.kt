package com.fishingpoints.presentation.screens.main.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.core.network.CombinedFishingForecast
import com.fishingpoints.domain.lunar.SolunarActivityLevel
import java.time.format.DateTimeFormatter


@Composable
fun CombinedFishingForecastCard(
    forecast: CombinedFishingForecast
) {
    val activityColor = getActivityColor(
        forecast.activityLevel * 10
    )

    val activityDescription = getActivityDescription(
        forecast.activityLevel * 10
    )

    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = colors.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Заголовок
            Text(
                text = "🎣 Прогноз активности рыб",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )



            // Активность рыб
            Text(
                text = "Активность рыб",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = activityDescription,
                color = activityColor,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Оценка с учётом погодных условий",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )


            HorizontalDivider(
                thickness = 2.dp,
                color = MaterialTheme.colorScheme.outline //   .outlineVariant
            )

            // Влияние Луны
            Text(
                text = "Влияние Луны на клёв",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = when (forecast.solunarLevel) {
                    SolunarActivityLevel.MAJOR ->
                        "🌕 Большой солунарный период"

                    SolunarActivityLevel.MINOR ->
                        "🌙 Малый солунарный период"

                    SolunarActivityLevel.NONE ->
                        "Активный солунарный период отсутствует"
                }
            )

            HorizontalDivider(
                thickness = 2.dp,
                color = MaterialTheme.colorScheme.outline //   .outlineVariant
            )

            // Совпадения периодов
            Text(
                text = "Совпадение перспективного времени с лунными периодами",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (forecast.overlaps.isEmpty()) {

                Text(
                    text = "Совпадений не обнаружено.",
                    color = colors.onSurfaceVariant
                )

            } else {

                forecast.overlaps.forEach { overlap ->

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {

                            Text(
                                text = when (overlap.timeType) {
                                    SolunarActivityLevel.MAJOR ->
                                        "🌕 Большой период"

                                    SolunarActivityLevel.MINOR ->
                                        "🌙 Малый период"

                                    SolunarActivityLevel.NONE ->
                                        "Нет периода"
                                },
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${
                                    overlap.start.format(
                                        DateTimeFormatter.ofPattern("HH:mm")
                                    )
                                } — ${
                                    overlap.end.format(
                                        DateTimeFormatter.ofPattern("HH:mm")
                                    )
                                }"
                            )

                            Text(
                                text = "Совпадение: ${overlap.durationMinutes} мин",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 2.dp,
                color = MaterialTheme.colorScheme.outline //   .outlineVariant
            )

            // Рекомендация
            Text(
                text = forecast.recommendation,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
