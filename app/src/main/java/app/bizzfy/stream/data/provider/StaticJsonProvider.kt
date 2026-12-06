package app.bizzfy.stream.data.provider

import app.bizzfy.stream.data.model.AppConfig
import app.bizzfy.stream.data.model.HomeRow
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.PlaybackInfo
import app.bizzfy.stream.data.model.ProviderConfig
import app.bizzfy.stream.data.model.RowConfig

class StaticJsonProvider(
    private val config: AppConfig
) : ContentProvider {
    override val id: String = "static-config"

    private val allItems: List<MediaItem> by lazy {
        config.providers.flatMap { p -> p.items.flatMap { flatten(it) } }
    }
    private val byId: Map<String, MediaItem> by lazy { allItems.associateBy { it.id } }

    override suspend fun getHomeRows(): List<HomeRow> {
        return config.home.rows.mapNotNull { row ->
            when (row.type) {
                "provider" -> buildProviderRow(row)
                "local_continue_watching", "local_my_list" -> null // handled by repository
                else -> null
            }
        }
    }

    override suspend fun search(query: String): List<MediaItem> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        return allItems.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.genres.any { g -> g.lowercase().contains(q) } ||
                it.channelName.lowercase().contains(q)
        }
    }

    override suspend fun getById(itemId: String): MediaItem? = byId[itemId]

    override suspend fun getPlayback(itemId: String): PlaybackInfo? {
        val item = byId[itemId] ?: return null
        val stream = item.streams.firstOrNull { it.url.isNotBlank() } ?: return null
        return PlaybackInfo(item = item, stream = stream)
    }

    private fun buildProviderRow(row: RowConfig): HomeRow? {
        val provider = config.providers.firstOrNull { it.id == row.providerId } ?: return null
        val items = provider.items
            .flatMap { flatten(it) } // include episodes? no; flatten keeps item itself; episodes are nested separately
            .filter { matchesFilter(it, row) }
            .let { list -> if (row.filter.featured == true) list.filter { it.featured } else list }
            .take(row.limit)
        val finalItems = items.ifEmpty {
            provider.items.filter { matchesFilter(it, row) }.take(row.limit)
        }
        if (finalItems.isEmpty()) return null
        return HomeRow(id = row.id, title = row.title, items = finalItems)
    }

    private fun matchesFilter(item: MediaItem, row: RowConfig): Boolean {
        val kindOk = row.filter.kind.isBlank() || item.kind.equals(row.filter.kind, ignoreCase = true)
        val featuredOk = row.filter.featured != true || item.featured
        val bucketOk = row.filter.bucket.isBlank() || item.bucket.equals(row.filter.bucket, ignoreCase = true)
        return kindOk && featuredOk && bucketOk
    }

    private fun flatten(item: MediaItem): List<MediaItem> {
        // For home/search we expose the item itself. Episodes remain under series details.
        return listOf(item)
    }

    fun getConfig(): AppConfig = config
}
