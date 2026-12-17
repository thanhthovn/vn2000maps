package com.thanhtho.vn2000maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GisApiResult(val title: String, val body: String)

object GisApi {
    private const val BASE = "https://vn2000.vn/api/"

    suspend fun lookup(path: String, parameters: Map<String, String>, title: String): GisApiResult =
        withContext(Dispatchers.IO) {
            val query = parameters.entries.joinToString("&") { (key, value) ->
                "$key=${URLEncoder.encode(value, "UTF-8")}"
            }
            val connection = (URL(BASE + path + "?" + query).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (status !in 200..299) error("Máy chủ trả về HTTP $status\n$response")
                GisApiResult(title, formatResponse(response))
            } finally {
                connection.disconnect()
            }
        }

    private fun formatResponse(response: String): String = try {
        val trimmed = response.trim()
        when {
            trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
            trimmed.startsWith("[") -> org.json.JSONArray(trimmed).toString(2)
            else -> trimmed
        }
    } catch (_: Exception) {
        response
    }
}
