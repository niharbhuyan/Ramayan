package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.IndianLanguage
import com.example.localization.RamayanLocalizationModule

/**
 * Horizontal one-tap script switcher showcasing Hindi, Sanskrit, Tamil, Telugu,
 * Bengali, Marathi, Gujarati, Kannada, Malayalam, Punjabi, Odia, and English,
 * with script-aware typography so matras and ligatures render cleanly.
 */
@Composable
fun IndicScriptQuickBar(
    languages: List<IndianLanguage>,
    selectedCode: String,
    onSelect: (IndianLanguage) -> Unit,
    modifier: Modifier = Modifier,
    translatedCodes: Set<String> = emptySet(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp)
) {
    val quickList = RamayanLocalizationModule.quickSwitchCodes.mapNotNull { code ->
        languages.firstOrNull { it.code == code }
    }

    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(quickList, key = { it.code }) { lang ->
            val selected = lang.code == selectedCode
            val isTranslatedOffline = translatedCodes.contains(lang.code)
            FilterChip(
                selected = selected,
                onClick = { onSelect(lang) },
                leadingIcon = if (isTranslatedOffline) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Saved offline",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else null,
                label = {
                    Text(
                        text = lang.nativeName,
                        style = RamayanLocalizationModule.adaptTextStyle(
                            MaterialTheme.typography.labelLarge,
                            lang.code
                        ),
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("indic_quick_chip_${lang.code}")
            )
        }
    }
}
