package com.pipsight.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.abs

@Entity(tableName = "trades")
data class Trade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val direction: TradeDirection,
    val entry: Double,
    val exit: Double?,
    val stopLoss: Double,
    val takeProfit: Double,
    val lotSize: Double,
    val date: Long,
    val strategy: String,
    val notes: String,
    val screenshotUri: String?
) {
    val riskReward: Double
        get() {
            val risk = abs(entry - stopLoss)
            val reward = abs(takeProfit - entry)
            return if (risk == 0.0) 0.0 else reward / risk
        }

    val result: TradeResult
        get() {
            val actualExit = exit ?: return TradeResult.OPEN
            val profit = when (direction) {
                TradeDirection.BUY -> actualExit - entry
                TradeDirection.SELL -> entry - actualExit
            }
            return when {
                profit > 0 -> TradeResult.WIN
                profit < 0 -> TradeResult.LOSS
                else -> TradeResult.BREAK_EVEN
            }
        }

    val profitPoints: Double
        get() {
            val actualExit = exit ?: return 0.0
            return when (direction) {
                TradeDirection.BUY -> actualExit - entry
                TradeDirection.SELL -> entry - actualExit
            }
        }
}

enum class TradeDirection { BUY, SELL }
enum class TradeResult { WIN, LOSS, BREAK_EVEN, OPEN }
