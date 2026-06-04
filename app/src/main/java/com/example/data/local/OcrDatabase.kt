package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.OcrJob
import com.example.data.model.OcrPage

@Database(entities = [OcrJob::class, OcrPage::class], version = 1, exportSchema = false)
abstract class OcrDatabase : RoomDatabase() {
    abstract fun ocrDao(): OcrDao

    companion object {
        @Volatile
        private var INSTANCE: OcrDatabase? = null

        fun getDatabase(context: Context): OcrDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    OcrDatabase::class.java,
                    "arabic_ocr_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
