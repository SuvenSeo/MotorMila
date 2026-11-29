package lk.motormila.app.ui.docs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import lk.motormila.app.R

@Composable
fun DocsScreen(
    onBack: () -> Unit,
    initialSectionId: String? = null,
) {
    val sections = remember {
        DocsCatalog.sections.map {
            DocumentSection(it.id, it.title, it.summary, it.body, it.bullets)
        }
    }
    MmDocumentLayout(
        screenTitle = stringResource(R.string.hub_docs_title),
        title = stringResource(R.string.document_v3_docs_title),
        eyebrow = stringResource(R.string.document_v3_docs_eyebrow),
        body = stringResource(R.string.document_v3_docs_body),
        sections = sections,
        onBack = onBack,
        initialSectionId = initialSectionId,
    )
}
