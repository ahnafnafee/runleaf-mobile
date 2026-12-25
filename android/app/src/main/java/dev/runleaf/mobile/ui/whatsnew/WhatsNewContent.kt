package dev.runleaf.mobile.ui.whatsnew

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.releasenotes.ReleaseNote
import dev.runleaf.mobile.domain.releasenotes.ReleaseNoteItem
import dev.runleaf.mobile.domain.releasenotes.ReleaseNoteKind
import dev.runleaf.mobile.ui.components.RunleafFeatureItem
import dev.runleaf.mobile.ui.components.RunleafFeatureItemTone
import dev.runleaf.mobile.ui.components.RunleafSectionHeader
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** The app icon closest to a release-notes icon key; an unknown key reads as the sparkle. */
internal fun releaseNoteIcon(key: String): ImageVector =
    when (key) {
        "edit" -> RunleafIcons.Edit
        "goal" -> RunleafIcons.Target
        "agent" -> RunleafIcons.Agent
        "image" -> RunleafIcons.Image
        "note" -> RunleafIcons.Description
        "search" -> RunleafIcons.Search
        "keyboard" -> RunleafIcons.Keyboard
        "attach" -> RunleafIcons.Paperclip
        "text-select" -> RunleafIcons.TextSelect
        "chat" -> RunleafIcons.MessageSquare
        "time" -> RunleafIcons.Clock
        "sheet" -> RunleafIcons.ExpandContent
        "server" -> RunleafIcons.Cloud
        "send" -> RunleafIcons.ArrowUpward
        "fix" -> RunleafIcons.Wrench
        "code" -> RunleafIcons.Code
        "qr" -> RunleafIcons.QrCode
        "git-branch" -> RunleafIcons.GitBranch
        "list" -> RunleafIcons.List
        "terminal" -> RunleafIcons.Terminal
        "slash" -> RunleafIcons.Slash
        "lock" -> RunleafIcons.Lock
        "archive" -> RunleafIcons.Archive
        "folder" -> RunleafIcons.Folder
        "sidebar" -> RunleafIcons.Sidebar
        "mic" -> RunleafIcons.Mic
        "at-sign" -> RunleafIcons.AtSign
        "fork" -> RunleafIcons.GitFork
        "feedback" -> RunleafIcons.RateReview
        "phone" -> RunleafIcons.Smartphone
        "star" -> RunleafIcons.Star
        else -> WhatsNewSparkleIcon
    }

/** The What's new eyebrow and the icon for an unknown key. */
internal val WhatsNewSparkleIcon: ImageVector
    get() = RunleafIcons.Sparkles

/** One release's items: new, then improved, then a Fixes header over the fixes. */
@Composable
internal fun WhatsNewReleaseItems(
    release: ReleaseNote,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        release.highlights.forEach { item -> WhatsNewItemRow(item) }
        val fixes = release.fixes
        if (fixes.isNotEmpty()) {
            RunleafSectionHeader(title = stringResource(R.string.whats_new_fixes))
            fixes.forEach { item -> WhatsNewItemRow(item) }
        }
    }
}

@Composable
private fun WhatsNewItemRow(item: ReleaseNoteItem) {
    RunleafFeatureItem(
        title = item.title,
        body = item.body,
        icon = releaseNoteIcon(item.iconKey),
        tone = if (item.kind == ReleaseNoteKind.Fixed) RunleafFeatureItemTone.Success else RunleafFeatureItemTone.Neutral,
    )
}
