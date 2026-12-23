package com.poketrader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.poketrader.data.Balance
import com.poketrader.data.CardRef
import com.poketrader.data.PriceSet
import com.poketrader.data.PriceTrend
import com.poketrader.data.PriceType
import com.poketrader.data.Side
import com.poketrader.data.Trade
import com.poketrader.data.TradeItem
import com.poketrader.data.TradeWithItems
import com.poketrader.data.Verdict
import com.poketrader.data.nCards
import com.poketrader.data.nStacks
import com.poketrader.ui.CardTile
import com.poketrader.ui.InfoTitle
import com.poketrader.ui.PokeColors
import com.poketrader.ui.VerdictBanner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.22: the verdict waits for both sides, "3 cards", the tick on a picked card and the readable colours. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h900dp-xhdpi")
class Release122Test {
    @get:Rule val compose = createComposeRule()

    private fun ref(name: String, variant: String = "Normal") =
        CardRef("x-$name", "en", name, "x", "151", "6", 165, "Double rare", null, variant.lowercase(), variant, null, false, 8.35, false)

    private fun item(side: String, price: Double?) = TradeItem(tradeId = 1, side = side, card = ref("X").copy(fallbackPrice = null), prices = PriceSet(trend = price))

    private fun trade(applied: Boolean, vararg items: TradeItem) = TradeWithItems(Trade(id = 1, applied = applied), items.toList())

    @Test fun verdictWaitsForBothSides() {
        fun verdict(t: TradeWithItems) = t.balance(PriceType.TREND, 5).verdict
        assertEquals(Verdict.EMPTY, verdict(trade(false)))
        assertEquals(Verdict.EMPTY, verdict(trade(false, item(Side.GIVE, 10.0))))
        assertEquals(Verdict.EMPTY, verdict(trade(false, item(Side.GET, 10.0))))
        assertEquals(Verdict.FAVORS_THEM, verdict(trade(false, item(Side.GIVE, 10.0), item(Side.GET, 1.0))))
        // A card without a price still counts as a card.
        assertEquals(Verdict.FAVORS_THEM, verdict(trade(false, item(Side.GIVE, 10.0), item(Side.GET, null))))
        // A finished gift keeps its verdict.
        assertEquals(Verdict.FAVORS_THEM, verdict(trade(true, item(Side.GIVE, 10.0))))
        assertEquals(Verdict.FAVORS_YOU, verdict(trade(true, item(Side.GET, 10.0))))
    }

    @Test fun countsReadNaturally() {
        assertEquals("0 cards", nCards(0))
        assertEquals("1 card", nCards(1))
        assertEquals("3 cards", nCards(3))
        assertEquals("1 stack", nStacks(1))
        assertEquals("2 stacks", nStacks(2))
    }

    @Test fun infoOpensBehindTheButton() {
        compose.setContent { PokeColors(false) { InfoTitle("Currency", "Converted daily.") } }
        compose.onNodeWithText("Converted daily.").assertDoesNotExist()
        compose.onNodeWithContentDescription("About: Currency").performClick()
        compose.onNodeWithText("Converted daily.").assertExists()
    }

    private fun shoot(dark: Boolean, file: String) {
        compose.setContent {
            PokeColors(dark) {
                Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row {
                            CardTile(ref("Blastoise ex", "Holo"), 3.13, 2, Modifier.weight(1f), trend = PriceTrend(-9.0), footnote = "Trade box", picked = true) {}
                            CardTile(ref("Bulbasaur"), 0.07, 1, Modifier.weight(1f), trend = PriceTrend(0.0)) {}
                            CardTile(ref("Charizard ex", "Holo"), 8.35, 1, Modifier.weight(1f), trend = PriceTrend(2.7), footnote = "Best cards") {}
                        }
                        VerdictBanner(Balance(14.61, 0.0, 5, incomplete = true), Modifier.fillMaxWidth())
                        VerdictBanner(Balance(10.0, 10.2, 5), Modifier.fillMaxWidth())
                        VerdictBanner(Balance(2.18, 3.22, 5), Modifier.fillMaxWidth())
                        VerdictBanner(Balance(14.61, 3.0, 5), Modifier.fillMaxWidth())
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$file.png", roborazziOptions = screenshotOptions)
    }

    @Test fun tilesAndVerdictsLight() = shoot(false, "tiles_verdicts_light")

    @Test fun tilesAndVerdictsDark() = shoot(true, "tiles_verdicts_dark")
}
