package com.pipsight.app.data

import android.content.Context
import com.pipsight.app.network.EconomicCalendarRepository
import com.pipsight.app.network.NetworkModule

class AppContainer(context: Context) {
    private val database = PipSightDatabase.get(context)
    val tradeRepository = TradeRepository(database.tradeDao())
    val calendarRepository = EconomicCalendarRepository()
}
