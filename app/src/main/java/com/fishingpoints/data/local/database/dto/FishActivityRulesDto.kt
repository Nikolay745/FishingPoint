package com.fishingpoints.data.local.database.dto

data class FishActivityRulesDto(
    val version: Int,
    val rules: List<FishActivityRuleDto>
)

data class FishActivityRuleDto(
    val fishName: String,
    val temperatureMin: Double?,
    val temperatureMax: Double?,
    val season: String?,
    val timeOfDay: String?,
    val region: String?,
    val activity: String,
    val description: String?,
    val confidence: String?
)

