package dev.samples.visibility

internal enum class OverlayAction { SHOW, HIDE, PIN_TO_CORNER }

internal data class OverlayDecision(
    val foregroundPackage: String?,
    val action: OverlayAction
)

/** Tracks the foreground in memory and applies deterministic hide/pin precedence. */
internal class AppVisibilityRules(private val ownPackage: String) {
    private val foreground = ForegroundAppTracker()

    fun poll(
        nowMs: Long,
        enabled: Boolean,
        hasUsageAccess: Boolean,
        hiddenPackages: Set<String>,
        pinnedPackages: Set<String>,
        query: (Long, Long) -> Result<ForegroundResume?>
    ): OverlayDecision {
        if (!enabled || !hasUsageAccess || (hiddenPackages.isEmpty() && pinnedPackages.isEmpty())) {
            foreground.clear()
            return OverlayDecision(null, OverlayAction.SHOW)
        }
        val pkg = foreground.update(nowMs, query)
        val action = when {
            pkg == null || pkg == ownPackage -> OverlayAction.SHOW
            pkg in hiddenPackages -> OverlayAction.HIDE
            pkg in pinnedPackages -> OverlayAction.PIN_TO_CORNER
            else -> OverlayAction.SHOW
        }
        return OverlayDecision(pkg, action)
    }
}
