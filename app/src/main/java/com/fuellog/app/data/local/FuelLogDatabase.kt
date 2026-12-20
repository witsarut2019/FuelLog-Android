package com.fuellog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fuellog.app.data.model.CarDocument
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.Vehicle

@Database(
    entities = [Vehicle::class, FuelEntry::class, ExpenseEntry::class, ReminderEntry::class, CarDocument::class],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FuelLogDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fuelEntryDao(): FuelEntryDao
    abstract fun expenseEntryDao(): ExpenseEntryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun carDocumentDao(): CarDocumentDao

    companion object {
        @Volatile
        private var INSTANCE: FuelLogDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `vehicleId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `dueDateMillis` INTEGER,
                        `dueOdometerKm` REAL,
                        `repeatMonths` INTEGER,
                        `repeatKm` REAL,
                        `isCompleted` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`vehicleId`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_reminders_vehicleId_isCompleted` ON `reminders` (`vehicleId`, `isCompleted`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `brand` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `modelKey` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `longitude` REAL")
                db.execSQL("ALTER TABLE `expense_entries` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `expense_entries` ADD COLUMN `longitude` REAL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `receiptPhotoPath` TEXT")
                db.execSQL("ALTER TABLE `expense_entries` ADD COLUMN `receiptPhotoPath` TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `chargeType` TEXT")
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `socStartPercent` INTEGER")
                db.execSQL("ALTER TABLE `fuel_entries` ADD COLUMN `socEndPercent` INTEGER")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `car_documents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `vehicleId` INTEGER NOT NULL,
                        `docType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `policyNumber` TEXT NOT NULL,
                        `emergencyPhone` TEXT NOT NULL,
                        `expiryDateMillis` INTEGER,
                        `photoPath` TEXT,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`vehicleId`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_car_documents_vehicleId` ON `car_documents` (`vehicleId`)")
            }
        }

        fun getInstance(context: Context): FuelLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FuelLogDatabase::class.java,
                    "fuellog.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
