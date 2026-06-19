package com.example.ticnewsreader.network

import com.example.ticnewsreader.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.util.concurrent.TimeUnit

// OkHttp client configured for large payload downloads.
// The 60s connect timeout prevents the worker from hanging indefinitely
// if the server is unreachable, allowing WorkManager to retry cleanly.
class BulletinApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    fun downloadBulletins(): ResponseBody {
        val request = Request.Builder()
            .url(BuildConfig.NEWS_ENDPOINT)
            .build()

        val response = client.newCall(request).execute()

        if (!response.isSuccessful) {
            throw Exception("Unexpected server response: ${response.code}")
        }

        return response.body ?: throw Exception("Empty response body from server")
    }
}