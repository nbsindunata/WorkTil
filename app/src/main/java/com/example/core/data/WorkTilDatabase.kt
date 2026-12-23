package com.example.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DocumentRecord::class,
        SignatureProfile::class,
        DocumentBookmark::class,
        AiMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WorkTilDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun signatureDao(): SignatureDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun aiMessageDao(): AiMessageDao

    companion object {
        @Volatile
        private var instance: WorkTilDatabase? = null

        fun getInstance(context: Context): WorkTilDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkTilDatabase::class.java,
                    "worktil_local.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
