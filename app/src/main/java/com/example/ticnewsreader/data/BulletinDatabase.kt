package com.example.ticnewsreader.data

import androidx.room.Database
import androidx.room.RoomDatabase

// version = 1 means this is the first schema. If we add columns later,
// we increment this number and provide a Migration object so Room
// knows how to upgrade existing user databases without data loss.
@Database(entities = [BulletinEntity::class], version = 1, exportSchema = false)
abstract class BulletinDatabase : RoomDatabase() {
    abstract fun bulletinDao(): BulletinDao
}