package com.nh.typemotion.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        ProjectAssetEntity::class,
        TimelineLayerEntity::class,
        TextLayerEntity::class,
        ImageLayerEntity::class,
        VideoLayerEntity::class,
        AudioLayerEntity::class,
        ShapeLayerEntity::class,
        KeyframeEntity::class,
        AnimationEntity::class,
        FontEntity::class,
        EffectEntity::class,
        BackgroundEntity::class,
        ExportEntity::class,
        EditingHistoryEntity::class,
        RecoveryEntity::class,
        TemplateEntity::class,
        BeatMarkerEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class TypeMotionDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun fontDao(): FontDao
    abstract fun exportDao(): ExportDao
    abstract fun recoveryDao(): RecoveryDao
    abstract fun historyDao(): HistoryDao
    abstract fun templateDao(): TemplateDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_projects_updatedAtMs ON projects(updatedAtMs)")
            }
        }

        @Volatile
        private var INSTANCE: TypeMotionDatabase? = null

        fun getInstance(context: Context): TypeMotionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TypeMotionDatabase::class.java,
                    "typemotion.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
