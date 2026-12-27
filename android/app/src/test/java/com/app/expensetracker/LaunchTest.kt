package com.app.expensetracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.google.firebase.FirebaseApp
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Starts the real app, with its real Hilt graph and Firebase set-up. */
@RunWith(RobolectricTestRunner::class)
class LaunchTest {
    // On a phone, Firebase starts itself before the app does. Robolectric doesn't do that.
    @get:Rule(order = 0)
    val firebase = object : ExternalResource() {
        override fun before() {
            FirebaseApp.initializeApp(RuntimeEnvironment.getApplication())
        }
    }

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `opens on the login screen when nobody is signed in`() {
        compose.onNodeWithText("Sign in").assertIsDisplayed()
    }
}
