package com.myhealth.app.data.update

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateClientTest {
    @Test
    fun compareVersions_handlesSemanticVersions() {
        assertTrue(GitHubUpdateClient.compareVersions("v1.3.4", "1.3.3") > 0)
        assertTrue(GitHubUpdateClient.compareVersions("v1.10.0", "1.9.9") > 0)
        assertEquals(0, GitHubUpdateClient.compareVersions("v1.3.3", "1.3.3"))
        assertTrue(GitHubUpdateClient.compareVersions("v1.3.2", "1.3.3") < 0)
    }

    @Test
    fun checkLatestRelease_returnsUpdateAvailableAndUpToDate() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val jsonBody = """
                {
                  "tag_name": "v1.3.4",
                  "body": "Novidades da versão",
                  "html_url": "https://github.com/danilohawila/myhealth-android/releases/tag/v1.3.4",
                  "assets": [
                    {
                      "name": "app-debug.apk",
                      "url": "https://api.github.com/repos/danilohawila/myhealth-android/releases/assets/123",
                      "browser_download_url": "https://github.com/danilohawila/myhealth-android/releases/download/v1.3.4/app-debug.apk"
                    }
                  ]
                }
            """.trimIndent()
            server.enqueue(MockResponse().setResponseCode(200).setBody(jsonBody))
            server.enqueue(MockResponse().setResponseCode(200).setBody(jsonBody))

            val client = GitHubUpdateClient(apiBaseUrl = server.url("/").toString().trimEnd('/'))

            val updateResult = client.checkLatestRelease("1.3.3").getOrThrow()
            assertTrue(updateResult is UpdateCheckResult.UpdateAvailable)
            val available = updateResult as UpdateCheckResult.UpdateAvailable
            assertEquals("v1.3.4", available.release.tagName)
            assertEquals("app-debug.apk", available.release.assetFileName)

            val upToDateResult = client.checkLatestRelease("1.3.4").getOrThrow()
            assertTrue(upToDateResult is UpdateCheckResult.UpToDate)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun isSafeDownloadUrl_enforcesHttpsExceptLocalhost() {
        assertTrue(GitHubUpdateClient.isSafeDownloadUrl("https://api.github.com/repos/a/b/releases/assets/1"))
        assertTrue(GitHubUpdateClient.isSafeDownloadUrl("http://127.0.0.1:8080/app.apk"))
        assertFalse(GitHubUpdateClient.isSafeDownloadUrl("http://example.com/app.apk"))
        assertFalse(GitHubUpdateClient.isSafeDownloadUrl(""))
    }
}
