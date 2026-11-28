package com.fishingpoints.presentation.screens.main.solunar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.milliseconds

@Composable fun SolunarTimeline(
    date: LocalDate,
    majorPeriods: List<SolunarPeriod>,
    minorPeriods: List<SolunarPeriod>
) {
    val zone = majorPeriods.firstOrNull()?.eventTime?.zone ?: minorPeriods.firstOrNull()?.eventTime?.zone ?: ZoneId.systemDefault()

    var now by remember {
        mutableStateOf(ZonedDateTime.now(zone))
    }

    LaunchedEffect(zone) {
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(30_000.milliseconds)
        }
    }

    val dayStart = date.atStartOfDay(zone)
    val dayEnd = date.plusDays(1).atStartOfDay(zone)

    val totalMinutes = Duration.between(
        dayStart,
        dayEnd
    ).toMinutes().toFloat()

    val currentMinutes = Duration.between(
        dayStart,
        now
    ).toMinutes().toFloat()

    val currentProgress = (
            currentMinutes / totalMinutes
            ).coerceIn(0f, 1f)

    val allPeriods = majorPeriods + minorPeriods

    val eventColors = mapOf(
        SolunarEventType.UPPER_CULMINATION to Color(0xFFFF9800),
        SolunarEventType.LOWER_CULMINATION to Color(0xFFAB47BC),
        SolunarEventType.MOONRISE to Color(0xFF42A5F5),
        SolunarEventType.MOONSET to Color(0xFF66BB6A)
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            text = "🌙 Астрономические события Луны",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )


        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {

            val width = size.width
            val height = size.height
            val barTop = 15.dp.toPx()
            val barHeight = 18.dp.toPx()

            drawRoundRect(
                color = Color.Gray.copy(alpha = 0.2f),
                topLeft = Offset(0f, barTop),
                size = Size(width, barHeight),
                cornerRadius = CornerRadius(8.dp.toPx())
            )

            allPeriods.forEach { period ->

                val start = maxOf(period.start, dayStart)
                val end = minOf(period.end, dayEnd)

                if (!end.isAfter(start)) return@forEach

                val startMinutes = Duration.between(
                    dayStart,
                    start
                ).toMinutes()

                val endMinutes = Duration.between(
                    dayStart,
                    end
                ).toMinutes()

                val left = width * (
                        startMinutes / totalMinutes
                        )

                val right = width * (
                        endMinutes / totalMinutes
                        )

                val color = eventColors[period.eventType]
                    ?: Color.Gray

                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, barTop),
                    size = Size(
                        (right - left).coerceAtLeast(0f),
                        barHeight
                    ),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
            }

            if (now.toLocalDate() == date) {

                val x = width * currentProgress

                drawLine(
                    color = Color.Red,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("00:00", style = MaterialTheme.typography.labelSmall)
            Text("06:00", style = MaterialTheme.typography.labelSmall)
            Text("12:00", style = MaterialTheme.typography.labelSmall)
            Text("18:00", style = MaterialTheme.typography.labelSmall)
            Text("24:00", style = MaterialTheme.typography.labelSmall)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            TimelineLegend(
                color = Color(0xFFFF9800),
                text = "Верхняя кульминация"
            )

            TimelineLegend(
                color = Color(0xFFAB47BC),
                text = "Нижняя кульминация"
            )

            TimelineLegend(
                color = Color(0xFF42A5F5),
                text = "Восход Луны"
            )

            TimelineLegend(
                color = Color(0xFF66BB6A),
                text = "Заход Луны"
            )

            TimelineLegend(
                color = Color.Red,
                text = "Текущее время"
            )
        }
    }


}


@Composable
private fun TimelineLegend(
    color: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(
                    color,
                    CircleShape
                )
        )

        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
