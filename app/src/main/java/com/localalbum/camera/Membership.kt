package com.localalbum.camera

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class MembershipUser(val id: String, val email: String)
internal data class MembershipEntitlement(
    val productId: String?,
    val source: String?,
    val status: String,
    val active: Boolean,
    val validUntil: Long?,
)

internal data class MembershipSnapshot(
    val user: MembershipUser,
    val entitlement: MembershipEntitlement,
)

/**
 * Pro 功能全部开放：不登录、不校验权益也能用全部功能。
 * 想恢复会员校验时改回 false 即可，入口与额度限制会一起回来。
 */
internal const val PRO_FEATURES_UNLOCKED = true

internal fun isMembershipActiveOffline(active: Boolean, validUntil: Long?, nowEpochSeconds: Long): Boolean =
    active && (validUntil == null || validUntil > nowEpochSeconds)

internal class MembershipException(
    val httpStatus: Int?,
    message: String,
) : Exception(message)

internal class MembershipApi(
    private val baseUrl: String,
    private val connectionFactory: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    suspend fun sendCode(email: String) = request("POST", "/v1/auth/email/send-code", body = JSONObject().put("email", email))

    suspend fun verifyCode(email: String, code: String): String {
        val response = request("POST", "/v1/auth/email/verify-code", body = JSONObject().put("email", email).put("code", code))
        return response.getJSONObject("user").let { user ->
            val token = response.optString("access_token")
            if (token.isBlank()) throw MembershipException(null, "服务端未返回登录令牌")
            token
        }
    }

    suspend fun account(token: String): MembershipUser {
        val response = request("GET", "/v1/me", token = token)
        return MembershipUser(response.optString("id"), response.optString("email"))
    }

    suspend fun entitlement(token: String): MembershipEntitlement {
        val response = request("GET", "/v1/entitlements", token = token).getJSONObject("entitlement")
        return MembershipEntitlement(
            productId = response.optString("product_id").takeIf(String::isNotBlank),
            source = response.optString("source").takeIf(String::isNotBlank),
            status = response.optString("status", "inactive"),
            active = response.optBoolean("active", false),
            validUntil = if (response.isNull("valid_until")) null else response.optLong("valid_until"),
        )
    }

    suspend fun redeem(token: String, code: String): MembershipEntitlement {
        val response = request("POST", "/v1/membership/redeem", token, JSONObject().put("code", code))
        val entitlement = response.getJSONObject("entitlement")
        return MembershipEntitlement(
            productId = entitlement.optString("product_id").takeIf(String::isNotBlank),
            source = entitlement.optString("source").takeIf(String::isNotBlank),
            status = entitlement.optString("status", "inactive"),
            active = entitlement.optBoolean("active", false),
            validUntil = if (entitlement.isNull("valid_until")) null else entitlement.optLong("valid_until"),
        )
    }

    suspend fun logout(token: String) {
        request("POST", "/v1/auth/logout", token = token)
    }

    private suspend fun request(
        method: String,
        path: String,
        token: String? = null,
        body: JSONObject? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        val root = baseUrl.trim().trimEnd('/')
        if (!root.startsWith("https://", ignoreCase = true)) {
            throw MembershipException(null, "会员服务尚未配置 HTTPS 地址")
        }
        val connection = try {
            connectionFactory(URL(root + path))
        } catch (_: Exception) {
            throw MembershipException(null, "无法连接会员服务，请检查网络后重试")
        }
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
            }
            if (!token.isNullOrBlank()) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val errorMessage = runCatching { JSONObject(responseText).getJSONObject("error").optString("message") }.getOrNull()
                val fallback = when (status) {
                    401 -> "登录已失效，请重新登录"
                    429 -> "操作太频繁，请稍后再试"
                    else -> "会员服务暂不可用，请稍后重试"
                }
                throw MembershipException(status, errorMessage?.takeIf(String::isNotBlank) ?: fallback)
            }
            if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
        } catch (error: MembershipException) {
            throw error
        } catch (_: Exception) {
            throw MembershipException(null, "会员服务连接失败，请检查网络后重试")
        } finally {
            connection.disconnect()
        }
    }
}

internal object MembershipTokenStore {
    private const val PREFS = "membership_secure_session"
    private const val TOKEN = "access_token"
    private const val ENTITLEMENT_ACTIVE = "entitlement_active"
    private const val ENTITLEMENT_VALID_UNTIL = "entitlement_valid_until"

    private fun preferences(context: Context) = EncryptedSharedPreferences.create(
        context,
        PREFS,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun load(context: Context): String? = runCatching { preferences(context).getString(TOKEN, null) }.getOrNull()

    fun save(context: Context, token: String) {
        preferences(context).edit().putString(TOKEN, token).apply()
    }

    fun saveEntitlement(context: Context, entitlement: MembershipEntitlement) {
        preferences(context).edit()
            .putBoolean(ENTITLEMENT_ACTIVE, entitlement.active)
            .putLong(ENTITLEMENT_VALID_UNTIL, entitlement.validUntil ?: 0L)
            .apply()
    }

    fun isEntitlementActive(context: Context, nowEpochSeconds: Long = System.currentTimeMillis() / 1000): Boolean {
        if (PRO_FEATURES_UNLOCKED) return true
        val prefs = runCatching { preferences(context) }.getOrNull() ?: return false
        val active = prefs.getBoolean(ENTITLEMENT_ACTIVE, false)
        val validUntil = prefs.getLong(ENTITLEMENT_VALID_UNTIL, 0L)
        return isMembershipActiveOffline(active, validUntil.takeIf { it != 0L }, nowEpochSeconds)
    }

    fun clearEntitlement(context: Context) {
        runCatching {
            preferences(context).edit()
                .remove(ENTITLEMENT_ACTIVE)
                .remove(ENTITLEMENT_VALID_UNTIL)
                .apply()
        }
    }

    fun clear(context: Context) {
        runCatching {
            preferences(context).edit()
                .remove(TOKEN)
                .remove(ENTITLEMENT_ACTIVE)
                .remove(ENTITLEMENT_VALID_UNTIL)
                .apply()
        }
    }
}
