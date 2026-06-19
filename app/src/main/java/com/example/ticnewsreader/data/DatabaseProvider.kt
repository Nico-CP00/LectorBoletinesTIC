package com.example.ticnewsreader.data

import android.content.Context
import androidx.room.Room
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

// Singleton that holds one database instance for the entire app lifecycle.
// Using SQLCipher's SupportFactory encrypts the SQLite file on disk,
// so even if the device is rooted, the bulletin data cannot be read raw.
object DatabaseProvider {

    @Volatile
    private var instance: BulletinDatabase? = null

    fun getDatabase(context: Context): BulletinDatabase {
        return instance ?: synchronized(this) {
            val passphrase = SQLiteDatabase.getBytes(
                SecureStorage.getOrCreateDatabasePassphrase(context)
                    .map { it.toChar() }
                    .toCharArray()
            )
            val factory = SupportFactory(passphrase)

            Room.databaseBuilder(
                context.applicationContext,
                BulletinDatabase::class.java,
                "bulletins.db"
            )
                .openHelperFactory(factory)
                .build()
                .also { instance = it }
        }
    }
}