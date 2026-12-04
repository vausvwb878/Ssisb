package com.aikeychat.app.data.local.typeconverters

import androidx.room.TypeConverter

class TypeConverters {
    @TypeConverter
    fun BooleanToInt(b: Boolean?): Int? = b?.let { if (it) 1 else 0 }

    @TypeConverter
    fun IntToBoolean(i: Int?): Boolean? = i?.let { it == 1 }
}
