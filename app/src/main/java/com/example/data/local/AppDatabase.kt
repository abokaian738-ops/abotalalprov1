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
        CardTemplateEntity::class,
        AdvancedTelegramBotEntity::class,
        TelegramCustomButtonEntity::class,
        CardBatchEntity::class,
        CardBatchItemEntity::class,
        FinancialRecordEntity::class
    ],
    version = 7,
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
    abstract fun advancedTelegramBotDao(): AdvancedTelegramBotDao
    abstract fun customTelegramButtonDao(): CustomTelegramButtonDao
    abstract fun cardBatchDao(): CardBatchDao
    abstract fun financialDao(): FinancialDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Version 4 intentionally changes no tables.
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE routers ADD COLUMN temperature TEXT NOT NULL DEFAULT '-'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS financial_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        routerId INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        amount REAL NOT NULL,
                        notes TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Rebuild card_templates safely preserving existing rows
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS card_templates_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        systemType TEXT NOT NULL,
                        profileName TEXT NOT NULL,
                        templateName TEXT NOT NULL,
                        categoryChip TEXT NOT NULL,
                        linkedUmProfile TEXT NOT NULL,
                        linkedHotspotProfile TEXT NOT NULL,
                        columnsPerPage INTEGER NOT NULL,
                        rowsPerPage INTEGER NOT NULL,
                        cardsCount INTEGER NOT NULL,
                        usernameDigits INTEGER NOT NULL,
                        scaleToA4 INTEGER NOT NULL,
                        marginHorizontalMm REAL NOT NULL,
                        marginVerticalMm REAL NOT NULL,
                        showPageNote INTEGER NOT NULL,
                        pageNote TEXT NOT NULL,
                        enableBackground INTEGER NOT NULL,
                        bgImageUri TEXT NOT NULL,
                        enableBorder INTEGER NOT NULL,
                        borderColorHex TEXT NOT NULL,
                        borderSizeMm REAL NOT NULL,
                        showUsername INTEGER NOT NULL,
                        enableCustomTitle INTEGER NOT NULL,
                        customTitleText TEXT NOT NULL,
                        fontColorHex TEXT NOT NULL,
                        fontSize REAL NOT NULL,
                        isFontBold INTEGER NOT NULL,
                        showPageNumber INTEGER NOT NULL,
                        userXPercent REAL NOT NULL,
                        userYPercent REAL NOT NULL,
                        showPassword INTEGER NOT NULL,
                        passwordText TEXT NOT NULL,
                        passwordFontSize REAL NOT NULL,
                        passwordXPercent REAL NOT NULL,
                        passwordYPercent REAL NOT NULL,
                        showPayment INTEGER NOT NULL,
                        paymentText TEXT NOT NULL,
                        paymentFontSize REAL NOT NULL,
                        paymentXPercent REAL NOT NULL,
                        paymentYPercent REAL NOT NULL,
                        showSerial INTEGER NOT NULL,
                        serialText TEXT NOT NULL,
                        serialFontSize REAL NOT NULL,
                        serialXPercent REAL NOT NULL,
                        serialYPercent REAL NOT NULL,
                        showPrice INTEGER NOT NULL,
                        priceTagText TEXT NOT NULL,
                        priceFontSize REAL NOT NULL,
                        priceXPercent REAL NOT NULL,
                        priceYPercent REAL NOT NULL,
                        showPos INTEGER NOT NULL,
                        posText TEXT NOT NULL,
                        posFontSize REAL NOT NULL,
                        posXPercent REAL NOT NULL,
                        posYPercent REAL NOT NULL,
                        enableBarcode INTEGER NOT NULL,
                        barcodeXPercent REAL NOT NULL,
                        barcodeYPercent REAL NOT NULL,
                        enableLogo INTEGER NOT NULL,
                        logoImageUri TEXT NOT NULL,
                        logoWidthMm REAL NOT NULL,
                        logoHeightMm REAL NOT NULL,
                        logoXPercent REAL NOT NULL,
                        logoYPercent REAL NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO card_templates_new (
                        id, userId, systemType, profileName, templateName,
                        categoryChip, linkedUmProfile, linkedHotspotProfile,
                        columnsPerPage, rowsPerPage, cardsCount, usernameDigits, scaleToA4,
                        marginHorizontalMm, marginVerticalMm, showPageNote, pageNote,
                        enableBackground, bgImageUri,
                        enableBorder, borderColorHex, borderSizeMm,
                        showUsername, enableCustomTitle, customTitleText, fontColorHex, fontSize, isFontBold,
                        showPageNumber, userXPercent, userYPercent,
                        showPassword, passwordText, passwordFontSize, passwordXPercent, passwordYPercent,
                        showPayment, paymentText, paymentFontSize, paymentXPercent, paymentYPercent,
                        showSerial, serialText, serialFontSize, serialXPercent, serialYPercent,
                        showPrice, priceTagText, priceFontSize, priceXPercent, priceYPercent,
                        showPos, posText, posFontSize, posXPercent, posYPercent,
                        enableBarcode, barcodeXPercent, barcodeYPercent,
                        enableLogo, logoImageUri, logoWidthMm, logoHeightMm, logoXPercent, logoYPercent,
                        updatedAt
                    )
                    SELECT
                        id, userId, systemType, profileName, templateName,
                        'فئة 100 ريال', '', '',
                        columnsPerPage, rowsPerPage, (columnsPerPage * rowsPerPage), 10, 1,
                        0.0, 0.0, 0, '',
                        CASE WHEN bgImageUri != '' THEN 1 ELSE 0 END, bgImageUri,
                        1, '#000000', 0.3,
                        showUsername, 0, '', '#111827', 10.0, 1,
                        1, userXPercent, userYPercent,
                        0, '{password}', 9.0, 50.0, 66.0,
                        0, '{payment}', 9.0, 25.0, 84.0,
                        0, '{serial}', 9.0, 75.0, 84.0,
                        showPrice, CASE WHEN priceTagText != '' THEN priceTagText ELSE '{price}' END, 9.0, priceXPercent, priceYPercent,
                        0, '{pos}', 9.0, 22.0, 20.0,
                        0, 50.0, 78.0,
                        0, '', 10.0, 10.0, 14.0, 24.0,
                        0
                    FROM card_templates
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE card_templates")
                db.execSQL("ALTER TABLE card_templates_new RENAME TO card_templates")

                // 2. Advanced Telegram Bot config
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS advanced_telegram_bot (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        botToken TEXT NOT NULL,
                        chatId TEXT NOT NULL,
                        botUsername TEXT NOT NULL,
                        botName TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        isCloudActive INTEGER NOT NULL,
                        detectCardSharing INTEGER NOT NULL,
                        enableCardsMenu INTEGER NOT NULL,
                        enableVoucherCreation INTEGER NOT NULL,
                        enablePortControls INTEGER NOT NULL,
                        enableAutoProtection INTEGER NOT NULL,
                        installedScriptRouterId INTEGER NOT NULL,
                        lastCloudHeartbeat INTEGER NOT NULL,
                        lastDetectionAlert TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                // 3. Custom Telegram Buttons
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_telegram_buttons (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        command TEXT NOT NULL,
                        description TEXT NOT NULL,
                        actionType TEXT NOT NULL,
                        payload TEXT NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        isBuiltIn INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // 4. Card Batches & Items
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS card_batches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId TEXT NOT NULL,
                        routerId INTEGER NOT NULL,
                        routerName TEXT NOT NULL,
                        batchCode TEXT NOT NULL,
                        serverType TEXT NOT NULL,
                        profileName TEXT NOT NULL,
                        priceLabel TEXT NOT NULL,
                        charType TEXT NOT NULL,
                        codeLength INTEGER NOT NULL,
                        prefix TEXT NOT NULL,
                        excludeSimilar INTEGER NOT NULL,
                        cardsCount INTEGER NOT NULL,
                        templateId INTEGER NOT NULL,
                        templateName TEXT NOT NULL,
                        isDisabled INTEGER NOT NULL,
                        isSyncedToRouter INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS card_batch_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        batchId INTEGER NOT NULL,
                        userId TEXT NOT NULL,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL,
                        profileName TEXT NOT NULL,
                        price TEXT NOT NULL,
                        serial TEXT NOT NULL,
                        paymentNumber TEXT NOT NULL,
                        posName TEXT NOT NULL,
                        isDisabled INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN mikrotikId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN startsWhen TEXT NOT NULL DEFAULT 'first-auth'")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN rateLimitMinRx TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN rateLimitMinTx TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN rateLimitBurstRx TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN rateLimitBurstTx TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN rateLimitPriority TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN downloadLimit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN uploadLimit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN transferLimit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN uptimeLimit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN limitationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE user_manager_profiles ADD COLUMN customer TEXT NOT NULL DEFAULT ''")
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
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
