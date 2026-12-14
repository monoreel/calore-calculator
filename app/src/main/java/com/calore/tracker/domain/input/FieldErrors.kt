package com.calore.tracker.domain.input

/**
 * When a text field shows its error line. The line takes room, so a line that comes and goes
 * with every key pushes the rest of the screen down and up ("1" is too little for a height,
 * "180" is fine). The rule keeps the screen still while the user types:
 *
 * - a field the user is not in shows its error at once;
 * - a field the user is typing in holds a new error back until they stop for a moment
 *   ([PAUSE_MS]) or leave the field;
 * - an error that is already on the screen stays until the value is right.
 */
object FieldErrors {

    /** How long without a key counts as "stopped typing". */
    const val PAUSE_MS = 1_200L

    fun visible(hasError: Boolean, focused: Boolean, typing: Boolean, shownBefore: Boolean): Boolean =
        hasError && (!focused || !typing || shownBefore)
}
