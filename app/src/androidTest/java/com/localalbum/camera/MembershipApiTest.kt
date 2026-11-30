package com.localalbum.camera

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

@RunWith(AndroidJUnit4::class)
class MembershipApiTest {
    @Test
    fun sendCodeAndVerifyCodeUseEmailEndpoints() = runBlocking {
        val send = FakeConnection(202, "{\"message\":\"sent\"}")
        val verify = FakeConnection(200, "{\"access_token\":\"access\",\"token_type\":\"Bearer\",\"expires_in\":2592000,\"user\":{\"id\":\"u1\",\"email\":\"a@example.com\"}}")
        val api = api(send, verify)

        api.sendCode("a@example.com")
        assertEquals("POST", send.requestMethod)
        assertEquals("application/json", send.getRequestProperty("Content-Type"))
        assertEquals("{\"email\":\"a@example.com\"}", send.body())
        assertEquals("access", api.verifyCode("a@example.com", "123456"))
        assertEquals("/v1/auth/email/verify-code", verify.requestedUrl?.path)
        assertEquals("{\"email\":\"a@example.com\",\"code\":\"123456\"}", verify.body())
    }

    @Test
    fun accountAndEntitlementsRequireBearerAndRespectServerActiveFlag() = runBlocking {
        val account = FakeConnection(200, "{\"id\":\"u1\",\"email\":\"a@example.com\"}")
        val active = FakeConnection(200, "{\"entitlement\":{\"product_id\":\"annual\",\"source\":\"manual_code\",\"status\":\"active\",\"active\":true,\"valid_until\":null}}")
        val inactive = FakeConnection(200, "{\"entitlement\":{\"product_id\":\"annual\",\"source\":\"manual_code\",\"status\":\"inactive\",\"active\":false,\"valid_until\":0}}")
        val api = api(account, active, inactive)

        assertEquals(MembershipUser("u1", "a@example.com"), api.account("token"))
        assertEquals("Bearer token", account.getRequestProperty("Authorization"))
        assertTrue(api.entitlement("token").active)
        assertFalse(api.entitlement("token").active)
    }

    @Test
    fun redeemAndLogoutSendAuthorizedRequests() = runBlocking {
        val redeem = FakeConnection(200, "{\"message\":\"ok\",\"entitlement\":{\"active\":true,\"status\":\"active\",\"valid_until\":null}}")
        val logout = FakeConnection(200, "{}")
        val api = api(redeem, logout)

        assertTrue(api.redeem("token", "gift-code").active)
        assertEquals("POST", redeem.requestMethod)
        assertEquals("Bearer token", redeem.getRequestProperty("Authorization"))
        assertEquals("{\"code\":\"gift-code\"}", redeem.body())
        api.logout("token")
        assertEquals("/v1/auth/logout", logout.requestedUrl?.path)
        assertEquals("Bearer token", logout.getRequestProperty("Authorization"))
    }

    @Test
    fun unauthorizedAndRateLimitedResponsesAreReported() = runBlocking {
        val unauthorized = api(FakeConnection(401, "{\"error\":{\"code\":\"unauthorized\",\"message\":\"expired\"}}"))
        val unauthorizedError = runCatching { unauthorized.account("old") }.exceptionOrNull() as MembershipException
        assertEquals(401, unauthorizedError.httpStatus)
        assertEquals("expired", unauthorizedError.message)

        val rateLimited = api(FakeConnection(429, "{}"))
        val rateError = runCatching { rateLimited.sendCode("a@example.com") }.exceptionOrNull() as MembershipException
        assertEquals(429, rateError.httpStatus)
        assertTrue(rateError.message.orEmpty().contains("稍后"))
    }

    @Test
    fun rejectedRedeemCodeReturnsServerMessage() = runBlocking {
        val api = api(FakeConnection(400, "{\"error\":{\"code\":\"invalid_code\",\"message\":\"兑换码无效\"}}"))
        val error = runCatching { api.redeem("token", "bad-code") }.exceptionOrNull() as MembershipException
        assertEquals(400, error.httpStatus)
        assertEquals("兑换码无效", error.message)
    }

    @Test
    fun networkFailureCanBeRetriedAndNonHttpsIsRejected() = runBlocking {
        val offline = MembershipApi("https://membership.example") { throw IOException("offline") }
        val networkError = runCatching { offline.sendCode("a@example.com") }.exceptionOrNull() as MembershipException
        assertEquals(null, networkError.httpStatus)
        assertTrue(networkError.message.orEmpty().contains("网络"))

        val insecure = MembershipApi("http://membership.example") { error("must not connect") }
        val configError = runCatching { insecure.sendCode("a@example.com") }.exceptionOrNull() as MembershipException
        assertTrue(configError.message.orEmpty().contains("HTTPS"))
    }

    @Test
    fun updateManifestRequiresHttpsAndValidSha256() {
        val update = UpdateManifest.parse(
            """{"versionCode":43,"versionName":"0.11.26","apkUrl":"https://updates.example/app.apk","sha256":"${"a".repeat(64)}"}""",
        )
        assertEquals(43L, update.versionCode)
        assertEquals("0.11.26", update.versionName)
        assertEquals("https://updates.example/app.apk", update.apkUrl)

        val insecure = runCatching {
            UpdateManifest.parse("""{"versionCode":43,"versionName":"0.11.26","apkUrl":"http://updates.example/app.apk","sha256":"${"a".repeat(64)}"}""")
        }.exceptionOrNull() as AppUpdateException
        assertTrue(insecure.message.orEmpty().contains("HTTPS"))
    }

    @Test
    fun freeCategoryLimitAllowsAtMostThreeAndMembersAreNotLimited() {
        assertTrue(canAddCategories(2, 1, membershipActive = false))
        assertFalse(canAddCategories(2, 2, membershipActive = false))
        assertFalse(canAddCategories(3, 1, membershipActive = false))
        assertTrue(canAddCategories(3, 5, membershipActive = true))
    }

    @Test
    fun offlineMembershipCacheHonorsServerExpiry() {
        val now = 1_800_000_000L
        assertTrue(isMembershipActiveOffline(active = true, validUntil = null, nowEpochSeconds = now))
        assertTrue(isMembershipActiveOffline(active = true, validUntil = now + 1, nowEpochSeconds = now))
        assertFalse(isMembershipActiveOffline(active = true, validUntil = now, nowEpochSeconds = now))
        assertFalse(isMembershipActiveOffline(active = false, validUntil = null, nowEpochSeconds = now))
    }

    private fun api(vararg connections: FakeConnection): MembershipApi {
        val queue = connections.toMutableList()
        return MembershipApi("https://membership.example") { url ->
            queue.removeAt(0).also { it.requestedUrl = url }
        }
    }

    private inner class FakeConnection(status: Int, private val response: String) : HttpURLConnection(URL("https://membership.example")) {
        private val requestBody = ByteArrayOutputStream()
        private val statusCode = status
        var requestedUrl: URL? = null

        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode(): Int = statusCode
        override fun getInputStream() = ByteArrayInputStream(response.toByteArray())
        override fun getErrorStream() = ByteArrayInputStream(response.toByteArray())
        override fun getOutputStream() = requestBody
        fun body() = requestBody.toString(Charsets.UTF_8.name())
    }
}
