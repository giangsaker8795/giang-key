package app.funput.funput.ime.clipboard.model

import java.time.Duration

/** Retention window for an unpinned clipboard entry. */
enum class ClipboardExpiry(
    internal val storageValue: String,
    /** Duration after which an unpinned entry is no longer returned. */
    val duration: Duration,
) {
    /** Retain unpinned entries for one hour. */
    HOUR("hour", Duration.ofHours(1)),

    /** Retain unpinned entries for one day. */
    DAY("day", Duration.ofDays(1)),

    /** Retain unpinned entries for one week. */
    WEEK("week", Duration.ofDays(7)),
    ;

    /** Defaults shared by Settings and the IME. */
    companion object {
        /** Giang Key default: unpinned entries auto-delete after 24 hours. */
        val Default: ClipboardExpiry = DAY

        internal fun fromStorageValue(value: String?): ClipboardExpiry =
            entries.firstOrNull { it.storageValue == value } ?: Default
    }
}
