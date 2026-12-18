package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChannelProfileEntity::class,
        IdeaEntity::class,
        VideoProjectEntity::class,
        ResearchBriefEntity::class,
        CreativeBriefEntity::class,
        ScriptRevisionEntity::class,
        StoryboardSceneEntity::class,
        ProductionTaskEntity::class,
        PublishingPackageEntity::class,
        RepurposedItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CreatorForgeDatabase : RoomDatabase() {
    abstract fun channelProfileDao(): ChannelProfileDao
    abstract fun ideaDao(): IdeaDao
    abstract fun projectDao(): ProjectDao
    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        @Volatile
        private var INSTANCE: CreatorForgeDatabase? = null

        fun getInstance(context: Context): CreatorForgeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CreatorForgeDatabase::class.java,
                    "creatorforge.db"
                ).build().also { INSTANCE = it }
            }
    }
}
