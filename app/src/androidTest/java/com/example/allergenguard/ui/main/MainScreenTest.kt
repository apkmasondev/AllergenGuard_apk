package com.example.allergenguard.ui.main

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.allergenguard.ui.scanner.ScanButton
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue

class MainScreenTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun scanButton_invokesAction() {
    var clicked = false
    composeTestRule.setContent {
      ScanButton(isScanning = false, onClick = { clicked = true })
    }

    composeTestRule.onNodeWithText("SKANUJ PRODUKT").performClick()

    assertTrue(clicked)
  }
}
