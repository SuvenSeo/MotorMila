package lk.motormila.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import lk.motormila.app.R
import lk.motormila.app.domain.model.Listing
import lk.motormila.app.ui.components.MmButton
import lk.motormila.app.ui.components.MmButtonStyle
import lk.motormila.app.ui.kit.MmHairline
import lk.motormila.app.ui.theme.MmColors
import lk.motormila.app.ui.theme.MmShapes
import lk.motormila.app.ui.theme.MmSpacing
import lk.motormila.app.ui.theme.MmType

@Composable
internal fun SearchQueryField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    suggestions: List<Listing>,
    recentSearches: List<String>,
    onSuggestionClick: (Listing) -> Unit,
    onRecentClick: (String) -> Unit,
    onRecentRemove: (String) -> Unit,
    onClearRecents: () -> Unit,
    onVoiceClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = MmColors.current
    val t = MmType.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    val finishEditing = {
        keyboard?.hide()
        focus.clearFocus()
    }
    val submit = {
        onSearch(query)
        finishEditing()
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MmSpacing.sm)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.mm_vehicle_search_cd), style = t.labelS) },
            textStyle = t.bodyM,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() }),
            shape = MmShapes.sm,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = c.surfaceRaised,
                unfocusedContainerColor = c.surfaceRaised,
                focusedBorderColor = c.brandText,
                unfocusedBorderColor = c.outlineStrong,
                focusedTextColor = c.textPrimary,
                unfocusedTextColor = c.textPrimary,
                focusedLabelColor = c.brandText,
                unfocusedLabelColor = c.textSecondary,
                cursorColor = c.brandText,
            ),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = c.textSecondary) },
            trailingIcon = {
                Row {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(MmSpacing.touch)) {
                            Icon(Icons.Filled.Close, stringResource(R.string.v19_search_clear_cd), tint = c.textSecondary)
                        }
                    }
                    if (onVoiceClick != null) {
                        IconButton(onClick = onVoiceClick, modifier = Modifier.size(MmSpacing.touch)) {
                            Icon(Icons.Filled.Mic, stringResource(R.string.mm_voice_search_cd), tint = c.brandText)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        )
        if (!focused || (query.isBlank() && recentSearches.isEmpty())) return@Column

        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(MmShapes.lg)
                .background(c.surfaceRaised).border(1.dp, c.outline, MmShapes.lg),
        ) {
            if (query.isNotBlank()) {
                item {
                    MmButton(
                        text = stringResource(R.string.v19_search_for_query, query.trim()),
                        onClick = submit,
                        style = MmButtonStyle.Ghost,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items(suggestions, key = { it.id }) { listing ->
                    MmHairline()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = MmSpacing.touch)
                            .clickable(role = Role.Button) {
                                finishEditing()
                                onSuggestionClick(listing)
                            }
                            .padding(MmSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MmSpacing.md),
                    ) {
                        AsyncImage(
                            model = listing.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(MmSpacing.touch).clip(MmShapes.sm),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(listing.displayName, color = c.textPrimary, style = t.label)
                            Text(listing.formattedPrice(), color = c.textSecondary, style = t.numeric)
                        }
                    }
                }
            } else {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = MmSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.v19_search_recent_title),
                            style = t.labelS,
                            color = c.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        MmButton(
                            text = stringResource(R.string.v19_search_clear_history),
                            onClick = onClearRecents,
                            style = MmButtonStyle.Ghost,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                items(recentSearches.take(5), key = { it }) { recent ->
                    MmHairline()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            recent,
                            style = t.bodyM,
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f).heightIn(min = MmSpacing.touch)
                                .clickable(role = Role.Button) {
                                    onRecentClick(recent)
                                    finishEditing()
                                }
                                .padding(MmSpacing.md),
                        )
                        IconButton(onClick = { onRecentRemove(recent) }, modifier = Modifier.size(MmSpacing.touch)) {
                            Icon(
                                Icons.Filled.Close,
                                stringResource(R.string.v19_search_remove_recent_cd, recent),
                                tint = c.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
