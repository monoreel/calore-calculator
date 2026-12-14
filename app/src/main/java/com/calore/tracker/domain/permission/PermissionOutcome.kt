package com.calore.tracker.domain.permission

/** How a request for an Android permission ended. */
enum class PermissionOutcome {
    GRANTED,

    /** The user said no, and Android will show its question again next time. */
    DENIED,

    /** The user said no for the second time just now: Android will not show its question again. */
    DENIED_FOR_GOOD,

    /**
     * Android showed no question (the user refused it for good earlier), or the question was
     * closed without an answer. Only the phone's settings can allow it now.
     */
    NOT_ASKED,
    ;

    /** Asking again shows nothing: the screen must offer the phone's settings instead. */
    val needsSettings: Boolean get() = this == DENIED_FOR_GOOD || this == NOT_ASKED
}

object PermissionOutcomes {
    /**
     * Android does not say whether it showed its question. It only says, before and after, whether
     * the app "should explain" the permission ([explainBefore], [explainAfter]): that is true only
     * between the first and the second "no".
     */
    fun of(granted: Boolean, explainBefore: Boolean, explainAfter: Boolean): PermissionOutcome = when {
        granted -> PermissionOutcome.GRANTED
        explainAfter -> PermissionOutcome.DENIED
        explainBefore -> PermissionOutcome.DENIED_FOR_GOOD
        else -> PermissionOutcome.NOT_ASKED
    }
}
