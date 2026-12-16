package com.hayalos.launcher

import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Locale

/**
 * Resolves ordinary, publicly exposed HTML5 media for HayCast.
 * It deliberately does not inspect DRM license traffic, app-private APIs, or protected players.
 * The fetched page is kept in memory only; source URLs are never persisted by this resolver.
 */
internal object HayCastMediaResolver {
    private const val MAX_PAGE_BYTES = 2 * 1024 * 1024

    fun resolve(input: String): String? {
        val initial = safeHttpUrl(input) ?: return null
        if (isDirectMedia(initial)) return initial

        val (connection, finalUrl) = openPublicConnection(initial) ?: return null
        return try {
            val type = connection.contentType.orEmpty().lowercase(Locale.ROOT)
            if (isMediaContentType(type) || isDirectMedia(finalUrl)) return finalUrl
            if (!type.contains("html") && !type.contains("xhtml")) return null

            val length = connection.contentLengthLong
            if (length > MAX_PAGE_BYTES) return null
            val bytes = connection.inputStream.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = stream.read(buffer)
                    if (count <= 0) break
                    total += count
                    if (total > MAX_PAGE_BYTES) return null
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            }
            val html = bytes.toString(Charsets.UTF_8)
            extractCandidates(html).asSequence()
                .mapNotNull { candidate -> resolveRelative(finalUrl, candidate) }
                .firstOrNull { candidate -> isDirectMedia(candidate) }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    private fun openPublicConnection(input: String): Pair<HttpURLConnection, String>? {
        var current = input
        repeat(6) { redirectCount ->
            val safe = safeHttpUrl(current) ?: return null
            if (!isPublicDestination(safe)) return null
            val connection = (URL(safe).openConnection() as? HttpURLConnection) ?: return null
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36 HayCast/1.0")
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,video/*,audio/*;q=0.9,*/*;q=0.7")
            connection.setRequestProperty("Range", "bytes=0-${MAX_PAGE_BYTES - 1}")
            connection.connect()
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirectCount >= 5) return null
                current = runCatching { URI(safe).resolve(location).toString() }.getOrNull() ?: return null
            } else {
                return connection to safe
            }
        }
        return null
    }

    internal fun isPublicDestination(raw: String): Boolean = runCatching {
        val uri = URI(raw)
        val host = uri.host?.lowercase(Locale.ROOT) ?: return@runCatching false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return@runCatching false
        val addresses = InetAddress.getAllByName(host)
        addresses.isNotEmpty() && addresses.all { address ->
            if (address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress ||
                address.isSiteLocalAddress || address.isMulticastAddress) return@all false
            val bytes = address.address.map { it.toInt() and 0xff }
            when (address) {
                is Inet4Address -> isPublicIpv4(bytes[0], bytes[1], bytes[2])
                is Inet6Address -> {
                    val mappedIpv4 = bytes.take(10).all { it == 0 } && bytes[10] == 255 && bytes[11] == 255
                    if (mappedIpv4) {
                        isPublicIpv4(bytes[12], bytes[13], bytes[14])
                    } else {
                        val first = bytes[0]
                        val documentationRange = first == 0x20 && bytes[1] == 0x01 && bytes[2] == 0x0d && bytes[3] == 0xb8
                        (first and 0xfe) != 0xfc &&
                            !(first == 0xfe && (bytes[1] and 0xc0) == 0x80) &&
                            !documentationRange
                    }
                }
                else -> true
            }
        }
    }.getOrDefault(false)

    private fun isPublicIpv4(a: Int, b: Int, c: Int): Boolean =
        a != 0 && a != 10 && a != 127 && a < 224 &&
            !(a == 100 && b in 64..127) &&
            !(a == 169 && b == 254) &&
            !(a == 172 && b in 16..31) &&
            !(a == 192 && b == 168) &&
            !(a == 192 && b == 0 && c in 0..2) &&
            !(a == 198 && b in 18..19) &&
            !(a == 198 && b == 51 && c == 100) &&
            !(a == 203 && b == 0 && c == 113)

    private fun safeHttpUrl(raw: String): String? {
        val value = raw.trim().removeSurrounding("\"", "\"")
        if (value.length !in 9..4096) return null
        return runCatching {
            val uri = URI(value)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if (scheme !in setOf("http", "https") || uri.host.isNullOrBlank() ||
                uri.rawUserInfo != null || uri.host.any { it.isWhitespace() }) null
            else uri.toASCIIString().takeIf(::isPublicDestination)
        }.getOrNull()
    }

    private fun isMediaContentType(type: String): Boolean =
        type.startsWith("video/") || type.startsWith("audio/") || type.startsWith("image/") ||
            type.contains("mpegurl") || type.contains("dash+xml") ||
            type.contains("application/vnd.apple.mpegurl")

    private fun isDirectMedia(raw: String): Boolean {
        val url = safeHttpUrl(raw) ?: return false
        val path = runCatching { URI(url).path.orEmpty().lowercase(Locale.ROOT) }.getOrDefault("")
        return listOf(".m3u8", ".mpd", ".mp4", ".m4v", ".mkv", ".webm", ".mov", ".mp3", ".m4a", ".aac", ".ogg", ".opus", ".ts", ".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp")
            .any { path.endsWith(it) }
    }

    private fun extractCandidates(html: String): List<String> {
        val patterns = listOf(
            Regex("""(?is)<meta[^>]+(?:property|name)=[\"'](?:og:video(?::url)?|twitter:player:stream)[\"'][^>]+content=[\"']([^\"']+)[\"']"""),
            Regex("""(?is)<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"'](?:og:video(?::url)?|twitter:player:stream)[\"']"""),
            Regex("""(?is)<(?:video|source)[^>]+(?:src|data-src)=[\"']([^\"']+)[\"']"""),
            Regex("""(?is)["']contentUrl["']\s*:\s*["']([^"']+)["']"""),
            Regex("""(?is)["'](?:file|src|source|hls|dashUrl|streamUrl)["']\s*:\s*["']([^"']+)["']"""),
            Regex("""(?is)<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']"""),
            Regex("""(?is)<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image|twitter:image)["']"""),
            Regex("""(?is)<img[^>]+(?:src|data-src)=["']([^"']+)["']""")
        )
        return patterns.flatMap { pattern -> pattern.findAll(html).map { decodeHtml(it.groupValues[1]) }.toList() }
            .distinct()
    }

    private fun resolveRelative(base: String, candidate: String): String? = runCatching {
        val decoded = candidate.replace("\\/", "/").trim()
        safeHttpUrl(URI(base).resolve(decoded).toString())
    }.getOrNull()

    private fun decodeHtml(value: String): String = value
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&#38;", "&", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .replace("&#x2F;", "/", ignoreCase = true)
}