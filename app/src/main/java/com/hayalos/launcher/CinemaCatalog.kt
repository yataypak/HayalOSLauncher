package com.hayalos.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CinemaTitle(
    val id: Int,
    val title: String,
    val poster: String,
    val mediaType: String,
    val year: String,
    val rating: String,
    val overview: String
)

/** Real trending movie and TV metadata from TMDB, with a small offline cache. */
object CinemaCatalog {
    private const val PREFS = "hayalos_cinema_catalog"
    private const val TOKEN_KEY = "tmdb_read_token"
    private const val CACHE_KEY = "catalog_json"
    private const val UPDATED_KEY = "catalog_updated"
    private const val CACHE_TTL_MS = 6 * 60 * 60 * 1000L
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"

    fun saveToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(TOKEN_KEY, token.trim()).apply()
    }

    fun token(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TOKEN_KEY, "").orEmpty()

    fun load(context: Context, forceRefresh: Boolean = false): List<CinemaTitle> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = parse(prefs.getString(CACHE_KEY, null))
        val accessToken = token(context).trim()
        if (accessToken.isBlank()) return cached
        if (!forceRefresh && cached.isNotEmpty() &&
            System.currentTimeMillis() - prefs.getLong(UPDATED_KEY, 0L) < CACHE_TTL_MS) return cached

        return try {
            val movies = request("movie", accessToken)
            val shows = request("tv", accessToken)
            val combined = (movies + shows).sortedByDescending { it.second }.take(20).map { it.first }
            if (combined.isNotEmpty()) {
                prefs.edit().putString(CACHE_KEY, encode(combined))
                    .putLong(UPDATED_KEY, System.currentTimeMillis()).apply()
                combined
            } else cached
        } catch (_: Exception) {
            cached
        }
    }

    private fun request(type: String, accessToken: String): List<Pair<CinemaTitle, Double>> {
        val url = URL("https://api.themoviedb.org/3/trending/$type/week?language=tr-TR")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 10000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HayalOS-Launcher")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("TMDB HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val results = JSONObject(body).optJSONArray("results") ?: JSONArray()
            return (0 until results.length()).mapNotNull { index ->
                val item = results.optJSONObject(index) ?: return@mapNotNull null
                val posterPath = item.optString("poster_path").takeIf { it.startsWith("/") } ?: return@mapNotNull null
                val title = item.optString(if (type == "movie") "title" else "name").takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val date = item.optString(if (type == "movie") "release_date" else "first_air_date")
                val year = date.take(4).takeIf { it.length == 4 }.orEmpty()
                val rating = item.optDouble("vote_average", 0.0).takeIf { it > 0.0 }?.let { String.format("%.1f", it) }.orEmpty()
                CinemaTitle(item.optInt("id"), title, IMAGE_BASE + posterPath, type, year, rating,
                    item.optString("overview")) to item.optDouble("popularity", 0.0)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(items: List<CinemaTitle>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("title", item.title)
                .put("poster", item.poster).put("type", item.mediaType)
                .put("year", item.year).put("rating", item.rating).put("overview", item.overview))
        }
        return array.toString()
    }

    private fun parse(raw: String?): List<CinemaTitle> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val poster = item.optString("poster")
                val title = item.optString("title")
                if (poster.startsWith("https://image.tmdb.org/") && title.isNotBlank()) {
                    CinemaTitle(item.optInt("id"), title, poster, item.optString("type"),
                        item.optString("year"), item.optString("rating"), item.optString("overview"))
                } else null
            }
        } catch (_: Exception) { emptyList() }
    }
}
