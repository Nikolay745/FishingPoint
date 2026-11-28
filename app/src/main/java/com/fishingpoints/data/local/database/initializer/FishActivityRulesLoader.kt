package com.fishingpoints.data.local.database.initializer


import android.content.Context
import com.fishingpoints.data.local.database.dto.FishActivityCatalogManifestDto
import com.fishingpoints.data.local.database.dto.FishActivityRulesDto
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class LoadedFishActivityCatalog(
    val id: String,
    val type: String,
    val region: String?,
    val version: Int,
    val rules: FishActivityRulesDto
)



@Singleton class FishActivityRulesLoader @Inject constructor(
    @param:ApplicationContext private val context: Context ) {

    private val gson = Gson()

    fun loadAll(): List<LoadedFishActivityCatalog> {

        val manifestJson = context.assets
            .open("fish_activity/manifest.json")
            .bufferedReader()
            .use { it.readText() }

        val manifest = gson.fromJson(
            manifestJson,
            FishActivityCatalogManifestDto::class.java
        )

        require(manifest.version > 0) {
            "Некорректная версия manifest"
        }

        require(manifest.catalogs.isNotEmpty()) {
            "Список каталогов пуст"
        }
        require(
            manifest.catalogs.map { it.id }.distinct().size ==
                    manifest.catalogs.size
        ) {
            "Обнаружены повторяющиеся ID каталогов"
        }

        return manifest.catalogs.map { catalog ->

            require(catalog.version > 0) {
                "Некорректная версия каталога: ${catalog.file}"
            }

            require(catalog.type in setOf("DEFAULT", "REGIONAL")) {
                "Неизвестный тип каталога: ${catalog.type}"
            }

            require(
                catalog.type != "REGIONAL" ||
                        !catalog.region.isNullOrBlank()
            ) {
                "Для регионального каталога не указан регион: ${catalog.file}"
            }

            val json = context.assets
                .open("fish_activity/${catalog.file}")
                .bufferedReader()
                .use { it.readText() }

            val rules = gson.fromJson(
                json,
                FishActivityRulesDto::class.java
            )

            require(rules.version == catalog.version) {
                "Версии manifest и JSON не совпадают: ${catalog.file}"
            }

            require(rules.rules.isNotEmpty()) {
                "Каталог не содержит правил: ${catalog.file}"
            }
            if (catalog.type == "DEFAULT") {
                require(rules.rules.all { it.region == null }) {
                    "Общий каталог содержит региональные правила: ${catalog.file}"
                }
            }

            if (catalog.type == "REGIONAL") {
                require(rules.rules.all {
                    it.region == catalog.region
                }) {
                    "Регион JSON не соответствует manifest: ${catalog.file}"
                }
            }

            LoadedFishActivityCatalog(
                id = catalog.id,
                type = catalog.type,
                region = catalog.region,
                version = catalog.version,
                rules = rules
            )


        }
    }


}