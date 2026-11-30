package ng.nifelux.colonai

import org.junit.Assert.assertEquals
import org.junit.Test

/** 0.40.0: tabs name themselves Chrome in the client hints (WebIdentity.chromeBrands). */
class WebIdentityTest {
    private fun b(n: String) = WebIdentity.Brand(n, "131", "131.0.6778.39")

    @Test fun webViewBrandBecomesChrome() {
        val out = WebIdentity.chromeBrands(listOf(b("Not_A Brand"), b("Chromium"), b("Android WebView")))
        assertEquals(listOf("Not_A Brand", "Chromium", "Google Chrome"), out.map { it.name })
    }

    @Test fun chromeAddedNextToChromiumWhenNoWebViewBrand() {
        val out = WebIdentity.chromeBrands(listOf(b("Chromium")))
        assertEquals(listOf("Chromium", "Google Chrome"), out.map { it.name })
    }

    @Test fun listWithChromeIsKept() {
        val out = WebIdentity.chromeBrands(listOf(b("Google Chrome"), b("Chromium")))
        assertEquals(listOf("Google Chrome", "Chromium"), out.map { it.name })
    }
}
