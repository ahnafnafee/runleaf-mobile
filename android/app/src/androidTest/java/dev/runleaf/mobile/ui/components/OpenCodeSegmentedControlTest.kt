package dev.runleaf.mobile.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.RunleafTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RunleafSegmentedControlTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val options =
        listOf(
            RunleafSegmentedControlOption("off", "Off", testTag = "segment_off"),
            RunleafSegmentedControlOption("needs", "Needs me", testTag = "segment_needs"),
            RunleafSegmentedControlOption("all", "Everything", testTag = "segment_all"),
        )

    @Test
    fun selectsAnotherSegment_andIgnoresTheSelectedOne() {
        val picks = mutableListOf<String>()
        composeTestRule.setContent {
            RunleafTheme {
                RunleafSegmentedControl(
                    options = options,
                    selection = "needs",
                    onSelect = { picks += it },
                    modifier = Modifier.testTag("track"),
                )
            }
        }

        composeTestRule.onNodeWithTag("segment_needs").assertIsSelected()
        composeTestRule.onNodeWithTag("segment_off").assertIsNotSelected()
        composeTestRule.onNodeWithTag("track").assertHeightIsEqualTo(36.dp)

        composeTestRule.onNodeWithTag("segment_needs").performClick()
        composeTestRule.onNodeWithTag("segment_all").performClick()

        assertEquals(listOf("all"), picks)
    }

    @Test
    fun disabledControl_ignoresTaps() {
        val picks = mutableListOf<String>()
        composeTestRule.setContent {
            RunleafTheme {
                RunleafSegmentedControl(
                    options = options,
                    selection = "off",
                    onSelect = { picks += it },
                    enabled = false,
                )
            }
        }

        composeTestRule.onNodeWithTag("segment_off").assertIsSelected().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("segment_all").assertIsNotEnabled().performClick()

        assertEquals(emptyList<String>(), picks)
    }

    @Test
    fun enabledSegments_areEnabled() {
        composeTestRule.setContent {
            RunleafTheme {
                RunleafSegmentedControl(options = options, selection = "off", onSelect = {})
            }
        }

        composeTestRule.onNodeWithTag("segment_all").assertIsEnabled()
    }
}
