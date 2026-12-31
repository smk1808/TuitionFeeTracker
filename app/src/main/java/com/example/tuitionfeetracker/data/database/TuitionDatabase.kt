package com.example.tuitionfeetracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.tuitionfeetracker.data.dao.MonthlyFeeDao
import com.example.tuitionfeetracker.data.dao.StudentDao
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity

@Database(
    entities = [
        StudentEntity::class,
        MonthlyFeeEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TuitionDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun monthlyFeeDao(): MonthlyFeeDao

    companion object {
        const val DATABASE_NAME = "tuition_fee_tracker.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE students ADD COLUMN board TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_students_classGrade ON students(classGrade)"
                )
            }
        }

        @Volatile
        private var INSTANCE: TuitionDatabase? = null

        fun getInstance(context: Context): TuitionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TuitionDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
