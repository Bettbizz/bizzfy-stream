package app.bizzfy.stream.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchProgressDao {
    @Query("SELECT * FROM watch_progress ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress WHERE itemId = :itemId LIMIT 1")
    suspend fun get(itemId: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WatchProgressEntity)

    @Query("DELETE FROM watch_progress WHERE itemId = :itemId")
    suspend fun remove(itemId: String)
}

@Dao
interface MyListDao {
    @Query("SELECT * FROM my_list ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MyListEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM my_list WHERE itemId = :itemId)")
    fun observeIsSaved(itemId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM my_list WHERE itemId = :itemId)")
    suspend fun isSaved(itemId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MyListEntity)

    @Query("DELETE FROM my_list WHERE itemId = :itemId")
    suspend fun remove(itemId: String)
}
