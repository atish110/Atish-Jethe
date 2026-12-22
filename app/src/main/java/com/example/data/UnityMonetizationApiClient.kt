package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class UnityMonetizationApiClient {

    suspend fun fetchRevenueReport(
        organizationCoreId: String,
        apiKey: String,
        gameIdFilter: String?,
        range: RevenueRange,
    ): Result<RevenueReport> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOrgId = organizationCoreId.trim()
            val cleanApiKey = apiKey.trim()
            require(cleanOrgId.isNotEmpty() && cleanApiKey.isNotEmpty()) {
                "Organization Core ID and Monetization Stats API Key are required."
            }

            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val endCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            val startCal = (endCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -range.days)
            }

            val query = buildString {
                append("fields=timestamp,revenue_sum,view_count,start_count")
                append("&groupBy=placement")
                append("&scale=day")
                append("&start=").append(URLEncoder.encode(isoFormat.format(startCal.time), "UTF-8"))
                append("&end=").append(URLEncoder.encode(isoFormat.format(endCal.time), "UTF-8"))
                if (!gameIdFilter.isNullOrBlank()) {
                    append("&gameIds=").append(URLEncoder.encode(gameIdFilter.trim(), "UTF-8"))
                }
            }

            val endpoint =
                "https://monetization.api.unity.com/stats/v1/operate/organizations/${URLEncoder.encode(cleanOrgId, "UTF-8")}?$query"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 25_000
                setRequestProperty("Authorization", "Token $cleanApiKey")
                setRequestProperty("Accept", "text/csv")
            }

            try {
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()

                if (status !in 200..299) {
                    val safeBody = CredentialSanitizer.redactMessage(body.take(180), cleanApiKey, cleanOrgId)
                    val friendly = when (status) {
                        401, 403 -> "Authentication failed (HTTP $status). Check your Monetization Stats API Key and Organization Core ID."
                        404 -> "Organization Core ID not found (HTTP 404). Verify it in Unity Cloud → Organization Settings."
                        429 -> "Rate limit reached (HTTP 429). Wait a moment before refreshing."
                        else -> "Unity Reporting API returned HTTP $status${if (safeBody.isNotBlank()) ": $safeBody" else "."}"
                    }
                    throw IllegalStateException(friendly)
                }

                parseCsvReport(body)
            } finally {
                connection.disconnect()
            }
        }
    }

    internal fun parseCsvReport(csvText: String): RevenueReport {
        val lines = csvText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.isEmpty()) {
            return RevenueReport(
                totalImpressions = 0L,
                totalRevenueUsd = 0.0,
                ecpmUsd = 0.0,
                rewardedCompletions = 0L,
                dailyPoints = emptyList(),
                fetchedAtMs = System.currentTimeMillis(),
            )
        }

        val headers = splitCsvLine(lines.first()).map { it.lowercase(Locale.US).trim() }
        val tsIdx = headers.indexOfFirst { it == "timestamp" || it == "date" }
        val revIdx = headers.indexOfFirst { it == "revenue_sum" || it == "revenue" }
        val viewIdx = headers.indexOfFirst { it == "view_count" || it == "views" || it == "impressions" }
        val startIdx = headers.indexOfFirst { it == "start_count" || it == "starts" }
        val placementIdx = headers.indexOfFirst { it.contains("placement") }

        val dailyRevenue = linkedMapOf<String, Double>()
        val dailyImpressions = linkedMapOf<String, Long>()
        val dailyRewarded = linkedMapOf<String, Long>()

        var totalRevenue = 0.0
        var totalImpressions = 0L
        var totalRewardedCompletions = 0L

        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            if (cols.size < headers.size) continue

            val rawDate = if (tsIdx >= 0 && tsIdx < cols.size) cols[tsIdx].take(10) else "Total"
            val revenue = if (revIdx >= 0 && revIdx < cols.size) cols[revIdx].toDoubleOrNull() ?: 0.0 else 0.0
            val views = if (viewIdx >= 0 && viewIdx < cols.size) cols[viewIdx].toDoubleOrNull()?.toLong() ?: 0L else 0L
            val starts = if (startIdx >= 0 && startIdx < cols.size) cols[startIdx].toDoubleOrNull()?.toLong() ?: 0L else 0L
            val placement = if (placementIdx >= 0 && placementIdx < cols.size) cols[placementIdx].lowercase(Locale.US) else ""

            val impressions = if (starts > 0L) starts else views
            val rewardedDone = if (placement.contains("reward")) views else 0L

            totalRevenue += revenue
            totalImpressions += impressions
            totalRewardedCompletions += rewardedDone

            dailyRevenue[rawDate] = (dailyRevenue[rawDate] ?: 0.0) + revenue
            dailyImpressions[rawDate] = (dailyImpressions[rawDate] ?: 0L) + impressions
            dailyRewarded[rawDate] = (dailyRewarded[rawDate] ?: 0L) + rewardedDone
        }

        val sortedDates = dailyRevenue.keys.sorted()
        val points = sortedDates.map { date ->
            DailyRevenuePoint(
                dateLabel = date,
                revenueUsd = dailyRevenue[date] ?: 0.0,
                impressions = dailyImpressions[date] ?: 0L,
                rewardedCompletions = dailyRewarded[date] ?: 0L,
            )
        }

        val ecpm = if (totalImpressions > 0L) {
            (totalRevenue / totalImpressions.toDouble()) * 1000.0
        } else {
            0.0
        }

        return RevenueReport(
            totalImpressions = totalImpressions,
            totalRevenueUsd = totalRevenue,
            ecpmUsd = ecpm,
            rewardedCompletions = totalRewardedCompletions,
            dailyPoints = points,
            fetchedAtMs = System.currentTimeMillis(),
        )
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }
}
