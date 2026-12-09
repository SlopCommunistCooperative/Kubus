package io.github.slopcommunistcooperative.meowmos.data.local

import androidx.room.TypeConverter
import io.github.slopcommunistcooperative.meowmos.data.model.MemoVisibility
import kotlin.time.Instant

class Converters {
    @TypeConverter
    fun fromTimestamp(value: Long?): Instant? {
        return value?.let { Instant.fromEpochMilliseconds(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Instant?): Long? {
        return date?.toEpochMilliseconds()
    }

    @TypeConverter
    fun toMemoVisibility(value: String) = enumValueOf<MemoVisibility>(value)

    @TypeConverter
    fun fromMemoVisibility(value: MemoVisibility) = value.name
}