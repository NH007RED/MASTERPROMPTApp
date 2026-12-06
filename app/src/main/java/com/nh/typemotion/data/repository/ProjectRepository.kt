package com.nh.typemotion.data.repository

import android.content.Context
import com.nh.typemotion.data.db.BackgroundEntity
import com.nh.typemotion.data.db.BeatMarkerEntity
import com.nh.typemotion.data.db.EditingHistoryEntity
import com.nh.typemotion.data.db.ExportEntity
import com.nh.typemotion.data.db.FontEntity
import com.nh.typemotion.data.db.ProjectEntity
import com.nh.typemotion.data.db.RecoveryEntity
import com.nh.typemotion.data.db.TimelineLayerEntity
import com.nh.typemotion.data.db.TypeMotionDatabase
import com.nh.typemotion.model.CustomFontInfo
import com.nh.typemotion.model.ExportFormat
import com.nh.typemotion.model.ExportRecord
import com.nh.typemotion.model.ExportStatus
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ProjectJsonCodec
import com.nh.typemotion.model.RecoverySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ProjectRepository(
    private val context: Context,
    private val db: TypeMotionDatabase
) {
    private val projectDir = File(context.filesDir, "projects").apply { mkdirs() }
    val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
    val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
    val mediaDir = File(context.filesDir, "media").apply { mkdirs() }

    fun observeProjects(): Flow<List<Project>> = db.projectDao().observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { ProjectJsonCodec.decode(entity.projectJson) }.getOrNull()
        }
    }

    fun observeFonts(): Flow<List<CustomFontInfo>> = db.fontDao().observeAll().map { entities ->
        builtInFonts() + entities.map {
            CustomFontInfo(
                id = it.id,
                displayName = it.displayName,
                familyName = it.familyName,
                filePath = it.filePath,
                isSystemBuiltIn = false,
                licenseNote = it.licenseNote
            )
        }
    }

    fun observeExports(): Flow<List<ExportRecord>> = db.exportDao().observeAll().map { list ->
        list.map {
            ExportRecord(
                id = it.id,
                projectId = it.projectId,
                projectName = it.projectName,
                format = runCatching { ExportFormat.valueOf(it.format) }.getOrDefault(ExportFormat.MP4_H264),
                filePath = it.filePath,
                width = it.width,
                height = it.height,
                fps = it.fps,
                durationUs = it.durationUs,
                fileSizeBytes = it.fileSizeBytes,
                hasAlpha = it.hasAlpha,
                status = runCatching { ExportStatus.valueOf(it.status) }.getOrDefault(ExportStatus.COMPLETED),
                createdAtMs = it.createdAtMs
            )
        }
    }

    fun observeRecoveries(): Flow<List<RecoverySnapshot>> = db.recoveryDao().observeAll().map { list ->
        list.map {
            RecoverySnapshot(
                id = it.id,
                projectId = it.projectId,
                projectName = it.projectName,
                reason = it.reason,
                savedAtMs = it.savedAtMs,
                projectJson = it.projectJson
            )
        }
    }

    suspend fun getProject(id: String): Project? = withContext(Dispatchers.IO) {
        db.projectDao().getById(id)?.let { entity ->
            runCatching { ProjectJsonCodec.decode(entity.projectJson) }.getOrNull()
        }
    }

    suspend fun saveProject(project: Project) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = project.copy(updatedAtMs = now)
        val json = ProjectJsonCodec.encode(updated)

        // Atomic write of project JSON backup file
        val target = File(projectDir, "${updated.id}.tmproj")
        val tmp = File(projectDir, "${updated.id}.tmproj.tmp")
        tmp.writeText(json)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }

        val entity = ProjectEntity(
            id = updated.id,
            name = updated.name,
            aspectRatio = updated.aspectRatio.name,
            fps = updated.fps,
            durationUs = updated.durationUs,
            version = updated.version,
            projectJson = json,
            createdAtMs = updated.createdAtMs,
            updatedAtMs = now
        )
        val bgEntity = BackgroundEntity(
            projectId = updated.id,
            type = updated.background.type.name,
            solidColor = updated.background.solidColor,
            gradientStartColor = updated.background.gradientStartColor,
            gradientEndColor = updated.background.gradientEndColor,
            gradientAngleDeg = updated.background.gradientAngleDeg,
            mediaPath = updated.background.mediaPath
        )
        val layerEntities = updated.layers.map { l ->
            TimelineLayerEntity(
                id = l.id,
                projectId = updated.id,
                name = l.name,
                type = l.type.name,
                startTimeUs = l.startTimeUs,
                endTimeUs = l.endTimeUs,
                zIndex = l.zIndex,
                isVisible = l.isVisible,
                isLocked = l.isLocked,
                isMuted = l.isMuted,
                groupId = l.groupId,
                posX = l.posX,
                posY = l.posY,
                scaleX = l.scaleX,
                scaleY = l.scaleY,
                rotationDeg = l.rotationDeg,
                opacity = l.opacity,
                blendMode = l.blendMode.name
            )
        }
        val beatEntities = updated.beatMarkers.map { b ->
            BeatMarkerEntity(
                id = b.id,
                projectId = updated.id,
                timeUs = b.timeUs,
                label = b.label
            )
        }
        db.projectDao().saveFullProjectGraph(entity, bgEntity, layerEntities, beatEntities)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        db.projectDao().deleteById(projectId)
        db.recoveryDao().deleteForProject(projectId)
        File(projectDir, "$projectId.tmproj").delete()
    }

    suspend fun duplicateProject(projectId: String): Project? = withContext(Dispatchers.IO) {
        val orig = getProject(projectId) ?: return@withContext null
        val copy = orig.copy(
            id = UUID.randomUUID().toString(),
            name = "${orig.name} (Copy)",
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        saveProject(copy)
        copy
    }

    suspend fun saveRecoverySnapshot(project: Project, reason: String) = withContext(Dispatchers.IO) {
        val json = ProjectJsonCodec.encode(project)
        val snap = RecoveryEntity(
            id = "rec_${project.id}",
            projectId = project.id,
            projectName = project.name,
            reason = reason,
            savedAtMs = System.currentTimeMillis(),
            projectJson = json
        )
        db.recoveryDao().upsert(snap)
    }

    suspend fun discardRecovery(id: String) = withContext(Dispatchers.IO) {
        db.recoveryDao().deleteById(id)
    }

    suspend fun recordHistory(projectId: String, actionLabel: String, snapshotJson: String) =
        withContext(Dispatchers.IO) {
            db.historyDao().insert(
                EditingHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    actionLabel = actionLabel,
                    snapshotJson = snapshotJson,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }

    suspend fun saveFont(font: CustomFontInfo) = withContext(Dispatchers.IO) {
        db.fontDao().upsert(
            FontEntity(
                id = font.id,
                displayName = font.displayName,
                familyName = font.familyName,
                filePath = font.filePath.orEmpty(),
                licenseNote = font.licenseNote,
                importedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun renameFont(id: String, newName: String) = withContext(Dispatchers.IO) {
        db.fontDao().rename(id, newName)
    }

    suspend fun deleteFont(font: CustomFontInfo) = withContext(Dispatchers.IO) {
        db.fontDao().deleteById(font.id)
        font.filePath?.let { File(it).delete() }
    }

    suspend fun saveExportRecord(record: ExportRecord) = withContext(Dispatchers.IO) {
        db.exportDao().upsert(
            ExportEntity(
                id = record.id,
                projectId = record.projectId,
                projectName = record.projectName,
                format = record.format.name,
                filePath = record.filePath,
                width = record.width,
                height = record.height,
                fps = record.fps,
                durationUs = record.durationUs,
                fileSizeBytes = record.fileSizeBytes,
                hasAlpha = record.hasAlpha,
                status = record.status.name,
                createdAtMs = record.createdAtMs
            )
        )
    }

    suspend fun deleteExportRecord(record: ExportRecord) = withContext(Dispatchers.IO) {
        db.exportDao().deleteById(record.id)
        File(record.filePath).delete()
    }

    fun calculateStorageBreakdown(): StorageStats {
        val projectsBytes = projectDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val exportsBytes = exportsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val fontsBytes = fontsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val mediaBytes = mediaDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val cacheBytes = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return StorageStats(projectsBytes, exportsBytes, fontsBytes, mediaBytes, cacheBytes)
    }

    fun clearCache() {
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    fun builtInFonts(): List<CustomFontInfo> = listOf(
        CustomFontInfo("sans_bold", "Sans Bold", "sans-serif", null, true, "Android System Roboto (Apache 2.0)"),
        CustomFontInfo("sans_condensed", "Sans Condensed", "sans-serif-condensed", null, true, "Android System Roboto Condensed (Apache 2.0)"),
        CustomFontInfo("serif_classic", "Serif Classic", "serif", null, true, "Android System Noto Serif (OFL 1.1)"),
        CustomFontInfo("mono_tech", "Mono Tech", "monospace", null, true, "Android System Droid Sans Mono (Apache 2.0)"),
        CustomFontInfo("sans_light", "Sans Light", "sans-serif-light", null, true, "Android System Roboto Light (Apache 2.0)"),
        CustomFontInfo("sans_black", "Sans Black", "sans-serif-black", null, true, "Android System Roboto Black (Apache 2.0)")
    )
}

data class StorageStats(
    val projectsBytes: Long,
    val exportsBytes: Long,
    val fontsBytes: Long,
    val mediaBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long get() = projectsBytes + exportsBytes + fontsBytes + mediaBytes + cacheBytes
}
