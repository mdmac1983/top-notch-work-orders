package com.topnotchlock.workorder.data.db

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [WorkOrderEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workOrderDao(): WorkOrderDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        /**
         * v1.7 and earlier shipped schema version 2. v1.8 adds the company profile id and
         * address to each History row; this keeps every existing History entry on upgrade.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE work_orders ADD COLUMN companyId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE work_orders ADD COLUMN companyAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Tests only: each Robolectric test gets its own app data, so drop the cached instance. */
        @VisibleForTesting
        fun resetForTests() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tnl_work_orders.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    // Safety net only (schema 1 from the very first builds, or a downgrade).
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
    }
}
