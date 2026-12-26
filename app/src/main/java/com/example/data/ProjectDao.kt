package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM saved_projects ORDER BY updatedAt DESC")
    fun getAllProjects(): Flow<List<SavedProjectEntity>>

    @Query("SELECT COUNT(*) FROM saved_projects")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: SavedProjectEntity): Long

    @Update
    suspend fun updateProject(project: SavedProjectEntity)

    @Query("SELECT * FROM saved_projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsSnapshot(): List<SavedProjectEntity>

    @Query("SELECT * FROM saved_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): SavedProjectEntity?

    @Query("UPDATE saved_projects SET analysisSummary = :summary WHERE id = :id")
    suspend fun updateAnalysisSummary(id: Long, summary: String)

    @Query("DELETE FROM saved_projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)
}
