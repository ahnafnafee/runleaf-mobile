package dev.runleaf.mobile.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import dev.runleaf.mobile.theme.LetterAccent
import dev.runleaf.mobile.theme.RunleafTheme
import dev.runleaf.mobile.ui.icons.RunleafIcons
import org.junit.Rule
import org.junit.Test

/** Search's chips sit in a row that scrolls sideways; their titles must still show (#929). */
class RunleafMenuChipTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun titlesShow_inARowThatScrollsSideways() {
        composeTestRule.setContent {
            RunleafTheme {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    RunleafMenuChip(
                        title = "acme-invoices",
                        onClick = {},
                        leading = RunleafMenuChipLeading.Letter('A', LetterAccent.Cyan),
                        selected = true,
                    )
                    RunleafMenuChip(
                        title = "Include archived · 2",
                        onClick = {},
                        leading = RunleafMenuChipLeading.Icon(RunleafIcons.Archive),
                        variant = RunleafMenuChipVariant.Toggle,
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("acme-invoices", useUnmergedTree = true).assertIsDisplayed().assertWidthIsAtLeast(40.dp)
        composeTestRule.onNodeWithText("Include archived · 2", useUnmergedTree = true).assertIsDisplayed().assertWidthIsAtLeast(40.dp)
    }
}
