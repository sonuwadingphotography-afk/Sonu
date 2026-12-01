package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PortfolioItem
import com.example.model.ServiceType
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StudioFooter
import com.example.ui.theme.EspressoDeep

@Composable
fun GalleryScreen(
    items: List<PortfolioItem>,
    selectedFilter: ServiceType?,
    isGujarati: Boolean,
    isExpandedWidth: Boolean,
    onSelectFilter: (ServiceType?) -> Unit,
    onToggleLanguage: () -> Unit,
    onPhotoClick: (PortfolioItem) -> Unit,
    onNavigateBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBackHome)

    val filterOptions = listOf(
        null,
        ServiceType.WEDDING,
        ServiceType.PRE_WEDDING,
        ServiceType.PORTRAIT,
        ServiceType.CINEMATIC_VIDEO,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
    ) {
        item(key = "gallery_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.brand_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LanguageToggleChip(
                        isGujarati = isGujarati,
                        onToggle = onToggleLanguage,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                GoldSectionHeader(
                    title = stringResource(
                        id = if (isGujarati) R.string.gallery_title_gu else R.string.gallery_title_en
                    ),
                    subtitle = stringResource(
                        id = if (isGujarati) R.string.gallery_subtitle_gu else R.string.gallery_subtitle_en
                    ),
                )
            }
        }

        item(key = "gallery_filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filterOptions) { category ->
                    val isSelected = selectedFilter == category
                    val label = if (category == null) {
                        stringResource(
                            id = if (isGujarati) R.string.filter_all_gu else R.string.filter_all_en
                        )
                    } else {
                        stringResource(id = category.titleRes)
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectFilter(category) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag(
                            "gallery_filter_${category?.name?.lowercase() ?: "all"}"
                        ),
                    )
                }
            }
        }

        item(key = "gallery_grid") {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 880.dp),
            ) {
                if (selectedFilter == null && items.isNotEmpty()) {
                    val featured = items.first()
                    val rest = items.drop(1)
                    PortfolioPhotoCard(
                        item = featured,
                        isGujarati = isGujarati,
                        aspectRatio = 16f / 10f,
                        onClick = { onPhotoClick(featured) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val columns = if (isExpandedWidth) 3 else 2
                    rest.chunked(columns).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowItems.forEach { photo ->
                                PortfolioPhotoCard(
                                    item = photo,
                                    isGujarati = isGujarati,
                                    aspectRatio = 4f / 4.4f,
                                    onClick = { onPhotoClick(photo) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items.forEach { photo ->
                        PortfolioPhotoCard(
                            item = photo,
                            isGujarati = isGujarati,
                            aspectRatio = 16f / 11f,
                            onClick = { onPhotoClick(photo) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        item(key = "gallery_footer") {
            StudioFooter()
        }
    }
}

@Composable
private fun PortfolioPhotoCard(
    item: PortfolioItem,
    isGujarati: Boolean,
    aspectRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.testTag("portfolio_card_${item.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio),
        ) {
            Image(
                painter = painterResource(id = item.imageRes),
                contentDescription = if (isGujarati) item.titleGu else item.titleEn,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                EspressoDeep.copy(alpha = 0.88f),
                            )
                        )
                    )
            )

            Surface(
                shape = CircleShape,
                color = EspressoDeep.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(16.dp),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
            ) {
                Text(
                    text = item.category.bookingValue.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isGujarati) item.titleGu else item.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isGujarati) item.subtitleGu else item.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
