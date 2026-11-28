package com.fishingpoints.presentation.screens.fishingRule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fishingpoints.data.local.entity.DailyAllowance
import com.fishingpoints.data.local.entity.Fish
import com.fishingpoints.data.local.entity.FishingBan
import com.fishingpoints.data.local.entity.Region
import com.fishingpoints.data.local.entity.RegionRule
import com.fishingpoints.data.repository.CurrentRegionRepository
import com.fishingpoints.data.repository.FishRepository
import com.fishingpoints.data.repository.FishingRepository
import com.fishingpoints.data.repository.RegionRepository
import com.fishingpoints.data.repository.RegulationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class FishingRuleViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    fishRepository: FishRepository,
    private val repository: FishingRepository,
    regionRepository: RegionRepository,
    private val regulationRepository: RegulationRepository,
    private val currentRegionRepository: CurrentRegionRepository


) : ViewModel() {
    companion object {
        private const val SELECTED_DATE = "selected_date"
    }

    // --------------------------------------------------
    // SELECTED STATE
    // --------------------------------------------------

    private val selectedRegionId =
        currentRegionRepository.selectedRegionId


    private val selectedDate =
        savedStateHandle.getStateFlow(
            key = SELECTED_DATE,
            initialValue = LocalDate.now()
        )

    private val errorMessage = MutableStateFlow<String?>(null)

    // --------------------------------------------------
    // DATABASE FLOWS
    // --------------------------------------------------

    private val fishFlow =
        fishRepository.getAllFish()

    private val regionFlow =
        regionRepository.getAllRegions()

    // --------------------------------------------------
    // DATE-DEPENDENT FLOWS
    // --------------------------------------------------

    @OptIn(ExperimentalCoroutinesApi::class)
    private val allowanceFlow: Flow<List<DailyAllowance>> =
        combine(
            selectedRegionId,
            selectedDate
        ) { regionId, date ->
            regionId to date
        }
            .distinctUntilChanged()
            .flatMapLatest { (regionId, date) ->

                if (regionId == null) {
                    flowOf(emptyList())
                } else {
                    repository.getDailyAllowanceForDate(
                        regionId = regionId,
                        date = date
                    )
                }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val regionRulesFlow: Flow<List<RegionRule>> =
        combine(
            selectedRegionId,
            selectedDate
        ) { regionId, date ->
            regionId to date
        }
            .distinctUntilChanged()
            .flatMapLatest { (regionId, date) ->

                if (regionId == null) {
                    flowOf(emptyList())
                } else {
                    regulationRepository.getRegionRulesForDate(
                        regionId = regionId,
                        date = date
                    )
                }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val allRegionRulesFlow: Flow<List<RegionRule>> =
        selectedRegionId
            .flatMapLatest { regionId ->

                if (regionId == null) {
                    flowOf(emptyList())
                } else {
                    regulationRepository.getAllRegionRules(
                        regionId = regionId
                    )
                }
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val fishingBanFlow: Flow<List<FishingBan>> =
        combine(
            selectedRegionId,
            selectedDate
        ) { regionId, date ->
            regionId to date
        }
            .distinctUntilChanged()
            .flatMapLatest { (regionId, date) ->

                if (regionId == null) {
                    flowOf(emptyList())
                } else {
                    regulationRepository.getActiveFishingBans(
                        regionId = regionId,
                        date = date
                    )

                }
            }

    // --------------------------------------------------
    // HELPERS
    // --------------------------------------------------

    private fun sortAllowancesByFishName(
        allowances: List<DailyAllowance>,
        fishList: List<Fish>
    ): List<DailyAllowance> {

        val fishNames = fishList.associate { fish ->
            fish.id to fish.name
        }

        return allowances.sortedWith(
            compareBy(
                { fishNames[it.fishId] ?: "" },
                { it.id }
            )
        )
    }

    // --------------------------------------------------
    // BASE STATE
    // --------------------------------------------------

    private val baseState: Flow<FishLimitUiState> =
        combine(
            fishFlow,
            regionFlow,
            selectedRegionId,
            selectedDate,
            allowanceFlow
        ) { fish, regions, regionId, date, allowances ->

            FishLimitUiState(
                fishList = fish,
                regionList = regions,
                selectedRegionId = regionId,
                selectedDate = date,
                dailyAllowance = sortAllowancesByFishName(
                    allowances = allowances,
                    fishList = fish
                )
            )
        }

    // --------------------------------------------------
    // UI STATE
    // --------------------------------------------------

    val uiState: StateFlow<FishLimitUiState> =
        combine(
            baseState,
            regionRulesFlow,
            allRegionRulesFlow,
            fishingBanFlow,
            currentRegionRepository.isDetectingRegion,
            errorMessage
        ) { values: Array<Any?> ->

            val state = values[0] as FishLimitUiState
            val rules = values[1] as List<RegionRule>
            val allRules = values[2] as List<RegionRule>
            val bans = values[3] as List<FishingBan>
            val detectingRegion = values[4] as Boolean
            val error = values[5] as String?

            state.copy(
                regionRules = rules,
                allRegionRules = allRules,
                fishingBans = bans,
                isDetectingRegion = detectingRegion,
                errorMessage = error
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FishLimitUiState()
        )

    // --------------------------------------------------
    // DATE
    // --------------------------------------------------

    fun selectDate(date: LocalDate) {
        savedStateHandle[SELECTED_DATE] = date
        errorMessage.value = null
    }

    fun showCurrentDate() {
        selectDate(LocalDate.now())
    }


    // --------------------------------------------------
    // REGION SELECTION
    // --------------------------------------------------

    fun selectRegion(regionId: Long) {
        currentRegionRepository.selectRegion(regionId)
        errorMessage.value = null
    }


    // --------------------------------------------------
    // SCREEN OPEN
    // --------------------------------------------------


    private fun launchDatabaseOperation(
        operation: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errorMessage.value =
                    "Не удалось выполнить операцию. Попробуйте ещё раз."
            }
        }
    }

    // --------------------------------------------------
    // DAILY ALLOWANCE CRUD
    // --------------------------------------------------

    fun insertDailyAllowance(allowance: DailyAllowance) {
        launchDatabaseOperation {
            repository.insertDailyAllowance(allowance)
        }
    }

    fun updateDailyAllowance(allowance: DailyAllowance) {
        launchDatabaseOperation {
            repository.updateDailyAllowance(allowance)
        }
    }

    fun deleteDailyAllowance(allowance: DailyAllowance) {
        launchDatabaseOperation {
            repository.deleteDailyAllowance(allowance)
        }
    }


    // --------------------------------------------------
    // FISHING BAN CRUD
    // --------------------------------------------------

    fun insertFishingBan(ban: FishingBan) {
        launchDatabaseOperation {
            regulationRepository.insertFishingBan(ban)
        }
    }

    fun updateFishingBan(ban: FishingBan) {
        launchDatabaseOperation {
            regulationRepository.updateFishingBan(ban)
        }
    }

    fun deleteFishingBan(ban: FishingBan) {
        launchDatabaseOperation {
            regulationRepository.deleteFishingBan(ban)
        }
    }


    // --------------------------------------------------
    // REGION RULE CRUD
    // --------------------------------------------------

    fun insertRegionRule(rule: RegionRule) {
        launchDatabaseOperation {
            regulationRepository.createRegionRule(rule)
        }
    }


    fun updateRegionRule(rule: RegionRule) {
        launchDatabaseOperation {
            regulationRepository.updateRegionRule(rule)
        }
    }

    fun deleteRegionRule(rule: RegionRule) {
        launchDatabaseOperation {
            regulationRepository.deleteRegionRule(rule)
        }
    }

    suspend fun getOverlappingRules(
        rule: RegionRule
    ): List<RegionRule> {

        return regulationRepository.getOverlappingRules(
            regionId = rule.regionId,
            validFrom = rule.validFrom,
            validUntil = rule.validUntil,
            excludeId = rule.id
        )
    }


// =========================================
// СОЗДАНИЕ РЕДАКЦИИ
// =========================================

    fun createRegionRuleRevision(
        previousRule: RegionRule,
        newRule: RegionRule
    ) {
        launchDatabaseOperation {
            regulationRepository.createRegionRuleRevision(
                previousRule = previousRule,
                newRule = newRule
            )
        }
    }
// =========================================
// SCREEN OPEN
// =========================================

    fun onScreenOpened() {
        viewModelScope.launch {
            currentRegionRepository.detectCurrentRegion()
        }
    }


}

data class FishLimitUiState(
    val fishList: List<Fish> = emptyList(),
    val regionList: List<Region> = emptyList(),
    val selectedRegionId: Long? = null,
    val selectedDate: LocalDate = LocalDate.now(),

    // Правила на выбранную дату
    val regionRules: List<RegionRule> = emptyList(),

    // Полная история правил региона
    val allRegionRules: List<RegionRule> = emptyList(),

    val dailyAllowance: List<DailyAllowance> = emptyList(),
    val fishingBans: List<FishingBan> = emptyList(),
    val isLoading: Boolean = false,
    val isDetectingRegion: Boolean = false,
    val errorMessage: String? = null
)
