package app.atc.player

import app.atc.player.data.Catalog
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    private val json = """[{"icao":"kjfk","iata":"JFK","name":"Kennedy","city":"New York","country":"United States",
      "feeds":[{"label":"Tower","mount":"kjfk_twr"},{"label":"Custom","url":"https://example.com/a"},{"label":"Bad"}]},
      {"icao":"EMPTY","feeds":[]}]"""

    @Test fun parsesMountsAndUrlsAndDropsInvalid() {
        val a = Catalog.parse(json)
        assertEquals(1, a.size)
        assertEquals("KJFK", a[0].icao)
        assertEquals(listOf("https://d.liveatc.net/kjfk_twr", "https://example.com/a"), a[0].feeds.map { it.url })
    }

    @Test fun searchMatchesIcaoCityCountry() {
        val a = Catalog.parse(json)[0]
        assertTrue(a.matches("jfk")); assertTrue(a.matches("new york")); assertTrue(a.matches("united")); assertFalse(a.matches("paris"))
    }
}
