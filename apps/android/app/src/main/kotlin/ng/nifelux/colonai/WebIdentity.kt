package ng.nifelux.colonai

import android.annotation.SuppressLint
import android.webkit.WebSettings
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/**
 * 0.40.0: browser tabs (Colon Browser and Colon AI's panel) present themselves as Chrome, the way YouTube and Google
 * expect a browser to. Besides the user agent (UserAgents), a WebView gives itself away twice: the X-Requested-With
 * header naming the app on every request, and the "Android WebView" brand in the Sec-CH-UA client hints. Both are
 * dropped where the device's WebView allows it; older WebViews keep them and nothing breaks.
 */
object WebIdentity {
    // The header allow-list is marked restricted in androidx.webkit 1.12 but is public on the WebView side.
    @SuppressLint("RestrictedApi")
    fun apply(s: WebSettings, desktop: Boolean) {
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
                WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
            }
        } catch (_: Exception) { /* not on this WebView */ }
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
            val now = WebSettingsCompat.getUserAgentMetadata(s)
            val brands = chromeBrands(now.brandVersionList.map { Brand(it.brand, it.majorVersion, it.fullVersion) })
                .map {
                    UserAgentMetadata.BrandVersion.Builder().setBrand(it.name).setMajorVersion(it.major)
                        .setFullVersion(it.full).build()
                }
            val b = UserAgentMetadata.Builder(now).setBrandVersionList(brands).setMobile(!desktop)
            if (desktop) b.setPlatform("Linux")
            WebSettingsCompat.setUserAgentMetadata(s, b.build())
        } catch (_: Exception) { /* not on this WebView */ }
    }

    data class Brand(val name: String, val major: String, val full: String)

    /** Pure: "Android WebView" becomes "Google Chrome"; Chromium and the made-up GREASE brand stay. */
    fun chromeBrands(list: List<Brand>): List<Brand> {
        val out = list.map { if (it.name.contains("WebView", ignoreCase = true)) it.copy(name = CHROME) else it }
        if (out.any { it.name == CHROME }) return out
        val chromium = out.firstOrNull { it.name == "Chromium" } ?: return out
        return out + chromium.copy(name = CHROME)
    }

    const val CHROME = "Google Chrome"
}
