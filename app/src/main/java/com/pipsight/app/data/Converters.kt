package com.pipsight.app.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun toDirection(value: String): TradeDirection = TradeDirection.valueOf(value)
    @TypeConverter fun fromDirection(value: TradeDirection): String = value.name
}
