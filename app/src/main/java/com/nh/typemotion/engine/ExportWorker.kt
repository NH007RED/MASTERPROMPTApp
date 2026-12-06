package com.nh.typemotion.engine

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.nh.typemotion.data.db.TypeMotionDatabase
import com.nh.typemotion.data.repository.ProjectRepository
import com.nh.typemotion.model.ExportConfig
import com.nh.typemotion.model.ExportFormat
import com.nh.typemotion.model.ExportResolution
import com.nh.typemotion.model.ProjectJsonCodec

class ExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val projectId = inputData.getString(KEY_PROJECT_ID) ?: return Result.failure()
        val formatName = inputData.getString(KEY_FORMAT) ?: ExportFormat.MP4_H264.name
        val resName = inputData.getString(KEY_RESOLUTION) ?: ExportResolution.RES_720P.name
        val fps = inputData.getInt(KEY_FPS, 30)
        val bitrate = inputData.getInt(KEY_BITRATE, 8)
        val transparent = inputData.getBoolean(KEY_TRANSPARENT, false)
        val includeAudio = inputData.getBoolean(KEY_INCLUDE_AUDIO, true)

        val db = TypeMotionDatabase.getInstance(applicationContext)
        val repo = ProjectRepository(applicationContext, db)
        val project = repo.getProject(projectId) ?: return Result.failure()

        val fontManager = FontManager(applicationContext)
        val compositor = FrameCompositor(fontManager)
        val exportEngine = ExportEngine(applicationContext, compositor, fontManager)

        val config = ExportConfig(
            format = runCatching { ExportFormat.valueOf(formatName) }.getOrDefault(ExportFormat.MP4_H264),
            resolution = runCatching { ExportResolution.valueOf(resName) }.getOrDefault(ExportResolution.RES_720P),
            aspectRatio = project.aspectRatio,
            fps = fps,
            bitrateMbps = bitrate,
            includeAudio = includeAudio,
            transparentBackground = transparent
        )

        repo.saveRecoverySnapshot(project, "Export in progress (${config.format.displayName})")

        val res = exportEngine.exportProject(
            project = project,
            config = config,
            isCancelled = { isStopped },
            onProgress = { prog ->
                setProgressAsync(
                    workDataOf(
                        KEY_PROGRESS to prog.fraction,
                        KEY_STAGE to prog.stage
                    )
                )
            }
        )

        return res.fold(
            onSuccess = { record ->
                repo.saveExportRecord(record)
                repo.discardRecovery("rec_${project.id}")
                Result.success(
                    workDataOf(
                        KEY_OUTPUT_PATH to record.filePath,
                        KEY_RECORD_ID to record.id
                    )
                )
            },
            onFailure = { err ->
                repo.saveRecoverySnapshot(project, "Interrupted export: ${err.message ?: "Unknown error"}")
                Result.failure(workDataOf(KEY_ERROR to (err.message ?: "Export failed")))
            }
        )
    }

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_FORMAT = "format"
        const val KEY_RESOLUTION = "resolution"
        const val KEY_FPS = "fps"
        const val KEY_BITRATE = "bitrate"
        const val KEY_TRANSPARENT = "transparent"
        const val KEY_INCLUDE_AUDIO = "include_audio"
        const val KEY_PROGRESS = "progress"
        const val KEY_STAGE = "stage"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_RECORD_ID = "record_id"
        const val KEY_ERROR = "error"
    }
}
