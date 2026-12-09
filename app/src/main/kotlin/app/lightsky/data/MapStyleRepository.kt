package app.lightsky.data

import app.lightsky.data.net.httpClient
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val EnglishName = JsonArray(listOf(JsonPrimitive("get"), JsonPrimitive("name_en")))

fun LocalizeMapStyle(style: String, language: String): String = Localize(Json.parseToJsonElement(style), language).toString()

private fun Localize(element: JsonElement, language: String): JsonElement = when (element) {
    EnglishName -> JsonArray(
        listOf(
            JsonPrimitive("coalesce"),
            JsonArray(listOf(JsonPrimitive("get"), JsonPrimitive("name:$language"))),
            EnglishName,
        ),
    )
    is JsonArray -> JsonArray(element.map { Localize(it, language) })
    is JsonObject -> JsonObject(element.mapValues { Localize(it.value, language) })
    else -> element
}

class mapStyleRepository(private val http: httpClient) {
    private val styles = ConcurrentHashMap<String, String>()

    suspend fun Localized(url: String, language: String): String? {
        val key = "$language $url"
        styles[key]?.let { return it }
        return try {
            withContext(Dispatchers.Default) { LocalizeMapStyle(http.Get(url), language) }.also { styles[key] = it }
        } catch (error: IOException) {
            null
        } catch (error: SerializationException) {
            null
        }
    }
}
