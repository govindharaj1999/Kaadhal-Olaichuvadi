package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [KuralEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun kuralDao(): KuralDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Non-destructive migration from v2 to v3 preserving existing classical entries and user favourites
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `kurals_v3` (
                        `uid` TEXT NOT NULL,
                        `collectionId` TEXT NOT NULL,
                        `kuralNumber` INTEGER NOT NULL,
                        `id` INTEGER NOT NULL,
                        `sectionId` TEXT NOT NULL,
                        `paalName` TEXT NOT NULL,
                        `chapterNumber` INTEGER NOT NULL,
                        `chapterName` TEXT NOT NULL,
                        `line1` TEXT NOT NULL,
                        `line2` TEXT NOT NULL,
                        `meaning` TEXT NOT NULL,
                        `explanation` TEXT NOT NULL,
                        `realLifeExample` TEXT NOT NULL,
                        `lifeLesson` TEXT NOT NULL,
                        `isFavourite` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`uid`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR REPLACE INTO `kurals_v3` (
                        `uid`, `collectionId`, `kuralNumber`, `id`, `sectionId`, `paalName`,
                        `chapterNumber`, `chapterName`, `line1`, `line2`, `meaning`, `explanation`,
                        `realLifeExample`, `lifeLesson`, `isFavourite`, `sortOrder`
                    )
                    SELECT
                        'thiruvalluvar_' || `kuralNumber`,
                        'thiruvalluvar',
                        `kuralNumber`,
                        `id`,
                        CASE
                            WHEN `kuralNumber` BETWEEN 1 AND 380 THEN 'tv_arathuppal'
                            WHEN `kuralNumber` BETWEEN 381 AND 1080 THEN 'tv_porutpal'
                            ELSE 'tv_kamathuppal'
                        END,
                        `paalName`,
                        `chapterNumber`,
                        `chapterName`,
                        `line1`,
                        `line2`,
                        `meaning`,
                        `explanation`,
                        '',
                        '',
                        `isFavourite`,
                        `sortOrder`
                    FROM `kurals`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `kurals`")
                db.execSQL("ALTER TABLE `kurals_v3` RENAME TO `kurals`")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_kurals_collectionId_kuralNumber` ON `kurals` (`collectionId`, `kuralNumber`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_kurals_collectionId_line1_line2` ON `kurals` (`collectionId`, `line1`, `line2`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kaadhal_olaichuvadi.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
