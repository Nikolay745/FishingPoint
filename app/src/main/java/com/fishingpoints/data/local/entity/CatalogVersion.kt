package com.fishingpoints.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "catalog_versions")
data class CatalogVersion(

    @PrimaryKey
    val catalogId: String,

    val version: Int,

    val updatedAt: Long = System.currentTimeMillis()
)
