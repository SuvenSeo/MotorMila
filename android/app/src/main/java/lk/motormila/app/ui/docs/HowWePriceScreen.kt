package lk.motormila.app.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import lk.motormila.app.R
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonSize
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmDotEyebrow
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmSlice
import lk.motormila.app.ui.kit.MmStackedBar
import lk.motormila.app.ui.kit.MmSurfaceBand
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

/**
 * `/how-we-price` — the method document every price claim in the app points
 * at. Ports `src/pages/HowWePrice.tsx`: same sections, in the same order,
 * with the thresholds read from [PriceMethod] so the copy cannot drift from
 * the scoring code it describes.
 *
 * The web page's live worked example (`components/pricing/WorkedExample`) is
 * not reproduced: it scores one real ad from a second round trip, and this
 * document is deliberately offline-readable. The CTA at the end leads to the
 * same place that example does.
 */
@Composable
fun HowWePriceScreen(
    onBack: () -> Unit,
    onOpenSafeTransfer: (() -> Unit)? = null,
    onOpenRemoval: (() -> Unit)? = null,
    onOpenEstimate: (() -> Unit)? = null,
    onOpenBrowse: (() -> Unit)? = null,
) {
    val toc = listOf(
        stringResource(R.string.hwp_toc_fmv),
        stringResource(R.string.hwp_toc_confidence),
        stringResource(R.string.hwp_toc_asking),
        stringResource(R.string.hwp_toc_verify),
        stringResource(R.string.hwp_toc_sources),
        stringResource(R.string.hwp_toc_freshness),
        stringResource(R.string.hwp_toc_limits),
    )

    MmProsePage(
        screenTitle = stringResource(R.string.hwp_screen_title),
        title = stringResource(R.string.hwp_title),
        accent = stringResource(R.string.hwp_title_accent),
        eyebrow = stringResource(R.string.hwp_eyebrow),
        body = stringResource(R.string.hwp_body),
        onBack = onBack,
        toc = toc,
        updated = stringResource(R.string.hwp_updated),
    ) {
        item(key = "fmv") {
            MmSection(title = stringResource(R.string.hwp_fmv_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(
                        listOf(
                            stringResource(R.string.hwp_fmv_p1),
                            stringResource(R.string.hwp_fmv_p2),
                        ),
                    )
                    MmBulletList(
                        listOf(
                            stringResource(R.string.hwp_fmv_b1),
                            stringResource(R.string.hwp_fmv_b2, PriceMethod.YEAR_WINDOW),
                            stringResource(R.string.hwp_fmv_b3),
                            stringResource(R.string.hwp_fmv_b4),
                            stringResource(R.string.hwp_fmv_b5),
                        ),
                    )
                    MmProse(listOf(stringResource(R.string.hwp_fmv_p3, PriceMethod.MAX_COMPS)))
                    MmMethodBlock(
                        title = stringResource(R.string.hwp_method_title),
                        steps = listOf(
                            stringResource(R.string.hwp_method_s1, PriceMethod.YEAR_WINDOW),
                            stringResource(R.string.hwp_method_s2, (PriceMethod.MILEAGE_CAP * 100).toInt()),
                            stringResource(R.string.hwp_method_s3, PriceMethod.MAX_COMPS),
                            stringResource(R.string.hwp_method_s4),
                        ),
                    )
                    DealBandsCard()
                }
            }
        }

        item(key = "confidence") {
            MmSection(
                title = stringResource(R.string.hwp_conf_title),
                description = stringResource(R.string.hwp_conf_intro),
                topPadding = MmSpacing.md,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    ConfidenceCard(
                        rows = listOf(
                            ConfidenceRow(
                                pips = 3,
                                term = stringResource(R.string.hwp_conf_high),
                                desc = stringResource(R.string.hwp_conf_high_desc, PriceMethod.HIGH_CONF_COMPS),
                            ),
                            ConfidenceRow(
                                pips = 2,
                                term = stringResource(R.string.hwp_conf_medium),
                                desc = stringResource(
                                    R.string.hwp_conf_medium_desc,
                                    PriceMethod.MEDIUM_CONF_COMPS,
                                    PriceMethod.HIGH_CONF_COMPS - 1,
                                ),
                            ),
                            ConfidenceRow(
                                pips = 1,
                                term = stringResource(R.string.hwp_conf_low),
                                desc = stringResource(R.string.hwp_conf_low_desc, PriceMethod.MEDIUM_CONF_COMPS),
                            ),
                            ConfidenceRow(
                                pips = 0,
                                term = stringResource(R.string.hwp_conf_none),
                                desc = stringResource(R.string.hwp_conf_none_desc),
                            ),
                        ),
                    )
                }
            }
        }

        item(key = "asking") {
            MmSection(title = stringResource(R.string.hwp_ask_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(listOf(stringResource(R.string.hwp_ask_p1)))
                    MmCallout(stringResource(R.string.hwp_ask_p2))
                }
            }
        }

        item(key = "verify") {
            MmSection(title = stringResource(R.string.hwp_verify_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(
                        listOf(
                            stringResource(R.string.hwp_verify_p1, PriceMethod.verifyBelowPct.toInt()),
                            stringResource(R.string.hwp_verify_p2),
                        ),
                    )
                    MmBulletList(
                        listOf(
                            stringResource(R.string.hwp_verify_b1),
                            stringResource(R.string.hwp_verify_b2),
                            stringResource(R.string.hwp_verify_b3),
                        ),
                        marker = MmBulletMarker.Caution,
                    )
                    if (onOpenSafeTransfer != null) {
                        MmLinkRow(stringResource(R.string.hwp_verify_link), onOpenSafeTransfer)
                    }
                }
            }
        }

        item(key = "sources") {
            MmSection(title = stringResource(R.string.hwp_sources_title), topPadding = MmSpacing.md) {
                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                    MmProse(listOf(stringResource(R.string.hwp_sources_p1)))
                    SourceDirectory()
                    MmProse(listOf(stringResource(R.string.hwp_sources_p2)))
                    if (onOpenRemoval != null) {
                        MmLinkRow(stringResource(R.string.hwp_sources_removal), onOpenRemoval)
                    }
                }
            }
        }

        item(key = "freshness") {
            MmSection(title = stringResource(R.string.hwp_fresh_title), topPadding = MmSpacing.md) {
                MmProse(listOf(stringResource(R.string.hwp_fresh_p1)))
            }
        }

        item(key = "limits") {
            MmSection(title = stringResource(R.string.hwp_limits_title), topPadding = MmSpacing.md) {
                MmBulletList(
                    listOf(
                        stringResource(R.string.hwp_limits_b1),
                        stringResource(R.string.hwp_limits_b2),
                        stringResource(R.string.hwp_limits_b3),
                        stringResource(R.string.hwp_limits_b4),
                        stringResource(R.string.hwp_limits_b5),
                    ),
                    marker = MmBulletMarker.Index,
                )
            }
        }

        if (onOpenEstimate != null || onOpenBrowse != null) {
            item(key = "cta") {
                Column(Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section)) {
                    MmSurfaceBand {
                        Text(
                            text = stringResource(R.string.hwp_cta_title),
                            style = MmType.current.titleM,
                            color = MmColors.current.textPrimary,
                        )
                        Spacer(Modifier.height(MmSpacing.md))
                        Row(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                            if (onOpenEstimate != null) {
                                MmButton(
                                    text = stringResource(R.string.hwp_cta_estimate),
                                    onClick = onOpenEstimate,
                                    size = MmButtonSize.Small,
                                )
                            }
                            if (onOpenBrowse != null) {
                                MmButton(
                                    text = stringResource(R.string.hwp_cta_browse),
                                    onClick = onOpenBrowse,
                                    style = MmButtonStyle.Secondary,
                                    size = MmButtonSize.Small,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The web's deal-band scale: below / near / above, with the thresholds that bound each. */
@Composable
private fun DealBandsCard() {
    val c = MmColors.current
    val below = PriceMethod.belowPct.toInt()
    val above = PriceMethod.abovePct.toInt()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surfaceRaised)
            .border(1.dp, c.outline, MmShapes.lg)
            .padding(MmSpacing.cardPadding),
    ) {
        MmDotEyebrow(stringResource(R.string.hwp_bands_title))
        Spacer(Modifier.height(14.dp))
        MmStackedBar(
            slices = listOf(
                MmSlice(stringResource(R.string.hwp_bands_below), 1.0, c.dealGood),
                MmSlice(stringResource(R.string.hwp_bands_near), 1.0, c.dealFair),
                MmSlice(stringResource(R.string.hwp_bands_above), 1.0, c.dealHigh),
            ),
        )
        Spacer(Modifier.height(12.dp))
        listOf(
            Triple(stringResource(R.string.hwp_bands_below), stringResource(R.string.hwp_bands_below_range, below), c.dealGood),
            Triple(
                stringResource(R.string.hwp_bands_near),
                stringResource(R.string.hwp_bands_near_range, below, above),
                c.dealFair,
            ),
            Triple(stringResource(R.string.hwp_bands_above), stringResource(R.string.hwp_bands_above_range, above), c.dealHigh),
        ).forEach { (label, range, tone) ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
            ) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(tone))
                Text(label, style = MmType.current.labelS, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(range, style = MmType.current.caption, color = c.textTertiary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.hwp_bands_caption, below, above),
            style = MmType.current.caption,
            color = c.textTertiary,
        )
    }
}

private data class ConfidenceRow(val pips: Int, val term: String, val desc: String)

@Composable
private fun ConfidenceCard(rows: List<ConfidenceRow>) {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.lg)
            .background(c.surface)
            .padding(MmSpacing.cardPadding),
    ) {
        rows.forEachIndexed { index, row ->
            if (index > 0) MmHairline()
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clearAndSetSemantics {},
                    ) {
                        repeat(3) { i ->
                            Box(
                                Modifier
                                    .size(width = 14.dp, height = 6.dp)
                                    .clip(MmShapes.pill)
                                    .background(if (i < row.pips) c.brandBright else c.outline),
                            )
                        }
                    }
                    Text(row.term, style = MmType.current.label, color = c.textPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Text(row.desc, style = MmType.current.bodyS, color = c.textSecondary)
            }
        }
    }
}

/** One row per source site: the name, then its domain. Mirrors `src/lib/listingSources.ts`. */
@Composable
private fun SourceDirectory() {
    val c = MmColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MmShapes.md)
            .border(1.dp, c.outline, MmShapes.md)
            .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
        ListingSources.forEachIndexed { index, source ->
            if (index > 0) MmHairline()
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(source.name, style = MmType.current.labelS, color = c.textPrimary, modifier = Modifier.weight(1f))
                Text(source.domain, style = MmType.current.caption, color = c.textTertiary)
            }
        }
    }
}

private data class ListingSource(val name: String, val domain: String)

private val ListingSources = listOf(
    ListingSource("ikman.lk", "ikman.lk"),
    ListingSource("Riyasewana", "riyasewana.com"),
    ListingSource("patpat.lk", "patpat.lk"),
    ListingSource("Hit Ad", "hitad.lk"),
    ListingSource("SaleMe.lk", "saleme.lk"),
    ListingSource("RiyaHub", "riyahub.lk"),
    ListingSource("AutoLanka", "autolanka.com"),
    ListingSource("Auto Lanka", "auto-lanka.com"),
    ListingSource("AutoDirect", "autodirect.lk"),
    ListingSource("AutoStream", "autostream.lk"),
    ListingSource("Carshop", "carshop.lk"),
    ListingSource("Cartivate Motors", "cartivatemotors.lk"),
    ListingSource("Cars at DIMO", "carsatdimo.lk"),
    ListingSource("PermitSale", "permitsale.lk"),
)
