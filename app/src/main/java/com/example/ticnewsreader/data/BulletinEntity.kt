package com.example.ticnewsreader.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

// Data class representing a single AI news bulletin stored in the local Room database.
// @JsonClass tells Moshi to generate a type-safe adapter at compile time via KSP,
// avoiding reflection overhead on the main thread.
@JsonClass(generateAdapter = true)
@Entity(tableName = "bulletins")
data class BulletinEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val summary: String,
    val url: String,
    val publishedAt: String
)