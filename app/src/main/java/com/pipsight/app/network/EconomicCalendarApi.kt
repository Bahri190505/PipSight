package com.pipsight.app.network

import retrofit2.http.GET

interface EconomicCalendarApi {
    @GET("calendar")
    suspend fun getEvents(): List<EconomicEvent>
}
