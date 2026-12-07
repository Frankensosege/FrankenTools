package com.frankensosege.frankentools.data.strings

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StringsDao {
    @Query("SELECT * FROM app_strings WHERE language = :language")
    fun observeByLanguage(language: String): Flow<List<StringEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StringEntity>)
}