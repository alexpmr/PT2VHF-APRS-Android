package com.pt2vhf.aprs.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #58.1: busca por indicativo (local) ou lugar (Nominatim do OpenStreetMap). */
class PlaceSearchTest {
    private fun st(call: String, heard: Long) = Station(call, -15.0, -47.0, '/', '>', "", heard, Medium.INTERNET, "", null, null)

    @Test fun urlCarriesOnlyTheTypedText() {
        val url = PlaceSearch.buildUrl("  Brasília   DF ", "pt")
        assertTrue(url.startsWith("https://nominatim.openstreetmap.org/search?"))
        assertTrue(url.contains("q=Bras%C3%ADlia+DF"))
        assertTrue(url.contains("accept-language=pt"))
        assertTrue(url.contains("limit=5"))
        assertFalse(url.contains("lat=") || url.contains("call="))
    }

    @Test fun languageIsSanitized() {
        assertTrue(PlaceSearch.buildUrl("x y", "PT&evil=1").contains("accept-language=ptevil"))
        assertTrue(PlaceSearch.buildUrl("x y", "").contains("accept-language=en"))
    }

    @Test fun shortQueryIsNotSent() {
        assertFalse(PlaceSearch.canSearch(" a "))
        assertTrue(PlaceSearch.canSearch("Rio"))
        assertEquals(PlaceSearch.Result.Empty, PlaceSearch.search("a", "en"))
    }

    @Test fun parsesNominatimJsonV2() {
        val body = """[
            {"place_id":1,"lat":"-15.7934036","lon":"-47.8823172","display_name":"Brasília, Distrito Federal, Brasil"},
            {"place_id":2,"lat":"abc","lon":"-47.0","display_name":"inválido"},
            {"place_id":3,"lat":"95.0","lon":"10.0","display_name":"fora da faixa"},
            {"place_id":4,"lat":"1.0","lon":"2.0","display_name":""}
        ]"""
        val places = PlaceSearch.parse(body)
        assertEquals(1, places.size)
        assertEquals("Brasília, Distrito Federal, Brasil", places[0].name)
        assertEquals(-15.7934036, places[0].lat, 1e-9)
        assertEquals(-47.8823172, places[0].lon, 1e-9)
    }

    @Test fun badBodyGivesNoPlaces() {
        assertTrue(PlaceSearch.parse("<html>erro</html>").isEmpty())
        assertTrue(PlaceSearch.parse("{}").isEmpty())
    }

    @Test fun callsignMatchIsLocalPrefixExactFirst() {
        val list = listOf(st("PT2VHF-9", 10), st("PT2VHF", 5), st("PT2ABC", 50), st("PY2TED", 99))
        assertEquals(listOf("PT2VHF", "PT2VHF-9"), PlaceSearch.matchStations("pt2vhf", list).map { it.call })
        assertEquals(listOf("PT2ABC", "PT2VHF-9", "PT2VHF"), PlaceSearch.matchStations("PT2", list).map { it.call })
        assertTrue(PlaceSearch.matchStations("  ", list).isEmpty())
    }
}
