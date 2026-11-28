package com.fishingpoints.data.local.database.dao


import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fishingpoints.data.local.entity.CatalogVersion

@Dao
interface CatalogVersionDao {

    @Query("""
        SELECT * FROM catalog_versions
        WHERE catalogId = :catalogId
        LIMIT 1
    """)
    suspend fun getVersion(
        catalogId: String
    ): CatalogVersion?

    @Query("SELECT * FROM catalog_versions")
    suspend fun getAllVersions(): List<CatalogVersion>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersion(
        version: CatalogVersion
    )

    @Query("""
        DELETE FROM catalog_versions
        WHERE catalogId = :catalogId
    """)
    suspend fun deleteVersion(catalogId: String)
}
