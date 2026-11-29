package lk.motormila.app.ui.legal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R
import lk.motormila.app.ui.docs.DocumentSection
import lk.motormila.app.ui.docs.MmDocumentLayout

@Composable
fun LegalScreen(
    documentId: String,
    onBack: () -> Unit,
    onOpenOther: () -> Unit,
) {
    val document = LegalCatalog.byId(documentId)
    val sections = remember(document) {
        document.sections.map {
            DocumentSection(id = it.heading, title = it.heading, paragraphs = it.paragraphs, bullets = it.bullets)
        }
    }
    val isTerms = document.id == "terms"
    MmDocumentLayout(
        screenTitle = stringResource(if (isTerms) R.string.settings_terms_title else R.string.settings_privacy_title),
        title = document.title,
        eyebrow = stringResource(R.string.settings_legal),
        body = document.subtitle,
        sections = sections,
        updated = document.updated,
        relatedLabel = stringResource(if (isTerms) R.string.settings_privacy_title else R.string.settings_terms_title),
        onOpenRelated = onOpenOther,
        onBack = onBack,
    )
}
