package com.myhealth.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val assetApiUrl: String,
    val assetFileName: String,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
}

enum class InstallResult {
    Launched,
    PermissionRequired
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String,
    val url: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

class GitHubUpdateClient(
    private val apiBaseUrl: String = "https://api.github.com",
    private val repo: String = "danilohawila/myhealth-android"
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val noRedirectClient = OkHttpClient.Builder()
        .followRedirects(false)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatestRelease(
        currentVersion: String,
        githubToken: String? = null
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = Request.Builder()
                .url("${apiBaseUrl.trimEnd('/')}/repos/$repo/releases/latest")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()

            githubToken?.trim()?.takeIf { it.isNotEmpty() }?.let { token ->
                reqBuilder.addHeader("Authorization", "Bearer $token")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 404) {
                    throw IllegalStateException(
                        "Release não encontrado (404). Se o repositório for privado, informe um GitHub Token com permissão de leitura em Contents."
                    )
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao consultar GitHub Releases: HTTP ${resp.code}")
                }
                val raw = resp.body?.string().orEmpty()
                val dto = json.decodeFromString<GitHubReleaseDto>(raw)
                val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                    ?: throw IllegalStateException("Nenhum arquivo .apk encontrado no release ${dto.tagName}.")

                val remoteVersion = dto.tagName.trim().removePrefix("v").removePrefix("V")
                if (compareVersions(remoteVersion, currentVersion) > 0) {
                    UpdateCheckResult.UpdateAvailable(
                        ReleaseInfo(
                            tagName = dto.tagName,
                            versionName = remoteVersion,
                            releaseNotes = dto.body.orEmpty().trim(),
                            assetApiUrl = apkAsset.url,
                            assetFileName = apkAsset.name,
                            htmlUrl = dto.htmlUrl
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate(currentVersion)
                }
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        githubToken: String? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val reqBuilder = Request.Builder()
                .url(release.assetApiUrl)
                .addHeader("Accept", "application/octet-stream")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()

            githubToken?.trim()?.takeIf { it.isNotEmpty() }?.let { token ->
                reqBuilder.addHeader("Authorization", "Bearer $token")
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, release.assetFileName)

            noRedirectClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code in listOf(301, 302, 303, 307, 308)) {
                    val location = resp.header("Location")
                        ?: throw IllegalStateException("Redirecionamento sem cabeçalho Location.")
                    val s3Req = Request.Builder().url(location).get().build()
                    client.newCall(s3Req).execute().use { s3Resp ->
                        if (!s3Resp.isSuccessful) {
                            throw IllegalStateException("Falha ao baixar APK: HTTP ${s3Resp.code}")
                        }
                        s3Resp.body?.byteStream()?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        } ?: throw IllegalStateException("Corpo vazio ao baixar APK.")
                    }
                } else if (resp.isSuccessful) {
                    resp.body?.byteStream()?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Corpo vazio ao baixar APK.")
                } else {
                    throw IllegalStateException("Falha ao baixar asset do release: HTTP ${resp.code}")
                }
            }
            outFile
        }
    }

    fun installApk(context: Context, apkFile: File): InstallResult {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return InstallResult.PermissionRequired
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(installIntent)
        return InstallResult.Launched
    }

    companion object {
        fun compareVersions(remote: String, current: String): Int {
            val rParts = remote.trim().removePrefix("v").removePrefix("V")
                .split(".").map { it.toIntOrNull() ?: 0 }
            val cParts = current.trim().removePrefix("v").removePrefix("V")
                .split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(rParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val c = cParts.getOrElse(i) { 0 }
                if (r != c) return r.compareTo(c)
            }
            return 0
        }
    }
}
