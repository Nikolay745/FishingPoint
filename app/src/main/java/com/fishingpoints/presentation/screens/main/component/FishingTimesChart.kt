package com.fishingpoints.presentation.screens.main.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fishingpoints.presentation.formatting.formatTimeRange
import com.fishingpoints.presentation.screens.main.model.BestFishingTime
//
//@Composable
//fun FishingTimesChart(
//    times: List<BestFishingTime>
//) {
//    var expanded by remember { mutableStateOf(false) }
//
//    val sortedTimes = remember(times) {
//        times.sortedBy { it.start }
//    }
//
//    val displayedTimes = if (expanded) {
//        sortedTimes
//    } else {
//        sortedTimes.take(4)
//    }
//
//    Card(
//        modifier = Modifier.fillMaxWidth()
//    ) {
//        Column(
//            modifier = Modifier.padding(16.dp),
//            verticalArrangement = Arrangement.spacedBy(12.dp)
//        ) {
//
//            // Заголовок карточки
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                verticalAlignment = Alignment.CenterVertically,
//                horizontalArrangement = Arrangement.SpaceBetween
//            ) {
//                Column(
//                    modifier = Modifier.weight(1f)
//                ) {
//                    Text(
//                        text = "Прогноз клёва сегодня",
//                        style = MaterialTheme.typography.titleLarge,
//                        fontWeight = FontWeight.Bold
//                    )
//
//                    Text(
//                        text = "Лучшее время для рыбалки",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = MaterialTheme.colorScheme.onSurfaceVariant
//                    )
//
//                    Text(
//                        text = "${times.size} временных интервалов",
//                        style = MaterialTheme.typography.bodySmall,
//                        color = MaterialTheme.colorScheme.onSurfaceVariant
//                    )
//                }
//
//                if (sortedTimes.isNotEmpty()) {
//                    IconButton(
//                        onClick = {
//                            expanded = !expanded
//                        }
//                    ) {
//                        Icon(
//                            imageVector = Icons.Default.ExpandMore,
//                            contentDescription = if (expanded) {
//                                "Свернуть интервалы"
//                            } else {
//                                "Развернуть интервалы"
//                            },
//                            modifier = Modifier.rotate(
//                                if (expanded) 180f else 0f
//                            ),
//                            tint = MaterialTheme.colorScheme.primary
//                        )
//                    }
//                }
//            }
//
//            // Если интервалов нет
//            if (sortedTimes.isEmpty()) {
//
//                Text(
//                    text = "Нет доступных интервалов",
//                    style = MaterialTheme.typography.bodyMedium,
//                    color = MaterialTheme.colorScheme.onSurfaceVariant
//                )
//
//            } else {
//
//                // Список интервалов
//                Column(
//                    modifier = Modifier.animateContentSize(),
//                    verticalArrangement = Arrangement.spacedBy(14.dp)
//                ) {
//
//                    displayedTimes.forEach { interval ->
//
//                        // Перевод рейтинга 0–5 в условную шкалу 0–100
//                        val probability = (interval.rating * 20)
//                            .toInt()
//                            .coerceIn(0, 100)
//
//                        // Текстовая оценка клёва
//                        val fishingDescription = when {
//                            probability >= 80 -> "Отличный клёв"
//                            probability >= 60 -> "Хороший клёв"
//                            probability >= 40 -> "Умеренный клёв"
//                            probability >= 20 -> "Слабый клёв"
//                            else -> "Почти нет клёва"
//                        }
//
//                        // Цвет в зависимости от прогноза
//                        val ratingColor = when {
//                            probability >= 80 -> Color(0xFF2E7D32)
//                            probability >= 60 -> Color(0xFF66BB6A)
//                            probability >= 40 -> Color(0xFFFFB300)
//                            probability >= 20 -> Color(0xFFEF6C00)
//                            else -> Color(0xFFD32F2F)
//                        }
//
//                        Column(
//                            verticalArrangement = Arrangement.spacedBy(6.dp)
//                        ) {
//
//                            // Время и вероятность клёва
//                            Row(
//                                modifier = Modifier.fillMaxWidth(),
//                                horizontalArrangement = Arrangement.SpaceBetween,
//                                verticalAlignment = Alignment.CenterVertically
//                            ) {
//
//                                Text(
//                                    text = formatTimeRange(
//                                        interval.start,
//                                        interval.end
//                                    ),
//                                    style = MaterialTheme.typography.bodyMedium,
//                                    fontWeight = FontWeight.Medium
//                                )
//
//                                Text(
//                                    text = "$probability%",
//                                    style = MaterialTheme.typography.titleMedium,
//                                    fontWeight = FontWeight.Bold,
//                                    color = ratingColor
//                                )
//                            }
//
//                            // Прогресс-бар
//                            LinearProgressIndicator(
//                                progress = {
//                                    probability / 100f
//                                },
//                                modifier = Modifier
//                                    .fillMaxWidth()
//                                    .height(8.dp)
//                                    .clip(RoundedCornerShape(50)),
//                                color = ratingColor,
//                                trackColor = MaterialTheme.colorScheme.surfaceVariant
//                            )
//
//                            // Описание клёва
//                            Text(
//                                text = fishingDescription,
//                                style = MaterialTheme.typography.labelLarge,
//                                fontWeight = FontWeight.Medium,
//                                color = ratingColor
//                            )
//                        }
//                    }
//
//                    // Кнопка раскрытия полного списка
//                    AnimatedVisibility(
//                        visible = sortedTimes.size > 4
//                    ) {
//                        Text(
//                            text = if (expanded) {
//                                "Свернуть"
//                            } else {
//                                "Показать все интервалы (${sortedTimes.size})"
//                            },
//                            modifier = Modifier
//                                .fillMaxWidth()
//                                .clickable {
//                                    expanded = !expanded
//                                }
//                                .padding(vertical = 6.dp),
//                            color = MaterialTheme.colorScheme.primary,
//                            style = MaterialTheme.typography.labelLarge,
//                            textAlign = TextAlign.Center
//                        )
//                    }
//                }
//            }
//        }
//    }
//}

@Composable
fun FishingTimesChart(
    times: List<BestFishingTime>
) {
    var expanded by remember { mutableStateOf(false) }

    val sortedTimes = remember(times) {
        times.sortedBy { it.start }
    }

    val displayedTimes = if (expanded) {
        sortedTimes
    } else {
        sortedTimes.take(4)
    }

    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Активность рыб сегодня",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Перспективные периоды по погодным условиям",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )

                    Text(
                        text = "${times.size} временных интервалов",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                if (sortedTimes.isNotEmpty()) {
                    IconButton(
                        onClick = { expanded = !expanded }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (expanded) {
                                "Свернуть интервалы"
                            } else {
                                "Развернуть интервалы"
                            },
                            modifier = Modifier.rotate(
                                if (expanded) 180f else 0f
                            ),
                            tint = colors.primary
                        )
                    }
                }
            }

            if (sortedTimes.isEmpty()) {

                Text(
                    text = "Нет доступных прогнозных интервалов",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )

            } else {

                Column(
                    modifier = Modifier.animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    displayedTimes.forEach { interval ->

                        val activity = interval.activityLevel
                            .coerceIn(0, 10)

                        val activityDescription = when {
                            activity >= 8 -> "Высокая активность рыб"
                            activity >= 6 -> "Хорошая активность рыб"
                            activity >= 4 -> "Умеренная активность рыб"
                            activity >= 2 -> "Низкая активность рыб"
                            else -> "Очень низкая активность рыб"
                        }

                        val activityColor = when {
                            activity >= 8 -> Color(0xFF2E7D32)
                            activity >= 6 -> Color(0xFF66BB6A)
                            activity >= 4 -> Color(0xFFFFB300)
                            activity >= 2 -> Color(0xFFEF6C00)
                            else -> Color(0xFFD32F2F)
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    text = formatTimeRange(
                                        interval.start,
                                        interval.end
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    text = "$activity/10",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activityColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = {
                                    activity / 10f
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = activityColor,
                                trackColor = colors.surfaceVariant
                            )

                            Text(
                                text = activityDescription,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = activityColor
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = sortedTimes.size > 4
                    ) {
                        Text(
                            text = if (expanded) {
                                "Свернуть"
                            } else {
                                "Показать все интервалы (${sortedTimes.size})"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expanded = !expanded
                                }
                                .padding(vertical = 6.dp),
                            color = colors.primary,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

