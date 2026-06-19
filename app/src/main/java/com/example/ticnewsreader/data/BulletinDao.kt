package com.example.ticnewsreader.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface BulletinDao {

    // Upsert = Insert or Update. If the bulletin already exists (same id),
    // Room replaces it instead of throwing a conflict exception.
    @Upsert
    suspend fun upsert(bulletin: BulletinEntity)

    @Query("SELECT * FROM bulletins ORDER BY publishedAt DESC")
    suspend fun getAll(): List<BulletinEntity>
}