package com.fishingpoints

import com.fishingpoints.data.local.entity.FishActivityRule
import com.fishingpoints.data.local.enums.FeedingActivity
import com.fishingpoints.data.local.enums.RuleConfidence
import com.fishingpoints.data.local.enums.RuleSource
import com.fishingpoints.data.local.enums.Season
import com.fishingpoints.data.local.enums.TimeOfDay
import com.fishingpoints.data.repository.FishActivityRuleRepository
import com.fishingpoints.domain.service.ActivityEstimateType
import com.fishingpoints.domain.service.FishActivityCalculator
import com.fishingpoints.domain.service.FishActivityResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class FishActivityCalculatorTest {

    private val fishId = 1L
    private val regionId = 10L

    private fun createRule(
        id: Long = 1L,
        temperatureMin: Double? = 10.0,
        temperatureMax: Double? = 20.0,
        season: Season? = Season.SPRING,
        timeOfDay: TimeOfDay? = TimeOfDay.MORNING,
        regionId: Long? = 10L,
        activity: FeedingActivity = FeedingActivity.HIGH,
        confidence: RuleConfidence = RuleConfidence.MEDIUM,
        source: RuleSource = RuleSource.DEFAULT
    ) = FishActivityRule(
        id = id,
        fishId = fishId,
        temperatureMin = temperatureMin,
        temperatureMax = temperatureMax,
        season = season,
        timeOfDay = timeOfDay,
        regionId = regionId,
        activity = activity,
        confidence = confidence,
        source = source
    )

    private fun createCalculator(
        rules: List<FishActivityRule>
    ): FishActivityCalculator {

        val repository = mockk<FishActivityRuleRepository>()

        coEvery {
            repository.getRulesByFishAndRegion(
                fishId = this@FishActivityCalculatorTest.fishId,
                regionId = this@FishActivityCalculatorTest.regionId
            )
        } returns rules

        return FishActivityCalculator(repository)
    }

    private suspend fun calculate(
        rules: List<FishActivityRule>,
        temperature: Double? = 15.0,
        season: Season? = Season.SPRING,
        time: TimeOfDay? = TimeOfDay.MORNING
    ): FishActivityResult {

        return createCalculator(rules).calculate(
            fishId = fishId,
            waterTemperature = temperature,
            season = season,
            timeOfDay = time,
            regionId = regionId
        )
    }

    // =========================================================
    // 1. NO RULES
    // =========================================================

    @Test
    fun `empty rules returns NONE`() = runTest {

        val result = calculate(emptyList())

        assertNull(result.activity)
        assertNull(result.matchedRule)
        assertEquals(ActivityEstimateType.NONE, result.estimateType)
        assertFalse(result.hasTemperatureRules)
        assertFalse(result.hasTemperatureMatch)
        assertFalse(result.temperatureMismatch)
        assertNotNull(result.description)
    }

    // =========================================================
    // 2. EXACT RULE
    // =========================================================

    @Test
    fun `matching exact rule returns RULE_MATCHED`() = runTest {

        val rule = createRule()

        val result = calculate(listOf(rule))

        assertEquals(FeedingActivity.HIGH, result.activity)
        assertEquals(rule.id, result.matchedRule?.id)

        assertEquals(
            ActivityEstimateType.RULE_MATCHED,
            result.estimateType
        )

        assertEquals(
            RuleConfidence.MEDIUM,
            result.confidence
        )

        assertTrue(result.hasTemperatureRules)
        assertTrue(result.hasTemperatureMatch)
        assertFalse(result.temperatureMismatch)
    }

    // =========================================================
    // 3. TEMPERATURE MATCH
    // =========================================================

    @Test
    fun `temperature at minimum boundary matches`() = runTest {

        val rule = createRule(
            temperatureMin = 10.0,
            temperatureMax = 20.0
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = 10.0
        )

        assertEquals(rule.id, result.matchedRule?.id)
        assertTrue(result.hasTemperatureMatch)
    }

    @Test
    fun `temperature at maximum boundary matches`() = runTest {

        val rule = createRule(
            temperatureMin = 10.0,
            temperatureMax = 20.0
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = 20.0
        )

        assertEquals(rule.id, result.matchedRule?.id)
        assertTrue(result.hasTemperatureMatch)
    }

    @Test
    fun `temperature below range produces mismatch`() = runTest {

        val rule = createRule(
            temperatureMin = 10.0,
            temperatureMax = 20.0
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = 5.0
        )

        assertNull(result.activity)
        assertTrue(result.temperatureMismatch)
        assertFalse(result.hasTemperatureMatch)
    }

    @Test
    fun `temperature above range produces mismatch`() = runTest {

        val rule = createRule(
            temperatureMin = 10.0,
            temperatureMax = 20.0
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = 25.0
        )

        assertNull(result.activity)
        assertTrue(result.temperatureMismatch)
    }

    @Test
    fun `unknown temperature does not produce mismatch`() = runTest {

        val rule = createRule()

        val result = calculate(
            rules = listOf(rule),
            temperature = null
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
        assertFalse(result.hasTemperatureMatch)
    }

    @Test
    fun `NaN temperature does not produce mismatch`() = runTest {

        val rule = createRule()

        val result = calculate(
            rules = listOf(rule),
            temperature = Double.NaN
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
    }

    @Test
    fun `infinite temperature does not produce mismatch`() = runTest {

        val rule = createRule()

        val result = calculate(
            rules = listOf(rule),
            temperature = Double.POSITIVE_INFINITY
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
    }

    // =========================================================
    // 4. SEASON
    // =========================================================

    @Test
    fun `wrong season does not match exact rule`() = runTest {

        val rule = createRule(
            season = Season.SPRING
        )

        val result = calculate(
            rules = listOf(rule),
            season = Season.SUMMER
        )

        assertNull(result.activity)
        assertEquals(ActivityEstimateType.NONE, result.estimateType)

        // Температура подходит, поэтому штрафа нет.
        assertFalse(result.temperatureMismatch)
    }

    @Test
    fun `ALL_YEAR rule is preliminary`() = runTest {

        val rule = createRule(
            season = Season.ALL_YEAR,
            timeOfDay = TimeOfDay.ANY
        )

        val result = calculate(
            rules = listOf(rule)
        )

        assertEquals(
            ActivityEstimateType.PRELIMINARY,
            result.estimateType
        )

        assertEquals(rule.id, result.matchedRule?.id)
        assertEquals(RuleConfidence.LOW, result.confidence)
        assertTrue(result.hasTemperatureMatch)
    }

    // =========================================================
    // 5. TIME OF DAY
    // =========================================================

    @Test
    fun `wrong time does not match exact rule`() = runTest {

        val rule = createRule(
            timeOfDay = TimeOfDay.MORNING
        )

        val result = calculate(
            rules = listOf(rule),
            time = TimeOfDay.EVENING
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
    }

    // =========================================================
    // 6. REGION
    // =========================================================

    @Test
    fun `global rule matches any region`() = runTest {

        val rule = createRule(
            regionId = null
        )

        val result = calculate(
            rules = listOf(rule)
        )

        assertEquals(rule.id, result.matchedRule?.id)
        assertEquals(
            ActivityEstimateType.RULE_MATCHED,
            result.estimateType
        )
    }

    @Test
    fun `rule from another region is not selected`() = runTest {

        val rule = createRule(
            regionId = 99L
        )

        val result = calculate(
            rules = listOf(rule)
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
    }

    // =========================================================
    // 7. RULE SPECIFICITY
    // =========================================================

    @Test
    fun `more specific rule wins`() = runTest {

        val generalRule = createRule(
            id = 1L,
            season = Season.ALL_YEAR,
            timeOfDay = TimeOfDay.ANY
        )

        val specificRule = createRule(
            id = 2L,
            season = Season.SPRING,
            timeOfDay = TimeOfDay.MORNING
        )

        val result = calculate(
            rules = listOf(generalRule, specificRule)
        )

        assertEquals(
            specificRule.id,
            result.matchedRule?.id
        )
    }

    @Test
    fun `higher confidence wins when specificity is equal`() = runTest {

        val lowRule = createRule(
            id = 1L,
            confidence = RuleConfidence.LOW
        )

        val highRule = createRule(
            id = 2L,
            confidence = RuleConfidence.HIGH
        )

        val result = calculate(
            rules = listOf(lowRule, highRule)
        )

        assertEquals(highRule.id, result.matchedRule?.id)
    }

    @Test
    fun `regional rule wins when specificity is equal`() = runTest {

        val globalRule = createRule(
            id = 1L,
            regionId = null
        )

        val regionalRule = createRule(
            id = 2L,
            regionId = regionId
        )

        val result = calculate(
            rules = listOf(globalRule, regionalRule)
        )

        assertEquals(regionalRule.id, result.matchedRule?.id)
    }

    @Test
    fun `custom rule wins when previous priorities are equal`() = runTest {

        val defaultRule = createRule(
            id = 1L,
            source = RuleSource.DEFAULT
        )

        val customRule = createRule(
            id = 2L,
            source = RuleSource.CUSTOM
        )

        val result = calculate(
            rules = listOf(defaultRule, customRule)
        )

        assertEquals(customRule.id, result.matchedRule?.id)
    }

//    @Test
//    fun `narrower temperature range wins when priorities are equal`() = runTest {
//
//        val wideRule = createRule(
//            id = 1L,
//            temperatureMin = 5.0,
//            temperatureMax = 25.0
//        )
//
//        val narrowRule = createRule(
//            id = 2L,
//            temperatureMin = 10.0,
//            temperatureMax = 20.0
//        )
//
//        val result = calculate(
//            rules = listOf(wideRule, narrowRule)
//        )
//
//        assertEquals(
//            narrowRule.id,
//            result.matchedRule?.id
//        )
//    }
@Test
fun `narrower temperature range wins when priorities are equal`() = runTest {

    val wideRule = createRule(
        id = 1L,
        temperatureMin = 5.0,
        temperatureMax = 25.0
    )

    val narrowRule = createRule(
        id = 2L,
        temperatureMin = 10.0,
        temperatureMax = 20.0
    )

    val result = calculate(
        rules = listOf(wideRule, narrowRule)
    )

    println("Selected rule: ${result.matchedRule?.id}")
    println("Selected range: ${result.matchedRule?.temperatureMin} - ${result.matchedRule?.temperatureMax}")

    assertEquals(
        narrowRule.id,
        result.matchedRule?.id
    )
}


    @Test
    fun `smaller ID wins when all priorities are equal`() = runTest {

        val rule1 = createRule(id = 1L)
        val rule2 = createRule(id = 2L)

        val result = calculate(
            rules = listOf(rule2, rule1)
        )

        assertEquals(1L, result.matchedRule?.id)
    }

    // =========================================================
    // 8. PRELIMINARY RULES
    // =========================================================

    @Test
    fun `general temperature rule returns PRELIMINARY`() = runTest {

        val rule = createRule(
            temperatureMin = 10.0,
            temperatureMax = 20.0,
            season = Season.ALL_YEAR,
            timeOfDay = TimeOfDay.ANY
        )

        val result = calculate(
            rules = listOf(rule)
        )

        assertNotNull(result.activity)

        assertEquals(
            ActivityEstimateType.PRELIMINARY,
            result.estimateType
        )

        assertEquals(
            RuleConfidence.LOW,
            result.confidence
        )
    }

    @Test
    fun `preliminary rule is not selected without temperature`() = runTest {

        val rule = createRule(
            season = Season.ALL_YEAR,
            timeOfDay = TimeOfDay.ANY
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = null
        )

        assertNull(result.activity)
        assertEquals(ActivityEstimateType.NONE, result.estimateType)
    }

    // =========================================================
    // 9. INVALID TEMPERATURE RANGE
    // =========================================================

    @Test
    fun `invalid temperature range is rejected`() = runTest {

        val rule = createRule(
            temperatureMin = 25.0,
            temperatureMax = 10.0
        )

        val result = calculate(
            rules = listOf(rule),
            temperature = 15.0
        )

        assertNull(result.activity)
        assertFalse(result.temperatureMismatch)
        assertEquals(ActivityEstimateType.NONE, result.estimateType)
    }

    // =========================================================
    // 10. TEMPERATURE RULE INFORMATION
    // =========================================================

    @Test
    fun `hasTemperatureRules is true when temperature rules exist`() = runTest {

        val rule = createRule()

        val result = calculate(
            rules = listOf(rule)
        )

        assertTrue(result.hasTemperatureRules)
    }

    @Test
    fun `rule without temperature range has no temperature match`() = runTest {

        val rule = createRule(
            temperatureMin = null,
            temperatureMax = null
        )

        val result = calculate(
            rules = listOf(rule)
        )

        assertEquals(rule.id, result.matchedRule?.id)
        assertFalse(result.hasTemperatureMatch)
        assertFalse(result.hasTemperatureRules)
    }
}
