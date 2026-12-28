package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MantraDao {
    @Query("SELECT * FROM mantras ORDER BY isFavorite DESC, isCustom DESC, id ASC")
    fun observeAllMantras(): Flow<List<MantraEntity>>

    @Query("SELECT * FROM mantras WHERE id = :id LIMIT 1")
    fun observeMantraById(id: Long): Flow<MantraEntity?>

    @Query("SELECT * FROM mantras WHERE id = :id LIMIT 1")
    suspend fun getMantraById(id: Long): MantraEntity?

    @Query("SELECT * FROM mantras ORDER BY id ASC LIMIT 1")
    suspend fun getFirstMantra(): MantraEntity?

    @Query("SELECT COUNT(*) FROM mantras")
    suspend fun getMantraCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mantra: MantraEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(mantras: List<MantraEntity>)

    @Update
    suspend fun update(mantra: MantraEntity)

    @Query("UPDATE mantras SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM mantras WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: Long)
}

@Dao
interface ChantSessionDao {
    @Query("SELECT * FROM chant_sessions ORDER BY completedAtMillis DESC")
    fun observeAllSessions(): Flow<List<ChantSessionEntity>>

    @Query("SELECT COALESCE(SUM(malasCompleted), 0) FROM chant_sessions WHERE dateKey = :dateKey")
    fun observeMalasForDate(dateKey: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ChantSessionEntity): Long

    @Query("DELETE FROM chant_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
