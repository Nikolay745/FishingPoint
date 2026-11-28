package com.fishingpoints.presentation.screens.main.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.core.network.SolunarFishingOverlap
import com.fishingpoints.domain.lunar.SolunarActivityLevel
import java.time.format.DateTimeFormatter
import kotlin.collections.forEach


@Composable
fun SolunarOverlapCard(
    overlaps: List<SolunarFishingOverlap>
) {

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Text(
            text = "🎣 Совпадение периодов",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (overlaps.isEmpty()) {

            Text(
                text = "Совпадений с перспективным временем рыбалки нет.",
                style = MaterialTheme.typography.bodyMedium
            )

        } else {

            overlaps.forEach { overlap ->

                val formatter =
                    DateTimeFormatter.ofPattern("HH:mm")

                val title = when (overlap.timeType) {
                    SolunarActivityLevel.MAJOR -> "🌕 Major"
                    SolunarActivityLevel.MINOR -> "🌙 Minor"
                    SolunarActivityLevel.NONE -> "Нет активности"
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {

                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {

                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${overlap.start.format(formatter)} — " +
                                    overlap.end.format(formatter),
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text(
                            text = "Совпадение: ${overlap.durationMinutes} мин."
                        )
                    }
                }
            }
        }
    }
}