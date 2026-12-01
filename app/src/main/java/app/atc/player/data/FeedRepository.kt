package app.atc.player.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Catalog parsing, kept free of Android types so it is unit-testable. */
object Catalog {
    const val DEFAULT_BASE = "https://d.liveatc.net/"

    fun parse(json: String, base: String = DEFAULT_BASE): List<Airport> {
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val feeds = o.optJSONArray("feeds")?.let { fa ->
                (0 until fa.length()).mapNotNull { j ->
                    val f = fa.optJSONObject(j) ?: return@mapNotNull null
                    val url = f.optString("url").ifBlank {
                        f.optString("mount").takeIf { it.isNotBlank() }?.let { base + it }.orEmpty()
                    }
                    if (url.isBlank()) null else Feed(f.optString("label", "Feed"), url)
                }
            }.orEmpty()
            val icao = o.optString("icao")
            if (icao.isBlank() || feeds.isEmpty()) null
            else Airport(
                icao.uppercase(), o.optString("iata"), o.optString("name", icao),
                o.optString("city"), o.optString("country"), feeds,
            )
        }.sortedBy { it.icao }
    }
}

/** Catalog from assets plus user data (favorites, recents, custom streams) in SharedPreferences. */
class FeedRepository(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("atc", Context.MODE_PRIVATE)

    val airports: List<Airport> by lazy {
        runCatching {
            Catalog.parse(app.assets.open("feeds.json").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }

    fun load(key: String): List<Station> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Station(o.getString("url"), o.getString("title"), o.optString("subtitle"))
        }
    }.getOrDefault(emptyList())

    fun save(key: String, list: List<Station>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("url", it.url).put("title", it.title).put("subtitle", it.subtitle))
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    var sleepMinutesDefault: Int
        get() = prefs.getInt("sleep_default", 30)
        set(v) = prefs.edit().putInt("sleep_default", v).apply()

    companion object {
        const val FAVORITES = "favorites"
        const val RECENTS = "recents"
        const val CUSTOM = "custom"
    }
}
