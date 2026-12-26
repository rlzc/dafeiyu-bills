package com.dafeiyu.bills.integration

import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

data class HttpResult(
    val code: Int,
    val body: String,
    val contentType: String,
)

object NativeHttp {
    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json, text/plain, */*")
            headers.forEach { (name, value) -> if (value.isNotBlank()) setRequestProperty(name, value) }
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            HttpResult(
                code = code,
                body = body,
                contentType = connection.contentType.orEmpty(),
            )
        } finally {
            connection.disconnect()
        }
    }
}
