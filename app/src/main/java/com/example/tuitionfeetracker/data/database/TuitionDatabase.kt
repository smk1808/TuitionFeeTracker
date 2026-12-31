package com.example.tuitionfeetracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.tuitionfeetracker.data.dao.MonthlyFeeDao
import com.example.tuitionfeetracker.data.dao.StudentDao
import com.example.tuitionfeetracker.data.entity.MonthlyFeeEntity
import com.example.tuitionfeetracker.data.entity.StudentEntity

@Database(
    entities = [
        StudentEntity::class,
        MonthlyFeeEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TuitionDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun monthlyFeeDao(): MonthlyFeeDao

    companion object {
        const val DATABASE_NAME = "tuition_fee_tracker.db"

        @Volatile
        private var INSTANCE: TuitionDatabase? = null

        fun getInstance(context: Context): TuitionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TuitionDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
