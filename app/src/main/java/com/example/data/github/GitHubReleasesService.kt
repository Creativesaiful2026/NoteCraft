package com.example.data.github

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GitHubAssetDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = "",
    @Json(name = "size") val size: Long = 0L,
    @Json(name = "download_count") val downloadCount: Int = 0,
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "id") val id: Long = 0L,
    @Json(name = "tag_name") val tagName: String = "",
    @Json(name = "name") val name: String? = null,
    @Json(name = "body") val body: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "html_url") val htmlUrl: String = "",
    @Json(name = "prerelease") val prerelease: Boolean = false,
    @Json(name = "draft") val draft: Boolean = false,
    @Json(name = "assets") val assets: List<GitHubAssetDto> = emptyList(),
)

interface GitHubReleasesApi {
    @Headers("Accept: application/vnd.github+json")
    @GET("repos/{owner}/{repo}/releases")
    suspend fun getReleases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int = 15,
    ): List<GitHubReleaseDto>
}

class GitHubReleaseRepository(
    private val api: GitHubReleasesApi = createDefaultApi(),
) {
    suspend fun fetchReleases(repoSlug: String): Result<List<GitHubReleaseDto>> {
        return try {
            val cleaned = normalizeSlug(repoSlug)
                ?: return Result.failure(
                    IllegalArgumentException("Enter a valid repository slug like owner/notecraft")
                )
            val (owner, repo) = cleaned
            val releases = api.getReleases(owner, repo)
                .filter { !it.draft }
            Result.success(releases)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLatestAvailableUpdate(
        repoSlug: String,
        currentVersionName: String,
    ): GitHubReleaseDto? {
        return fetchReleases(repoSlug).getOrNull()?.let { releases ->
            val latest = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
            if (latest != null && isNewerVersion(latest.tagName, currentVersionName)) {
                latest
            } else {
                null
            }
        }
    }

    companion object {
        const val DEFAULT_REPO_SLUG = "Creativesaiful2026/NoteCraft"
        private val SLUG_REGEX = Regex("^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$")

        fun normalizeSlug(input: String): Pair<String, String>? {
            val trimmed = input.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removeSuffix(".git")
                .trim('/')
            val match = SLUG_REGEX.matchEntire(trimmed) ?: return null
            return match.groupValues[1] to match.groupValues[2]
        }

        fun isNewerVersion(remoteTag: String, localVersionName: String): Boolean {
            val remoteParts = parseSemVer(remoteTag)
            val localParts = parseSemVer(localVersionName)
            for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }

        private fun parseSemVer(raw: String): List<Int> {
            val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return clean.split(".").map { it.toIntOrNull() ?: 0 }
        }

        private fun createDefaultApi(): GitHubReleasesApi {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val client = OkHttpClient.Builder().build()
            return Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GitHubReleasesApi::class.java)
        }
    }
}
