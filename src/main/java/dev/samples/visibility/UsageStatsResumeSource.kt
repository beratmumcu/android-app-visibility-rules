package dev.samples.visibility

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process

/** Optional adapter for an app that has asked the user for Usage Access. */
@Suppress("DEPRECATION")
internal class UsageStatsResumeSource(private val context: Context) {
    fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val op = AppOpsManager.OPSTR_GET_USAGE_STATS
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(op, Process.myUid(), context.packageName)
        } else {
            ops.checkOpNoThrow(op, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // The simulator omits the manifest permission. Host apps declare it and grant Usage Access.
    @SuppressLint("MissingPermission")
    fun latestResume(startMs: Long, endMs: Long): Result<ForegroundResume?> = runCatching {
        check(hasUsageAccess()) { "Usage Access is required" }
        val manager = requireNotNull(context.getSystemService(UsageStatsManager::class.java))
        val events = requireNotNull(manager.queryEvents(startMs, endMs))
        val resumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        val event = UsageEvents.Event()
        var latest: ForegroundResume? = null
        while (events.getNextEvent(event)) {
            val owner = event.packageName
            if (event.eventType == resumed && !owner.isNullOrBlank() &&
                event.timeStamp >= (latest?.timestampMs ?: 0L)
            ) {
                latest = ForegroundResume(owner, event.timeStamp)
            }
        }
        latest
    }
}
