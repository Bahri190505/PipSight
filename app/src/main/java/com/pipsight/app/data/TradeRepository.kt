package com.pipsight.app.data

import kotlinx.coroutines.flow.Flow

class TradeRepository(private val dao: TradeDao) {
    val trades: Flow<List<Trade>> = dao.observeTrades()

    suspend fun save(trade: Trade) = dao.insert(trade)
    suspend fun delete(trade: Trade) = dao.delete(trade)
}
