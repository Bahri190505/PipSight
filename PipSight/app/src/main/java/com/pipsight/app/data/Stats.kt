package com.pipsight.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TradingStats(
    val totalTrades: Int,
    val winRate: Float,
    val averageRiskReward: Double,
    val openTrades: Int,
    val monthlyPerformance: List<MonthlyPerformance>
)

data class MonthlyPerformance(val month: String, val points: Double)

fun List<Trade>.toStats(): TradingStats {
    val closed = filter { it.result != TradeResult.OPEN }
    val wins = closed.count { it.result == TradeResult.WIN }
    val monthFormatter = SimpleDateFormat("MMM", Locale.getDefault())

    return TradingStats(
        totalTrades = size,
        winRate = if (closed.isEmpty()) 0f else wins.toFloat() / closed.size,
        averageRiskReward = if (isEmpty()) 0.0 else map { it.riskReward }.average(),
        openTrades = count { it.result == TradeResult.OPEN },
        monthlyPerformance = closed
            .groupBy { monthFormatter.format(Date(it.date)) }
            .map { (month, trades) -> MonthlyPerformance(month, trades.sumOf { it.profitPoints }) }
    )
}
