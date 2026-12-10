package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        SessionEntity::class,
        WorkspaceSettingsEntity::class,
        CategoryEntity::class,
        ProjectEntity::class,
        TaskEntity::class,
        NoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RuznegarDatabase : RoomDatabase() {
    abstract fun dao(): RuznegarDao

    companion object {
        @Volatile
        private var INSTANCE: RuznegarDatabase? = null

        fun getInstance(context: Context): RuznegarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RuznegarDatabase::class.java,
                    "ruznegar.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
