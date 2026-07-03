package com.pipsight.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pipsight.app.data.TradeRepository
import com.pipsight.app.network.EconomicCalendarRepository

class PipSightViewModelFactory(
    private val tradeRepository: TradeRepository,
    private val calendarRepository: EconomicCalendarRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PipSightViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PipSightViewModel(tradeRepository, calendarRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
