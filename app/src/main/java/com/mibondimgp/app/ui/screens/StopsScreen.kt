package com.mibondimgp.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.RectangleShape
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.ui.theme.MgpColors
import com.mibondimgp.app.ui.viewmodel.MainUiState
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

// Sección Paradas: listado, buscador y selector interactivo en mapa por ramal para saltar directo a Arribos.
@Composable
fun StopsScreen(
    state: MainUiState,
    onSelectLine: (BusLine) -> Unit,
    onSelectSubline: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onSelectStopAndOpenArrivals: (StopOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = Color(state.selectedLine.colorHex)
    var filterQuery by remember { mutableStateOf("") }
    var showMapPicker by remember { mutableStateOf(false) }

    val branches = state.routeTrack?.branches.orEmpty()
    val activeBranch = branches.firstOrNull { it.id == state.selectedBranchId } ?: branches.firstOrNull()
    val realStops = remember(state.streetStops, state.stops) {
        (state.streetStops + state.stops).distinctBy { "${it.id}_${it.flag}" }
    }

    val branchStops = remember(realStops, activeBranch, state.selectedLine.code) {
        buildBranchStops(
            lineCode = state.selectedLine.code,
            selectedBranch = activeBranch,
            intersectionStops = realStops
        )
    }

    val filtered = remember(filterQuery, branchStops) {
        val q = filterQuery.trim()
        if (q.isEmpty()) branchStops
        else branchStops.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.id.contains(q, ignoreCase = true) ||
                it.flag.contains(q, ignoreCase = true)
        }
    }

    if (showMapPicker) {
        StopsMapPickerDialog(
            line = state.selectedLine,
            branches = branches,
            selectedBranch = activeBranch,
            selectedSubline = state.selectedSubline,
            intersectionStops = realStops,
            onSelectSubline = onSelectSubline,
            onSelectBranch = onSelectBranch,
            onDismiss = { showMapPicker = false },
            onConfirmStop = { stop ->
                showMapPicker = false
                onSelectStopAndOpenArrivals(stop)
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MgpColors.DeepOcean),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppConstants.Messages.STOPS_TITLE,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MgpColors.TextPrimary
                    )
                    Text(
                        text = AppConstants.Messages.STOPS_SUBTITLE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MgpColors.TextSecondary
                    )
                }

                OutlinedButton(
                    onClick = { showMapPicker = true },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = lineColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = " ${AppConstants.Messages.STOPS_OPEN_MAP}",
                        color = MgpColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.lines, key = { it.code }) { line ->
                    val selected = line.code == state.selectedLine.code
                    val accent = Color(line.colorHex)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectLine(line) }
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accent else MgpColors.BorderSubtle,
                                shape = RoundedCornerShape(50)
                            ),
                        color = if (selected) accent.copy(alpha = 0.24f) else MgpColors.OceanCard
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = line.name,
                                color = MgpColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isOutbound = state.selectedSubline == AppConstants.Defaults.SUBLINE_OUTBOUND
                StopsDirectionChip(
                    label = AppConstants.Messages.ROUTES_OUTBOUND_LABEL,
                    selected = isOutbound,
                    accentColor = lineColor,
                    onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_OUTBOUND) },
                    modifier = Modifier.weight(1f)
                )
                StopsDirectionChip(
                    label = AppConstants.Messages.ROUTES_INBOUND_LABEL,
                    selected = !isOutbound,
                    accentColor = lineColor,
                    onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_INBOUND) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (branches.isNotEmpty()) {
            item {
                StopsBranchSelector(
                    branches = branches,
                    selectedBranch = activeBranch,
                    accentColor = activeBranch?.let { Color(it.colorHex) } ?: lineColor,
                    onSelectBranch = onSelectBranch
                )
            }
        }

        item {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = lineColor)
                },
                placeholder = { Text(AppConstants.Messages.STOPS_FILTER_PLACEHOLDER) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = lineColor,
                    unfocusedBorderColor = MgpColors.BorderSubtle,
                    focusedTextColor = MgpColors.TextPrimary,
                    unfocusedTextColor = MgpColors.TextPrimary
                )
            )
        }

        items(filtered, key = { "${it.id}_${it.name}_${it.flag}" }) { stop ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MgpColors.OceanCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(lineColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = lineColor
                            )
                        }
                        Column {
                            Text(
                                text = stop.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MgpColors.TextPrimary
                            )
                            Text(
                                text = "${stop.id} · ${stop.flag.ifBlank { state.selectedLine.company }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MgpColors.TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { onSelectStopAndOpenArrivals(stop) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = lineColor)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBus,
                            contentDescription = AppConstants.Messages.STOPS_VIEW_ARRIVALS,
                            tint = MgpColors.DeepOcean,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun StopsMapPickerDialog(
    line: BusLine,
    branches: List<RouteBranch>,
    selectedBranch: RouteBranch?,
    selectedSubline: String,
    intersectionStops: List<StopOption>,
    onSelectSubline: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmStop: (StopOption) -> Unit
) {
    val activeColor = selectedBranch?.let { Color(it.colorHex) } ?: Color(line.colorHex)
    val routePoints = selectedBranch?.points.orEmpty()
    val mappableStops = remember(line.code, selectedSubline, selectedBranch, intersectionStops) {
        buildBranchStops(
            lineCode = line.code,
            selectedBranch = selectedBranch,
            intersectionStops = intersectionStops
        ).filter { it.lat != null && it.lon != null && it.lat != 0.0 && it.lon != 0.0 }
    }
    var pickedStop by remember(mappableStops) { mutableStateOf(mappableStops.firstOrNull()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = MgpColors.OceanSurface
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                    factory = { context ->
                        MapView(context).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            minZoomLevel = 4.0
                            maxZoomLevel = 19.5
                            setOnTouchListener { view, event ->
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                                        view.parent?.requestDisallowInterceptTouchEvent(true)
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                                        view.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                                false
                            }
                            val mdpCenter = GeoPoint(
                                AppConstants.Defaults.MDP_CENTER_LAT,
                                AppConstants.Defaults.MDP_CENTER_LON
                            )
                            setExpectedCenter(mdpCenter)
                            controller.setZoom(13.5)
                            controller.setCenter(mdpCenter)
                            onResume()
                        }
                    },
                    update = { mapView ->
                        mapView.overlays.clear()

                        val routeGeo = routePoints.map { GeoPoint(it.lat, it.lon) }
                        if (routeGeo.isNotEmpty()) {
                            val polyline = Polyline().apply {
                                setPoints(routeGeo)
                                outlinePaint.color = activeColor.copy(alpha = 0.7f).toArgb()
                                outlinePaint.strokeWidth = 5f
                            }
                            mapView.overlays.add(polyline)
                        }

                        mappableStops.forEach { stop ->
                            val isSelected = pickedStop?.id == stop.id && pickedStop?.name == stop.name
                            val marker = Marker(mapView).apply {
                                position = GeoPoint(stop.lat!!, stop.lon!!)
                                title = stop.name
                                snippet = stop.id
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setSize(if (isSelected) 40 else 28, if (isSelected) 40 else 28)
                                    setColor(MgpColors.TransitGold.toArgb())
                                    setStroke(
                                        if (isSelected) 6 else 4,
                                        if (isSelected) AndroidColor.WHITE else MgpColors.DeepOcean.toArgb()
                                    )
                                }
                                setOnMarkerClickListener { _, _ ->
                                    pickedStop = stop
                                    true
                                }
                            }
                            mapView.overlays.add(marker)
                        }

                        val key = "${line.code}_${selectedSubline}_${selectedBranch?.id}_${mappableStops.size}_${routeGeo.size}"
                        if (mapView.tag != key) {
                            mapView.tag = key
                            val allGeo = mappableStops.map { GeoPoint(it.lat!!, it.lon!!) }
                                .ifEmpty { routeGeo }
                            if (allGeo.size >= 2) {
                                val box = BoundingBox.fromGeoPoints(allGeo)
                                mapView.post {
                                    if (mapView.width > 0 && mapView.height > 0) {
                                        mapView.zoomToBoundingBox(box, false, 64)
                                    }
                                }
                            } else if (allGeo.size == 1) {
                                mapView.controller.setZoom(15.0)
                                mapView.controller.setCenter(allGeo.first())
                            }
                        }
                        mapView.invalidate()
                    }
                )

                Surface(
                    color = MgpColors.OceanSurface.copy(alpha = 0.96f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .zIndex(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${AppConstants.Messages.STOPS_MAP_TITLE} · ${line.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MgpColors.TextPrimary
                                )
                                Text(
                                    text = AppConstants.Messages.STOPS_MAP_HINT,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MgpColors.TextSecondary
                                )
                            }
                            TextButton(onClick = onDismiss) {
                                Text(AppConstants.Messages.STOPS_CLOSE_MAP, color = MgpColors.TextSecondary)
                            }
                        }

                        if (branches.isNotEmpty()) {
                            StopsBranchSelector(
                                branches = branches,
                                selectedBranch = selectedBranch,
                                accentColor = activeColor,
                                onSelectBranch = onSelectBranch
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isOutbound = selectedSubline == AppConstants.Defaults.SUBLINE_OUTBOUND
                            StopsDirectionChip(
                                label = AppConstants.Messages.ROUTES_OUTBOUND_LABEL,
                                selected = isOutbound,
                                accentColor = activeColor,
                                onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_OUTBOUND) },
                                modifier = Modifier.weight(1f)
                            )
                            StopsDirectionChip(
                                label = AppConstants.Messages.ROUTES_INBOUND_LABEL,
                                selected = !isOutbound,
                                accentColor = activeColor,
                                onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_INBOUND) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Surface(
                    color = MgpColors.OceanCard.copy(alpha = 0.96f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .zIndex(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pickedStop?.name ?: AppConstants.Messages.STOPS_MAP_HINT,
                                style = MaterialTheme.typography.titleMedium,
                                color = MgpColors.TextPrimary
                            )
                            if (pickedStop != null) {
                                Text(
                                    text = "${pickedStop!!.id} · ${pickedStop!!.flag.ifBlank { line.company }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MgpColors.TextSecondary
                                )
                            }
                        }
                        Button(
                            enabled = pickedStop != null,
                            onClick = { pickedStop?.let(onConfirmStop) },
                            colors = ButtonDefaults.buttonColors(containerColor = activeColor)
                        ) {
                            Text(
                                text = AppConstants.Messages.STOPS_MAP_SELECT_BUTTON,
                                color = MgpColors.DeepOcean,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopsBranchSelector(
    branches: List<RouteBranch>,
    selectedBranch: RouteBranch?,
    accentColor: Color,
    onSelectBranch: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val canSwitch = branches.size > 1

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = canSwitch) { expanded = true }
                .border(1.5.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
            color = MgpColors.OceanElevated
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Column {
                        Text(
                            text = AppConstants.Messages.BRANCH_LABEL,
                            color = MgpColors.TextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = selectedBranch?.name ?: branches.first().name,
                            color = MgpColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (canSwitch) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.2f),
                        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Cambiar",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        if (canSwitch) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(MgpColors.OceanElevated)
            ) {
                branches.forEach { br ->
                    val brColor = Color(br.colorHex)
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(brColor)
                                )
                                Text(br.name, color = MgpColors.TextPrimary)
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelectBranch(br.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StopsDirectionChip(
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
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else MgpColors.BorderSubtle,
                shape = RoundedCornerShape(14.dp)
            ),
        color = if (selected) accentColor.copy(alpha = 0.2f) else MgpColors.OceanCard
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = MgpColors.TextPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp
            )
        }
    }
}

private fun buildBranchStops(
    lineCode: String,
    selectedBranch: RouteBranch?,
    intersectionStops: List<StopOption>
): List<StopOption> {
    val matchingInter = if (selectedBranch != null) {
        intersectionStops.filter { st ->
            st.flag.isBlank() ||
                st.flag.contains(selectedBranch.name, ignoreCase = true) ||
                selectedBranch.name.contains(st.flag, ignoreCase = true)
        }
    } else {
        intersectionStops
    }

    val branchPoints = selectedBranch?.stops.orEmpty().ifEmpty { selectedBranch?.points.orEmpty() }
    if (branchPoints.isEmpty()) {
        return matchingInter.ifEmpty { intersectionStops }
    }

    val branchName = selectedBranch?.name.orEmpty()
    val fromBranch = branchPoints.mapIndexed { idx, pt ->
        val nearby = matchingInter.firstOrNull { st ->
            st.lat != null && st.lon != null &&
                kotlin.math.abs(st.lat - pt.lat) < 0.0015 &&
                kotlin.math.abs(st.lon - pt.lon) < 0.0015
        }
        nearby ?: StopOption(
            id = "P${lineCode}_${idx + 1}",
            name = pt.label?.takeIf { it.isNotBlank() } ?: "Parada ${idx + 1}",
            flag = branchName,
            lat = pt.lat,
            lon = pt.lon
        )
    }

    val extras = matchingInter.filter { st ->
        st.lat != null && st.lon != null && st.lat != 0.0 && st.lon != 0.0 &&
            fromBranch.none { it.id == st.id && it.name == st.name }
    }
    return (fromBranch + extras).distinctBy { "${it.id}_${it.name}_${it.lat}_${it.lon}" }
}
