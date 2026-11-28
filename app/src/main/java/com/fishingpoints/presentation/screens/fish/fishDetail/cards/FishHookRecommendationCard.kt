package com.fishingpoints.presentation.screens.fish.fishDetail.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.presentation.components.fishHookRecommendations

@Composable
fun FishHookRecommendationCard(
    fishName: String
) {
    val recommendation = fishHookRecommendations
        .firstOrNull {
            it.fishName.equals(fishName.trim(), ignoreCase = true)
        } ?: return

    InfoCard("🪝 Рекомендации по крючкам") {

        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Рекомендуемый размер
            // Диапазон размеров
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HookSizeItem(
                    title = "Минимальный",
                    size = recommendation.minHook
                )

                HookSizeItem(
                    title = "Рекомендуемый",
                    size = recommendation.recommendedHook
                )

                HookSizeItem(
                    title = "Максимальный",
                    size = recommendation.maxHook
                )
            }

            HorizontalDivider()

            // Дополнительная рекомендация
            Text(
                text = "💡 ${recommendation.note}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Размеры крючков ориентировочные. " +
                        "Выбирайте крючок с учетом размера рыбы, " +
                        "наживки и способа ловли.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HookSizeItem(
    title: String,
    size: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "№$size",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
