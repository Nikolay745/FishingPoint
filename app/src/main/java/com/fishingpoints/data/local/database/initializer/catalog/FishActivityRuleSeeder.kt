package com.fishingpoints.data.local.database.initializer.catalog


import android.util.Log
import androidx.room.withTransaction
import com.fishingpoints.data.local.database.FishingDatabase
import com.fishingpoints.data.local.database.dao.CatalogVersionDao
import com.fishingpoints.data.local.database.dao.FishActivityRuleDao
import com.fishingpoints.data.local.database.dao.FishDao
import com.fishingpoints.data.local.database.dao.RegionDao
import com.fishingpoints.data.local.database.initializer.FishActivityRulesLoader
import com.fishingpoints.data.local.entity.CatalogVersion
import com.fishingpoints.data.local.entity.FishActivityRule
import com.fishingpoints.data.local.enums.FeedingActivity
import com.fishingpoints.data.local.enums.RuleConfidence
import com.fishingpoints.data.local.enums.RuleSource
import com.fishingpoints.data.local.enums.Season
import com.fishingpoints.data.local.enums.TimeOfDay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FishActivityRuleSeeder @Inject constructor(
    private val database: FishingDatabase,
    private val loader: FishActivityRulesLoader,
    private val fishDao: FishDao,
    private val regionDao: RegionDao,
    private val ruleDao: FishActivityRuleDao,
    private val catalogVersionDao: CatalogVersionDao
) {

    suspend fun seedIfEmpty() {

        // Сначала загружаем и проверяем все JSON.
        val catalogs = loader.loadAll()

        database.withTransaction {

            for (catalog in catalogs) {

                val savedVersion =
                    catalogVersionDao.getVersion(catalog.id)

                // Каталог уже актуален.
                if (savedVersion != null &&
                    savedVersion.version >= catalog.version
                ) {
                    Log.d(
                        "FishRules",
                        "Каталог ${catalog.id} уже актуален. " +
                                "Версия: ${savedVersion.version}"
                    )
                    continue
                }

                val newRules = mutableListOf<FishActivityRule>()

                for (dto in catalog.rules.rules) {

                    val fish = fishDao.getFishByName(dto.fishName)
                        ?: throw IllegalStateException(
                            "Рыба не найдена: ${dto.fishName}"
                        )

                    val regionName = dto.region ?: catalog.region

                    val regionId = regionName?.let { name ->

                        regionDao.getRegionByName(name)?.id
                            ?: throw IllegalStateException(
                                "Регион не найден: $name"
                            )
                    }

                    newRules.add(
                        FishActivityRule(
                            fishId = fish.id,
                            temperatureMin = dto.temperatureMin,
                            temperatureMax = dto.temperatureMax,

                            season = dto.season?.let {
                                Season.valueOf(it)
                            },

                            timeOfDay = dto.timeOfDay?.let {
                                TimeOfDay.valueOf(it)
                            },

                            regionId = regionId,

                            activity = FeedingActivity.valueOf(
                                dto.activity
                            ),

                            description = dto.description,

                            confidence = dto.confidence?.let {
                                RuleConfidence.valueOf(it)
                            } ?: RuleConfidence.MEDIUM,

                            source = RuleSource.DEFAULT,

                            catalogId = catalog.id
                        )
                    )
                }

                // Удаляем только правила обновляемого каталога.
                ruleDao.deleteRulesByCatalogId(catalog.id)

                // Добавляем новую версию правил.
                ruleDao.insertRules(newRules)

                // Сохраняем версию каталога.
                catalogVersionDao.insertVersion(
                    CatalogVersion(
                        catalogId = catalog.id,
                        version = catalog.version
                    )
                )
            }
        }

    }
}
