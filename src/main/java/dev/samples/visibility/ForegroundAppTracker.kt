package dev.samples.visibility

internal data class ForegroundResume(val packageName: String, val timestampMs: Long)

/** Remembers the last resumed package in memory across polls with no new activity events. */
internal class ForegroundAppTracker {
    private var lastQueryMs: Long? = null
    private var mostRecentResume: ForegroundResume? = null

    fun update(
        nowMs: Long,
        query: (startMs: Long, endMs: Long) -> Result<ForegroundResume?>
    ): String? {
        val previousQuery = lastQueryMs
        if (previousQuery != null && nowMs < previousQuery) clear()
        val earliest = (nowMs - INITIAL_LOOKBACK_MS).coerceAtLeast(0L)
        val startMs = maxOf(lastQueryMs?.minus(QUERY_OVERLAP_MS) ?: earliest, earliest)
        val resume = query(startMs, nowMs).getOrElse { return mostRecentResume?.packageName }
        val previous = mostRecentResume
        if (resume != null && (previous == null || resume.timestampMs >= previous.timestampMs)) {
            mostRecentResume = resume
        }
        lastQueryMs = nowMs
        return mostRecentResume?.packageName
    }

    fun clear() {
        lastQueryMs = null
        mostRecentResume = null
    }

    private companion object {
        const val QUERY_OVERLAP_MS = 5_000L
        const val INITIAL_LOOKBACK_MS = 24 * 60 * 60 * 1000L
    }
}
