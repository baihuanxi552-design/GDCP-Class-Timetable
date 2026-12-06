package cn.gdcp.timetable

import android.webkit.CookieManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class JwImportSessionTest {
    @Test fun closingImporterRetainsWebViewSession() {
        val page = "https://jw.gdcp.edu.cn/"
        val cookies = CookieManager.getInstance()
        val importer = Robolectric.buildActivity(JwImportActivity::class.java).setup()
        cookies.setCookie(page, "test-session=yes; Secure; HttpOnly")
        importer.pause().stop().destroy()

        val reopened = Robolectric.buildActivity(JwImportActivity::class.java).setup()
        try {
            assertEquals("test-session=yes", cookies.getCookie(page))
        } finally {
            reopened.pause().stop().destroy()
        }
    }
}
