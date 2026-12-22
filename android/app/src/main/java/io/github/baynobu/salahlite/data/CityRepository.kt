package io.github.baynobu.salahlite.data

import android.content.Context
import org.json.JSONArray

data class IndonesianCity(
    val name: String,
    val province: String,
    val lat: Double,
    val lon: Double,
    val tzHours: Double,
)

class CityRepository(private val context: Context) {
    private val cachedCities: List<IndonesianCity> by lazy { loadCities() }

    fun getAll(): List<IndonesianCity> = cachedCities

    fun search(query: String): List<IndonesianCity> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return cachedCities
        return cachedCities.filter {
            it.name.lowercase().contains(q) || it.province.lowercase().contains(q)
        }
    }

    private fun loadCities(): List<IndonesianCity> {
        return runCatching {
            val raw = context.assets.open("indonesia_cities.json").bufferedReader().use { it.readText() }
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        IndonesianCity(
                            name = obj.getString("name"),
                            province = obj.getString("province"),
                            lat = obj.getDouble("lat"),
                            lon = obj.getDouble("lon"),
                            tzHours = obj.getDouble("tz"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
