package lk.motormila.app.ui.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import lk.motormila.app.domain.model.DistrictStat
import lk.motormila.app.domain.model.HotDeal
import lk.motormila.app.domain.model.Insights
import lk.motormila.app.domain.model.PriceDrop
import lk.motormila.app.domain.model.StatsSummary
import lk.motormila.app.domain.model.TrendingModel
import lk.motormila.app.ui.home.HomeContent
import lk.motormila.app.ui.home.HomeUiState
import lk.motormila.app.ui.kit.MmChartCard
import lk.motormila.app.ui.kit.MmDataTable
import lk.motormila.app.ui.kit.MmFaq
import lk.motormila.app.ui.kit.MmFaqList
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmHeroSize
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoCard
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmReportTabs
import lk.motormila.app.ui.kit.MmResultPanel
import lk.motormila.app.ui.kit.MmResultRow
import lk.motormila.app.ui.kit.MmSectionHeader
import lk.motormila.app.ui.kit.MmSlice
import lk.motormila.app.ui.kit.MmSourceEntry
import lk.motormila.app.ui.kit.MmSourceLedger
import lk.motormila.app.ui.kit.MmStat
import lk.motormila.app.ui.kit.MmStatStrip
import lk.motormila.app.ui.kit.MmTable
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MotormilaTheme
import org.junit.Rule
import org.junit.Test

/**
 * Review shots for the v3 "paper, ink and evidence" language: the new Home and
 * one gallery of every kit component, in light and dark.
 *
 * Record with:
 *   cd android && MM_SHOWROOM=1 ./gradlew :app:recordPaparazziDirectDebug \
 *     --tests '*ShowroomV3ScreenshotsTest*'
 * Images land in app/src/test/snapshots/images/. Fixture data is illustrative.
 */
class ShowroomV3ScreenshotsTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6)

    private fun shot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        org.junit.Assume.assumeTrue(System.getenv("MM_SHOWROOM") == "1")
        paparazzi.snapshot(name = "${name}_${if (dark) "dark" else "light"}") {
            MotormilaTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(MmColors.current.background)) { content() }
            }
        }
    }

    private fun districts() = listOf(
        DistrictStat("Colombo", 6.9, 79.8, 4_821, 12_400_000.0, 9_750_000.0, "Toyota", "Aqua", 420),
        DistrictStat("Gampaha", 7.1, 80.0, 3_104, 8_900_000.0, 7_200_000.0, "Suzuki", "Wagon R", 310),
        DistrictStat("Kandy", 7.3, 80.6, 2_412, 9_800_000.0, 8_400_000.0, "Toyota", "Aqua", 260),
        DistrictStat("Galle", 6.0, 80.2, 1_208, 10_200_000.0, 8_900_000.0, "Honda", "Fit", 140),
        DistrictStat("Kurunegala", 7.5, 80.4, 980, 8_100_000.0, 7_000_000.0, "Toyota", "Vitz", 90),
    )

    private fun state() = HomeUiState(
        isLoading = false,
        summary = StatsSummary(
            totalListings = 12_525,
            avgPriceLkr = 9_840_000.0,
            goodDealsCount = 1_284,
            districtsCovered = 5,
            sourceCount = 6,
            listingsThisWeek = 1_902,
        ),
        insights = Insights(
            newListings24h = 342,
            trendingModels = listOf(
                TrendingModel("Toyota", "Aqua", 2_140, 9_250_000.0, -1.4, null),
                TrendingModel("Suzuki", "Wagon R", 1_870, 5_600_000.0, 0.8, null),
                TrendingModel("Honda", "Fit", 1_204, 7_900_000.0, 2.1, null),
            ),
            hotDeals = listOf(
                HotDeal(1, "Toyota", "Aqua G Grade", 2017, "Colombo", "ikman", 8_150_000.0, 16.4, null),
                HotDeal(2, "Honda", "Fit Hybrid", 2016, "Gampaha", "riyasewana", 6_950_000.0, 9.2, null),
                HotDeal(3, "Suzuki", "Wagon R FX", 2018, "Kandy", "patpat", 4_880_000.0, 7.1, null),
            ),
        ),
        priceDrops = listOf(
            PriceDrop(Sweep.nissan, 1_125_000.0, 950_000.0, 15.6, "2026-11-27"),
        ),
        districts = districts(),
    )

    @Test
    fun home_light() = shot("home", dark = false) {
        HomeContent(
            state = state(), onRefresh = {}, onRetry = {}, onDismissCached = {},
            banner = {}, onListingClick = {}, onSearchClick = {}, onAlertsClick = {}, onSeeAll = {},
        )
    }

    @Test
    fun home_dark() = shot("home", dark = true) {
        HomeContent(
            state = state(), onRefresh = {}, onRetry = {}, onDismissCached = {},
            banner = {}, onListingClick = {}, onSearchClick = {}, onAlertsClick = {}, onSeeAll = {},
        )
    }

    @Test
    fun hero_light() = shot("hero", dark = false) { HeroBlock() }

    @Test
    fun hero_dark() = shot("hero", dark = true) { HeroBlock() }

    @Composable
    private fun HeroBlock() {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            MmPhotoHero(
                image = MmHeroArt.colombo,
                title = "Colombo",
                accent = "asking prices, updated hourly",
                eyebrow = "Live district",
                body = "Every ad in the district, read from the marketplaces sellers actually use.",
                caption = "4,821 ads · median Rs 9.75 Mn · most listed Toyota Aqua",
                size = MmHeroSize.Short,
                stats = listOf(
                    MmStat("Median asking", "Rs 9.75 Mn", "4,821 ads"),
                    MmStat("Below typical", "1,284", "vs similar Aquas"),
                ),
            )
            MmSectionHeader(title = "Best priced today", eyebrow = "Below typical asking", actionLabel = "See all")
            MmStatStrip(
                items = listOf(
                    MmStat("Ads indexed", "12,525", "6 marketplaces · 5 districts"),
                    MmStat("Avg asking", "Rs 9.84 Mn", "All listed ads"),
                    MmStat("New today", "342", "Last 24 hours"),
                ),
                modifier = Modifier.padding(20.dp),
            )
        }
    }

    @Test
    fun evidence_light() = shot("evidence", dark = false) { EvidenceBlock() }

    @Test
    fun evidence_dark() = shot("evidence", dark = true) { EvidenceBlock() }

    @Composable
    private fun EvidenceBlock() {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MmResultPanel(
                value = "Rs 8.15 Mn",
                label = "Asking price",
                caption = "16% below the typical asking price of a 2017 Aqua",
                slices = listOf(
                    MmSlice("Typical asking", 70.0, Color(0xFF0067E6)),
                    MmSlice("This ad", 30.0, Color(0xFF26BA75)),
                ),
                rows = listOf(
                    MmResultRow("Typical asking · 2017 Aqua", "Rs 9.75 Mn"),
                    MmResultRow("Compared ads", "148", hint = "Same year, ±20,000 km"),
                    MmResultRow("This ad", "Rs 8.15 Mn", emphasis = true),
                ),
                footnote = "Asking prices are compared with asking prices, not with sale values.",
            )
            MmChartCard(
                title = "Median asking, Colombo",
                subtitle = "Last 6 months · all body types",
                value = "Rs 9.75 Mn",
                table = MmTable(
                    columns = listOf("Month", "Median"),
                    rows = listOf(
                        listOf("Jun", "9.2 Mn"), listOf("Jul", "9.3 Mn"),
                        listOf("Aug", "9.5 Mn"), listOf("Sep", "9.6 Mn"),
                    ),
                ),
            ) {
                Text("chart", style = lk.motormila.app.ui.theme.MmType.current.caption)
            }
            MmSourceLedger(
                entries = listOf(
                    MmSourceEntry("Colombo", 4_821, "Rs 9.75 Mn"),
                    MmSourceEntry("Gampaha", 3_104, "Rs 7.20 Mn"),
                    MmSourceEntry("Kandy", 2_412, "Rs 8.40 Mn"),
                ),
                title = "Where the stock is",
                totalLabel = "Total ads indexed",
                total = 12_525,
            )
            MmMethodBlock(
                title = "How we price",
                steps = listOf(
                    "We read asking prices from 6 Sri Lankan marketplaces, every day.",
                    "We group each ad with the same make, model, year and mileage band.",
                    "A fair price is what similar cars are asking — never a promise of value.",
                ),
                footnote = "Estimates compare asking prices with asking prices.",
            )
            MmFaqList(
                items = listOf(
                    MmFaq("Where do these ads come from?", "Public listings on the marketplaces named above."),
                    MmFaq("What does 'below typical' mean?", "The asking price is under the median for similar cars."),
                ),
            )
        }
    }

    @Test
    fun cards_light() = shot("cards", dark = false) { CardBlock() }

    @Test
    fun cards_dark() = shot("cards", dark = true) { CardBlock() }

    @Composable
    private fun CardBlock() {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MmReportTabs(tabs = listOf("Overview", "Prices", "Districts", "Models"), selectedIndex = 1, onSelect = {})
            MmPhotoCard(
                image = MmHeroArt.buy,
                title = "Every ad, one search",
                eyebrow = "Buy",
                meta = "12,525 ads · 6 marketplaces",
            )
            MmDataTable(
                table = MmTable(
                    columns = listOf("District", "Ads", "Median"),
                    rows = listOf(
                        listOf("Colombo", "4,821", "Rs 9.75 Mn"),
                        listOf("Gampaha", "3,104", "Rs 7.20 Mn"),
                        listOf("Kandy", "2,412", "Rs 8.40 Mn"),
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
