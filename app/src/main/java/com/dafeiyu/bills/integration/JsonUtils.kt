package com.dafeiyu.bills.integration

import com.dafeiyu.bills.model.Currency
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.ArrayDeque

fun Any?.toBigDecimalOrNull(): BigDecimal? = when (this) {
    null, JSONObject.NULL -> null
    is BigDecimal -> this
    is Number -> runCatching { BigDecimal(toString()) }.getOrNull()
    is String -> runCatching { BigDecimal(trim()) }.getOrNull()
    else -> null
}

fun Any?.toLongValueOrNull(): Long? = when (this) {
    null, JSONObject.NULL -> null
    is Number -> runCatching { toLong() }.getOrNull()
    is String -> trim().toLongOrNull()
    else -> null
}

fun JSONObject.longValue(name: String): Long? = opt(name).toLongValueOrNull()

fun JSONObject.decimal(name: String): BigDecimal? = opt(name).toBigDecimalOrNull()

fun JSONObject.unwrapData(): JSONObject {
    val data = optJSONObject("data")
    if (data != null && !has("billing") && !has("user") && !has("workspace")) return data
    return this
}

fun JSONObject.objects(name: String): List<JSONObject> {
    val array = optJSONArray(name) ?: return emptyList()
    return buildList {
        for (i in 0 until array.length()) array.optJSONObject(i)?.let(::add)
    }
}

fun JSONArray.objects(): List<JSONObject> = buildList {
    for (i in 0 until length()) optJSONObject(i)?.let(::add)
}

fun JSONObject.deepFindObject(targetKey: String): JSONObject? {
    val queue = ArrayDeque<JSONObject>()
    queue.add(this)
    var visited = 0
    while (queue.isNotEmpty() && visited < 400) {
        val current = queue.removeFirst()
        visited++
        if (current.has(targetKey)) {
            current.optJSONObject(targetKey)?.let { return it }
        }
        val iterator = current.keys()
        while (iterator.hasNext()) {
            val key = iterator.next()
            when (val value = current.opt(key)) {
                is JSONObject -> queue.add(value)
                is JSONArray -> for (i in 0 until value.length()) value.optJSONObject(i)?.let(queue::add)
            }
        }
    }
    return null
}

fun JSONObject.firstDecimal(vararg names: String): BigDecimal? {
    for (name in names) decimal(name)?.let { return it }
    return null
}

fun BigDecimal.roundMoney(): BigDecimal = setScale(2, RoundingMode.HALF_UP)

fun BigDecimal.fractionOf(denominator: BigDecimal): Float {
    if (denominator <= BigDecimal.ZERO) return 0f
    return divide(denominator, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
}

fun microCentsToDollars(value: BigDecimal): BigDecimal =
    value.divide(BigDecimal("100000000"), 4, RoundingMode.HALF_UP).roundMoney()

fun minorUnitsToAmount(value: BigDecimal): BigDecimal =
    value.divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

fun parseObjectsFromJsonBody(body: String, vararg keys: String): List<JSONObject> {
    val trimmed = body.trim()
    if (trimmed.isEmpty()) return emptyList()
    if (trimmed.startsWith("[")) {
        return runCatching { JSONArray(trimmed).objects() }.getOrDefault(emptyList())
    }
    val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
    val queue = ArrayDeque<JSONObject>()
    queue.add(root)
    var visited = 0
    while (queue.isNotEmpty() && visited < 24) {
        val current = queue.removeFirst()
        visited++
        for (key in keys) {
            val value = current.opt(key)
            if (value is JSONArray) return value.objects()
        }
        when (val data = current.opt("data")) {
            is JSONArray -> return data.objects()
            is JSONObject -> queue.add(data)
        }
        for (containerKey in listOf("result", "payload", "response")) {
            (current.opt(containerKey) as? JSONObject)?.let(queue::add)
        }
    }
    return emptyList()
}

fun parseCurrency(value: String?, fallback: Currency): Currency = when (value?.trim()?.uppercase()) {
    "USD", "US$", "$" -> Currency.USD
    "CNY", "RMB", "CN¥", "¥" -> Currency.CNY
    else -> fallback
}

fun parseEpochMillis(value: String?): Long? {
    val raw = value?.trim().orEmpty()
    if (raw.isEmpty() || raw == "null") return null
    val numeric = raw.toBigDecimalOrNull()
    if (numeric != null) {
        val longValue = numeric.toLong()
        if (longValue <= 0L) return null
        return if (longValue < 100_000_000_000L) longValue * 1000L else longValue
    }
    val instant = runCatching { Instant.parse(raw) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(raw).toInstant() }.getOrNull()
    if (instant != null) return instant.toEpochMilli()
    val local = runCatching { LocalDateTime.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(raw, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(raw, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) }.getOrNull()
    if (local != null) return local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return runCatching {
        java.time.LocalDate.parse(raw.take(10)).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
}

fun JSONObject.epochMillis(vararg names: String): Long? {
    for (name in names) {
        val parsed = when (val value = opt(name)) {
            is Number -> parseEpochMillis(value.toString())
            is String -> parseEpochMillis(value)
            else -> null
        }
        if (parsed != null) return parsed
    }
    return null
}

fun formatDateLabel(timestampMillis: Long?): String =
    timestampMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            .format(DateTimeFormatter.ofPattern("MM/dd"))
    }.orEmpty()

fun parseResetCaption(value: String?, fallback: String = "重置时间未知"): String {
    if (value.isNullOrBlank()) return fallback
    val parsed = runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: return fallback
    val now = Instant.now()
    val days = ChronoUnit.DAYS.between(now, parsed)
    val hours = ChronoUnit.HOURS.between(now, parsed)
    return when {
        parsed.isBefore(now) -> "即将重置"
        days >= 1 -> "${days} 天后重置"
        hours >= 1 -> "${hours} 小时后重置"
        else -> "即将重置"
    }
}

fun parseDateLabel(value: String?): String {
    if (value.isNullOrBlank()) return ""
    parseEpochMillis(value)?.let { return formatDateLabel(it) }
    return value.trim().take(10)
}

fun currentTimeLabel(): String = java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
