package com.poketrader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.poketrader.data.CardRef
import com.poketrader.data.CardmarketFix
import com.poketrader.data.CmProduct
import com.poketrader.data.CollectionItem
import com.poketrader.data.CollectionRow
import com.poketrader.data.DEFAULT_CONDITION_PCTS
import com.poketrader.data.JumboMatch
import com.poketrader.data.PriceEntity
import com.poketrader.data.PriceSet
import com.poketrader.data.PriceSource
import com.poketrader.data.PriceType
import com.poketrader.data.Pricing
import com.poketrader.data.Settings
import com.poketrader.data.SourcePrice
import com.poketrader.data.TcgAttack
import com.poketrader.data.TcgCard
import com.poketrader.data.TcgCardSet
import com.poketrader.data.TcgThirdParty
import com.poketrader.data.TcgVariant
import com.poketrader.data.TradeItem
import com.poketrader.data.ValueHistory
import com.poketrader.data.tcgplayerPrices
import com.poketrader.ui.CardTile
import com.poketrader.ui.ConditionSection
import com.poketrader.ui.PokeColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.24: a copy's price follows its condition. */
class ConditionPriceTest {
    private val card = promo("SM60", 313449).printings("en").first()
    private val guide = PriceEntity(313449, avg = 30.0, low = 7.0, trend = 100.0, avg1 = null, avg7 = null, avg30 = 25.0, null, null, null, null, null, null)
    private fun row(condition: String, qty: Int = 1) = CollectionRow(CollectionItem(card = card, condition = condition, quantity = qty), guide)

    @After fun reset() {
        Pricing.conditionPct = null
        Pricing.source = PriceSource.CARDMARKET
        Pricing.tcgplayer = emptyMap()
        Pricing.usdPerEuro = null
    }

    @Test fun eachConditionCountsForItsPart() {
        Pricing.conditionPct = DEFAULT_CONDITION_PCTS
        val worth = listOf("MT", "NM", "EX", "GD", "LP", "PL", "PO").map { row(it).unitPrice(PriceType.TREND)!! }
        listOf(100.0, 100.0, 85.0, 70.0, 60.0, 45.0, 30.0).zip(worth).forEach { (want, got) -> assertEquals(want, got, 1e-9) }
        assertEquals("EX 85%", row("EX").conditionNote(PriceType.TREND))
        assertNull(row("NM").conditionNote(PriceType.TREND))
        // The collection's total (and so its chart) counts it too.
        assertEquals(100.0 + 2 * 85.0, ValueHistory.sourceTotal(listOf(row("NM"), row("EX", 2)), PriceSource.CARDMARKET, PriceType.TREND), 1e-9)
    }

    @Test fun switchedOffNothingChanges() {
        assertEquals(100.0, row("PO").unitPrice(PriceType.TREND)!!, 1e-9)
        assertNull(row("PO").conditionNote(PriceType.TREND))
    }

    @Test fun lowestListingStaysAsItIs() {
        Pricing.conditionPct = DEFAULT_CONDITION_PCTS
        assertEquals(7.0, row("PO").unitPrice(PriceType.LOW)!!, 1e-9)
        assertNull(row("PO").conditionNote(PriceType.LOW))
    }

    @Test fun tcgplayersPriceIsLoweredWhateverTheCardmarketTypeIs() {
        Pricing.conditionPct = DEFAULT_CONDITION_PCTS
        Pricing.source = PriceSource.TCGPLAYER
        Pricing.usdPerEuro = 2.0
        Pricing.tcgplayer = mapOf(Pricing.key(card) to SourcePrice(Pricing.key(card), "tcgplayer", 80.0))
        assertEquals(40.0 * 0.85, row("EX").unitPrice(PriceType.LOW)!!, 1e-9)
        assertEquals("EX 85%", row("EX").conditionNote(PriceType.LOW))
        // No price there: Cardmarket's lowest listing stands in, unchanged.
        Pricing.tcgplayer = emptyMap()
        assertEquals(7.0, row("EX").unitPrice(PriceType.LOW)!!, 1e-9)
        assertNull(row("EX").conditionNote(PriceType.LOW))
    }

    @Test fun tradesCountItExceptAnAgreedPrice() {
        Pricing.conditionPct = DEFAULT_CONDITION_PCTS
        val item = TradeItem(tradeId = 1, side = "GIVE", card = card, condition = "PL", quantity = 2, prices = PriceSet(trend = 100.0))
        assertEquals(90.0, item.lineTotal(PriceType.TREND), 1e-9)
        assertEquals("PL 45%", item.conditionNote(PriceType.TREND))
        val agreed = item.copy(customPrice = 60.0)
        assertEquals(120.0, agreed.lineTotal(PriceType.TREND), 1e-9)
        assertNull(agreed.conditionNote(PriceType.TREND))
    }

    @Test fun percentagesAreSavedAndRead() {
        val changed = DEFAULT_CONDITION_PCTS + ("EX" to 90)
        assertEquals(changed, Settings.decodePcts(Settings.encodePcts(changed)))
        assertEquals(DEFAULT_CONDITION_PCTS, Settings.decodePcts(null))
        assertEquals(DEFAULT_CONDITION_PCTS + ("GD" to 100), Settings.decodePcts("GD=400,XX=5,rubbish,EX="))
    }
}

private val WING = listOf("Wing Attack", "Crimson Storm", "Raging Out GX")
private val RAGING = listOf("Raging Destruction", "Steam Artillery", "Dreadful Flames GX")

private fun promo(number: String, product: Int?, name: String = "Charizard GX", attacks: List<String> = WING, set: String = "SM Black Star Promos", more: List<TcgVariant> = emptyList()) = TcgCard(
    id = "smp-$number", localId = number, name = name, set = TcgCardSet("smp", set), rarity = "Promo", attacks = attacks.map(::TcgAttack),
    variantsDetailed = listOf(TcgVariant("holo", size = "standard", variantId = "s", thirdParty = product?.let { TcgThirdParty(cardmarket = it) })) + more,
)

/** 1.24: promos offer a jumbo version TCGdex doesn't list, priced only when its product is certain. */
class JumboVersionTest {
    private val wing = "Charizard GX [Wing Attack | Crimson Storm | Raging Out GX]"
    private val raging = "Charizard GX [Raging Destruction | Steam Artillery | Dreadful Flames GX]"
    // Cardmarket's expansion 1757 as it was in December 2026.
    private val expansion = listOf(
        CmProduct(313449, wing, 1757), CmProduct(363934, wing, 1757), CmProduct(368856, raging, 1757), CmProduct(370634, raging, 1757),
    )

    @Test fun promosOfferAJumboLast() {
        val p = promo("SM60", 313449).printings("en")
        assertEquals(listOf("Holo", "Jumbo · Holo"), p.map { it.variantLabel })
        assertTrue(p[1].oversized)
        // Without a certain product there's no price, rather than the normal card's.
        assertNull(p[1].cardmarketId)
        assertNull(p[1].fallbackPrice)
        assertFalse(Pricing.isApprox(p[1]))
        assertEquals("Holo", promo("SM60", 313449).defaultPrinting("en", false).variantLabel)
        assertEquals("Holo", promo("SM60", 313449).defaultPrinting("en", true).variantLabel)
        assertTrue(tcgplayerPrices(promo("SM60", 313449)).isEmpty())
    }

    @Test fun otherCardsAndListedJumbosStayAsTheyWere() {
        assertEquals(1, promo("9", 1, set = "Hidden Fates").printings("en").size)
        val listed = promo("SM60", 313449, more = listOf(TcgVariant("holo", size = "jumbo", variantId = "real", thirdParty = TcgThirdParty(cardmarket = 5))))
        assertEquals(listOf("s", "real"), listed.printings("en").map { it.variantId })
        assertFalse(listed.printings("en")[1].hasGuessedPrice)
        assertEquals(2, promo("001", null, set = "メガ プロモカード").printings("ja").size)
    }

    @Test fun findsTheSecondProductAndMarksIt() {
        val card = promo("SM60", 313449)
        val own = JumboMatch.ownLinks(card.tcgdexLinks())!!
        assertEquals(setOf(313449), own)
        val left = JumboMatch.leftover(own, wing, expansion)
        // The set's other Charizard GX has other attacks, so it can't be sold under this name.
        val other = promo("SM195", 368856, attacks = RAGING)
        assertFalse(JumboMatch.lookAlike(card, other))
        assertEquals(363934, JumboMatch.pick(own, left, emptyList()))
        val jumbo = card.copy(cardmarketFixes = mapOf(TcgCard.JUMBO_ID to CardmarketFix(363934))).printings("en").last()
        assertEquals(363934, jumbo.cardmarketId)
        assertTrue(Pricing.isApprox(jumbo))
    }

    @Test fun anyDoubtMeansNoPrice() {
        val own = setOf(313449)
        // Another card of the set claims the second product, shares this one's, or isn't linked at all.
        val left = JumboMatch.leftover(own, wing, expansion)
        assertNull(JumboMatch.pick(own, left, listOf(promo("SM99", 363934))))
        assertNull(JumboMatch.pick(own, left, listOf(promo("SM99", 313449))))
        assertNull(JumboMatch.pick(own, left, listOf(promo("SM99", null))))
        // Two products left over.
        assertNull(JumboMatch.pick(own, left + 9, emptyList()))
        assertTrue(JumboMatch.lookAlike(promo("SM60", 1), promo("SM99", 2)))
        // A version of the card itself without a link (a stamped one, say) might be the second product.
        assertNull(JumboMatch.ownLinks(promo("SM60", 313449, more = listOf(TcgVariant("holo", stamp = listOf("staff"), variantId = "x"))).tcgdexLinks()))
    }
}

/** 1.24's new pieces of screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xhdpi")
class Release124ScreenTest {
    @get:Rule val compose = createComposeRule()

    private val card: CardRef = promo("SM60", 313449).printings("en").first()
    private val jumbo = card.copy(variantId = TcgCard.JUMBO_ID, variantLabel = "Jumbo · Holo", cardmarketId = 363934)

    private fun show(dark: Boolean, onPct: (String, Int) -> Unit = { _, _ -> }) = compose.setContent {
        PokeColors(dark) {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.padding(16.dp)) {
                    ConditionSection(true, DEFAULT_CONDITION_PCTS, {}, onPct)
                    Row {
                        CardTile(card, 27.52, 2, Modifier.width(130.dp), conditionNote = "EX 85%") {}
                        CardTile(jumbo, 13.02, 1, Modifier.width(130.dp)) {}
                    }
                }
            }
        }
    }

    @Test fun percentagesChangeInFives() {
        val changes = mutableListOf<Pair<String, Int>>()
        show(false) { c, p -> changes += c to p }
        compose.onNodeWithContentDescription("Less for Excellent").performClick()
        compose.onNodeWithContentDescription("More for Poor").performClick()
        compose.onNodeWithText("EX 85%").assertExists()
        assertEquals(listOf("EX" to 80, "PO" to 35), changes)
    }

    @Test fun light() {
        show(false)
        compose.onRoot().captureRoboImage("src/test/screenshots/condition_light.png", roborazziOptions = screenshotOptions)
    }

    @Test fun dark() {
        show(true)
        compose.onRoot().captureRoboImage("src/test/screenshots/condition_dark.png", roborazziOptions = screenshotOptions)
    }
}
