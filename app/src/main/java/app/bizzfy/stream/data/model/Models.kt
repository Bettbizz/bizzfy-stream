package app.bizzfy.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppConfig(
    val version: Int = 1,
    val app: AppMeta = AppMeta(),
    val sources: SourceConfig = SourceConfig(),
    val home: HomeConfig = HomeConfig(),
    val providers: List<ProviderConfig> = emptyList()
)

@Serializable
data class AppMeta(
    val name: String = "Bizzfy Stream",
    val region: String = ""
)

@Serializable
data class SourceConfig(
    val tmdbApiKey: String = "",
    val remoteConfigUrl: String = "",
    val footballApi: FootballApiConfig = FootballApiConfig()
)

@Serializable
data class FootballApiConfig(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val apiKey: String = "",
    val apiHost: String = "",
    val leaguesPath: String = "/leagues",
    val matchesPath: String = "/matches",
    val liveMatchesPath: String = "/matches/live",
    val authHeader: String = "x-rapidapi-key",
    val hostHeader: String = "x-rapidapi-host",
    val useRapidApiHeaders: Boolean = true
)

@Serializable
data class HomeConfig(
    val hero: HeroConfig = HeroConfig(),
    val rows: List<RowConfig> = emptyList()
)

@Serializable
data class HeroConfig(
    val mode: String = "auto_from_row",
    val rowId: String = "trending",
    val fallbackItemId: String = ""
)

@Serializable
data class RowConfig(
    val id: String,
    val title: String,
    val type: String, // provider | local_continue_watching | local_my_list
    val providerId: String = "",
    val filter: RowFilter = RowFilter(),
    val limit: Int = 20
)

@Serializable
data class RowFilter(
    val kind: String = "",
    val featured: Boolean? = null,
    val bucket: String = ""
)

@Serializable
data class ProviderConfig(
    val id: String,
    val type: String, // static | remote_json
    val title: String = "",
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
    val items: List<MediaItem> = emptyList()
)

@Serializable
data class MediaItem(
    val id: String,
    val kind: String, // live | replay | league | team | highlight
    val title: String,
    val description: String = "",
    val poster: String = "",
    val backdrop: String = "",
    val logo: String = "",
    val year: Int? = null,
    val rating: String = "",
    val runtimeMin: Int? = null,
    val genres: List<String> = emptyList(),
    val featured: Boolean = false,
    val channelName: String = "",
    val bucket: String = "", // today | soon | replay etc.
    val now: ProgramInfo? = null,
    val next: ProgramInfo? = null,
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val seasons: List<Season> = emptyList()
)

@Serializable
data class ProgramInfo(
    val title: String = "",
    val start: String = "",
    val end: String = ""
)

@Serializable
data class StreamSource(
    val id: String = "main",
    val type: String = "hls", // hls | dash | mp4
    val url: String,
    val quality: String = "auto",
    val drm: String? = null,
    val headers: Map<String, String> = emptyMap()
)

@Serializable
data class SubtitleTrack(
    val lang: String = "en",
    val label: String = "English",
    val url: String
)

@Serializable
data class Season(
    val number: Int,
    val episodes: List<MediaItem> = emptyList()
)

data class HomeRow(
    val id: String,
    val title: String,
    val items: List<MediaItem>
)

data class PlaybackInfo(
    val item: MediaItem,
    val stream: StreamSource,
    val startPositionMs: Long = 0L
)

enum class NavTab(val label: String, val route: String) {
    SEARCH("Search", "search"),
    HOME("Home", "home"),
    LIVE("Live", "live"),
    REPLAYS("Replays", "catalog/replay"),
    LEAGUES("Leagues", "catalog/league"),
    MY_LIST("My List", "mylist"),
    SETTINGS("Settings", "settings")
}
