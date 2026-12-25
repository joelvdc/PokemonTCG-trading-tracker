package com.poketrader.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import com.poketrader.data.ReceivedClear
import com.poketrader.data.SwipeAction
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poketrader.BuildConfig
import com.poketrader.container
import com.poketrader.data.AppCurrency
import com.poketrader.data.ExchangeRates
import com.poketrader.data.PriceSource
import com.poketrader.data.PriceType
import com.poketrader.data.PriceUpdateState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private val typeHelp = mapOf(
    PriceType.TREND to "Cardmarket's smoothed recent sale price. The usual choice for trades.",
    PriceType.AVG to "Average price of recent sales.",
    PriceType.AVG30 to "Average over the last 30 days: steadier for volatile cards.",
    PriceType.AVG7 to "Average over the last 7 days.",
    PriceType.AVG1 to "Average of yesterday's sales: can jump around.",
    PriceType.LOW to "Cheapest current listing (any condition): tends to be low.",
)

/** What each Cardmarket price is, for the ⓘ. Since 1.22. */
private val typeInfo = PriceType.entries.joinToString("\n\n") { t -> "${t.label}: ${typeHelp[t]}" }

/**
 * The groups of Settings (since 1.23): the Settings tab lists them, each with what it's set to now, and each opens its
 * own page ("settings/<key>"). Backups opens its existing page.
 */
enum class SettingsCategory(val title: String, val icon: ImageVector, val route: String) {
    PRICES("Prices", Icons.Default.Euro, "settings/prices"),
    COLLECTION("Collection & trades", Icons.Default.Style, "settings/collection"),
    WISHLIST("Wishlist", Icons.Default.Star, "settings/wishlist"),
    SYNC("Sync", Icons.Default.CloudSync, "settings/sync"),
    BACKUPS("Backups", Icons.Default.Restore, "backups"),
    APPEARANCE("Appearance", Icons.Default.Palette, "settings/appearance"),
    ABOUT("About", Icons.Default.Info, "settings/about"),
    ;

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.route == "settings/$key" }
    }
}

/** One short line per group with what it's set to now. */
@Composable
private fun settingsSummaries(): Map<SettingsCategory, String> {
    val c = LocalContext.current.container
    val priceType by c.settings.priceType.collectAsStateWithLifecycle()
    val priceSource by c.settings.priceSource.collectAsStateWithLifecycle()
    val currency by c.settings.currency.collectAsStateWithLifecycle()
    val tolerance by c.settings.tolerancePct.collectAsStateWithLifecycle()
    val alertType by c.settings.alertPriceType.collectAsStateWithLifecycle()
    val themeMode by c.settings.themeMode.collectAsStateWithLifecycle()
    val sync by c.sync.status.collectAsStateWithLifecycle()
    return mapOf(
        SettingsCategory.PRICES to listOf(priceSource.label, priceType.label, currency.name).joinToString(" · "),
        SettingsCategory.COLLECTION to "Fair trade ±$tolerance%",
        SettingsCategory.WISHLIST to "Alerts on ${if (priceSource == PriceSource.CARDMARKET) alertType.label else priceSource.label}",
        SettingsCategory.SYNC to when {
            !sync.connected -> "Not connected"
            sync.lastError != null -> "Last sync failed"
            !sync.ready -> "Not synced yet"
            else -> "Connected"
        },
        SettingsCategory.BACKUPS to if (c.backups.lastBackupAt == 0L) "No backup yet" else "Last backup: ${Fmt.dateTime(c.backups.lastBackupAt)}",
        SettingsCategory.APPEARANCE to themeMode.label,
        SettingsCategory.ABOUT to "Version ${BuildConfig.VERSION_NAME}",
    )
}

@Composable
fun SettingsScreen(nav: NavController) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TopAppBar(title = { Text("Settings") }) },
    ) { pad ->
        SettingsCategoryList(settingsSummaries(), Modifier.padding(pad)) { nav.navigate(it.route) { launchSingleTop = true } }
    }
}

/** The Settings tab: each group with its icon, name and current values. */
@Composable
internal fun SettingsCategoryList(summaries: Map<SettingsCategory, String>, modifier: Modifier = Modifier, onOpen: (SettingsCategory) -> Unit) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        SettingsCategory.entries.forEach { cat ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(cat) }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(cat.icon, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(cat.title, style = MaterialTheme.typography.titleMedium)
                    summaries[cat]?.let {
                        Text(
                            it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One group's page, with the settings that used to sit in one long list (all unchanged). Since 1.23. */
@Composable
fun SettingsCategoryScreen(nav: NavController, cat: SettingsCategory) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(cat.title) },
                navigationIcon = { IconButton(onClick = { nav.safePopBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (cat) {
                SettingsCategory.PRICES -> PriceSettings()
                SettingsCategory.COLLECTION -> CollectionSettings()
                SettingsCategory.WISHLIST -> WishlistSettings()
                SettingsCategory.SYNC -> SyncSection()
                SettingsCategory.APPEARANCE -> AppearanceSettings()
                SettingsCategory.ABOUT -> AboutApp()
                SettingsCategory.BACKUPS -> {} // opens BackupsScreen
            }
        }
    }
}

@Composable
private fun PriceSettings() {
    val c = LocalContext.current.container
    val priceType by c.settings.priceType.collectAsStateWithLifecycle()
    val priceSource by c.settings.priceSource.collectAsStateWithLifecycle()
    val sourceStatus by c.priceSources.status.collectAsStateWithLifecycle()
    val currency by c.settings.currency.collectAsStateWithLifecycle()
    val rates by c.exchangeRates.rates.collectAsStateWithLifecycle()
    val lastFetch by c.settings.lastPriceFetch.collectAsStateWithLifecycle()
    val guideDate by c.settings.priceGuideDate.collectAsStateWithLifecycle()
    val count by c.prices.count.collectAsStateWithLifecycle(0)
    val state by c.prices.state.collectAsStateWithLifecycle()
    val catalogState by c.catalog.state.collectAsStateWithLifecycle()
    val catalogCount by c.catalog.count.collectAsStateWithLifecycle(0)
    val catalogFetched by c.settings.catalogFetchedAt.collectAsStateWithLifecycle()
    val autoUpdate by c.settings.autoUpdate.collectAsStateWithLifecycle()
    val wifiOnly by c.settings.wifiOnly.collectAsStateWithLifecycle()

    PriceSourceSection(priceSource, sourceStatus, c.settings::setPriceSource)

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    InfoTitle(
        if (priceSource == PriceSource.CARDMARKET) "Price used for valuing cards" else "Cardmarket price",
        (if (priceSource == PriceSource.CARDMARKET) "" else "Used for cards TCGplayer has no price for (shown with ≈), and in the comparisons.\n\n") + typeInfo,
    )
    PriceType.entries.forEach { t ->
        Row(
            Modifier.fillMaxWidth().clickable { c.settings.setPriceType(t) }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = t == priceType, onClick = { c.settings.setPriceType(t) })
            Text(t.label)
        }
    }

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    val conditionAdjust by c.settings.conditionAdjust.collectAsStateWithLifecycle()
    val conditionPcts by c.settings.conditionPcts.collectAsStateWithLifecycle()
    ConditionSection(conditionAdjust, conditionPcts, c.settings::setConditionAdjust, c.settings::setConditionPct)

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    CurrencySection(currency, rates, c.settings::setCurrency)

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    InfoTitle(
        "Cardmarket data",
        "Prices update once a day (about 15 MB) and Cardmarket's card list once a week (about 14 MB), when you open the app and in the background. " +
            "On Wi-Fi only, automatic updates wait for Wi-Fi; “Update now” always works.\n\n" +
            "The card list is used to check TCGdex's links to Cardmarket, so cards TCGdex doesn't link (or links to the wrong card) still get a price.\n\n" +
            "Cards already in a trade keep the price they had when added: use “Refresh prices” in the trade to update them.",
    )
    Text("Price guide date: ${formatGuideDate(guideDate)}")
    Text("Products with prices: $count")
    Text("Prices downloaded: ${if (lastFetch == 0L) "never" else Fmt.dateTime(lastFetch)}")
    Text("Card list: ${if (catalogCount == 0) "not downloaded yet" else "$catalogCount cards, downloaded ${Fmt.dateTime(catalogFetched)}"}")
    listOf(state, catalogState).forEach { s ->
        when (s) {
            is PriceUpdateState.Running -> Text(s.message, color = MaterialTheme.colorScheme.primary)
            is PriceUpdateState.Failed -> Text("Last update failed: ${s.message}", color = MaterialTheme.colorScheme.error)
            PriceUpdateState.Idle -> {}
        }
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = { c.appScope.launch { c.updater.updateNow() } },
        enabled = state !is PriceUpdateState.Running && catalogState !is PriceUpdateState.Running && !sourceStatus.running,
    ) { Text("Update now") }
    Spacer(Modifier.height(12.dp))
    SwitchRow(
        title = "Update automatically",
        checked = autoUpdate,
        onChange = { c.settings.setAutoUpdate(it); c.updater.schedule() },
    )
    SwitchRow(
        title = "Only on Wi-Fi",
        checked = wifiOnly,
        enabled = autoUpdate,
        onChange = { c.settings.setWifiOnly(it); c.updater.schedule() },
    )
}

@Composable
private fun CollectionSettings() {
    val c = LocalContext.current.container
    val tolerance by c.settings.tolerancePct.collectAsStateWithLifecycle()
    val swipeRight by c.settings.swipeRight.collectAsStateWithLifecycle()
    val swipeLeft by c.settings.swipeLeft.collectAsStateWithLifecycle()

    SwipeSection(swipeRight, swipeLeft, c.settings::setSwipe)

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    InfoTitle("Fair trade margin: ±$tolerance%", "Trades whose sides differ by no more than this are shown as fair.")
    Slider(
        value = tolerance.toFloat(),
        onValueChange = { c.settings.setTolerance(it.roundToInt()) },
        valueRange = 0f..20f,
        steps = 19,
    )
}

@Composable
private fun WishlistSettings() {
    val c = LocalContext.current.container
    val priceSource by c.settings.priceSource.collectAsStateWithLifecycle()
    val alertType by c.settings.alertPriceType.collectAsStateWithLifecycle()
    val autoUpdate by c.settings.autoUpdate.collectAsStateWithLifecycle()
    val receivedClear by c.settings.receivedClear.collectAsStateWithLifecycle()
    val toCollection by c.settings.receivedToCollection.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(c.wishWatch.notifier.allowed()) }
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { notificationsAllowed = c.wishWatch.notifier.allowed() }

    WishlistAlertsSection(priceSource, alertType, autoUpdate, notificationsAllowed, onAllow = {
        if (android.os.Build.VERSION.SDK_INT >= 33) notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }) { t -> c.settings.setAlertPriceType(t); c.wishWatch.checkSoon(c.appScope) }

    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    ReceivedCardsSection(receivedClear, toCollection, c.settings::setReceivedClear, c.settings::setReceivedToCollection)
}

@Composable
private fun AppearanceSettings() {
    val c = LocalContext.current.container
    val themeMode by c.settings.themeMode.collectAsStateWithLifecycle()
    com.poketrader.data.ThemeMode.entries.forEach { m ->
        Row(
            Modifier.fillMaxWidth().clickable { c.settings.setThemeMode(m) }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = m == themeMode, onClick = { c.settings.setThemeMode(m) })
            Text(m.label)
        }
    }
}

@Composable
private fun AboutApp() {
    Text("Version ${BuildConfig.VERSION_NAME}")
    Text("Cards and pictures: TCGdex")
    Text("Prices: Cardmarket, TCGplayer")
    Spacer(Modifier.height(12.dp))
    Text(
        "Unofficial fan app, not affiliated with Nintendo, The Pokémon Company, TCGdex or Cardmarket.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Settings → Swiping cards in the collection: what a swipe to the right and to the left does. Since 1.20. */
@Composable
internal fun SwipeSection(right: SwipeAction, left: SwipeAction, onPick: (right: Boolean, SwipeAction) -> Unit) {
    InfoTitle(
        "Swiping cards in the collection",
        "Works in the list and compact views; every swipe can be undone. Press and hold a card to select several (in every view).",
    )
    DropdownSelector("Swipe right →", right, SwipeAction.entries.toList(), { it.label }, { onPick(true, it) }, Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    DropdownSelector("← Swipe left", left, SwipeAction.entries.toList(), { it.label }, { onPick(false, it) }, Modifier.fillMaxWidth())
}

/** Settings → Wishlist price alerts: what alerts compare against, and notifications. Since 1.20. */
@Composable
internal fun WishlistAlertsSection(
    source: PriceSource,
    alertType: PriceType,
    autoUpdate: Boolean,
    notificationsAllowed: Boolean,
    onAllow: () -> Unit,
    onAlertType: (PriceType) -> Unit,
) {
    val small = MaterialTheme.typography.bodySmall
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    InfoTitle(
        "Wishlist price alerts",
        "Open a card on the wishlist and set a price: you get a notification when it costs that much or less " +
            "(for “any version” cards, the cheapest version). Prices are checked when they update, a few times a day.\n\n" + typeInfo,
    )
    if (!autoUpdate) {
        Text(
            "“Update automatically” is off.",
            style = small, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp),
        )
    }
    if (!notificationsAllowed) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Notifications are off for Poké Trader.", Modifier.weight(1f), style = small, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onAllow) { Text("Allow") }
        }
    }
    Spacer(Modifier.height(8.dp))
    if (source == PriceSource.CARDMARKET) {
        DropdownSelector("Cardmarket price for alerts", alertType, PriceType.entries.toList(), { it.label }, onAlertType, Modifier.fillMaxWidth())
    } else {
        Text("Uses ${source.label}'s price", style = small, color = muted)
    }
}

/** Settings → Received wishlist cards: when they're cleared, and whether they also go into the collection. Since 1.20. */
@Composable
internal fun ReceivedCardsSection(clear: ReceivedClear, toCollection: Boolean, onClear: (ReceivedClear) -> Unit, onToCollection: (Boolean) -> Unit) {
    InfoTitle(
        "Received wishlist cards",
        "Swipe a wishlist card to the right (or tick “Received” in its window) once it has arrived: it moves to the wishlist's " +
            "Received section, as a record. It's kept until you clear it (⋮ → Clear received cards), or as chosen here.\n\n" +
            "With “Add received cards to the collection”, a card goes into Unsorted (near mint, its version) when you mark it received. " +
            "Without it, swipe the card on from Received to choose the binder, condition and price.",
    )
    DropdownSelector("Clear received cards automatically", clear, ReceivedClear.entries.toList(), { it.label }, onClear, Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
    SwitchRow(
        title = "Add received cards to the collection",
        checked = toCollection,
        onChange = onToCollection,
    )
}

@Composable
internal fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f).padding(end = 12.dp), color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

private fun formatGuideDate(raw: String?): String {
    if (raw == null) return "not downloaded yet"
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).parse(raw)
        if (d != null) Fmt.dateTime(d.time) else raw
    } catch (e: Exception) {
        raw
    }
}

/** Settings → Prices → Price by condition: a switch, and what a copy in each condition counts for. Since 1.24. */
@Composable
internal fun ConditionSection(on: Boolean, pcts: Map<String, Int>, onSwitch: (Boolean) -> Unit, onPct: (String, Int) -> Unit) {
    InfoTitle(
        "Price by condition",
        "Price sources have one price per card. A copy counts for this part of it, marked e.g. “EX 85%”. " +
            "Agreed prices, the wishlist and Cardmarket's lowest listing stay as they are.",
    )
    SwitchRow("Adjust for condition", on, onSwitch)
    if (!on) return
    for ((code, label) in com.poketrader.data.CONDITIONS) {
        val pct = pcts[code] ?: 100
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f))
            IconButton(onClick = { onPct(code, pct - 5) }, enabled = pct > 0) { Icon(Icons.Default.Remove, "Less for $label") }
            Text("$pct%", Modifier.width(52.dp), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            IconButton(onClick = { onPct(code, pct + 5) }, enabled = pct < 100) { Icon(Icons.Default.Add, "More for $label") }
        }
    }
}

/** Settings → Currency: what prices are shown in, and the rates used. Since 1.15. */
@Composable
internal fun CurrencySection(currency: AppCurrency, rates: ExchangeRates?, onPick: (AppCurrency) -> Unit) {
    InfoTitle(
        "Currency",
        "Prices come from Cardmarket in euros and are converted with the European Central Bank's daily rates. " +
            "Price fields have their own currency button. CSV files keep euros.",
    )
    AppCurrency.entries.forEach { cur ->
        Row(Modifier.fillMaxWidth().clickable { onPick(cur) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = cur == currency, onClick = { onPick(cur) })
            Text(cur.label)
        }
    }
    if (currency != AppCurrency.EUR) {
        Text(
            rateLine(currency, rates),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "1 € = 7.4603 DKK · rates of 9 Oct 2026 (ECB)". */
internal fun rateLine(currency: AppCurrency, rates: ExchangeRates?): String {
    val rate = rates?.rate(currency)
    return when {
        rate != null -> {
            val day = runCatching {
                java.time.LocalDate.parse(rates.date).format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))
            }.getOrDefault(rates.date)
            "1 € = %.4f %s · rates of %s (European Central Bank)".format(rate, currency.name, day)
        }
        currency == AppCurrency.DKK -> "1 € ≈ 7.46 DKK (the krone's fixed rate) until the first download of the daily rates."
        else -> "Waiting for the daily exchange rates: prices show in euros until then."
    }
}

/** Settings → Price source: where a card's price comes from. Since 1.16. */
@Composable
internal fun PriceSourceSection(source: PriceSource, status: com.poketrader.data.PriceSourceStore.Status, onPick: (PriceSource) -> Unit) {
    InfoTitle(
        "Price source",
        "Where card prices come from: the collection total, sorting, filters and trades use it. The value screen, the stats and each " +
            "card's page compare both.\n\n" +
            "Cardmarket: Europe's market, in euros. Has price types and trend arrows.\n\n" +
            "TCGplayer: America's largest market, with one market price per version (any condition), converted from dollars with the daily " +
            "exchange rates. English prints only; special versions (stamps, patterns, jumbo) use Cardmarket's. " +
            "Its prices download once a day with Cardmarket's, about a minute per 1,000 cards.",
    )
    PriceSource.entries.forEach { s ->
        Row(Modifier.fillMaxWidth().clickable { onPick(s) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = s == source, onClick = { onPick(s) })
            Text(s.label)
        }
    }
    Text(
        when {
            status.running -> "Getting TCGplayer's prices… ${status.done} of ${status.total} cards"
            status.tcgplayerAt == 0L -> "TCGplayer's prices: not downloaded yet"
            else -> "TCGplayer's prices: ${Fmt.dateTime(status.tcgplayerAt)}"
        },
        style = MaterialTheme.typography.bodySmall,
        color = if (status.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    status.error?.let { Text("Last update: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
}
