package ng.nifelux.colonai

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopUrlsTest {
    @Test fun desktopLeavesTheMobileAddress() {
        assertEquals("https://www.youtube.com/watch?v=abc&t=5",
            DesktopUrls.desktop("https://m.youtube.com/watch?v=abc&t=5"))
        assertEquals("https://www.facebook.com/home.php", DesktopUrls.desktop("https://m.facebook.com/home.php"))
        assertEquals("https://www.twitter.com/x", DesktopUrls.desktop("https://mobile.twitter.com/x"))
        assertEquals("https://en.wikipedia.org/wiki/Lagos#History",
            DesktopUrls.desktop("https://en.m.wikipedia.org/wiki/Lagos#History"))
        assertEquals("https://www.bbc.co.uk/news", DesktopUrls.desktop("https://m.bbc.co.uk/news"))
        assertEquals("http://www.example.com:8080/p", DesktopUrls.desktop("http://M.example.com:8080/p"))
    }

    @Test fun otherAddressesStayAsTheyAre() {
        listOf("https://www.youtube.com/", "https://github.com/x", "https://m.com/", "https://example.com/m.html",
            "https://www.google.com/search?q=m.youtube.com", "colon:home", "not a url", "")
            .forEach { assertEquals(it, DesktopUrls.desktop(it)) }
        assertEquals("https://github.com/x", DesktopUrls.mobile("https://github.com/x"))
        assertEquals("https://m.youtube.com/", DesktopUrls.mobile("https://m.youtube.com/"))
    }

    @Test fun mobileGoesBackForTheBigSites() {
        assertEquals("https://m.youtube.com/watch?v=abc", DesktopUrls.mobile("https://www.youtube.com/watch?v=abc"))
        assertEquals("https://m.facebook.com/", DesktopUrls.mobile("https://facebook.com/"))
        assertEquals("https://en.m.wikipedia.org/wiki/Lagos", DesktopUrls.mobile("https://en.wikipedia.org/wiki/Lagos"))
        assertEquals("https://www.wikipedia.org/", DesktopUrls.mobile("https://www.wikipedia.org/"))
    }
}
