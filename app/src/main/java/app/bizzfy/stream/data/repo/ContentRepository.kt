package app.bizzfy.stream.data.repo

import android.content.Context
import app.bizzfy.stream.data.config.ConfigLoader
import app.bizzfy.stream.data.local.AppDatabase
import app.bizzfy.stream.data.local.MyListEntity
import app.bizzfy.stream.data.local.WatchProgressEntity
import app.bizzfy.stream.data.model.HomeRow
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.PlaybackInfo
import app.bizzfy.stream.data.provider.StaticJsonProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ContentRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val provider by lazy { StaticJsonProvider(ConfigLoader.load(context)) }
    private val watchDao = db.watchProgressDao()
    private val myListDao = db.myListDao()

    fun observeHomeRows(): Flow<List<HomeRow>> {
        val staticRowsFlow = flow {
            emit(withContext(Dispatchers.IO) { provider.getHomeRows() })
        }
        val continueFlow = watchDao.observeRecent().map { list -> list.map { it.toMediaItem(progressMs = it.positionMs, durationMs = it.durationMs) } }
        val myListFlow = myListDao.observeAll().map { list -> list.map { it.toMediaItem() } }

        return combine(staticRowsFlow, continueFlow, myListFlow) { staticRows, continueItems, myListItems ->
            val configRows = provider.getConfig().home.rows
            configRows.mapNotNull { rowCfg ->
                when (rowCfg.type) {
                    "local_continue_watching" -> if (continueItems.isEmpty()) null else HomeRow(rowCfg.id, rowCfg.title, continueItems)
                    "local_my_list" -> if (myListItems.isEmpty()) null else HomeRow(rowCfg.id, rowCfg.title, myListItems)
                    "provider" -> staticRows.firstOrNull { it.id == rowCfg.id }
                    else -> null
                }
            }
        }
    }

    suspend fun getItem(itemId: String): MediaItem? = withContext(Dispatchers.IO) {
        provider.getById(itemId)
    }

    suspend fun search(query: String): List<MediaItem> = withContext(Dispatchers.IO) {
        provider.search(query)
    }

    suspend fun getPlayback(itemId: String): PlaybackInfo? = withContext(Dispatchers.IO) {
        val base = provider.getPlayback(itemId) ?: return@withContext null
        val progress = watchDao.get(itemId)
        val start = when {
            progress == null -> 0L
            progress.durationMs > 0 && progress.positionMs > progress.durationMs - 15_000 -> 0L
            else -> progress.positionMs
        }
        base.copy(startPositionMs = start)
    }

    suspend fun saveProgress(item: MediaItem, positionMs: Long, durationMs: Long) {
        if (positionMs <= 0L) return
        watchDao.upsert(
            WatchProgressEntity(
                itemId = item.id,
                title = item.title,
                poster = item.poster,
                backdrop = item.backdrop,
                kind = item.kind,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun observeIsSaved(itemId: String): Flow<Boolean> = myListDao.observeIsSaved(itemId)

    suspend fun toggleMyList(item: MediaItem) {
        if (myListDao.isSaved(item.id)) {
            myListDao.remove(item.id)
        } else {
            myListDao.upsert(
                MyListEntity(
                    itemId = item.id,
                    title = item.title,
                    poster = item.poster,
                    backdrop = item.backdrop,
                    kind = item.kind,
                    description = item.description,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun configHeroFallbackId(): String = provider.getConfig().home.hero.fallbackItemId

    fun configHeroRowId(): String = provider.getConfig().home.hero.rowId

    private fun WatchProgressEntity.toMediaItem(progressMs: Long, durationMs: Long): MediaItem = MediaItem(
        id = itemId,
        kind = kind,
        title = title,
        description = if (durationMs > 0) "Resume ${formatMs(progressMs)} / ${formatMs(durationMs)}" else "Continue watching",
        poster = poster,
        backdrop = backdrop
    )

    private fun MyListEntity.toMediaItem(): MediaItem = MediaItem(
        id = itemId,
        kind = kind,
        title = title,
        description = description,
        poster = poster,
        backdrop = backdrop
    )

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }
}
