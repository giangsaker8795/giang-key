package app.funput.funput.ime.clipboard.controller

import app.funput.funput.ime.clipboard.model.ClipboardEntry

internal data class ClipboardHistoryState(
    /** Toolbar icon/panel visible: active session, not a password or keypad field. */
    val available: Boolean = false,
    /** History recording enabled by the user; panel explains and offers enabling when false. */
    val enabled: Boolean = false,
    val loading: Boolean = false,
    val entries: List<ClipboardEntry> = emptyList(),
)
