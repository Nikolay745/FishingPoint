package com.fishingpoints.data.local.database



import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    /**
     * Версия 1 -> 2
     *
     * Добавляем поддержку идентификаторов каталогов
     * и таблицы хранения версий.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {

        override fun migrate(db: SupportSQLiteDatabase) {

            // Идентификатор JSON-каталога
            db.execSQL(
                """
                ALTER TABLE fish_activity_rules
                ADD COLUMN catalogId TEXT
                """.trimIndent()
            )

            // Основная таблица версий
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS catalog_versions (
                    catalogId TEXT NOT NULL,
                    version INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(catalogId)
                )
                """.trimIndent()
            )

            // Таблица, существовавшая в промежуточной версии 2
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS fish_activity_catalog_versions (
                    catalogId TEXT NOT NULL,
                    version INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(catalogId)
                )
                """.trimIndent()
            )
        }
    }

    /**
     * Версия 2 -> 3
     *
     * Удаляем дублирующую таблицу версий.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {

        override fun migrate(db: SupportSQLiteDatabase) {

            db.execSQL(
                """
                DROP TABLE IF EXISTS fish_activity_catalog_versions
                """.trimIndent()
            )
        }
    }
}
