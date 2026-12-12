package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeployedBotDao {
    @Query("SELECT * FROM deployed_bots ORDER BY lastDeployedAt DESC")
    fun observeAll(): Flow<List<DeployedBotEntity>>

    @Query("SELECT * FROM deployed_bots WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DeployedBotEntity?

    @Query("SELECT * FROM deployed_bots WHERE workerName = :workerName LIMIT 1")
    suspend fun getByWorkerName(workerName: String): DeployedBotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bot: DeployedBotEntity)

    @Query("DELETE FROM deployed_bots WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM deployed_bots WHERE workerName = :workerName")
    suspend fun deleteByWorkerName(workerName: String)
}
