package lk.motormila.app.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.ui.kit.MmMethodBlock

@Composable
internal fun PriceComparisonMethod(modifier: Modifier = Modifier) {
    MmMethodBlock(
        title = stringResource(R.string.discovery_method_title),
        steps = listOf(
            stringResource(R.string.discovery_method_ads),
            stringResource(R.string.discovery_method_comparables),
            stringResource(R.string.discovery_method_verdict),
        ),
        footnote = stringResource(R.string.discovery_method_footnote),
        modifier = modifier,
    )
}
