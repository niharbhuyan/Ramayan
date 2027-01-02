package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Episode
import com.example.data.EpisodeFilterMode
import com.example.data.EpisodeProgress
import com.example.data.IndianLanguage
import com.example.data.Kanda
import com.example.data.RamayanCatalog
import com.example.localization.RamayanLocalizationModule
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.BadgeTag
import com.example.ui.components.EpicArtwork
import com.example.ui.components.GoldenDivider
import com.example.ui.components.IndicScriptQuickBar
import com.example.ui.components.KandaBrowserSection
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.RamayanLogoBadge
import com.example.ui.components.RamayanVideoWatermark
import com.example.ui.theme.DiyaGlow

@Composable
fun LibraryScreen(
    language: IndianLanguage,
    languages: List<IndianLanguage>,
    kandas: List<Kanda>,
    episodes: List<Episode>,
    selectedKanda: Kanda?,
    episodeFilterMode: EpisodeFilterMode,
    searchQuery: String,
    cachedIds: Set<String>,
    mediaTrackCounts: Map<String, Int>,
    totalCachedCount: Int,
    progressMap: Map<String, EpisodeProgress>,
    lastEpisodeId: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onSelectLanguage: (IndianLanguage) -> Unit,
    onSelectKanda: (Kanda?) -> Unit,
    onSelectFilterMode: (EpisodeFilterMode) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenEpisode: (Episode) -> Unit,
    onPlayAudio: (Episode) -> Unit,
    onWatchTheater: (Episode) -> Unit,
    onToggleBookmark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locStrings = remember(language.code) { RamayanLocalizationModule.strings(language.code) }
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)
    val openPrivacyPolicy = {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, privacyPolicyUrl, Toast.LENGTH_LONG).show()
        }
    }

    val continueEpisode = remember(lastEpisodeId) { RamayanCatalog.findEpisode(lastEpisodeId) }
    val completedCount = remember(progressMap) { progressMap.values.count { it.isCompleted } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand & Language Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RamayanLogoBadge(size = 44.dp)
                        Column {
                            Text(
                                text = "SHRIMAD RAMAYAN",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Ramayan",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LanguageSelectorPill(
                            language = language,
                            onClick = onOpenLanguagePicker
                        )
                        IconButton(
                            onClick = openPrivacyPolicy,
                            modifier = Modifier.testTag("privacy_policy_header_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = stringResource(R.string.privacy_policy),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to light parchment theme" else "Switch to dark obsidian theme",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Majestic Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .aspectRatio(16f / 9.2f)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onOpenEpisode(continueEpisode) }
                        .testTag("hero_continue_card")
                ) {
                    EpicArtwork(
                        drawableRes = R.drawable.img_hero_ayodhya,
                        contentDescription = "Golden sunrise over ancient Ayodhya palace skyline",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x22000000),
                                        Color(0x66160A04),
                                        Color(0xDD1A0B05)
                                    )
                                )
                            )
                    )
                    RamayanVideoWatermark(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgeTag(
                                label = "42 EPISODES · 7 KANDAS",
                                containerColor = DiyaGlow.copy(alpha = 0.25f),
                                contentColor = Color(0xFFFFECC0),
                                leadingSpark = true
                            )
                            BadgeTag(
                                label = "4K · 23 LANGS",
                                containerColor = Color(0x55FFFFFF),
                                contentColor = Color.White
                            )
                        }
                        Text(
                            text = language.greeting,
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.titleLarge, language.code),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${locStrings.continuePrefix} ${RamayanLocalizationModule.formatEpisodeHeading(continueEpisode.number, language.code)}: ${continueEpisode.title}",
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.bodySmall, language.code),
                            color = Color(0xFFEEDCC8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onOpenEpisode(continueEpisode) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE68A2E),
                                    contentColor = Color(0xFF1F0D02)
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_read_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = locStrings.readEpisode,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = { onWatchTheater(continueEpisode) },
                                shape = RoundedCornerShape(50),
                                color = Color(0x44FFFFFF),
                                border = BorderStroke(1.dp, Color(0x88FFE0A8)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_theater_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = locStrings.watchTheater,
                                        style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reading Journey Progress Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = locStrings.epicProgress,
                                style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.titleMedium, language.code),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$completedCount / 42 done · ${cachedIds.size} in ${language.englishName} · $totalCachedCount total offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (completedCount / 42f).coerceIn(0.03f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            // 10-Language Core Indic Quick Switch Strip
            item {
                IndicScriptQuickBar(
                    languages = languages,
                    selectedCode = language.code,
                    onSelect = onSelectLanguage
                )
            }

            // Rich 7-Kanda Visual Browser with Imagery & Episode Counts
            item {
                KandaBrowserSection(
                    kandas = kandas,
                    selectedKanda = selectedKanda,
                    languageCode = language.code,
                    progressMap = progressMap,
                    onSelectKanda = onSelectKanda
                )
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search episodes, Kandas, characters…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .testTag("episode_search_input")
                )
            }

            // Kanda Horizontal Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedKanda == null,
                            onClick = { onSelectKanda(null) },
                            label = {
                                Text(
                                    text = locStrings.allKandas,
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kanda_chip_all")
                        )
                    }
                    items(kandas, key = { it.id }) { kanda ->
                        FilterChip(
                            selected = selectedKanda == kanda,
                            onClick = { onSelectKanda(kanda) },
                            label = {
                                Text(
                                    text = "${kanda.number}. ${RamayanLocalizationModule.localizedKandaTitle(kanda, language.code)}",
                                    style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelLarge, language.code),
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("kanda_chip_${kanda.id}")
                        )
                    }
                }
            }

            // Active Kanda banner description
            if (selectedKanda != null) {
                item {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${RamayanLocalizationModule.localizedKandaTitle(selectedKanda, language.code)} · ${selectedKanda.englishTitle}",
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.headlineMedium, language.code),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = RamayanLocalizationModule.localizedKandaSubtitle(selectedKanda, language.code),
                            style = RamayanLocalizationModule.adaptTextStyle(
                                MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                language.code
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GoldenDivider(modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            // Episode Management Filter Bar (All / Bookmarked / Completed / Offline / With Streams)
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EpisodeFilterMode.entries) { mode ->
                        FilterChip(
                            selected = episodeFilterMode == mode,
                            onClick = { onSelectFilterMode(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("episode_filter_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Empty filtered state
            if (episodes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matching episodes",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try clearing your search or switching back to All episodes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Episode List (Room-backed)
            items(episodes, key = { it.id }) { episode ->
                val isCached = cachedIds.contains(episode.id)
                val progress = progressMap[episode.id]
                val trackCount = mediaTrackCounts[episode.id] ?: 0
                EpisodeCard(
                    episode = episode,
                    language = language,
                    isCached = isCached,
                    trackCount = trackCount,
                    isBookmarked = progress?.isBookmarked == true,
                    isCompleted = progress?.isCompleted == true,
                    onClick = { onOpenEpisode(episode) },
                    onListen = { onPlayAudio(episode) },
                    onWatch = { onWatchTheater(episode) },
                    onBookmark = { onToggleBookmark(episode.id) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // About & Privacy Policy footer card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    onClick = openPrivacyPolicy,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("privacy_policy_footer_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RamayanLogoBadge(size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Privacy Policy",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ramayan · com.niharsales.ramayan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open Privacy Policy",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Non-intrusive AdMob banner anchored at end of feed
            item {
                AdBannerSlot(modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun EpisodeCard(
    episode: Episode,
    language: IndianLanguage,
    isCached: Boolean,
    trackCount: Int,
    isBookmarked: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit,
    onListen: () -> Unit,
    onWatch: () -> Unit,
    onBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("episode_card_${episode.number}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 88.dp, height = 88.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    EpicArtwork(
                        drawableRes = episode.artworkRes,
                        contentDescription = episode.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        color = Color(0xCC231208),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "EP ${episode.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE5B4),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = RamayanLocalizationModule.localizedKandaTitle(episode.kanda, language.code),
                            style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.labelSmall, language.code),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = episode.sanskritTitle,
                        style = RamayanLocalizationModule.adaptTextStyle(MaterialTheme.typography.bodySmall, "sa"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.testTag("bookmark_ep_${episode.number}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark episode",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = episode.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeTag(
                        label = if (isCached) "Saved · ${language.nativeName}" else "${episode.estimatedMinutes} min · AI Write",
                        containerColor = if (isCached) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isCached) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        leadingSpark = !isCached
                    )
                    if (trackCount > 0) {
                        BadgeTag(
                            label = "$trackCount stream${if (trackCount > 1) "s" else ""}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onListen,
                        modifier = Modifier.testTag("listen_ep_${episode.number}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = "Listen to episode",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onWatch,
                        modifier = Modifier.testTag("watch_ep_${episode.number}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = "Watch in Theater",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
