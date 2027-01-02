package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EpisodeProgress
import com.example.data.Kanda
import com.example.data.RamayanCatalog
import com.example.localization.RamayanLocalizationModule
import com.example.ui.theme.DiyaGlow

/**
 * Rich visual browser component listing all 7 Kandas of the Ramayan
 * with epic artwork, Sanskrit & English titles, episode counts, and completion badges.
 */
@Composable
fun KandaBrowserSection(
    kandas: List<Kanda>,
    selectedKanda: Kanda?,
    languageCode: String = "en",
    progressMap: Map<String, EpisodeProgress>,
    onSelectKanda: (Kanda?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "The 7 Kandas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap any book to browse its episodes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (selectedKanda != null) {
                TextButton(
                    onClick = { onSelectKanda(null) },
                    modifier = Modifier.testTag("kanda_browser_show_all")
                ) {
                    Text("Show All (42)")
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(kandas, key = { it.id }) { kanda ->
                val isSelected = selectedKanda == kanda
                val kandaEpisodes = RamayanCatalog.episodesFor(kanda)
                val completedInKanda = kandaEpisodes.count { progressMap[it.id]?.isCompleted == true }

                KandaCard(
                    kanda = kanda,
                    languageCode = languageCode,
                    isSelected = isSelected,
                    completedCount = completedInKanda,
                    onClick = {
                        onSelectKanda(if (isSelected) null else kanda)
                    }
                )
            }
        }
    }
}

@Composable
private fun KandaCard(
    kanda: Kanda,
    languageCode: String,
    isSelected: Boolean,
    completedCount: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = if (isSelected) BorderStroke(2.5.dp, DiyaGlow)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shadowElevation = if (isSelected) 6.dp else 2.dp,
        modifier = Modifier
            .width(204.dp)
            .height(142.dp)
            .clickable(onClick = onClick)
            .testTag("kanda_card_${kanda.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            EpicArtwork(
                drawableRes = kanda.artworkRes,
                contentDescription = "${kanda.englishTitle} artwork",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x33000000),
                                Color(0x88140903),
                                Color(0xE8160A04)
                            )
                        )
                    )
            )

            // Top row: Kanda index & episode count indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) DiyaGlow else Color(0x99201007)
                ) {
                    Text(
                        text = "KANDA ${kanda.number}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color(0xFF211003) else Color(0xFFFFE5B4),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xAA0D0704)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (completedCount >= kanda.episodeCount && kanda.episodeCount > 0) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed Kanda",
                                tint = DiyaGlow,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = if (completedCount > 0) "$completedCount/${kanda.episodeCount} Ep"
                            else "${kanda.episodeCount} Episodes",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Bottom titles
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = kanda.sanskritName,
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelMedium, "sa"),
                    color = Color(0xFFFFDC96),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = RamayanLocalizationModule.localizedKandaTitle(kanda, languageCode),
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.titleMedium, languageCode),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = RamayanLocalizationModule.localizedKandaSubtitle(kanda, languageCode),
                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, languageCode),
                    color = Color(0xFFE6D4C0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
