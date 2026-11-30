package io.github.unusul.hub.update

/**
 * A GitHub release that carries the app's APK plus [BUILD_INFO], a JSON file `{"build": N}`
 * where N is the versionCode of the APKs in that release.
 */
data class ReleaseSource(
    val owner: String,
    val repo: String,
    val tag: String,
    val apkAsset: String,
) {
    fun assetUrl(name: String) = "https://github.com/$owner/$repo/releases/download/$tag/$name"

    companion object {
        const val BUILD_INFO = "build.json"
    }
}

sealed interface UpdateCheck {
    data class Available(val installed: Long, val latest: Long) : UpdateCheck
    data class UpToDate(val installed: Long) : UpdateCheck
    data class Failed(val error: Exception) : UpdateCheck
}
