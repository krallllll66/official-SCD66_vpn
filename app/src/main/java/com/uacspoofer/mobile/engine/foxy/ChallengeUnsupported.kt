package com.uacspoofer.mobile.engine.foxy

class FastlyChallengeError(message: String) : Exception(message)

/** Anti-bot challenges are not solved by the app; the user signs in on Mozilla's own page. */
class FastlyChallengeSolver(@Suppress("UNUSED_PARAMETER") cookieJar: SimpleCookieJar) {
    suspend fun solveAndInstall(
        challengedBody: String? = null,
        challengedOrigin: String? = null,
        userAgent: String = FirefoxAccountHeaders.controlPlaneUserAgent,
    ): Unit = throw FastlyChallengeError("Mozilla asked for a browser check; try another network or try again later")
}
