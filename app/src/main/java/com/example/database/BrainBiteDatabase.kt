package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [ReviewerEntity::class, QuizAttemptEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(StudyTypeConverters::class)
abstract class BrainBiteDatabase : RoomDatabase() {
    abstract fun reviewerDao(): ReviewerDao
    abstract fun quizAttemptDao(): QuizAttemptDao

    companion object {
        @Volatile
        private var INSTANCE: BrainBiteDatabase? = null

        fun getInstance(context: Context): BrainBiteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrainBiteDatabase::class.java,
                    "brainbite_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
