package com.usj.petcare.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.usj.petcare.data.local.dao.CareLogDao
import com.usj.petcare.data.local.dao.CareTaskDao
import com.usj.petcare.data.local.dao.PetDao
import com.usj.petcare.data.local.entity.CareLogEntity
import com.usj.petcare.data.local.entity.CareTaskEntity
import com.usj.petcare.data.local.entity.PetEntity

@Database(
    entities = [PetEntity::class, CareTaskEntity::class, CareLogEntity::class],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun petDao(): PetDao
    abstract fun careTaskDao(): CareTaskDao
    abstract fun careLogDao(): CareLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `care_tasks` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`petId` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`repeatInterval` INTEGER NOT NULL, " +
                        "`repeatUnit` TEXT NOT NULL, " +
                        "`startDateEpochDay` INTEGER NOT NULL, " +
                        "`nextDueEpochDay` INTEGER NOT NULL, " +
                        "`notes` TEXT NOT NULL, " +
                        "FOREIGN KEY(`petId`) REFERENCES `pets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_tasks_petId` ON `care_tasks` (`petId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `care_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`taskId` INTEGER, " +
                        "`petId` INTEGER NOT NULL, " +
                        "`taskTitle` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`dueEpochDay` INTEGER NOT NULL, " +
                        "`completedAtMillis` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`petId`) REFERENCES `pets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`taskId`) REFERENCES `care_tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_care_logs_petId` ON `care_logs` (`petId`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_care_logs_taskId_dueEpochDay` " +
                        "ON `care_logs` (`taskId`, `dueEpochDay`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `care_tasks` ADD COLUMN `reminderMinuteOfDay` INTEGER")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pet_care.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
