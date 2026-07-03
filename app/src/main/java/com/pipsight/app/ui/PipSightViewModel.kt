package com.pipsight.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pipsight.app.data.Trade
import com.pipsight.app.data.TradeDirection
import com.pipsight.app.data.TradeRepository
import com.pipsight.app.data.TradingStats
import com.pipsight.app.data.toStats
import com.pipsight.app.network.EconomicCalendarRepository
import com.pipsight.app.network.EconomicEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TradeFormState(
    val symbol: String = "XAUUSD",
    val direction: TradeDirection = TradeDirection.BUY,
    val entry: String = "",
    val exit: String = "",
    val stopLoss: String = "",
    val takeProfit: String = "",
    val lotSize: String = "0.01",
    val strategy: String = "Breakout",
    val notes: String = "",
    val screenshotUri: String? = null
)

data class PipSightUiState(
    val trades: List<Trade> = emptyList(),
    val stats: TradingStats = emptyList<Trade>().toStats(),
    val events: List<EconomicEvent> = emptyList(),
    val form: TradeFormState = TradeFormState(),
    val message: String? = null,
    val loadingEvents: Boolean = false
)

class PipSightViewModel(
    private val tradeRepository: TradeRepository,
    private val calendarRepository: EconomicCalendarRepository
) : ViewModel() {
    private val form = MutableStateFlow(TradeFormState())
    private val events = MutableStateFlow<List<EconomicEvent>>(emptyList())
    private val message = MutableStateFlow<String?>(null)
    private val loadingEvents = MutableStateFlow(false)

    val uiState: StateFlow<PipSightUiState> = combine(
        tradeRepository.trades,
        form,
        events,
        message,
        loadingEvents
    ) { trades, formState, eventList, currentMessage, loading ->
        PipSightUiState(
            trades = trades,
            stats = trades.toStats(),
            events = eventList,
            form = formState,
            message = currentMessage,
            loadingEvents = loading
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PipSightUiState())

    init {
        refreshCalendar()
        seedDemoTrades()
    }

    fun updateForm(transform: (TradeFormState) -> TradeFormState) {
        form.value = transform(form.value)
        message.value = null
    }

    fun saveTrade() {
        val state = form.value
        val trade = Trade(
            symbol = state.symbol.trim().uppercase(),
            direction = state.direction,
            entry = state.entry.toDoubleOrNull() ?: return show("Entry harus angka."),
            exit = state.exit.toDoubleOrNull(),
            stopLoss = state.stopLoss.toDoubleOrNull() ?: return show("Stop loss harus angka."),
            takeProfit = state.takeProfit.toDoubleOrNull() ?: return show("Take profit harus angka."),
            lotSize = state.lotSize.toDoubleOrNull() ?: return show("Lot harus angka."),
            date = System.currentTimeMillis(),
            strategy = state.strategy.ifBlank { "Unlabeled" },
            notes = state.notes,
            screenshotUri = state.screenshotUri
        )
        viewModelScope.launch {
            tradeRepository.save(trade)
            form.value = TradeFormState()
            show("Trade tersimpan. R:R ${String.format("%.2f", trade.riskReward)}")
        }
    }

    fun deleteTrade(trade: Trade) {
        viewModelScope.launch {
            tradeRepository.delete(trade)
            show("Trade dihapus.")
        }
    }

    fun refreshCalendar() {
        viewModelScope.launch {
            loadingEvents.value = true
            events.value = calendarRepository.loadEvents()
            loadingEvents.value = false
        }
    }

    private fun seedDemoTrades() {
        viewModelScope.launch {
            if (tradeRepository.trades.first().isNotEmpty()) return@launch
            val now = System.currentTimeMillis()
            val demo = listOf(
                Trade(symbol = "XAUUSD", direction = TradeDirection.BUY, entry = 2320.0, exit = 2337.0, stopLoss = 2312.0, takeProfit = 2344.0, lotSize = 0.02, date = now - 86400000L * 3, strategy = "Liquidity Sweep", notes = "Entry setelah rejection H1.", screenshotUri = null),
                Trade(symbol = "EURUSD", direction = TradeDirection.SELL, entry = 1.0870, exit = 1.0825, stopLoss = 1.0900, takeProfit = 1.0810, lotSize = 0.05, date = now - 86400000L * 12, strategy = "News Pullback", notes = "Close manual sebelum NY close.", screenshotUri = null),
                Trade(symbol = "USOIL", direction = TradeDirection.BUY, entry = 78.4, exit = 77.9, stopLoss = 77.8, takeProfit = 80.0, lotSize = 0.01, date = now - 86400000L * 24, strategy = "Trend Continuation", notes = "Invalid setelah inventory.", screenshotUri = null)
            )
            demo.forEach { tradeRepository.save(it) }
        }
    }

    private fun show(text: String) {
        message.value = text
    }
}
