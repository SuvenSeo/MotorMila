package lk.motormila.app.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.ui.common.ProNotifyBlock
import lk.motormila.app.ui.common.mmScreenPadding
import lk.motormila.app.ui.common.mn
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmFaq
import lk.motormila.app.ui.kit.MmFaqList
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmHeroArt
import lk.motormila.app.ui.kit.MmMethodBlock
import lk.motormila.app.ui.kit.MmPhotoHero
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.pricing.PricingCatalog
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun ProPreview(
    comingSoon: Boolean,
    onUpgrade: (() -> Unit)? = null,
    onOpenDistrict: ((String) -> Unit)? = null,
) {
    val c = MmColors.current
    val type = MmType.current
    LazyColumn(
        Modifier.fillMaxSize().background(c.background),
        contentPadding = mmScreenPadding(bottom = MmSpacing.xl),
    ) {
        item(key = "hero") {
            MmPhotoHero(
                image = MmHeroArt.tools,
                title = stringResource(R.string.pp3_pro_preview_title),
                accent = stringResource(if (comingSoon) R.string.scr_price_pro_soon else R.string.pp3_pro_preview_accent),
                eyebrow = stringResource(R.string.scr_pro_title),
            )
        }
        item(key = "plan") {
            MmSection(
                title = stringResource(R.string.pp3_pro_plan),
                eyebrow = stringResource(R.string.pp3_price_plans),
                description = stringResource(if (comingSoon) R.string.scr_pro_soon_body else R.string.pp3_pro_paywall_body),
            ) {
                ProPaper {
                    ProEvidenceRow(
                        stringResource(R.string.pp3_price_per_month),
                        stringResource(R.string.pp3_price_pro_monthly),
                    )
                    if (comingSoon) {
                        MmHairline()
                        ProEvidenceRow(
                            stringResource(R.string.pp3_price_plan_status),
                            stringResource(R.string.pp3_price_planned),
                        )
                    }
                }
            }
        }
        item(key = "example") {
            MmSection(
                title = stringResource(R.string.pp3_pro_example),
                eyebrow = stringResource(R.string.pp3_pro_preview_accent),
                description = stringResource(R.string.pp3_pro_example_note),
            ) {
                ProPaper {
                    Text(
                        "Toyota Aqua",
                        style = type.titleS,
                        color = c.textPrimary,
                        modifier = Modifier.padding(MmSpacing.cardPadding),
                    )
                    MmHairline()
                    ProEvidenceRow(stringResource(R.string.pp3_pro_median), mn(6_900_000.0))
                    MmHairline()
                    ProEvidenceRow(stringResource(R.string.pp3_pro_listings), "167")
                    MmHairline()
                    ProEvidenceRow(stringResource(R.string.pp3_pro_top_district), stringResource(R.string.pp3_district_gampaha))
                }
            }
        }
        item(key = "features") {
            MmSection(
                title = stringResource(R.string.pp3_pro_features),
                eyebrow = stringResource(R.string.pp3_pro_locked),
                description = stringResource(R.string.pp3_pro_unlock_description),
            ) {
                ProPaper {
                    PricingCatalog.proFeatures.forEachIndexed { index, feature ->
                        if (index > 0) MmHairline()
                        Row(
                            Modifier.fillMaxWidth().padding(MmSpacing.cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm),
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(MmSpacing.lg),
                            )
                            Text(
                                stringResource(feature),
                                style = type.bodyM,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
        if (onOpenDistrict != null) {
            item(key = "district_links") {
                MmSection(
                    title = stringResource(R.string.pp3_pro_districts),
                    eyebrow = stringResource(R.string.pp3_pro_areas),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                        listOf(
                            "Colombo" to R.string.pp3_district_colombo,
                            "Gampaha" to R.string.pp3_district_gampaha,
                        ).forEach { (district, label) ->
                            MmButton(
                                text = stringResource(label),
                                onClick = { onOpenDistrict(district) },
                                style = MmButtonStyle.Secondary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        item(key = "action") {
            MmSection(
                title = stringResource(if (comingSoon) R.string.pp3_pro_launch else R.string.pp3_pro_unlock),
                eyebrow = stringResource(R.string.scr_pro_title),
            ) {
                if (comingSoon) {
                    ProNotifyBlock()
                } else if (onUpgrade != null) {
                    MmButton(
                        text = stringResource(R.string.pp3_pro_unlock),
                        onClick = onUpgrade,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "method") {
            MmMethodBlock(
                title = stringResource(R.string.pp3_method_title),
                steps = listOf(
                    stringResource(R.string.pp3_method_public_ads),
                    stringResource(R.string.pp3_method_asking),
                    stringResource(R.string.pp3_method_gap),
                ),
                modifier = Modifier.padding(horizontal = MmSpacing.gutter).padding(top = MmSpacing.section),
            )
        }
        item(key = "faq") {
            MmSection(
                title = stringResource(R.string.scr_price_faq),
                eyebrow = stringResource(R.string.pp3_price_faq_eyebrow),
            ) {
                MmFaqList(
                    items = PricingCatalog.faqs.filter {
                        it.question == R.string.scr_price_faq_source_q ||
                            (comingSoon && it.question == R.string.scr_price_faq_pro_q)
                    }.map { MmFaq(stringResource(it.question), stringResource(it.answer)) },
                )
            }
        }
    }
}
