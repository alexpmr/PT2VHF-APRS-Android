package com.pt2vhf.aprs.data

import com.pt2vhf.aprs.BuildConfig
import org.json.JSONArray
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

/**
 * #58.1: busca única "indicativo ou lugar" no mapa.
 *
 * O indicativo é procurado só nas estações já guardadas no aparelho (nada sai do celular). O lugar usa o
 * Nominatim do OpenStreetMap, e só quando o usuário toca em "Buscar lugar": o texto digitado vai ao
 * nominatim.openstreetmap.org, sem indicativo, posição ou identificador do aparelho. Segue a política de uso do
 * Nominatim: User-Agent próprio, no máximo 1 pedido por segundo, sem busca automática enquanto digita.
 */
object PlaceSearch {
    const val ENDPOINT = "https://nominatim.openstreetmap.org/search"
    const val MAX_RESULTS = 5
    const val MIN_QUERY = 2
    const val MAX_QUERY = 120
    private const val MAX_BYTES = 64 * 1024
    private const val MIN_INTERVAL_MS = 1_100L

    data class Place(val name: String, val lat: Double, val lon: Double)

    sealed class Result {
        data class Found(val places: List<Place>) : Result()
        object Empty : Result()
        object Failure : Result()
        object TooSoon : Result()
    }

    @Volatile private var lastRequestAt = 0L

    fun normalize(query: String): String = query.trim().replace(Regex("\\s+"), " ").take(MAX_QUERY)

    fun canSearch(query: String): Boolean = normalize(query).length >= MIN_QUERY

    fun buildUrl(query: String, language: String): String {
        val q = URLEncoder.encode(normalize(query), "UTF-8")
        val lang = language.lowercase().filter { it in 'a'..'z' || it == '-' }.take(12).ifEmpty { "en" }
        return "$ENDPOINT?format=jsonv2&limit=$MAX_RESULTS&addressdetails=0&accept-language=$lang&q=$q"
    }

    /** Lê a resposta jsonv2 do Nominatim; ignora itens sem nome ou com coordenada inválida. */
    fun parse(body: String): List<Place> = try {
        val array = JSONArray(body)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("display_name").trim()
            val lat = o.optString("lat").toDoubleOrNull()
            val lon = o.optString("lon").toDoubleOrNull()
            if (name.isEmpty() || lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) null
            else Place(name.take(200), lat, lon)
        }.take(MAX_RESULTS)
    } catch (e: Exception) {
        emptyList()
    }

    /** Indicativos guardados que começam com o texto (sem diferença de maiúsculas), os ouvidos há menos tempo antes. */
    fun matchStations(query: String, stations: Collection<Station>, limit: Int = MAX_RESULTS): List<Station> {
        val q = normalize(query).uppercase()
        if (q.isEmpty()) return emptyList()
        return stations.filter { it.call.uppercase().startsWith(q) }
            .sortedWith(compareBy<Station>({ it.call.uppercase() != q }, { -it.lastHeard }))
            .take(limit)
    }

    /** Pedido de rede; chamar fora da thread principal. */
    fun search(query: String, language: String, now: Long = System.currentTimeMillis()): Result {
        if (!canSearch(query)) return Result.Empty
        synchronized(this) {
            if (now - lastRequestAt < MIN_INTERVAL_MS) return Result.TooSoon
            lastRequestAt = now
        }
        val conn = URL(buildUrl(query, language)).openConnection() as HttpsURLConnection
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("User-Agent", "PT2VHF-APRS-Android/${BuildConfig.VERSION_NAME} (+https://www.pt2vhf.com/aprs)")
        conn.setRequestProperty("Accept", "application/json")
        return try {
            if (conn.responseCode != 200) return Result.Failure
            val bytes = conn.inputStream.use { input ->
                val buf = java.io.ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                    if (buf.size() > MAX_BYTES) return Result.Failure
                }
                buf.toByteArray()
            }
            val places = parse(String(bytes, Charsets.UTF_8))
            if (places.isEmpty()) Result.Empty else Result.Found(places)
        } catch (e: Exception) {
            Result.Failure
        } finally {
            conn.disconnect()
        }
    }
}
