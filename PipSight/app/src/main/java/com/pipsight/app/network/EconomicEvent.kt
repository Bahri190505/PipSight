package com.pipsight.app.network

data class EconomicEvent(
    val title: String,
    val currency: String,
    val impact: String,
    val time: String,
    val forecast: String?,
    val previous: String?,
    val actual: String? = null,
    val date: String = "Hari ini",
    val status: String = "Released",
    val groupLabel: String = "TERBARU",
    val countryCode: String = currency,
    val source: String = "Official",
    val sourceUrl: String = "",
    val tradingNote: String = "Perhatikan volatilitas sebelum dan sesudah rilis data."
)
