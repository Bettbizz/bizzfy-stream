package app.bizzfy.stream.data.provider

import app.bizzfy.stream.data.model.AppConfig
import app.bizzfy.stream.data.model.FootballApiConfig
import app.bizzfy.stream.data.model.HomeRow
import app.bizzfy.stream.data.model.MediaItem
import app.bizzfy.stream.data.model.PlaybackInfo
import app.bizzfy.stream.data.model.ProgramInfo
import app.bizzfy.stream.data.model.StreamSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class FootballApiProvider(
    private val config: AppConfig,
    private val client: OkHttpClient = OkHttpClient()
) : ContentProvider {
    override val id: String = "football-api"

    private val api: FootballApiConfig = config.sources.footballApi
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true; explicitNulls = false }

    private val cacheTtlMs = 60_000L
    @Volatile private var cachedAt: Long = 0L
    @Volatile private var cachedMatches: List<MediaItem> = emptyList()
    @Volatile private var cachedLeagues: List<MediaItem> = emptyList()

    fun isConfigured(): Boolean = api.enabled && api.baseUrl.isNotBlank() && api.apiKey.isNotBlank()

    fun hasData(): Boolean = cachedMatches.isNotEmpty() || cachedLeagues.isNotEmpty()

    override suspend fun getHomeRows(): List<HomeRow> {
        if (!isConfigured()) return emptyList()
        refreshIfNeeded()
        val live = cachedMatches.filter { it.bucket == "live" }
        val upcoming = cachedMatches.filter { it.bucket != "live" }
        val soon = upcoming.filter { it.bucket == "soon" }
        val today = upcoming.filter { it.bucket == "today" }
        val later = upcoming.filter { it.bucket == "upcoming" || it.bucket !in setOf("soon", "today") }

        val startingSoonItems = when {
            soon.isNotEmpty() -> soon
            today.isNotEmpty() -> today
            else -> upcoming
        }
        val todayItems = when {
            soon.isNotEmpty() && today.isNotEmpty() -> today + later
            soon.isNotEmpty() && today.isEmpty() -> later
            today.isNotEmpty() -> later
            else -> emptyList()
        }

        return buildList {
            if (live.isNotEmpty()) add(HomeRow("live_now", "Live Now", live.take(20)))
            if (startingSoonItems.isNotEmpty()) add(HomeRow("starting_soon", "Starting Soon", startingSoonItems.take(20)))
            if (todayItems.isNotEmpty()) add(HomeRow("today_matches", "Today's Matches", todayItems.take(20)))
            if (startingSoonItems.isEmpty() && todayItems.isEmpty() && upcoming.isNotEmpty()) {
                add(HomeRow("today_matches", "Upcoming Matches", upcoming.take(20)))
            }
            if (cachedLeagues.isNotEmpty()) add(HomeRow("leagues", "Top Leagues", cachedLeagues.take(20)))
        }
    }

    override suspend fun search(query: String): List<MediaItem> {
        if (!isConfigured()) return emptyList()
        refreshIfNeeded()
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()
        return (cachedMatches + cachedLeagues).filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.channelName.lowercase().contains(q) ||
                it.genres.any { g -> g.lowercase().contains(q) }
        }
    }

    override suspend fun getById(itemId: String): MediaItem? {
        if (!isConfigured()) return null
        refreshIfNeeded()
        return (cachedMatches + cachedLeagues).firstOrNull { it.id == itemId }
    }

    override suspend fun getPlayback(itemId: String): PlaybackInfo? {
        val item = getById(itemId) ?: return null
        val stream = selectBestStream(item.streams) ?: return null
        return PlaybackInfo(item = item, stream = stream)
    }

    private fun selectBestStream(streams: List<StreamSource>): StreamSource? {
        val playable = streams.filter { it.url.isNotBlank() }
        // Prefer HLS direct, then DASH (DRM), then FLV, then anything else.
        return playable.firstOrNull { it.type == "hls" }
            ?: playable.firstOrNull { it.type == "dash" }
            ?: playable.firstOrNull { it.type == "flv" }
            ?: playable.firstOrNull()
    }

    @Synchronized
    private fun refreshIfNeeded(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && cachedMatches.isNotEmpty() && now - cachedAt < cacheTtlMs) return
        runCatching {
            android.util.Log.i("BizzfyFootball", "refresh start enabled=${api.enabled} base=${api.baseUrl} key=${if (api.apiKey.isBlank()) "EMPTY" else "set"}")
            val leagues = fetchLeagues()
            val matches = fetchMatches()
            android.util.Log.i("BizzfyFootball", "refresh fetched leagues=${leagues.size} matches=${matches.size}")
            if (leagues.isNotEmpty()) cachedLeagues = leagues
            if (matches.isNotEmpty()) cachedMatches = matches
            if (leagues.isNotEmpty() || matches.isNotEmpty()) cachedAt = now
        }.onFailure {
            android.util.Log.e("BizzfyFootball", "refresh failed ${it.javaClass.simpleName}: ${it.message}")
        }
    }

    private fun fetchLeagues(): List<MediaItem> {
        val root = getJson(api.leaguesPath) ?: return emptyList()
        val arr = root["leagues"] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val name = obj.str("name") ?: return@mapNotNull null
            val logo = obj.str("logo").orEmpty()
            val matches = obj.int("matches")
            val live = obj.int("live")
            val upcoming = obj.int("upcoming")
            val desc = buildString {
                if (live > 0) append("$live live")
                if (upcoming > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("$upcoming upcoming")
                }
                if (matches > 0) {
                    if (isNotEmpty()) append(" • ")
                    append("$matches matches")
                }
            }
            MediaItem(
                id = "league-${slug(name)}",
                kind = "league",
                title = name,
                description = desc.ifBlank { "Football league" },
                poster = logo,
                backdrop = logo,
                logo = logo,
                genres = listOf("Football", "League"),
                channelName = "League",
                featured = live > 0
            )
        }
    }

    private fun fetchMatches(): List<MediaItem> {
        val live = getJson(api.liveMatchesPath)?.let { parseMatches(it, forceLive = true) }.orEmpty()
        val all = getJson(api.matchesPath)?.let { parseMatches(it, forceLive = false) }.orEmpty()
        val merged = LinkedHashMap<String, MediaItem>()
        (live + all).forEach { merged[it.id] = it }
        return merged.values.sortedWith(
            compareBy<MediaItem> { if (it.bucket == "live") 0 else 1 }
                .thenBy { it.now?.start?.toLongOrNull() ?: Long.MAX_VALUE }
        )
    }

    private fun parseMatches(root: JsonObject, forceLive: Boolean): List<MediaItem> {
        val arr = root["matches"] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { el -> parseMatch(el as? JsonObject ?: return@mapNotNull null, forceLive) }
    }

    private fun parseMatch(obj: JsonObject, forceLive: Boolean): MediaItem? {
        val home = obj.str("home_team_name") ?: return null
        val away = obj.str("away_team_name") ?: return null
        val league = obj.str("league_name").orEmpty()
        val statusRaw = obj.str("match_status").orEmpty()
        val time = obj.long("match_time")
        val homeLogo = obj.str("home_team_logo").orEmpty()
        val awayLogo = obj.str("away_team_logo").orEmpty()
        val leagueLogo = obj.str("league_logo").orEmpty().let { if (it.contains("nologoo", true)) "" else it }
        val homeScore = obj.str("homeTeamScore") ?: "0"
        val awayScore = obj.str("awayTeamScore") ?: "0"

        val status = normalizeStatus(statusRaw, forceLive)
        val isLive = status.isLive
        val title = "$home vs $away"
        val stableTime = time ?: 0L
        val id = "match-${slug(league)}-${slug(home)}-${slug(away)}-$stableTime"
        val poster = homeLogo.ifBlank { awayLogo.ifBlank { leagueLogo } }
        val backdrop = awayLogo.ifBlank { homeLogo.ifBlank { leagueLogo } }
        val timeLabel = formatMatchTime(time)
        val scoreLabel = "$homeScore - $awayScore"
        val nowTitle = when {
            isLive -> if (status.label.isNotBlank() && status.label.lowercase() !in setOf("live", "1h", "2h")) "LIVE • ${status.label}" else "LIVE"
            else -> timeLabel
        }
        val desc = buildString {
            if (league.isNotBlank()) append(league)
            if (isNotEmpty()) append(" • ")
            append(if (isLive) "Live now" else "Kickoff $timeLabel")
            append(" • ")
            append(scoreLabel)
        }

        val servers = (obj["servers"] as? JsonArray).orEmpty().mapNotNull { parseServer(it as? JsonObject ?: return@mapNotNull null) }

        return MediaItem(
            id = id,
            kind = "live",
            title = title,
            description = desc,
            poster = poster,
            backdrop = backdrop,
            logo = leagueLogo,
            rating = statusRaw,
            genres = listOfNotNull("Football", league.takeIf { it.isNotBlank() }),
            featured = isLive,
            channelName = league,
            bucket = if (isLive) "live" else bucketForTime(time),
            now = ProgramInfo(title = nowTitle, start = time?.toString().orEmpty(), end = ""),
            next = ProgramInfo(title = if (isLive) "In progress" else "Scheduled", start = ""),
            streams = servers
        )
    }

    private data class StatusInfo(val isLive: Boolean, val label: String)

    private fun normalizeStatus(raw: String, forceLive: Boolean): StatusInfo {
        val s = raw.trim().lowercase()
        if (forceLive) return StatusInfo(true, raw)
        if (s.isBlank() || s == "vs" || s == "not started" || s == "ns" || s == "upcoming" || s == "scheduled") {
            return StatusInfo(false, raw)
        }
        val live = s == "live" || s == "ht" || s == "1h" || s == "2h" || s == "et" || s == "p" ||
            s.contains("'") || s.contains("half") || s.contains("live") || s.contains("pen") || s.contains("break")
        return StatusInfo(live, raw)
    }

    private fun parseServer(obj: JsonObject): StreamSource? {
        val name = obj.str("name") ?: "Server"
        val rawUrl = obj.str("url") ?: return null
        val typeRaw = obj.str("type").orEmpty().lowercase()
        val headers = parseHeaders(obj["header"])
        val (url, drm) = splitDrmUrl(rawUrl)
        val type = detectType(url, typeRaw, drm)
        return StreamSource(
            id = slug(name),
            type = type,
            url = url,
            quality = name,
            drm = drm,
            headers = headers
        )
    }

    private fun parseHeaders(el: JsonElement?): Map<String, String> {
        val obj = el as? JsonObject ?: return emptyMap()
        return obj.entries.mapNotNull { (k, v) ->
            val value = (v as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            k to value
        }.toMap()
    }

    private fun splitDrmUrl(raw: String): Pair<String, String?> {
        val parts = raw.split("|", limit = 2)
        val url = parts[0].trim()
        if (parts.size == 1) return url to null
        val meta = parts[1]
        val params = meta.split("&").mapNotNull {
            val p = it.split("=", limit = 2)
            if (p.size == 2) p[0].trim() to p[1].trim() else null
        }.toMap()
        val scheme = (params["drmScheme"] ?: params["drmscheme"] ?: "").lowercase()
        val license = params["drmLicense"] ?: params["drmlicense"] ?: params["license"] ?: ""
        return if (scheme.contains("clearkey") && license.contains(":")) {
            url to "clearkey:$license"
        } else {
            url to null
        }
    }

    private fun detectType(url: String, typeRaw: String, drm: String?): String {
        val u = url.lowercase()
        return when {
            u.contains(".m3u8") -> "hls"
            u.contains(".mpd") || drm != null || typeRaw == "drm" -> "dash"
            u.contains(".flv") -> "flv"
            u.contains(".mp4") -> "mp4"
            typeRaw == "direct" -> "hls"
            else -> "hls"
        }
    }

    private fun getJson(path: String): JsonObject? {
        val url = buildUrl(path) ?: return null
        val reqBuilder = Request.Builder().url(url).get()
        if (api.apiKey.isNotBlank()) reqBuilder.header(api.authHeader.ifBlank { "x-rapidapi-key" }, api.apiKey)
        if (api.useRapidApiHeaders && api.apiHost.isNotBlank()) {
            reqBuilder.header(api.hostHeader.ifBlank { "x-rapidapi-host" }, api.apiHost)
        }
        reqBuilder.header("Accept", "application/json")
        return try {
            android.util.Log.i("BizzfyFootball", "GET $url")
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                android.util.Log.i("BizzfyFootball", "RESP ${resp.code} ${url} bytes=${body.length}")
                if (!resp.isSuccessful) return null
                if (body.isBlank()) return null
                json.parseToJsonElement(body).jsonObject
            }
        } catch (e: Exception) {
            android.util.Log.e("BizzfyFootball", "ERR $url ${e.javaClass.simpleName}: ${e.message}")
            null
        }
    }

    private fun buildUrl(path: String): String? {
        val base = api.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return null
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return base + cleanPath
    }

    private fun formatMatchTime(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "TBD"
        return try {
            val fmt = SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault())
            fmt.timeZone = TimeZone.getDefault()
            fmt.format(Date(epochSeconds * 1000L))
        } catch (_: Exception) {
            epochSeconds.toString()
        }
    }

    private fun bucketForTime(epochSeconds: Long?): String {
        if (epochSeconds == null || epochSeconds <= 0L) return "soon"
        val now = System.currentTimeMillis() / 1000L
        val diff = epochSeconds - now
        return when {
            diff <= 0L -> "soon" // past/started but status said vs; keep visible
            diff <= 60 * 60 -> "soon"
            diff <= 24 * 60 * 60 -> "today"
            else -> "upcoming"
        }
    }

    private fun slug(value: String): String = value.lowercase()
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .ifBlank { "item" }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int = (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
    private fun JsonObject.long(key: String): Long? {
        val p = this[key] as? JsonPrimitive ?: return null
        return p.contentOrNull?.toLongOrNull()
    }
}
