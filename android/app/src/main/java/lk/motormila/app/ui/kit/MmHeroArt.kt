package lk.motormila.app.ui.kit

import androidx.annotation.DrawableRes
import lk.motormila.app.R

/**
 * House photography bundled with the app (mirrors the web's
 * `src/lib/visualAssets.ts` slots, one photo per purpose). Every photo is a
 * real district scene or a neutral used-car yard; a district always shows its
 * own town, never another. Null means "no photo for this place", and the
 * caller falls back to the paper hero instead of inventing one.
 */
object MmHeroArt {
    @DrawableRes val colombo = R.drawable.hero_colombo
    @DrawableRes val kandy = R.drawable.hero_kandy
    @DrawableRes val galle = R.drawable.hero_galle
    @DrawableRes val gampaha = R.drawable.hero_gampaha

    /** Hub cards (web `assets/nav/`). */
    @DrawableRes val buy = R.drawable.card_buy
    @DrawableRes val prices = R.drawable.card_prices
    @DrawableRes val sell = R.drawable.card_sell
    @DrawableRes val tools = R.drawable.card_tools

    /**
     * The district's own photo where we have one (Colombo, Kandy, Galle,
     * Gampaha — same list as the web `districtVisual`), else [gampaha], the
     * neutral yard, so a page never shows one town captioned as another.
     */
    @DrawableRes
    fun forDistrict(district: String?): Int {
        val key = district?.lowercase()?.trim() ?: return gampaha
        return when {
            key.startsWith("colombo") -> colombo
            key.startsWith("kandy") -> kandy
            key.startsWith("galle") -> galle
            else -> gampaha
        }
    }

    /** True when we hold the district's own photograph (not the neutral yard). */
    fun hasOwnPhoto(district: String?): Boolean =
        district?.lowercase()?.trim()?.let {
            it.startsWith("colombo") || it.startsWith("kandy") || it.startsWith("galle") || it.startsWith("gampaha")
        } == true
}
