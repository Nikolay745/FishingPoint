package com.fishingpoints.data.local.database.dto

data class FishActivityCatalogManifestDto(
    val version: Int,
    val catalogs: List<FishActivityCatalogDto>
)

data class FishActivityCatalogDto(
    val id: String,
    val file: String,
    val type: String,
    val region: String?,
    val version: Int
)
