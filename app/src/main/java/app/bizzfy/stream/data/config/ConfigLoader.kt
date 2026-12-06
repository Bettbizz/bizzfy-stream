package app.bizzfy.stream.data.config

import android.content.Context
import app.bizzfy.stream.data.model.AppConfig
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

object ConfigLoader {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    fun load(context: Context, client: OkHttpClient = OkHttpClient()): AppConfig {
        // Prefer local override file (for testing), then bundled asset.
        val override = context.filesDir.resolve("config.json")
        val raw = when {
            override.exists() -> override.readText()
            else -> context.assets.open("config.default.json").bufferedReader().use { it.readText() }
        }
        val base = json.decodeFromString<AppConfig>(raw)

        val remoteUrl = base.sources.remoteConfigUrl.trim()
        if (remoteUrl.isBlank()) return base
        return try {
            val req = Request.Builder().url(remoteUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return base
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) base else json.decodeFromString<AppConfig>(body)
            }
        } catch (_: Exception) {
            base
        }
    }
}
