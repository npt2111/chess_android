package com.example.chess.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.chess.data.local.dao.MatchHistoryDao
import com.example.chess.data.local.entity.MatchHistoryEntity

@Database(
    entities = [MatchHistoryEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ChessDatabase : RoomDatabase() {
    abstract fun matchHistoryDao(): MatchHistoryDao

    companion object {
        private const val DATABASE_NAME = "chess_database"

        @Volatile
        private var instance: ChessDatabase? = null

        fun getInstance(context: Context): ChessDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChessDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
