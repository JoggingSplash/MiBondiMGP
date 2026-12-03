package com.mibondimgp.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.ui.components.AnimatedBondiHero
import com.mibondimgp.app.ui.components.AnimatedBondiTrackProgress
import com.mibondimgp.app.ui.theme.MgpColors
import com.mibondimgp.app.ui.viewmodel.MainUiState
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

// Sección principal
@Composable
fun ArrivalsScreen(
    state: MainUiState,
    onSelectLine: (BusLine) -> Unit,
    onSelectBranch: (String) -> Unit,
    onSelectStreet: (Int) -> Unit,
    onSelectIntersection: (Int) -> Unit,
    onSelectStop: (Int) -> Unit,
    onQuickStopChange: (String) -> Unit,
    onQueryQuickStop: () -> Unit,
    onRefreshArrivals: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenCloudflare: () -> Unit,
    onEnableDemo: () -> Unit,
    onConnectLive: () -> Unit,
    onOpenStops: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = Color(state.selectedLine.colorHex)
    val currentStopId = state.selectedStop?.id ?: state.quickStopCode.trim()
    val isFavorite = state.favorites.any {
        it.stopId == currentStopId && it.lineCode == state.selectedLine.code
    }
    var searchByCode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MgpColors.DeepOcean),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnimatedBondiHero(
                lineLabel = state.selectedLine.name,
                lineColor = lineColor,
                statusLabel = state.selectedLine.company,
                isDemoMode = state.demoMode,
                onConnectLive = onConnectLive
            )
        }

        item {
            Text(
                text = AppConstants.Messages.BUS_LINES_TITLE,
                style = MaterialTheme.typography.titleMedium,
                color = MgpColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.lines, key = { it.code }) { line ->
                    val selected = line.code == state.selectedLine.code
                    val accent = Color(line.colorHex)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectLine(line) }
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accent else MgpColors.BorderSubtle,
                                shape = RoundedCornerShape(18.dp)
                            ),
                        color = if (selected) accent.copy(alpha = 0.22f) else MgpColors.OceanCard
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Column {
                                Text(
                                    text = line.name,
                                    color = MgpColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = line.company,
                                    color = MgpColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MgpColors.OceanCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = AppConstants.Messages.QUERY_CARD_TITLE,
                        style = MaterialTheme.typography.titleMedium,
                        color = MgpColors.TextPrimary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchModeTab(
                            label = AppConstants.Messages.SEARCH_MODE_ROUTE,
                            selected = !searchByCode,
                            accentColor = lineColor,
                            onClick = { searchByCode = false },
                            modifier = Modifier.weight(1f)
                        )
                        SearchModeTab(
                            label = AppConstants.Messages.SEARCH_MODE_CODE,
                            selected = searchByCode,
                            accentColor = lineColor,
                            onClick = { searchByCode = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (searchByCode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.quickStopCode,
                                onValueChange = onQuickStopChange,
                                label = { Text(AppConstants.Messages.STOP_CODE_LABEL) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = lineColor,
                                    unfocusedBorderColor = MgpColors.BorderSubtle,
                                    focusedTextColor = MgpColors.TextPrimary,
                                    unfocusedTextColor = MgpColors.TextPrimary
                                )
                            )
                            Button(
                                onClick = onQueryQuickStop,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = lineColor)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MgpColors.DeepOcean)
                            }
                        }
                    } else {
                        SearchableSelectorField(
                            label = AppConstants.Messages.STREET_LABEL,
                            selectedText = state.selectedStreet?.name.orEmpty(),
                            placeholder = AppConstants.Messages.STREET_PLACEHOLDER,
                            options = state.streets.map { it.name },
                            accentColor = lineColor,
                            onSelectIndex = onSelectStreet
                        )
                        SearchableSelectorField(
                            label = AppConstants.Messages.INTERSECTION_LABEL,
                            selectedText = state.selectedIntersection?.name.orEmpty(),
                            placeholder = AppConstants.Messages.INTERSECTION_PLACEHOLDER,
                            options = state.intersections.map { it.name },
                            accentColor = lineColor,
                            onSelectIndex = onSelectIntersection
                        )
                        val validStopFlags = state.stops.mapNotNull { s ->
                            s.flag.takeIf { it.isNotBlank() }
                        }.distinct()
                        val branches = state.routeTrack?.branches.orEmpty()
                        val allowedBranches = if (validStopFlags.isNotEmpty()) {
                            branches.filter { br ->
                                validStopFlags.any { fl ->
                                    br.name.contains(fl, ignoreCase = true) || fl.contains(br.name, ignoreCase = true)
                                }
                            }
                        } else {
                            branches
                        }
                        if (allowedBranches.isNotEmpty()) {
                            val selectedBranch = allowedBranches.firstOrNull { it.id == state.selectedBranchId }
                                ?: allowedBranches.first()
                            SelectorDropdown(
                                label = AppConstants.Messages.BRANCH_LABEL,
                                selectedText = selectedBranch.name,
                                options = allowedBranches.map { it.name },
                                onSelectIndex = { idx ->
                                    allowedBranches.getOrNull(idx)?.let { branch ->
                                        onSelectBranch(branch.id)
                                        val matchingStopIdx = state.stops.indexOfFirst { st ->
                                            st.flag.contains(branch.name, ignoreCase = true) ||
                                                branch.name.contains(st.flag, ignoreCase = true)
                                        }
                                        if (matchingStopIdx >= 0) {
                                            onSelectStop(matchingStopIdx)
                                        }
                                    }
                                }
                            )
                        }
                        SelectorDropdown(
                            label = AppConstants.Messages.STOP_LABEL,
                            selectedText = state.selectedStop?.let { "${it.id} · ${it.name}" }
                                ?: AppConstants.Messages.STOP_PLACEHOLDER,
                            options = state.stops.map {
                                if (it.flag.isNotBlank()) "${it.id} · ${it.name} (${it.flag})"
                                else "${it.id} · ${it.name}"
                            },
                            onSelectIndex = onSelectStop
                        )
                        StopMiniMapCard(
                            stopLat = state.selectedStop?.lat,
                            stopLon = state.selectedStop?.lon,
                            stopLabel = state.selectedStop?.name ?: currentStopId,
                            accentColor = lineColor,
                            onClick = onOpenStops
                        )
                    }
                }
            }
        }

        if (state.cloudflareRequired && !state.demoMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MgpColors.CoralAlert.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MgpColors.CoralAlert.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = AppConstants.Messages.CLOUDFLARE_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = MgpColors.CoralAlert
                        )
                        Text(
                            text = AppConstants.Messages.CLOUDFLARE_BODY,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MgpColors.TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onOpenCloudflare) {
                                Text(AppConstants.Messages.CLOUDFLARE_ACTION_VALIDATE)
                            }
                            OutlinedButton(onClick = onEnableDemo) {
                                Text(AppConstants.Messages.CLOUDFLARE_ACTION_DEMO)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = AppConstants.Messages.UPCOMING_ARRIVALS_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MgpColors.TextPrimary
                    )
                    Text(
                        text = "Parada $currentStopId · Línea ${state.selectedLine.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MgpColors.TextSecondary
                    )
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Favorito",
                            tint = if (isFavorite) MgpColors.TransitGold else MgpColors.TextSecondary
                        )
                    }
                    IconButton(onClick = onRefreshArrivals) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar",
                            tint = MgpColors.AtlanticCyan
                        )
                    }
                }
            }
        }

        if (state.isLoadingArrivals || state.isLoadingCatalog) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = lineColor)
                }
            }
        } else if (state.arrivalsError != null && state.arrivals.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MgpColors.OceanCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.arrivalsError,
                        color = MgpColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.arrivals) { arrival ->
                ArrivalCard(arrival = arrival, accentColor = lineColor)
            }
        }
    }
}

@Composable
private fun ArrivalCard(arrival: ArrivalInfo, accentColor: Color) {
    val etaBadgeColor = when {
        (arrival.etaMinutes ?: 99) <= 4 -> MgpColors.SeafoamGreen
        (arrival.etaMinutes ?: 99) <= 12 -> MgpColors.TransitGold
        else -> MgpColors.AtlanticCyan
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MgpColors.OceanCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBus,
                            contentDescription = null,
                            tint = accentColor
                        )
                    }
                    Column {
                        Text(
                            text = arrival.destination,
                            style = MaterialTheme.typography.titleMedium,
                            color = MgpColors.TextPrimary
                        )
                        val meta = listOfNotNull(
                            arrival.unitId,
                            arrival.distanceMeters?.let { "a ${it} m" }
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MgpColors.TextSecondary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(etaBadgeColor.copy(alpha = 0.18f))
                        .border(1.dp, etaBadgeColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = arrival.etaText,
                        color = etaBadgeColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }

            AnimatedBondiTrackProgress(
                etaMinutes = arrival.etaMinutes,
                lineColor = accentColor
            )
        }
    }
}

@Composable
private fun SearchModeTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else MgpColors.BorderSubtle,
                shape = RoundedCornerShape(14.dp)
            ),
        color = if (selected) accentColor.copy(alpha = 0.2f) else MgpColors.OceanSurface
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) MgpColors.TextPrimary else MgpColors.TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SearchableSelectorField(
    label: String,
    selectedText: String,
    placeholder: String,
    options: List<String>,
    accentColor: Color,
    onSelectIndex: (Int) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = options.isNotEmpty()) { showPicker = true }
            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(14.dp)),
        color = MgpColors.OceanSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, fontSize = 11.sp, color = MgpColors.TextSecondary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedText.ifBlank { placeholder },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (selectedText.isNotBlank()) MgpColors.TextPrimary else MgpColors.TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (options.isNotEmpty()) accentColor else MgpColors.TextSecondary
            )
        }
    }

    if (showPicker) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(query, options) {
            val q = query.trim()
            if (q.isEmpty()) options.mapIndexed { idx, text -> idx to text }
            else options.mapIndexedNotNull { idx, text ->
                if (text.contains(q, ignoreCase = true)) idx to text else null
            }
        }

        Dialog(onDismissRequest = { showPicker = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MgpColors.OceanSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MgpColors.TextPrimary
                        )
                        TextButton(onClick = { showPicker = false }) {
                            Text("Cerrar", color = MgpColors.TextSecondary)
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(placeholder) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = accentColor)
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = MgpColors.TextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = MgpColors.BorderSubtle,
                            focusedTextColor = MgpColors.TextPrimary,
                            unfocusedTextColor = MgpColors.TextPrimary
                        )
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.first }) { (originalIdx, text) ->
                            val isSelected = text == selectedText
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showPicker = false
                                        onSelectIndex(originalIdx)
                                    },
                                color = if (isSelected) accentColor.copy(alpha = 0.22f) else MgpColors.OceanCard
                            ) {
                                Text(
                                    text = text,
                                    color = MgpColors.TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorDropdown(
    label: String,
    selectedText: String,
    options: List<String>,
    onSelectIndex: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = options.isNotEmpty()) { expanded = true }
                .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(14.dp)),
            color = MgpColors.OceanSurface
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(text = label, fontSize = 11.sp, color = MgpColors.TextSecondary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MgpColors.TextPrimary
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MgpColors.OceanElevated)
        ) {
            options.forEachIndexed { idx, text ->
                DropdownMenuItem(
                    text = { Text(text, color = MgpColors.TextPrimary) },
                    onClick = {
                        expanded = false
                        onSelectIndex(idx)
                    }
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun StopMiniMapCard(
    stopLat: Double?,
    stopLon: Double?,
    stopLabel: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val userLocation = remember(context) { getLastKnownUserLocation(context) }
    val targetLat = stopLat ?: userLocation?.latitude ?: AppConstants.Defaults.MDP_CENTER_LAT
    val targetLon = stopLon ?: userLocation?.longitude ?: AppConstants.Defaults.MDP_CENTER_LON

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(18.dp))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(false)
                    isClickable = false
                    isFocusable = false
                    setOnTouchListener { _, _ -> false }
                    controller.setZoom(15.2)
                    controller.setCenter(GeoPoint(targetLat, targetLon))
                    onResume()
                }
            },
            update = { mapView ->
                mapView.overlays.clear()
                val stopPoint = GeoPoint(targetLat, targetLon)
                val stopMarker = Marker(mapView).apply {
                    position = stopPoint
                    title = stopLabel
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setSize(30, 30)
                        setColor(accentColor.toArgb())
                        setStroke(5, MgpColors.DeepOcean.toArgb())
                    }
                }
                mapView.overlays.add(stopMarker)

                if (userLocation != null) {
                    val userMarker = Marker(mapView).apply {
                        position = GeoPoint(userLocation.latitude, userLocation.longitude)
                        title = AppConstants.Messages.MINI_MAP_USER_LOCATION
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createPersonMarkerDrawable(mapView.context)
                    }
                    mapView.overlays.add(userMarker)
                }

                val key = "${targetLat}_${targetLon}_${userLocation?.latitude}"
                if (mapView.tag != key) {
                    mapView.tag = key
                    mapView.controller.setZoom(15.2)
                    mapView.controller.setCenter(stopPoint)
                }
                mapView.invalidate()
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = MgpColors.DeepOcean.copy(alpha = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onClick)
                .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(50))
        ) {
            Text(
                text = AppConstants.Messages.MINI_MAP_OPEN_STOPS,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun getLastKnownUserLocation(context: Context): Location? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) {
        return null
    }
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
    val netEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    if (!gpsEnabled && !netEnabled) return null
    val gpsLoc = if (gpsEnabled) runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull() else null
    val netLoc = if (netEnabled) runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull() else null
    return gpsLoc ?: netLoc
}

private fun createPersonMarkerDrawable(context: Context): BitmapDrawable {
    val size = 48
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.DeepOcean.toArgb()
        style = Paint.Style.FILL
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.SeafoamGreen.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    val personPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.SeafoamGreen.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.42f, bgPaint)
    canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.42f, ringPaint)
    canvas.drawCircle(size * 0.5f, 16f, 5f, personPaint)
    canvas.drawRoundRect(16f, 23f, 32f, 36f, 6f, 6f, personPaint)
    return BitmapDrawable(context.resources, bmp)
}
