package com.example.data.database

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
        
    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Any::class.java
    )
    
    private val adapterByMoshi = moshi.adapter<Map<String, Any>>(mapType)

    @TypeConverter
    fun fromString(value: String?): Map<String, Any>? {
        if (value.isNullOrEmpty()) return null
        return try {
            adapterByMoshi.fromJson(value)
        } catch (e: Exception) {
            null
        }
    }

    @TypeConverter
    fun toString(map: Map<String, Any>?): String? {
        if (map == null) return null
        return try {
            adapterByMoshi.toJson(map)
        } catch (e: Exception) {
            null
        }
    }
}
