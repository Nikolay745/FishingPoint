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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fishingpoints.domain.lunar.SolunarActivityLevel
import com.fishingpoints.domain.lunar.SolunarInfluence


@Composable
fun SolunarInfluenceCard(
    influence: SolunarInfluence
) {

    val (title, color) = when (influence.level) {

        SolunarActivityLevel.MAJOR ->
            "Большой период Major" to Color(0xFFFFB300)

        SolunarActivityLevel.MINOR ->
            "Малый период Minor" to Color(0xFF42A5F5)

        SolunarActivityLevel.NONE ->
            "Нет солунарной активности" to
                    MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            Text(
                text = "🎣 Солунарное влияние",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = title,
                color = color,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = influence.description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
