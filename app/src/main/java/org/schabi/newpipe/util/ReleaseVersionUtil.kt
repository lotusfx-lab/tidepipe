package org.schabi.newpipe.util

import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object ReleaseVersionUtil {
    // TidePipe privacy: automatic update checks are disabled by design.
    // TidePipe never contacts an update server (no periodic "phone home" to
    // discover new versions). Updates are installed manually from the channel
    // the user obtained TidePipe from (GitHub Releases / F-Droid / the user's
    // own build). Keeping this `false` also hides the upstream update
    // settings screens, which point at TeamNewPipe's signed-release channel.
    // The expiry helpers below are retained because NewVersionWorker and its
    // unit tests still reference them; they are unreachable in TidePipe.
    val isReleaseApk: Boolean = false

    fun isLastUpdateCheckExpired(expiry: Long): Boolean {
        return Instant.ofEpochSecond(expiry) < Instant.now()
    }

    /**
     * Coerce expiry date time in between 6 hours and 72 hours from now
     *
     * @return Epoch second of expiry date time
     */
    fun coerceUpdateCheckExpiry(expiryString: String?): Long {
        val nowPlus6Hours = ZonedDateTime.now().plusHours(6)
        val expiry = expiryString?.let {
            ZonedDateTime.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(it))
                .coerceIn(nowPlus6Hours, nowPlus6Hours.plusHours(66))
        } ?: nowPlus6Hours
        return expiry.toEpochSecond()
    }
}
