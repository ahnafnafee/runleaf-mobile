package dev.runleaf.mobile.ui.sessionchat

import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.text.UiText

/** Top-of-timeline Syncing pill copy while a cached timeline waits for network confirmation. */
object SessionMessageSyncChrome {
    val statusLabel: UiText = UiText.resource(R.string.timeline_syncing)
}
