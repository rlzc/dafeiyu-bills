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
    ): HttpResult = request(
        method = "GET",
        url = url,
        headers = headers,
        body = null,
        connectTimeoutMs = connectTimeoutMs,
        readTimeoutMs = readTimeoutMs,
    )

    fun postJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        json: String,
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): HttpResult = request(
        method = "POST",
        url = url,
        headers = headers,
        body = json,
        connectTimeoutMs = connectTimeoutMs,
        readTimeoutMs = readTimeoutMs,
    )

    fun putJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        json: String,
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): HttpResult = request(
        method = "PUT",
        url = url,
        headers = headers,
        body = json,
        connectTimeoutMs = connectTimeoutMs,
        readTimeoutMs = readTimeoutMs,
    )

    fun delete(
        url: String,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 15_000,
        readTimeoutMs: Int = 20_000,
    ): HttpResult = request(
        method = "DELETE",
        url = url,
        headers = headers,
        body = null,
        connectTimeoutMs = connectTimeoutMs,
        readTimeoutMs = readTimeoutMs,
    )

    private fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        body: String?,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
    ): HttpResult {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json, text/plain, */*")
            headers.forEach { (name, value) -> if (value.isNotBlank()) setRequestProperty(name, value) }
        }
        return try {
            if (body != null) {
                connection.doOutput = true
                if (connection.getRequestProperty("Content-Type").isNullOrBlank()) {
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                connection.outputStream.use { out -> out.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            HttpResult(
                code = code,
                body = responseBody,
                contentType = connection.contentType.orEmpty(),
            )
        } finally {
            connection.disconnect()
        }
    }
}
