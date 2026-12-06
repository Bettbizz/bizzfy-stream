package app.bizzfy.stream.data.provider

import app.bizzfy.stream.data.model.HomeRow
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.PlaybackInfo

interface ContentProvider {
    val id: String
    suspend fun getHomeRows(): List<HomeRow>
    suspend fun search(query: String): List<MediaItem>
    suspend fun getById(itemId: String): MediaItem?
    suspend fun getPlayback(itemId: String): PlaybackInfo?
}
