package com.mibondimgp.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.FavoriteStop
import com.mibondimgp.app.ui.theme.MgpColors

// Sección Favoritos
@Composable
fun StarScreen(
    favorites: List<FavoriteStop>,
    onOpenFavorite: (FavoriteStop) -> Unit,
    onRemoveFavorite: (stopId: String, lineCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MgpColors.DeepOcean),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = AppConstants.Messages.FAVORITES_TITLE,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MgpColors.TextPrimary
                )
                Text(
                    text = AppConstants.Messages.FAVORITES_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MgpColors.TextSecondary
                )
            }
        }

        if (favorites.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MgpColors.OceanCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MgpColors.TransitGold,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = AppConstants.Messages.FAVORITES_EMPTY_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = MgpColors.TextPrimary
                        )
                        Text(
                            text = AppConstants.Messages.FAVORITES_EMPTY_BODY,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MgpColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(favorites, key = { "${it.stopId}_${it.lineCode}" }) { fav ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MgpColors.OceanCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenFavorite(fav) }
                        .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MgpColors.TransitGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fav.lineCode,
                                    color = MgpColors.TransitGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "Parada ${fav.stopId} · Línea ${fav.lineName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MgpColors.TextPrimary
                                )
                                Text(
                                    text = "${fav.streetName} y ${fav.intersectionName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MgpColors.TextSecondary
                                )
                            }
                        }

                        IconButton(onClick = { onRemoveFavorite(fav.stopId, fav.lineCode) }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Quitar favorito",
                                tint = MgpColors.CoralAlert
                            )
                        }
                    }
                }
            }
        }
    }
}
