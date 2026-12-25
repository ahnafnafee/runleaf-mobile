package dev.runleaf.mobile.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.icons.RunleafIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RunleafOverflowMenuLayoutTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun dividerKeepsThePanelAtItsContentWidth() {
        composeTestRule.setContent {
            RunleafTheme(darkTheme = false) {
                RunleafTopBarOverflowHost(
                    expanded = true,
                    onDismissRequest = {},
                    entries =
                        listOf(
                            RunleafOverflowMenuEntry(
                                title = "Archived sessions",
                                icon = RunleafIcons.Archive,
                                subtitle = "4 in All projects",
                                onClick = {},
                                testTag = ARCHIVED_TAG,
                            ),
                            RunleafOverflowMenuEntry(
                                title = "Settings",
                                icon = RunleafIcons.Settings,
                                onClick = {},
                                testTag = SETTINGS_TAG,
                                dividerAbove = true,
                            ),
                        ),
                ) {
                    RunleafTopBar(title = "Sessions")
                }
            }
        }

        val archived = composeTestRule.onNodeWithTag(ARCHIVED_TAG).getUnclippedBoundsInRoot()
        val settings = composeTestRule.onNodeWithTag(SETTINGS_TAG).getUnclippedBoundsInRoot()
        val metrics = composeTestRule.activity.resources.displayMetrics
        val windowWidth = metrics.widthPixels / metrics.density
        assertTrue(
            "Menu row is ${archived.width} wide in a $windowWidth dp window",
            archived.width.value < windowWidth - 64f,
        )
        // The tag sits inside the row padding, so the 200 dp minimum reads a little narrower.
        assertTrue(archived.width >= 170.dp)
        // Every row spans the panel, so the whole row takes the tap.
        assertEquals(archived.width.value, settings.width.value, 0.5f)
    }

    private companion object {
        const val ARCHIVED_TAG = "overflowArchived"
        const val SETTINGS_TAG = "overflowSettings"
    }
}
