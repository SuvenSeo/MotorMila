package lk.motormila.app.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lk.motormila.app.R
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
fun PriceIndexScreen(
    onBack: () -> Unit,
    onOpenPro: () -> Unit,
    viewModel: PriceIndexViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = MmColors.current
    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch).padding(horizontal = MmSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(MmSpacing.touch)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.mr_back), tint = c.textPrimary)
            }
            Text(
                text = stringResource(R.string.mr_index_eyebrow),
                modifier = Modifier.padding(horizontal = MmSpacing.sm),
                color = c.textPrimary,
                style = MmType.current.titleS,
            )
        }
        MmHairline()
        when {
            state.isLoading || state.error != null -> Box(Modifier.padding(MmSpacing.gutter)) {
                ReportNotice(
                    text = stringResource(if (state.isLoading) R.string.mr_loading else R.string.mr_index_error),
                    loading = state.isLoading,
                    onRetry = if (state.isLoading) null else viewModel::refresh,
                )
            }
            else -> PriceIndexPane(index = state.index, onOpenPro = onOpenPro)
        }
    }
}
