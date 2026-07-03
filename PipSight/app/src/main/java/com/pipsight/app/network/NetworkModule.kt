package com.pipsight.app.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object NetworkModule {
    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        .build()

    val calendarApi: EconomicCalendarApi = Retrofit.Builder()
        // Ganti URL ini dengan endpoint ForexFactory/penyedia kalender ekonomi yang kamu pakai.
        .baseUrl("https://example.com/api/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(EconomicCalendarApi::class.java)
}
