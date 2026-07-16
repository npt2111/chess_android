package com.example.chess.di

import android.content.Context
import com.example.chess.data.local.ChessDatabase
import com.example.chess.data.repository.MatchHistoryRepository
import com.example.chess.data.repository.MatchHistoryRepositoryImpl

object DatabaseModule {
    fun provideMatchHistoryRepository(context: Context): MatchHistoryRepository =
        MatchHistoryRepositoryImpl(
            ChessDatabase.getInstance(context).matchHistoryDao()
        )
}
