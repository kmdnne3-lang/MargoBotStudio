package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DeployedBotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MargoDatabase : RoomDatabase() {
    abstract fun deployedBotDao(): DeployedBotDao

    companion object {
        @Volatile
        private var instance: MargoDatabase? = null

        fun getInstance(context: Context): MargoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MargoDatabase::class.java,
                    "margo_bot_studio.db"
                ).build().also { instance = it }
            }
        }
    }
}
