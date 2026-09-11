package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [PresetEntity::class, ScoreEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun presetDao(): PresetDao
    abstract fun scoreDao(): ScoreDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "textureplay_database"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).presetDao()
                                dao.insertPreset(
                                    PresetEntity(
                                        name = "Standard Arcade",
                                        gravity = 1.0f,
                                        playerSpeed = 1.0f,
                                        jumpForce = 1.0f,
                                        bounceFactor = 0.6f,
                                        lives = 3,
                                        obstacleDensity = 1.0f,
                                        zenMode = false,
                                        edgeSensitivity = 0.5f,
                                        isDefault = true
                                    )
                                )
                                dao.insertPreset(
                                    PresetEntity(
                                        name = "Gravité Lunaire",
                                        gravity = 0.4f,
                                        playerSpeed = 0.8f,
                                        jumpForce = 1.3f,
                                        bounceFactor = 0.9f,
                                        lives = 5,
                                        obstacleDensity = 0.7f,
                                        zenMode = false,
                                        edgeSensitivity = 0.4f,
                                        isDefault = true
                                    )
                                )
                                dao.insertPreset(
                                    PresetEntity(
                                        name = "Hyper Vitesse",
                                        gravity = 1.4f,
                                        playerSpeed = 1.7f,
                                        jumpForce = 1.4f,
                                        bounceFactor = 0.8f,
                                        lives = 2,
                                        obstacleDensity = 1.4f,
                                        zenMode = false,
                                        edgeSensitivity = 0.6f,
                                        isDefault = true
                                    )
                                )
                                dao.insertPreset(
                                    PresetEntity(
                                        name = "Exploration Zen",
                                        gravity = 0.8f,
                                        playerSpeed = 1.0f,
                                        jumpForce = 1.1f,
                                        bounceFactor = 0.5f,
                                        lives = 99,
                                        obstacleDensity = 0.5f,
                                        zenMode = true,
                                        edgeSensitivity = 0.5f,
                                        isDefault = true
                                    )
                                )
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
