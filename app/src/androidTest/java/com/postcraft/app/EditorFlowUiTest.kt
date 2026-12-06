package com.postcraft.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorFlowUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun addText_changeFont_andOpenExportSheet() {
        // 1. Enter editor via offline sample demo canvas
        composeRule.onNodeWithText("Try sample demo canvas").performClick()

        // 2. Add a new text layer from the Text tab
        composeRule.onNodeWithText("Text").performClick()
        composeRule.onNodeWithText("Add text").performClick()

        // 3. Switch to Font strip and pick Classic (Inter Bold)
        composeRule.onNodeWithText("Font").performClick()
        composeRule.onNodeWithText("Classic").performClick()
        composeRule.onNodeWithText("Inter Bold").assertIsDisplayed()

        // 4. Open Export sheet and verify full-res export controls
        composeRule.onNodeWithText("Export").performClick()
        composeRule.onNodeWithText("Export image").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
        composeRule.onNodeWithText("Share").assertIsDisplayed()
    }
}
