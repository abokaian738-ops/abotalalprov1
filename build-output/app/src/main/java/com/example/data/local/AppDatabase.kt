package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.*

@Database(
    entities = [
        RouterEntity::class,
        NetworkDeviceEntity::class,
        AlertEntity::class,
        NetworkLogEntity::class,
        UserManagerUserEntity::class,
        UserManagerProfileEntity::class,
        HotspotUserEntity::class,
        HotspotProfileEntity::class,
        HotspotActiveSessionEntity::class,
        TelegramConfigEntity::class,
        CardTemplateEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun routerDao(): RouterDao
    abstract fun networkDeviceDao(): NetworkDeviceDao
    abstract fun alertDao(): AlertDao
    abstract fun networkLogDao(): NetworkLogDao
    abstract fun userManagerDao(): UserManagerDao
    abstract fun hotspotDao(): HotspotDao
    abstract fun telegramConfigDao(): TelegramConfigDao
    abstract fun cardTemplateDao(): CardTemplateDao

    companion object {
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Version 4 intentionally changes no tables. The purpose is to remove
                // destructive migration behavior and establish explicit migration discipline.
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "talal_pro_database"
                )
                .addMigrations(MIGRATION_3_4)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
