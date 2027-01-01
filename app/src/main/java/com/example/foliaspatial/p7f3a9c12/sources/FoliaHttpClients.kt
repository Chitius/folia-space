package com.example.foliaspatial.p7f3a9c12.sources

import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

/**
 * Shared OkHttp dispatcher and connection pool for standalone source clients,
 * cover/preview fetchers, and lyric providers so per-request calls never leak
 * thread pools or sockets.
 */
object FoliaHttpClients {
    private val sharedDispatcher: Dispatcher = Dispatcher().apply {
        maxRequests = 48
        maxRequestsPerHost = 12
    }

    private val sharedConnectionPool: ConnectionPool = ConnectionPool(
        maxIdleConnections = 16,
        keepAliveDuration = 5L,
        timeUnit = TimeUnit.MINUTES,
    )

    val shared: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(sharedDispatcher)
        .connectionPool(sharedConnectionPool)
        .connectTimeout(6L, TimeUnit.SECONDS)
        .readTimeout(10L, TimeUnit.SECONDS)
        .writeTimeout(10L, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun newClient(
        connectTimeoutSec: Long = 6L,
        readTimeoutSec: Long = 10L,
        writeTimeoutSec: Long = 10L,
        callTimeoutSec: Long? = null,
        followRedirects: Boolean = true,
        followSslRedirects: Boolean = followRedirects,
        configure: (OkHttpClient.Builder.() -> Unit)? = null,
    ): OkHttpClient = shared.newBuilder()
        .connectTimeout(connectTimeoutSec.coerceAtLeast(1L), TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec.coerceAtLeast(1L), TimeUnit.SECONDS)
        .writeTimeout(writeTimeoutSec.coerceAtLeast(1L), TimeUnit.SECONDS)
        .apply {
            if (callTimeoutSec != null && callTimeoutSec > 0L) {
                callTimeout(callTimeoutSec, TimeUnit.SECONDS)
            }
        }
        .followRedirects(followRedirects)
        .followSslRedirects(followSslRedirects)
        .apply { configure?.invoke(this) }
        .build()
}
