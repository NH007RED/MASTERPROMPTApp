package com.nh.typemotion.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackground(bg: BackgroundEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLayers(layers: List<TimelineLayerEntity>)

    @Query("DELETE FROM timeline_layers WHERE projectId = :projectId")
    suspend fun deleteLayersForProject(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeatMarkers(markers: List<BeatMarkerEntity>)

    @Query("DELETE FROM beat_markers WHERE projectId = :projectId")
    suspend fun deleteBeatMarkersForProject(projectId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: ProjectAssetEntity)

    @Query("SELECT * FROM project_assets WHERE projectId = :projectId")
    suspend fun getAssetsForProject(projectId: String): List<ProjectAssetEntity>

    @Transaction
    suspend fun saveFullProjectGraph(
        project: ProjectEntity,
        background: BackgroundEntity,
        layers: List<TimelineLayerEntity>,
        beatMarkers: List<BeatMarkerEntity>
    ) {
        upsert(project)
        insertBackground(background)
        deleteLayersForProject(project.id)
        if (layers.isNotEmpty()) insertLayers(layers)
        deleteBeatMarkersForProject(project.id)
        if (beatMarkers.isNotEmpty()) insertBeatMarkers(beatMarkers)
    }
}

@Dao
interface FontDao {
    @Query("SELECT * FROM fonts ORDER BY importedAtMs DESC")
    fun observeAll(): Flow<List<FontEntity>>

    @Query("SELECT * FROM fonts WHERE id = :id")
    suspend fun getById(id: String): FontEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(font: FontEntity)

    @Query("UPDATE fonts SET displayName = :newName WHERE id = :id")
    suspend fun rename(id: String, newName: String)

    @Query("DELETE FROM fonts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExportDao {
    @Query("SELECT * FROM exports ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ExportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(export: ExportEntity)

    @Query("DELETE FROM exports WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM exports")
    suspend fun clearAll()
}

@Dao
interface RecoveryDao {
    @Query("SELECT * FROM recovery_snapshots ORDER BY savedAtMs DESC")
    fun observeAll(): Flow<List<RecoveryEntity>>

    @Query("SELECT * FROM recovery_snapshots WHERE projectId = :projectId ORDER BY savedAtMs DESC LIMIT 1")
    suspend fun getLatestForProject(projectId: String): RecoveryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: RecoveryEntity)

    @Query("DELETE FROM recovery_snapshots WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM recovery_snapshots WHERE projectId = :projectId")
    suspend fun deleteForProject(projectId: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM editing_history WHERE projectId = :projectId ORDER BY timestampMs DESC LIMIT 50")
    suspend fun getRecent(projectId: String): List<EditingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: EditingHistoryEntity)

    @Query("DELETE FROM editing_history WHERE projectId = :projectId")
    suspend fun clearForProject(projectId: String)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates")
    suspend fun getAll(): List<TemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<TemplateEntity>)
}
