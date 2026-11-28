package com.fishingpoints.presentation.screens.main.cards


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.domain.lunar.LunarFishingForecast
import com.fishingpoints.domain.lunar.SolunarActivityStatus
import com.fishingpoints.presentation.screens.main.solunar.SolunarActivity
import com.fishingpoints.presentation.screens.main.solunar.SolunarEventType
import com.fishingpoints.presentation.screens.main.solunar.SolunarPeriod
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter


@Composable
fun SolunarPeriodsCard(
    majorPeriods: List<SolunarPeriod>,
    minorPeriods: List<SolunarPeriod>,
    currentTime: ZonedDateTime
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "🎣 Солунарные периоды",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (majorPeriods.isEmpty() && minorPeriods.isEmpty()) {

            Text(
                text = "Нет рассчитанных солунарных периодов.",
                style = MaterialTheme.typography.bodyMedium
            )

        } else {

            majorPeriods.forEach { period ->

                SolunarPeriodItem(
                    period = period,
                    now = currentTime
                )

            }

            minorPeriods.forEach { period ->

                SolunarPeriodItem(
                    period = period,
                    now = currentTime
                )

            }
        }

        Text(
            text = "Солунарные периоды являются дополнительным " +
                    "ориентиром и не гарантируют усиления клёва.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )


    }
}

@Composable
private fun SolunarPeriodItem(period: SolunarPeriod?, now: ZonedDateTime) {
    if (period == null) return

    val formatter = DateTimeFormatter.ofPattern("HH:mm")

    val (title, description, emoji) = when (period.eventType) {

        SolunarEventType.UPPER_CULMINATION -> Triple(
            "Верхняя кульминация",
            "Луна достигает максимальной высоты над горизонтом",
            "🌕"
        )

        SolunarEventType.LOWER_CULMINATION -> Triple(
            "Нижняя кульминация",
            "Луна достигает минимальной высоты над горизонтом",
            "🌑"
        )

        SolunarEventType.MOONRISE -> Triple(
            "Восход Луны",
            "Момент появления Луны над горизонтом",
            "🌙"
        )

        SolunarEventType.MOONSET -> Triple(
            "Заход Луны",
            "Момент ухода Луны за горизонт",
            "🌘"
        )
    }

    val isActive = !now.isBefore(period.start) &&
            now.isBefore(period.end)

    val isUpcoming = now.isBefore(period.start)

    val status = when {
        isActive -> "● Сейчас активен"
        isUpcoming -> "○ Начнётся ${formatRemaining(period.start, now)}"
        else -> "✓ Период завершился"
    }

    val statusColor = when {
        isActive -> MaterialTheme.colorScheme.primary
        isUpcoming -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(
            alpha = 0.7f
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = "$emoji $title",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.width(8.dp))

                Text(
                    text = status,
                    color = statusColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Column {
                    Text(
                        text = "Начало",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = period.start.format(formatter),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Событие",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = period.eventTime.format(formatter),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Окончание",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = period.end.format(formatter),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }


}

private fun formatRemaining(
    target: ZonedDateTime,
    now: ZonedDateTime
): String {

    val duration = Duration.between(now, target)

    if (duration.isNegative || duration.isZero) {
        return "сейчас"
    }

    val totalMinutes = duration.toMinutes()
    val days = totalMinutes / 1440
    val hours = (totalMinutes % 1440) / 60
    val minutes = totalMinutes % 60

    return when {
        days > 0 -> "через $days д. $hours ч."
        hours > 0 -> "через $hours ч. $minutes мин."
        else -> "через $minutes мин."
    }
}

@Composable
private fun SolunarActivityBanner(
    activity: SolunarActivity,
    now: ZonedDateTime
) {

    val title: String
    val description: String
    val color: Color

    when (activity.status) {

        SolunarActivityStatus.ACTIVE -> {

            title = "Сейчас активен ${activity.periodType}"

            description = activity.period?.let {
                "Завершится в ${
                    it.end.format(DateTimeFormatter.ofPattern("HH:mm"))
                }"
            } ?: ""

            color = MaterialTheme.colorScheme.primary
        }

        SolunarActivityStatus.UPCOMING -> {

            title = "Ближайший период: ${activity.periodType}"

            description = activity.nextPeriod?.let {
                "Начнётся ${formatRemaining(it.start, now)}"
            } ?: ""

            color = MaterialTheme.colorScheme.secondary
        }

        SolunarActivityStatus.FINISHED -> {

            title = "Солунарные периоды завершились"

            description = "Сегодня новых периодов не ожидается"

            color = MaterialTheme.colorScheme.onSurfaceVariant
        }

        SolunarActivityStatus.NO_PERIODS -> {

            title = "Нет данных о периодах"

            description = "Не удалось определить солунарную активность"

            color = MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f)
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {

            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

fun calculateSolunarActivity(
    majorPeriods: List<SolunarPeriod>,
    minorPeriods: List<SolunarPeriod>,
    now: ZonedDateTime
): SolunarActivity {

    val allPeriods = (
            majorPeriods.map { "Major" to it } +
                    minorPeriods.map { "Minor" to it }
            ).sortedBy { it.second.start }

    if (allPeriods.isEmpty()) {
        return SolunarActivity(
            status = SolunarActivityStatus.NO_PERIODS,
            periodType = null,
            period = null,
            nextPeriod = null
        )
    }

    // Ищем активный большой период.
    val activeMajor = majorPeriods.firstOrNull {
        !now.isBefore(it.start) && now.isBefore(it.end)
    }

    // Ищем активный малый период.
    val activeMinor = minorPeriods.firstOrNull {
        !now.isBefore(it.start) && now.isBefore(it.end)
    }


    val activityScore = when {
        activeMajor != null && activeMinor != null -> 100
        activeMajor != null -> 100
        activeMinor != null -> 50
        else -> 0
    }

    val activePeriod = activeMajor ?: activeMinor


    if (activePeriod != null) {

        val nextPeriod = allPeriods
            .filter { it.second.start.isAfter(activePeriod.end) }
            .minByOrNull { it.second.start }

        return SolunarActivity(
            status = SolunarActivityStatus.ACTIVE,
            periodType = if (activeMajor != null) "Major" else "Minor",
            period = activePeriod,
            nextPeriod = nextPeriod?.second,
            activityScore = activityScore

        )
    }

    // Ищем ближайший будущий период.
    val upcoming = allPeriods.firstOrNull {
        it.second.start.isAfter(now)
    }

    if (upcoming != null) {
        return SolunarActivity(
            status = SolunarActivityStatus.UPCOMING,
            periodType = upcoming.first,
            period = null,
            nextPeriod = upcoming.second,
            activityScore = activityScore

        )
    }

    return SolunarActivity(
        status = SolunarActivityStatus.FINISHED,
        periodType = null,
        period = null,
        nextPeriod = null,
        activityScore = activityScore

    )
}

fun getActivityDescription(score: Int): String {
    return when {
        score >= 75 -> "Высокая активность"
        score >= 50 -> "Хорошая активность"
        score >= 25 -> "Умеренная активность"
        else -> "Низкая активность"
    }
}

fun getActivityColor(score: Int): Color {
    return when {
        score >= 75 -> Color(0xFF2E7D32)
        score >= 50 -> Color(0xFF8BC34A)
        score >= 25 -> Color(0xFFFFA000)
        else -> Color(0xFF9E9E9E)
    }
}


@Composable
fun LunarFishingForecastCard(
    forecast: LunarFishingForecast,
    now: ZonedDateTime
) {
    val color = when {
        forecast.currentActivity ->
            MaterialTheme.colorScheme.primary

        forecast.nextPeriodStart != null ->
            MaterialTheme.colorScheme.secondary

        else ->
            MaterialTheme.colorScheme.onSurfaceVariant
    }

    val remaining = forecast.nextPeriodStart?.let {
        formatRemaining(it, now)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = "🎣 Лунный прогноз для рыбалки",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = forecast.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Text(
                text = forecast.description,
                style = MaterialTheme.typography.bodyMedium
            )

            if (forecast.nextPeriodStart != null) {

                HorizontalDivider()

                Text(
                    text = "Следующий период: ${forecast.nextPeriodName}",
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = forecast.nextPeriodStart.format(
                        DateTimeFormatter.ofPattern("dd.MM HH:mm")
                    )
                )

                Text(
                    text = "Начнётся $remaining",
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider()

            Text(
                text = "Периодов сегодня: ${forecast.todayPeriodsCount}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
