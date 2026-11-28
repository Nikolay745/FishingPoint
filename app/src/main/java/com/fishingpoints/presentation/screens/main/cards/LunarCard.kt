package com.fishingpoints.presentation.screens.main.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.domain.lunar.LunarInfo
import com.fishingpoints.domain.lunar.SolunarActivityStatus
import com.fishingpoints.presentation.screens.main.solunar.SolunarTimeline
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun LunarCard(
    lunarInfo: LunarInfo,
    currentTime: ZonedDateTime
) {
    var expanded by rememberSaveable {
        mutableStateOf(false)
    }

    val colors = MaterialTheme.colorScheme

    val illumination = lunarInfo.illumination
        .takeIf { it.isFinite() }
        ?.coerceIn(0.0, 100.0)
        ?: 0.0

    // Текущая солунарная активность
    val activity = remember(
        lunarInfo.majorPeriods,
        lunarInfo.minorPeriods,
        currentTime
    ) {
        calculateSolunarActivity(
            majorPeriods = lunarInfo.majorPeriods,
            minorPeriods = lunarInfo.minorPeriods,
            now = currentTime
        )
    }

    // Цвет активности
    val activityColor = when (activity.status) {
        SolunarActivityStatus.ACTIVE ->
            Color(0xFF43A047)

        SolunarActivityStatus.UPCOMING ->
            Color(0xFFFFA726)

        else ->
            colors.onSurfaceVariant
    }

    // Текст активности
    val activityText = when (activity.status) {
        SolunarActivityStatus.ACTIVE ->
            "Сейчас активен ${activity.periodType} период"

        SolunarActivityStatus.UPCOMING ->
            "Скоро начнётся ${activity.periodType} период"

        SolunarActivityStatus.FINISHED ->
            "Солунарные периоды завершились"

        SolunarActivityStatus.NO_PERIODS ->
            "Нет данных об активности"
    }

    // Информация о ближайшем событии
    val relevantPeriod = when (activity.status) {
        SolunarActivityStatus.ACTIVE ->
            activity.period

        SolunarActivityStatus.UPCOMING ->
            activity.nextPeriod

        else -> null
    }

    val periodDescription = when (activity.status) {
        SolunarActivityStatus.ACTIVE ->
            "Завершится в"

        SolunarActivityStatus.UPCOMING ->
            "Начнётся в"

        else -> ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surfaceVariant.copy(
                alpha = 0.4f
            )
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // =================================
            // ФАЗА ЛУНЫ
            // =================================

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "Фаза и освещенность Луны",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )


                    Text(
                        text = lunarInfo.phaseName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                Text(
                    text = String.format(
                        LocalLocale.current.platformLocale,
                        "%.0f%%",
                        illumination
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider(
                color = colors.outlineVariant
            )

            // =================================
            // СОЛУНАРНАЯ АКТИВНОСТЬ
            // =================================

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {

                Text(
                    text = "🎣 Активность клёва по Луне",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )

                Text(
                    text = activityText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = activityColor
                )

                relevantPeriod?.let { period ->

                    Text(
                        text = "$periodDescription ${
                            period.end.format(
                                DateTimeFormatter.ofPattern("HH:mm")
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            // =================================
            // РАСКРЫТИЕ ПОДРОБНОСТЕЙ
            // =================================

            HorizontalDivider(
                color = colors.outlineVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button
                    ) {
                        expanded = !expanded
                    }
                    .semantics {
                        contentDescription = "Подробная информация о Луне"
                        stateDescription = if (expanded) {
                            "Развернуто"
                        } else {
                            "Свернуто"
                        }
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = if (expanded) {
                        "Скрыть подробности"
                    } else {
                        "Подробнее о Луне"
                    },
                    color = colors.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.width(6.dp))

                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = null,
                    tint = colors.primary
                )
            }

            // =================================
            // ПОДРОБНАЯ ИНФОРМАЦИЯ
            // =================================

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    HorizontalDivider()

                    // Положение Луны

                    Text(
                        text = "Положение Луны",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Icon(
                            imageVector = if (lunarInfo.isAboveHorizon) {
                                Icons.Default.Visibility
                            } else {
                                Icons.Default.VisibilityOff
                            },
                            contentDescription = null,
                            tint = colors.primary
                        )

                        Spacer(Modifier.width(8.dp))

                        Column {

                            Text(
                                text = if (lunarInfo.isAboveHorizon) {
                                    "Луна над горизонтом"
                                } else {
                                    "Луна под горизонтом"
                                },
                                fontWeight = FontWeight.Medium
                            )

                            Text(
                                text = "Высота: %.1f°".format(
                                    lunarInfo.moonAltitude
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    // Солунарные периоды

                    SolunarPeriodsCard(
                        majorPeriods = lunarInfo.majorPeriods,
                        minorPeriods = lunarInfo.minorPeriods,
                        currentTime = currentTime
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    // Временная шкала

                    Text(
                        text = "Временная шкала",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    SolunarTimeline(
                        date = currentTime.toLocalDate(),
                        majorPeriods = lunarInfo.majorPeriods,
                        minorPeriods = lunarInfo.minorPeriods
                    )

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    // Рекомендация

                    Text(
                        text = "🎣 Влияние на рыбалку",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = lunarInfo.recommendation,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = "Лунные фазы и солунарные периоды " +
                                "являются дополнительными ориентирами, " +
                                "а не гарантией хорошего клёва.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
