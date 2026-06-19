package com.example.ticnewsreader.parser

import com.example.ticnewsreader.data.BulletinEntity
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okio.BufferedSource

// Stream Parser using Moshi's JsonReader API.
// Instead of loading the entire JSON into memory (which would cause an
// OutOfMemoryError on large AI datasets), this class reads one bulletin
// at a time from the network byte stream.
// The heap footprint stays constant regardless of how large the file is,
// keeping vmpressure low and avoiding the Low Memory Killer Daemon (LMKD).
class BulletinStreamParser(
    moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
) {
    private val adapter: JsonAdapter<BulletinEntity> =
        moshi.adapter(BulletinEntity::class.java)

    suspend fun parseArray(
        source: BufferedSource,
        onItem: suspend (BulletinEntity) -> Unit
    ) {
        // beginArray() moves the cursor to the opening [ bracket of the JSON array.
        // hasNext() checks if more objects exist without loading them into memory.
        // Each bulletin is parsed, passed to onItem() for immediate database write,
        // then discarded by the Garbage Collector before the next one is read.
        JsonReader.of(source).use { reader ->
            reader.beginArray()
            while (reader.hasNext()) {
                val entity = adapter.fromJson(reader)
                if (entity != null) {
                    onItem(entity)
                }
            }
            reader.endArray()
        }
    }
}