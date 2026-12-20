package com.joshuagomez.shifttracker.data.local

import androidx.room.TypeConverter
import com.joshuagomez.shifttracker.data.model.DeductionCategory
import org.json.JSONArray
import java.math.BigDecimal

class Converters {

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? =
        value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? =
        value?.takeIf { it.isNotBlank() }?.let { BigDecimal(it) }

    @TypeConverter
    fun fromCategory(category: DeductionCategory): String =
        category.name

    @TypeConverter
    fun toCategory(name: String): DeductionCategory =
        runCatching { DeductionCategory.valueOf(name) }
            .getOrDefault(DeductionCategory.OTRO)

    @TypeConverter
    fun fromStringList(value: List<String>?): String? =
        value?.let { JSONArray(it).toString() }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()

        return runCatching {
            val array = JSONArray(value)
            List(array.length()) { index -> array.getString(index) }
        }.getOrDefault(emptyList())
    }
}
