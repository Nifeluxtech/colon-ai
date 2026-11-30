package ng.nifelux.colonai

/**
 * The new-tab page (0.40.1 premium look): the Colon Browser mark, a search box with Study / Developer / Research
 * search targets, the "Hey Colon" card, Quick Access tiles, the user's bookmarks and the Browser Tools row. Static
 * HTML with no script and no network assets (HomeStyle holds the CSS and inline SVG), loaded with
 * loadDataWithBaseURL, so it works offline. Pure, unit-tested (escaping, actions) in HomePageTest.
 *
 * The assistant card and the tools row are `colon:` links that only the screen showing the page acts on
 * ([action], BrowserWeb, BrowserHost.onHomeAction); a screen that doesn't handle them passes actions = false and
 * the page leaves them out (Colon AI's in-chat browser panel).
 */
object HomePage {
    const val ACTION_PREFIX = "colon:"
    const val ASSISTANT = "assistant"
    const val TABS = "tabs"
    const val BOOKMARKS = "bookmarks"
    const val HISTORY = "history"
    const val DOWNLOADS = "downloads"
    const val PRIVATE = "private"
    val ACTIONS = setOf(ASSISTANT, TABS, BOOKMARKS, HISTORY, DOWNLOADS, PRIVATE)

    /** A Quick Access tile: a real site, drawn as a coloured square with a letter or a small inline icon. */
    data class Site(val name: String, val url: String, val color: String, val glyph: String, val ink: String = "#fff")

    val QUICK = listOf(
        Site("Google", "https://www.google.com/", "#FFFFFF", "<b class=\"g\">G</b>", "#4285F4"),
        Site("YouTube", "https://m.youtube.com/", "#FF0033", HomeStyle.PLAY),
        Site("WhatsApp", "https://web.whatsapp.com/", "#25D366", HomeStyle.BUBBLE),
        Site("Facebook", "https://m.facebook.com/", "#1877F2", "<b>f</b>"),
        Site("X", "https://x.com/", "#000000", "<b>X</b>"),
        Site("Wikipedia", "https://www.wikipedia.org/", "#FFFFFF", "<b class=\"serif\">W</b>", "#111111"),
        Site("ChatGPT", "https://chatgpt.com/", "#10A37F", HomeStyle.SPARKLE),
        Site("Gmail", "https://mail.google.com/", "#FFFFFF", "<b>M</b>", "#EA4335"),
        Site("Netflix", "https://www.netflix.com/", "#141414", "<b>N</b>", "#E50914"),
        Site("Jumia", "https://www.jumia.com.ng/", "#F68B1E", "<b>J</b>"),
    )

    /** Search targets: each takes the box's `q` like Google does (Enter still searches Google). */
    data class Mode(val label: String, val site: String, val action: String, val icon: String)

    val MODES = listOf(
        Mode("Study", "Scholar", "https://scholar.google.com/scholar", HomeStyle.CAP),
        Mode("Developer", "Stack Overflow", "https://stackoverflow.com/search", HomeStyle.CODE),
        Mode("Research", "Perplexity", "https://www.perplexity.ai/search", HomeStyle.SEARCH),
    )

    /**
     * The home-page action a tapped link asks for, or null. Only a user's tap ([gesture]) on the home page itself
     * ([pageUrl] is UrlRules.HOME) counts, so no web page can open the browser's own screens.
     */
    fun action(url: String?, pageUrl: String?, gesture: Boolean): String? {
        if (!gesture || pageUrl != UrlRules.HOME || url == null) return null
        if (!url.startsWith(ACTION_PREFIX, ignoreCase = true)) return null
        return url.substring(ACTION_PREFIX.length).lowercase().takeIf { it in ACTIONS }
    }

    fun html(bookmarks: List<BrowserStore.Entry>, dark: Boolean, private: Boolean = false,
             separateCookies: Boolean = true, actions: Boolean = false): String {
        val parts = mapOf(
            "VARS" to HomeStyle.palette(dark, private),
            "CSS" to HomeStyle.CSS,
            "MODE" to if (private) "private" else "normal",
            "LOGO" to if (private) HomeStyle.LOGO_PRIVATE else HomeStyle.LOGO,
            "BADGE" to if (private) "<span class=\"badge\">${HomeStyle.LOCK}Private tab</span>" else "",
            "TAG" to if (private) "Nothing you visit here is saved to history." else "Browse Smarter. Do More.",
            "MODES" to MODES.joinToString("") { modeButton(it) },
            "ASSISTANT" to if (actions) HomeStyle.ASSISTANT_CARD else "",
            "QUICK" to QUICK.joinToString("") { siteTile(it) },
            "BOOKMARKS" to bookmarkSection(bookmarks),
            "TOOLS" to if (actions) HomeStyle.TOOLS else "",
            "FOOTER" to footer(private, separateCookies),
        )
        // One pass: text put in (a bookmark's title) is never scanned again for markers.
        return Regex("<!--([A-Z]+)-->").replace(HomeStyle.TEMPLATE) { m -> parts[m.groupValues[1]] ?: "" }
    }

    private fun modeButton(m: Mode): String =
        "<button type=\"submit\" formaction=\"${m.action}\" title=\"Search ${m.site}\">${m.icon}" +
            "<span><b>${m.label}</b><small>${m.site}</small></span></button>"

    private fun siteTile(s: Site): String =
        "<a class=\"tile\" href=\"${s.url}\"><i style=\"background:${s.color};color:${s.ink}\">${s.glyph}</i>" +
            "<span>${s.name}</span></a>"

    /** The user's bookmarks as letter tiles (escaped: titles and URLs come from web pages). */
    fun bookmarkSection(bookmarks: List<BrowserStore.Entry>): String {
        if (bookmarks.isEmpty()) return ""
        val tiles = bookmarks.take(10).joinToString("") { b ->
            val label = b.title.ifBlank { UrlRules.originOf(b.url)?.substringAfter("://") ?: b.url }
            val letter = label.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '•'
            "<a class=\"tile\" href=\"${UrlRules.html(b.url)}\"><i class=\"mark\" style=\"background:" +
                "${avatarColor(b.url)}\">${UrlRules.html(letter.toString())}</i>" +
                "<span>${UrlRules.html(label.take(40))}</span></a>"
        }
        return "<section><h2>${HomeStyle.STAR}Your bookmarks</h2><div class=\"grid\">$tiles</div></section>"
    }

    /** A steady colour per site for letter avatars (the same palette the native lists use). */
    fun avatarColor(key: String): String {
        val host = UrlRules.originOf(key)?.substringAfter("://") ?: key
        return AVATARS[Math.floorMod(host.hashCode(), AVATARS.size)]
    }

    val AVATARS = listOf("#3D6BFF", "#0EA5E9", "#8B5CF6", "#F97316", "#10B981", "#EC4899", "#EAB308", "#6366F1")

    /** The line at the bottom: what this tab keeps (private tabs say exactly what is and isn't separated). */
    fun footer(private: Boolean, separateCookies: Boolean): String = when {
        !private -> "Colon Browser · your history and bookmarks stay on this phone"
        separateCookies -> "Private tab · no history is saved, and its cookies and site data are deleted when you " +
            "close your last private tab"
        else -> "Private tab · no history is saved. This phone's WebView can't keep a private tab's cookies " +
            "apart from your other tabs"
    }
}
