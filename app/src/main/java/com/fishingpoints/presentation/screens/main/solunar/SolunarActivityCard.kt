package com.fishingpoints.presentation.screens.main.solunar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.domain.lunar.SolunarActivityStatus
import java.time.format.DateTimeFormatter

@Composable
fun SolunarActivityCard(
    activity: SolunarActivity
) {
    val statusText = when (activity.status) {
        SolunarActivityStatus.ACTIVE ->
            "● Сейчас активен"

        SolunarActivityStatus.UPCOMING ->
            "○ Скоро начнётся"

        SolunarActivityStatus.FINISHED ->
            "✓ Все периоды завершены"

        SolunarActivityStatus.NO_PERIODS ->
            "Нет данных"
    }

    val statusColor = when (activity.status) {
        SolunarActivityStatus.ACTIVE -> Color(0xFF4CAF50)
        SolunarActivityStatus.UPCOMING -> Color(0xFFFF9800)
        SolunarActivityStatus.FINISHED -> MaterialTheme.colorScheme.onSurfaceVariant
        SolunarActivityStatus.NO_PERIODS -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = "🎣 Текущая солунарная активность",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold
            )

            activity.period?.let { period ->
                Text(
                    text = "${activity.periodType}: ${period.eventType}"
                )

                Text(
                    text = "Начало: ${
                        period.start.format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        )
                    }"
                )

                Text(
                    text = "Окончание: ${
                        period.end.format(
                            DateTimeFormatter.ofPattern("HH:mm")
                        )
                    }"
                )
            }

            activity.nextPeriod?.let { period ->

                HorizontalDivider()

                Text(
                    text = "Следующий период",
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "${activity.periodType ?: "Период"}: ${period.eventType}"
                )

                Text(
                    text = period.start.format(
                        DateTimeFormatter.ofPattern("dd.MM HH:mm")
                    )
                )
            }
        }
    }
}
