package io.github.slopcommunistcooperative.meowmos.ui.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.slopcommunistcooperative.meowmos.data.module.AndroidHttpClientFactory
import okhttp3.OkHttpClient

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HttpClientEntryPoint {
    fun httpClientFactory(): AndroidHttpClientFactory
}

fun Context.currentAccountHttpClient(): OkHttpClient {
    val entryPoint = EntryPointAccessors.fromApplication(applicationContext, HttpClientEntryPoint::class.java)
    return entryPoint.httpClientFactory().activeOkHttpClient
}

@Composable
fun currentAccountHttpClient(): OkHttpClient {
    return LocalContext.current.currentAccountHttpClient()
}
