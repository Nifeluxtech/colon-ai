package ng.nifelux.colonai

import java.net.URI

/**
 * 0.40.1: "Desktop site" also leaves a site's separate mobile address, which a reload would keep: m.youtube.com,
 * m.facebook.com, mobile.twitter.com -> www.; en.m.wikipedia.org -> en.wikipedia.org. Turning it off goes back to
 * the mobile address only for the few big sites that have one (the rest choose by user agent). Pure, unit-tested
 * in DesktopUrlsTest.
 */
object DesktopUrls {
    /** Sites whose mobile pages live on m.<site> (www.<site> -> m.<site>, or <lang>.m.wikipedia.org). */
    private val MOBILE_HOSTS = setOf("youtube.com", "facebook.com")
    private val WIKI = Regex("^([a-z0-9-]+)\\.(wikipedia|wiktionary|wikivoyage|wikibooks)\\.org$")

    /** The desktop form of [url]; [url] itself when it has no mobile address. */
    fun desktop(url: String): String {
        val host = hostOf(url) ?: return url
        val labels = host.split('.')
        val next = when {
            labels.size >= 3 && labels[0] in MOBILE_PREFIXES -> "www." + labels.drop(1).joinToString(".")
            labels.size >= 4 && labels[1] in MOBILE_PREFIXES ->
                (listOf(labels[0]) + labels.drop(2)).joinToString(".") // en.m.wikipedia.org
            else -> return url
        }
        return withHost(url, host, next)
    }

    /** The mobile form of [url] for the sites that need one; [url] itself otherwise. */
    fun mobile(url: String): String {
        val host = hostOf(url) ?: return url
        val bare = host.removePrefix("www.")
        val next = when {
            bare in MOBILE_HOSTS -> "m.$bare"
            !host.startsWith("www.") && WIKI.matches(host) -> WIKI.replace(host, "$1.m.$2.org")
            else -> return url
        }
        return withHost(url, host, next)
    }

    private val MOBILE_PREFIXES = setOf("m", "mobile")

    private fun hostOf(url: String): String? = try {
        val u = URI(url)
        if (u.scheme?.lowercase() in setOf("http", "https")) u.host?.lowercase() else null
    } catch (_: Exception) { null }

    /** [url] with its host [from] (as found, any case) replaced by [to]. */
    private fun withHost(url: String, from: String, to: String): String {
        val at = url.indexOf("://") + 3
        val i = url.indexOf(from, at, ignoreCase = true)
        return if (at < 3 || i < 0) url else url.substring(0, i) + to + url.substring(i + from.length)
    }
}
