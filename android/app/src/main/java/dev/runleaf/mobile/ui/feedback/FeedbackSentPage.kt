package dev.runleaf.mobile.ui.feedback

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.R
import dev.runleaf.mobile.domain.feedback.FeedbackGitHubLinks
import dev.runleaf.mobile.domain.feedback.FeedbackKind
import dev.runleaf.mobile.platform.AppClipboard
import dev.runleaf.mobile.theme.CodeTextStyle
import dev.runleaf.mobile.theme.RunleafSmallShape
import dev.runleaf.mobile.theme.openCodeColor
import dev.runleaf.mobile.ui.components.RunleafButton
import dev.runleaf.mobile.ui.components.RunleafButtonContrast
import dev.runleaf.mobile.ui.components.RunleafButtonVariant
import dev.runleaf.mobile.ui.components.RunleafEmptyState
import dev.runleaf.mobile.ui.components.RunleafListItem
import dev.runleaf.mobile.ui.components.RunleafListItemStyle
import dev.runleaf.mobile.ui.components.StartDecorator
import dev.runleaf.mobile.ui.icons.RunleafIcons

/** The sent page (#1151): thanks, then the GitHub issue as it is posted, found later, or still posting. */
@Composable
internal fun FeedbackSentBody(
    kind: FeedbackKind,
    status: FeedbackSendStatus.Sent,
    onOpenLink: (String) -> Unit,
    onCopyLink: (String) -> Unit,
) {
    val issue = status.issue
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RunleafEmptyState(
            title =
                stringResource(
                    if (issue is FeedbackIssueState.Posted) R.string.feedback_sent_github_title else R.string.feedback_sent_title,
                ),
            message = stringResource(issue.messageRes(kind)),
            icon = RunleafIcons.Check,
        )
        when (issue) {
            FeedbackIssueState.Posting -> PostingRow()
            is FeedbackIssueState.Posted ->
                IssueLinkRow(
                    title = stringResource(R.string.feedback_sent_issue, issue.number.toString()),
                    icon = RunleafIcons.MessageSquare,
                    onOpen = { onOpenLink(issue.url) },
                    onCopy = { onCopyLink(issue.url) },
                )
            is FeedbackIssueState.NotYet ->
                IssueLinkRow(
                    title = stringResource(R.string.feedback_sent_find),
                    icon = RunleafIcons.Search,
                    onOpen = { onOpenLink(issue.searchUrl) },
                    onCopy = { onCopyLink(issue.searchUrl) },
                )
        }
        Text(
            text = stringResource(R.string.feedback_sent_reference, status.reference),
            style = CodeTextStyle,
            color = openCodeColor("text-strong"),
            modifier =
                Modifier
                    .clip(RunleafSmallShape)
                    .background(openCodeColor("surface-raised-base"))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * While posting: a disabled "Getting your link…" button and a quiet Close, so waiting reads as the
 * expected path. Once there is a link: Done and the link button.
 */
@Composable
internal fun FeedbackSentActions(
    issue: FeedbackIssueState,
    onDone: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val link = issue.linkUrl
    if (link == null) {
        PostingActions(onClose = onDone)
        return
    }
    val done = stringResource(R.string.feedback_done)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText(done),
            contrast = RunleafButtonContrast.Low,
            onClick = onDone,
            modifier = Modifier.weight(1f),
        )
        RunleafButton(
            variant =
                RunleafButtonVariant.FullWidthText(
                    stringResource(
                        if (issue is FeedbackIssueState.Posted) R.string.feedback_sent_open_issue else R.string.feedback_sent_open_search,
                    ),
                ),
            onClick = { onOpenLink(link) },
            modifier = Modifier.weight(1f),
        )
    }
}

private fun FeedbackIssueState.messageRes(kind: FeedbackKind): Int =
    when (this) {
        is FeedbackIssueState.Posted -> R.string.feedback_sent_github_message
        is FeedbackIssueState.NotYet -> R.string.feedback_sent_later_message
        FeedbackIssueState.Posting ->
            when (kind) {
                FeedbackKind.Bug -> R.string.feedback_sent_bug
                FeedbackKind.Feedback -> R.string.feedback_sent_idea
            }
    }

@Composable
private fun PostingActions(onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.feedback_sent_getting_link)),
            enabled = false,
            onClick = {},
        )
        RunleafButton(
            variant = RunleafButtonVariant.FullWidthText(stringResource(R.string.bottom_sheet_close)),
            contrast = RunleafButtonContrast.Text,
            onClick = onClose,
        )
    }
}

/** The issue row's placeholder: same place and shape, filled in when the link arrives. Not tappable. */
@Composable
private fun PostingRow() {
    SentIssueRow(
        title = stringResource(R.string.feedback_sent_posting),
        icon = RunleafIcons.MessageSquare,
        onClick = null,
    ) {
        Box(modifier = Modifier.size(PostingTrailingSize), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(PostingSpinnerSize),
                strokeWidth = 2.dp,
                color = openCodeColor("icon-strong-base"),
            )
        }
    }
}

@Composable
private fun IssueLinkRow(
    title: String,
    icon: ImageVector,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
) {
    SentIssueRow(title = title, icon = icon, onClick = onOpen) {
        RunleafButton(
            variant = RunleafButtonVariant.IconCircle(RunleafIcons.ContentCopy, stringResource(R.string.feedback_sent_copy_link)),
            contrast = RunleafButtonContrast.Low,
            onClick = onCopy,
        )
    }
}

@Composable
private fun SentIssueRow(
    title: String,
    icon: ImageVector,
    onClick: (() -> Unit)?,
    trailing: @Composable () -> Unit,
) {
    RunleafListItem(
        title = title,
        subtitle = FeedbackGitHubLinks.REPOSITORY_LABEL,
        subtitleReadsLeftToRight = true,
        style = RunleafListItemStyle.Card,
        startDecorator = StartDecorator.Icon(icon, null),
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 16.dp),
        trailing = trailing,
    )
}

/** The copy button's 40 dp footprint and 18 dp glyph, so the row keeps its size when the link arrives. */
private val PostingTrailingSize = 40.dp
private val PostingSpinnerSize = 18.dp

/** Puts [url] on the clipboard; Android 13 and later confirm it with their own overlay. */
internal fun copyFeedbackLink(
    context: Context,
    url: String,
) {
    AppClipboard.copyText(context, url)
}
