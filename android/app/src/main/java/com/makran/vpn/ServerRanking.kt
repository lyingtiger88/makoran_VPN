package com.makran.vpn

import org.json.JSONObject
import java.net.URI
import java.net.Socket
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class ServerProfile(
    val name: String,
    val host: String,
    val port: Int,
    val protocol: String,
    val rawConfig: String
)

data class ProbeResult(
    val server: ServerProfile,
    val latencyMs: Long?,
    val successRate: Double,
    val score: Int
)

object ServerRanking {
    fun parse(raw: String): ServerProfile? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        return try {
            if (value.startsWith("vmess://", true)) {
                val payload = value.substringAfter("://").substringBefore('#')
                val decoded = decodeBase64(payload)
                val json = JSONObject(decoded)
                val host = json.optString("add").takeIf { it.isNotBlank() } ?: return null
                val port = json.optString("port").toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
                val name = json.optString("ps").ifBlank { host }
                ServerProfile(name, host, port, "vmess", value)
            } else {
                val uri = URI(value)
                val protocol = uri.scheme?.lowercase() ?: return null
                if (protocol !in setOf("vless", "trojan", "ss")) return null
                val host = uri.host ?: return null
                val port = uri.port.takeIf { it in 1..65535 } ?: return null
                val name = uri.fragment?.let { java.net.URLDecoder.decode(it, "UTF-8") }?.ifBlank { host } ?: host
                ServerProfile(name, host, port, protocol, value)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase64(value: String): String {
        val normalized = value.replace('-', '+').replace('_', '/')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return String(android.util.Base64.decode(padded, android.util.Base64.DEFAULT), Charsets.UTF_8)
    }

    fun probe(server: ServerProfile): ProbeResult {
        val samples = mutableListOf<Long>()
        repeat(3) {
            try {
                val start = System.nanoTime()
                Socket().use {
                    it.tcpNoDelay = true
                    it.connect(InetSocketAddress(server.host, server.port), 1800)
                }
                samples.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start))
            } catch (_: Exception) {
                // A failed TCP attempt is recorded as endpoint unavailability.
            }
        }
        val median = samples.sorted().let { if (it.isEmpty()) null else it[it.size / 2] }
        val ratio = samples.size / 3.0
        val score = if (median == null) 0 else
            (ratio * 70.0 + 30.0 * 180.0 / (median + 180.0)).toInt().coerceIn(0, 100)
        return ProbeResult(server, median, ratio, score)
    }

    fun rank(servers: List<ServerProfile>): List<ProbeResult> {
        val pool = Executors.newFixedThreadPool(6)
        return try {
            servers.take(60)
                .map { pool.submit<ProbeResult> { probe(it) } }
                .mapNotNull { runCatching { it.get(10, TimeUnit.SECONDS) }.getOrNull() }
                .sortedWith(compareByDescending<ProbeResult> { it.score }.thenBy { it.latencyMs ?: Long.MAX_VALUE })
        } finally {
            pool.shutdownNow()
        }
    }
}
