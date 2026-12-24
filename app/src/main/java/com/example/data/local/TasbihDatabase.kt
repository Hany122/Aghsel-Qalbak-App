package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WirdSessionEntity::class,
        CustomDhikrEntity::class,
        DhikrConfigEntity::class,
        DailyLogEntity::class,
        ExternalDhikrLogEntity::class,
        WirdGoalEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class TasbihDatabase : RoomDatabase() {
    abstract fun tasbihDao(): TasbihDao

    companion object {
        private const val DATABASE_NAME = "wash_heart_tasbih.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dhikr_configs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `text` TEXT NOT NULL,
                        `targetCount` INTEGER NOT NULL,
                        `isCustom` INTEGER NOT NULL,
                        `totalCount` INTEGER NOT NULL,
                        `lastUsedAtMillis` INTEGER,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `dhikr_configs` (`text`, `targetCount`, `isCustom`, `totalCount`, `lastUsedAtMillis`, `sortOrder`, `createdAtMillis`)
                    SELECT `text`, `defaultTarget`, 1, 0, NULL, 100, `createdAtMillis` FROM `custom_dhikr`
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_logs` (
                        `dateKey` TEXT NOT NULL,
                        `dhikrText` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`, `dhikrText`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `dhikr_configs` ADD COLUMN `targetCountText` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `dhikr_configs` SET `targetCountText` = CAST(`targetCount` AS TEXT) WHERE `targetCountText` = ''")
                db.execSQL("ALTER TABLE `wird_sessions` ADD COLUMN `countText` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `wird_sessions` ADD COLUMN `targetCountText` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `wird_sessions` SET `countText` = CAST(`count` AS TEXT) WHERE `countText` = ''")
                db.execSQL("UPDATE `wird_sessions` SET `targetCountText` = CAST(`targetCount` AS TEXT) WHERE `targetCountText` = ''")
                db.execSQL("ALTER TABLE `custom_dhikr` ADD COLUMN `defaultTargetText` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `custom_dhikr` SET `defaultTargetText` = CAST(`defaultTarget` AS TEXT) WHERE `defaultTargetText` = ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `external_dhikr_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `operationId` TEXT NOT NULL,
                        `dhikrText` TEXT NOT NULL,
                        `addedCount` INTEGER NOT NULL,
                        `addedCountText` TEXT NOT NULL,
                        `previousCountText` TEXT NOT NULL,
                        `newCountText` TEXT NOT NULL,
                        `targetCountText` TEXT NOT NULL,
                        `operationType` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_external_dhikr_logs_operationId` ON `external_dhikr_logs` (`operationId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_external_dhikr_logs_createdAtMillis` ON `external_dhikr_logs` (`createdAtMillis`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `awrad_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dhikrText` TEXT NOT NULL,
                        `targetCountText` TEXT NOT NULL,
                        `currentCountText` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `healingSpotsRaw` TEXT NOT NULL,
                        `currentGoalIstighfarText` TEXT NOT NULL,
                        `currentGoalSinsDecreasedText` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_awrad_goals_updatedAtMillis` ON `awrad_goals` (`updatedAtMillis`)"
                )
                db.execSQL(
                    "ALTER TABLE `external_dhikr_logs` ADD COLUMN `goalId` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        @Volatile
        private var INSTANCE: TasbihDatabase? = null

        fun getInstance(context: Context): TasbihDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasbihDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
