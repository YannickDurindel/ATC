package app.atc.player.data

/** A single listenable stream. [url] doubles as the stable identity. */
data class Station(val url: String, val title: String, val subtitle: String)

data class Feed(val label: String, val url: String)

data class Airport(
    val icao: String,
    val iata: String,
    val name: String,
    val city: String,
    val country: String,
    val feeds: List<Feed>,
) {
    fun station(feed: Feed) = Station(feed.url, "$icao ${feed.label}", "$name · $city")

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return icao.lowercase().contains(q) || iata.lowercase().contains(q) ||
            name.lowercase().contains(q) || city.lowercase().contains(q) ||
            country.lowercase().contains(q)
    }
}
