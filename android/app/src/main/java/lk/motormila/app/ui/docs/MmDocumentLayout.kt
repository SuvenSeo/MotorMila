package lk.motormila.app.ui.docs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.launch
import lk.motormila.app.R
import lk.motormila.app.ui.common.MmScreen
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmCompactHero
import lk.motormila.app.ui.kit.MmDocumentToc
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.kit.MmSection
import lk.motormila.app.ui.kit.MmTocEntry
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmMotion
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

internal data class DocumentSection(
    val id: String,
    val title: String,
    val summary: String? = null,
    val paragraphs: List<String>,
    val bullets: List<String>,
)

@Composable
internal fun MmDocumentLayout(
    screenTitle: String,
    title: String,
    eyebrow: String,
    body: String,
    sections: List<DocumentSection>,
    onBack: () -> Unit,
    initialSectionId: String? = null,
    updated: String? = null,
    relatedLabel: String? = null,
    onOpenRelated: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reduced = MmMotion.reduced
    val colors = MmColors.current
    val type = MmType.current
    val measurer = rememberTextMeasurer()
    val measure = measurer.measure(AnnotatedString("0".repeat(68)), style = type.bodyM, softWrap = false).size.width
    val maxColumnWidth = with(LocalDensity.current) { measure.toDp() } + MmSpacing.gutter * 2

    LaunchedEffect(initialSectionId) {
        val index = sections.indexOfFirst { it.id == initialSectionId }
        if (index >= 0) listState.scrollToItem(index + 2)
    }

    MmScreen(title = screenTitle, onBack = onBack, largeTitle = false) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = maxColumnWidth).fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(bottom = MmSpacing.section),
                verticalArrangement = Arrangement.spacedBy(MmSpacing.lg),
            ) {
                item(key = "document-hero") {
                    MmCompactHero(title = title, eyebrow = eyebrow, body = body)
                }
                item(key = "document-contents") {
                    MmDocumentToc(
                        entries = sections.mapIndexed { index, section ->
                            MmTocEntry(section.title) {
                                scope.launch {
                                    if (reduced) listState.scrollToItem(index + 2)
                                    else listState.animateScrollToItem(index + 2)
                                }
                            }
                        },
                        modifier = Modifier.padding(horizontal = MmSpacing.gutter),
                        title = stringResource(R.string.document_v3_toc),
                    )
                }
                items(sections, key = { it.id }) { section ->
                    MmSection(title = section.title, description = section.summary, topPadding = MmSpacing.md) {
                        Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.md)) {
                            section.paragraphs.forEach { paragraph ->
                                Text(paragraph, style = type.bodyM, color = colors.textPrimary)
                            }
                            if (section.bullets.isNotEmpty()) {
                                MmHairline()
                                Column(verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                                    section.bullets.forEach { bullet ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
                                            Text("•", style = type.bodyM, color = colors.brandText)
                                            Text(bullet, style = type.bodyM, color = colors.textSecondary, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (updated != null || (relatedLabel != null && onOpenRelated != null)) {
                    item(key = "document-footer") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = MmSpacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(MmSpacing.md),
                        ) {
                            MmHairline()
                            if (updated != null) {
                                Text(updated, style = type.caption, color = colors.textSecondary)
                            }
                            if (relatedLabel != null && onOpenRelated != null) {
                                MmButton(relatedLabel, onOpenRelated, style = MmButtonStyle.Secondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
