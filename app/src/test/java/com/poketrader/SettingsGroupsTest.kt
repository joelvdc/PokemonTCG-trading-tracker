package com.poketrader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.poketrader.ui.PokeColors
import com.poketrader.ui.SettingsCategory
import com.poketrader.ui.SettingsCategoryList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.23: the Settings tab lists its groups, each opening its own page. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-xhdpi")
class SettingsGroupsTest {
    @get:Rule val compose = createComposeRule()

    private val summaries = mapOf(
        SettingsCategory.PRICES to "Cardmarket · Trend price · EUR",
        SettingsCategory.COLLECTION to "Fair trade ±5%",
        SettingsCategory.WISHLIST to "Alerts on Lowest listing",
        SettingsCategory.SYNC to "Connected",
        SettingsCategory.BACKUPS to "Last backup: Dec 23, 2026 12:00 PM",
        SettingsCategory.APPEARANCE to "Same as the phone",
        SettingsCategory.ABOUT to "Version 1.23",
    )

    private fun show(dark: Boolean, onOpen: (SettingsCategory) -> Unit = {}) = compose.setContent {
        PokeColors(dark) {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) { SettingsCategoryList(summaries, onOpen = onOpen) }
        }
    }

    @Test fun everyGroupOpens() {
        val opened = mutableListOf<SettingsCategory>()
        show(false) { opened += it }
        SettingsCategory.entries.forEach { compose.onNodeWithText(it.title).performClick() }
        assertEquals(SettingsCategory.entries.toList(), opened)
    }

    @Test fun addressesLeadBackToTheirGroup() {
        SettingsCategory.entries.filter { it != SettingsCategory.BACKUPS }.forEach { assertEquals(it, SettingsCategory.of(it.route.removePrefix("settings/"))) }
        assertNull(SettingsCategory.of("backups"))
        assertNull(SettingsCategory.of(null))
    }

    @Test fun listLight() {
        show(false)
        compose.onRoot().captureRoboImage("src/test/screenshots/settings_light.png", roborazziOptions = screenshotOptions)
    }

    @Test fun listDark() {
        show(true)
        compose.onRoot().captureRoboImage("src/test/screenshots/settings_dark.png", roborazziOptions = screenshotOptions)
    }
}
