package com.localalbum.camera

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

internal data class AppUpdate(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
)

internal sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Available(val update: AppUpdate) : UpdateCheckResult
}

internal class AppUpdateException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal object UpdateManifest {
    fun parse(json: String): AppUpdate {
        val obj = JSONObject(json)
        val versionCode = obj.optLong("versionCode", -1L)
        val versionName = obj.optString("versionName").trim()
        val apkUrl = obj.optString("apkUrl").trim()
        val sha256 = obj.optString("sha256").replace(":", "").lowercase()
        if (versionCode <= 0 || versionName.isBlank()) throw AppUpdateException("更新清单版本信息无效")
        if (!apkUrl.startsWith("https://", ignoreCase = true)) throw AppUpdateException("更新 APK 地址必须使用 HTTPS")
        if (!sha256.matches(Regex("[0-9a-f]{64}"))) throw AppUpdateException("更新清单 SHA-256 格式无效")
        return AppUpdate(versionCode, versionName, apkUrl, sha256)
    }
}

internal class AppUpdateClient(
    private val context: Context,
    private val manifestUrl: String,
    private val connectionFactory: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    suspend fun check(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (manifestUrl.isBlank()) return@withContext UpdateCheckResult.NotConfigured
        requireHttps(manifestUrl)
        val manifest = requestText(manifestUrl)
        val update = UpdateManifest.parse(manifest)
        val currentVersion = if (android.os.Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
        if (update.versionCode > currentVersion) UpdateCheckResult.Available(update) else UpdateCheckResult.UpToDate
    }

    suspend fun download(update: AppUpdate): File = withContext(Dispatchers.IO) {
        requireHttps(update.apkUrl)
        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(folder, "update-${update.versionCode}.apk")
        val temp = File(folder, "update-${update.versionCode}.part")
        val connection = openFollowingHttpsRedirects(update.apkUrl)
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw AppUpdateException("下载更新失败（HTTP $status）")
            val length = connection.contentLengthLong
            if (length > MAX_APK_BYTES) throw AppUpdateException("更新文件超过大小限制")
            connection.inputStream.use { input ->
                temp.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_APK_BYTES) throw AppUpdateException("更新文件超过大小限制")
                        output.write(buffer, 0, count)
                    }
                }
            }
            val actualHash = temp.inputStream().use { stream ->
                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            }
            if (!actualHash.equals(update.sha256, ignoreCase = true)) throw AppUpdateException("更新文件校验失败，未启动安装")
            validatePackageAndSigner(temp, update)
            if (apk.exists()) apk.delete()
            if (!temp.renameTo(apk)) throw AppUpdateException("无法保存更新文件")
            apk
        } catch (error: AppUpdateException) {
            throw error
        } catch (error: Exception) {
            throw AppUpdateException("更新下载失败，请检查网络后重试", error)
        } finally {
            temp.delete()
            connection.disconnect()
        }
    }

    private fun validatePackageAndSigner(apk: File, update: AppUpdate) {
        val archive = if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
        } ?: throw AppUpdateException("下载文件不是有效的 Android 安装包")
        if (archive.packageName != context.packageName) throw AppUpdateException("更新包名与当前应用不匹配")
        val archiveVersion = if (android.os.Build.VERSION.SDK_INT >= 28) archive.longVersionCode else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (archiveVersion != update.versionCode) throw AppUpdateException("更新包版本与更新清单不匹配")
        val installed = if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }
        val installedSigners = installed.signingInfo?.apkContentsSigners.orEmpty()
        val updateSigners = archive.signingInfo?.apkContentsSigners.orEmpty()
        if (installedSigners.isEmpty() || updateSigners.isEmpty()) throw AppUpdateException("无法验证应用签名")
        val installedHashes = installedSigners.map { sha256(it.toByteArray()) }.toSet()
        if (updateSigners.none { sha256(it.toByteArray()) in installedHashes }) {
            throw AppUpdateException("更新签名与当前应用不一致，已取消安装")
        }
    }

    private suspend fun requestText(url: String): String = withContext(Dispatchers.IO) {
        val connection = open(url)
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = false
            val status = connection.responseCode
            if (status !in 200..299) throw AppUpdateException("检查更新失败（HTTP $status）")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (error: AppUpdateException) {
            throw error
        } catch (error: Exception) {
            throw AppUpdateException("检查更新失败，请检查网络后重试", error)
        } finally {
            connection.disconnect()
        }
    }

    private fun open(address: String): HttpURLConnection = try {
        connectionFactory(URL(address))
    } catch (error: Exception) {
        throw AppUpdateException("更新服务地址无效", error)
    }

    private fun openFollowingHttpsRedirects(address: String): HttpURLConnection {
        var current = URL(address)
        repeat(6) {
            if (!current.protocol.equals("https", ignoreCase = true)) {
                throw AppUpdateException("更新下载跳转不是 HTTPS，已取消下载")
            }
            val connection = open(current.toString())
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            val status = connection.responseCode
            if (status in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw AppUpdateException("更新下载地址跳转无效")
                current = try {
                    URL(current, location)
                } catch (error: Exception) {
                    throw AppUpdateException("更新下载地址跳转无效", error)
                }
            } else {
                return connection
            }
        }
        throw AppUpdateException("更新下载跳转次数过多")
    }

    private fun requireHttps(address: String) {
        if (!address.startsWith("https://", ignoreCase = true)) throw AppUpdateException("更新服务必须使用 HTTPS")
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        private const val MAX_APK_BYTES = 300L * 1024L * 1024L
    }
}

internal fun canInstallUnknownApps(context: Context): Boolean =
    android.os.Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

internal fun openUnknownAppsSettings(context: Context) {
    if (android.os.Build.VERSION.SDK_INT >= 26) {
        context.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
        })
    }
}

internal fun launchUpdateInstaller(context: Context, apk: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
    context.startActivity(Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    })
}
