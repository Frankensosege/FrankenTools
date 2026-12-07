package com.frankensosege.frankentools.data.strings

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [StringEntity::class], version = 1, exportSchema = true)
abstract class StringsDatabase : RoomDatabase() {
    abstract fun stringsDao(): StringsDao

    companion object {
        private const val DATABASE_NAME = "strings.db"

        @Volatile
        private var instance: StringsDatabase? = null

        fun getInstance(context: Context): StringsDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StringsDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}