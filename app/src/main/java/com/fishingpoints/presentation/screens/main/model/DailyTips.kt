package com.fishingpoints.presentation.screens.main.model

import com.fishingpoints.domain.recommendation.adviceToDay.FishingTipResult


/**  * Дневные советы  */
data class DailyTips(
    val timeRecommendation: String = "",
    val seasonRecommendation: String = "",
    val tackleRecommendations: List<String> = emptyList(),
    val baitRecommendations: List<String> = emptyList(),
    val groundbaitRecommendation: String = "",
    val attractantRecommendation: String = "",
    val tipOfTheDay: FishingTipResult? = null, // Подробный совет от FishingTipEngine
    val personalizedTip: String = ""           // Краткий персонализированный совет по погоде

)