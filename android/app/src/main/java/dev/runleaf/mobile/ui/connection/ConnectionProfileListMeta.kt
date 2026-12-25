package dev.runleaf.mobile.ui.connection

import dev.runleaf.mobile.domain.connection.ConnectionProfile
import dev.runleaf.mobile.ui.components.RunleafListItemStatus
import dev.runleaf.mobile.ui.components.RunleafListItemStatusTone

internal fun ConnectionProfile.listCaption(isActive: Boolean): String? = serverProtocol?.takeIf { isActive }?.apiCaption

/**
 * [activeLabel] is the localised "Active" text (`R.string.servers_status_active`). [signInFailedLabel],
 * when set, replaces it on the active server whose sign-in failed.
 */
internal fun ConnectionProfile.listStatus(
    isActive: Boolean,
    activeLabel: String,
    signInFailedLabel: String? = null,
): RunleafListItemStatus? =
    when {
        isActive && signInFailedLabel != null -> RunleafListItemStatus(signInFailedLabel, RunleafListItemStatusTone.Error)
        isActive -> RunleafListItemStatus(activeLabel, RunleafListItemStatusTone.Interactive)
        else -> serverProtocol?.let { RunleafListItemStatus(it.shortLabel, RunleafListItemStatusTone.Info) }
    }
