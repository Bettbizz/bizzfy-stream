package app.bizzfy.stream.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val itemId: String,
    val title: String,
    val poster: String,
    val backdrop: String,
    val kind: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

@Entity(tableName = "my_list")
data class MyListEntity(
    @PrimaryKey val itemId: String,
    val title: String,
    val poster: String,
    val backdrop: String,
    val kind: String,
    val description: String,
    val addedAt: Long
)
