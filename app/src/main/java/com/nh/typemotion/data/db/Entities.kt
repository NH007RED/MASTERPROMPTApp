package com.nh.typemotion.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val aspectRatio: String,
    val fps: Int,
    val durationUs: Long,
    val version: Int,
    val projectJson: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Entity(
    tableName = "project_assets",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ProjectAssetEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val assetType: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAtMs: Long
)

@Entity(
    tableName = "timeline_layers",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("zIndex")]
)
data class TimelineLayerEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val type: String,
    val startTimeUs: Long,
    val endTimeUs: Long,
    val zIndex: Int,
    val isVisible: Boolean,
    val isLocked: Boolean,
    val isMuted: Boolean,
    val groupId: String?,
    val posX: Float,
    val posY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val blendMode: String
)

@Entity(
    tableName = "text_layers",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class TextLayerEntity(
    @PrimaryKey val layerId: String,
    val text: String,
    val fontId: String,
    val fontFamilyName: String,
    val fontFilePath: String?,
    val fontSizeSp: Float,
    val fontWeight: Int,
    val isBold: Boolean,
    val isItalic: Boolean,
    val isUnderline: Boolean,
    val letterSpacingEm: Float,
    val wordSpacingPx: Float,
    val lineSpacingMultiplier: Float,
    val alignment: String,
    val fillColor: Long,
    val strokeColor: Long,
    val strokeWidthPx: Float,
    val shadowRadius: Float,
    val glowRadius: Float,
    val isThreeDEnabled: Boolean,
    val threeDDepth: Float
)

@Entity(
    tableName = "image_layers",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class ImageLayerEntity(
    @PrimaryKey val layerId: String,
    val filePath: String,
    val cornerRadiusPx: Float
)

@Entity(
    tableName = "video_layers",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class VideoLayerEntity(
    @PrimaryKey val layerId: String,
    val filePath: String,
    val trimStartUs: Long,
    val trimEndUs: Long,
    val volume: Float
)

@Entity(
    tableName = "audio_layers",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class AudioLayerEntity(
    @PrimaryKey val layerId: String,
    val filePath: String,
    val title: String,
    val trimStartUs: Long,
    val trimEndUs: Long,
    val volume: Float,
    val fadeInUs: Long,
    val fadeOutUs: Long
)

@Entity(
    tableName = "shape_layers",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class ShapeLayerEntity(
    @PrimaryKey val layerId: String,
    val shapeType: String,
    val widthFraction: Float,
    val heightFraction: Float,
    val fillColor: Long,
    val strokeColor: Long,
    val strokeWidthPx: Float,
    val cornerRadiusPx: Float
)

@Entity(
    tableName = "keyframes",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId"), Index("timeUs")]
)
data class KeyframeEntity(
    @PrimaryKey val id: String,
    val layerId: String,
    val timeUs: Long,
    val property: String,
    val value: Float,
    val interpolation: String
)

@Entity(
    tableName = "animations",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class AnimationEntity(
    @PrimaryKey val id: String,
    val layerId: String,
    val preset: String,
    val isInAnimation: Boolean,
    val startTimeUs: Long,
    val durationUs: Long,
    val delayUs: Long,
    val easing: String,
    val speed: Float,
    val reverse: Boolean,
    val loopCount: Int
)

@Entity(tableName = "fonts")
data class FontEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val familyName: String,
    val filePath: String,
    val licenseNote: String,
    val importedAtMs: Long
)

@Entity(
    tableName = "effects",
    foreignKeys = [
        ForeignKey(
            entity = TimelineLayerEntity::class,
            parentColumns = ["id"],
            childColumns = ["layerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("layerId")]
)
data class EffectEntity(
    @PrimaryKey val layerId: String,
    val blurRadius: Float,
    val glowStrength: Float,
    val glitchIntensity: Float,
    val noiseAmount: Float,
    val lightStreaks: Float,
    val vignetteStrength: Float,
    val particleType: String,
    val particleDensity: Float
)

@Entity(
    tableName = "backgrounds",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class BackgroundEntity(
    @PrimaryKey val projectId: String,
    val type: String,
    val solidColor: Long,
    val gradientStartColor: Long,
    val gradientEndColor: Long,
    val gradientAngleDeg: Float,
    val mediaPath: String?
)

@Entity(tableName = "exports", indices = [Index("projectId"), Index("createdAtMs")])
data class ExportEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val format: String,
    val filePath: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val durationUs: Long,
    val fileSizeBytes: Long,
    val hasAlpha: Boolean,
    val status: String,
    val createdAtMs: Long
)

@Entity(tableName = "editing_history", indices = [Index("projectId"), Index("timestampMs")])
data class EditingHistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val actionLabel: String,
    val snapshotJson: String,
    val timestampMs: Long
)

@Entity(tableName = "recovery_snapshots", indices = [Index("projectId"), Index("savedAtMs")])
data class RecoveryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val projectName: String,
    val reason: String,
    val savedAtMs: Long,
    val projectJson: String
)

@Entity(tableName = "templates", indices = [Index("category")])
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String,
    val projectJson: String
)

@Entity(
    tableName = "beat_markers",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId"), Index("timeUs")]
)
data class BeatMarkerEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val timeUs: Long,
    val label: String
)
