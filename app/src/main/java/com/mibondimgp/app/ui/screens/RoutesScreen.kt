package com.mibondimgp.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.ui.theme.MgpColors
import com.mibondimgp.app.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable

// Sección Recorridos: selector de línea, dropdown de ramales con trazado propio y mapa centrado en Mar del Plata.
@Composable
fun RoutesScreen(
    state: MainUiState,
    onSelectLine: (BusLine) -> Unit,
    onSelectSubline: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onRefreshArrivals: () -> Unit = {},
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier // :V como llora el IDE
) {
    val lineColor = Color(state.selectedLine.colorHex)
    val route = state.routeTrack
    val branches = route?.branches.orEmpty()
    val activeBranch = branches.firstOrNull { it.id == state.selectedBranchId } ?: branches.firstOrNull()
    val activeColor = activeBranch?.let { Color(it.colorHex) } ?: lineColor
    val activePoints = activeBranch?.points ?: route?.points.orEmpty()
    val activeStops = activeBranch?.stops ?: route?.stops.orEmpty()
    val routeTitle = route?.let {
        it.title.replaceFirst("Línea ${it.lineCode}", "Línea ${state.selectedLine.name}")
    }

    var elapsedSeconds by remember(state.arrivals, state.selectedLine.code) { mutableLongStateOf(0L) }
    LaunchedEffect(state.arrivals, state.selectedLine.code) {
        elapsedSeconds = 0L
        while (true) {
            delay(AppConstants.Defaults.ARRIVAL_TICK_MS.milliseconds)
            elapsedSeconds += 1L
        }
    }

    LaunchedEffect(state.selectedLine.code, state.selectedStop?.id, state.demoMode) {
        while (true) {
            delay(LIVE_POLL_INTERVAL_MS.milliseconds)
            onRefreshArrivals()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "route_bus")
    val routeProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = AppConstants.Defaults.ROUTE_ANIMATION_DURATION_MS,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "route_bus_progress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MgpColors.DeepOcean)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = AppConstants.Messages.ROUTES_TITLE,
                style = MaterialTheme.typography.headlineLarge,
                color = MgpColors.TextPrimary
            )
            Text(
                text = routeTitle ?: AppConstants.Messages.ROUTES_SUBTITLE_FALLBACK,
                style = MaterialTheme.typography.bodyMedium,
                color = MgpColors.TextSecondary
            )
        }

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
                    Text(
                        text = "Línea ${line.name}",
                        color = MgpColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (branches.size > 1) {
            BranchDropdown(
                selectedName = activeBranch?.name ?: branches.first().name,
                selectedColor = activeColor,
                options = branches.map { it.name to Color(it.colorHex) },
                onSelectIndex = { idx ->
                    branches.getOrNull(idx)?.let { onSelectBranch(it.id) }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SublineChip(
                label = AppConstants.Messages.ROUTES_OUTBOUND_LABEL,
                selected = state.selectedSubline == AppConstants.Defaults.SUBLINE_OUTBOUND,
                accentColor = activeColor,
                onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_OUTBOUND) },
                modifier = Modifier.weight(1f)
            )
            SublineChip(
                label = AppConstants.Messages.ROUTES_INBOUND_LABEL,
                selected = state.selectedSubline == AppConstants.Defaults.SUBLINE_INBOUND,
                accentColor = activeColor,
                onClick = { onSelectSubline(AppConstants.Defaults.SUBLINE_INBOUND) },
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MgpColors.OceanCard,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(24.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                OsmRouteMap(
                    branchKey = "${state.selectedLine.code}_${state.selectedSubline}_${activeBranch?.id}_${activePoints.size}",
                    activePoints = activePoints,
                    activeStops = activeStops,
                    selectedStop = state.selectedStop,
                    activeColor = activeColor,
                    arrivals = state.arrivals,
                    elapsedSeconds = elapsedSeconds,
                    busProgress = routeProgress
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MgpColors.DeepOcean.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .border(1.dp, activeColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.arrivals.isNotEmpty()) MgpColors.SeafoamGreen
                                    else MgpColors.TransitGold
                                )
                        )
                        Text(
                            text = if (state.arrivals.isNotEmpty()) {
                                "En vivo · ${state.arrivals.size} u."
                            } else {
                                "Sin arribos"
                            },
                            color = MgpColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = onRefreshArrivals,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualizar rastreo",
                                tint = activeColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (state.isLoadingRoute) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MgpColors.DeepOcean.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = activeColor)
                    }
                } else if (activePoints.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MgpColors.OceanSurface.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(50))
                    ) {
                        Text(
                            text = state.routeError ?: AppConstants.Messages.ROUTES_EMPTY,
                            color = MgpColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchDropdown(
    selectedName: String,
    selectedColor: Color,
    options: List<Pair<String, Color>>,
    onSelectIndex: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = options.isNotEmpty()) { expanded = true }
                .border(1.5.dp, selectedColor.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
            color = MgpColors.OceanCard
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
                            .background(selectedColor)
                    )
                    Column {
                        Text(
                            text = AppConstants.Messages.BRANCH_LABEL,
                            fontSize = 11.sp,
                            color = MgpColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MgpColors.TextPrimary
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = selectedColor
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MgpColors.OceanElevated)
        ) {
            options.forEachIndexed { idx, (name, color) ->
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
                                    .background(color)
                            )
                            Text(name, color = MgpColors.TextPrimary)
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectIndex(idx)
                    }
                )
            }
        }
    }
}

@Composable
private fun SublineChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else MgpColors.BorderSubtle,
                shape = RoundedCornerShape(16.dp)
            ),
        color = if (selected) accentColor.copy(alpha = 0.2f) else MgpColors.OceanCard
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = MgpColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun OsmRouteMap(
    branchKey: String,
    activePoints: List<RoutePoint>,
    activeStops: List<RoutePoint>,
    selectedStop: StopOption?,
    activeColor: Color,
    arrivals: List<ArrivalInfo>,
    elapsedSeconds: Long,
    busProgress: Float
) {
    val busPositions = remember(activePoints, selectedStop, arrivals, elapsedSeconds, busProgress) {
        computeLiveBusPositions(
            activePoints = activePoints,
            selectedStop = selectedStop,
            arrivals = arrivals,
            elapsedSeconds = elapsedSeconds,
            fallbackProgress = busProgress
        )
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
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
                controller.setZoom(AppConstants.Defaults.MAP_DEFAULT_ZOOM)
                controller.setCenter(mdpCenter)
                onResume()
            }
        },
        update = { mapView ->
            mapView.overlays.clear()

            val geoPoints = activePoints.map { GeoPoint(it.lat, it.lon) }
            if (geoPoints.isNotEmpty()) {
                val outerLine = Polyline().apply {
                    setPoints(geoPoints)
                    outlinePaint.color = activeColor.copy(alpha = 0.28f).toArgb()
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                val innerLine = Polyline().apply {
                    setPoints(geoPoints)
                    outlinePaint.color = activeColor.toArgb()
                    outlinePaint.strokeWidth = 6f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                mapView.overlays.add(outerLine)
                mapView.overlays.add(innerLine)

                val arrowStep = (geoPoints.size / 8).coerceAtLeast(1)
                var idx = arrowStep / 2
                while (idx < geoPoints.size - 1) {
                    val p1 = geoPoints[idx]
                    val nextIdx = (idx + 1 until geoPoints.size).firstOrNull { j ->
                        val dLat = abs(geoPoints[j].latitude - p1.latitude)
                        val dLon = abs(geoPoints[j].longitude - p1.longitude)
                        dLat > 0.0008 || dLon > 0.0008
                    }
                    if (nextIdx != null) {
                        val p2 = geoPoints[nextIdx]
                        val dLat = abs(p2.latitude - p1.latitude)
                        val dLon = abs(p2.longitude - p1.longitude)
                        if (dLat <= 0.015 && dLon <= 0.015) {
                            val bearing = computeBearingDegrees(p1, p2)
                            val arrowMarker = Marker(mapView).apply {
                                position = GeoPoint(
                                    (p1.latitude + p2.latitude) / 2.0,
                                    (p1.longitude + p2.longitude) / 2.0
                                )
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createArrowDrawable(mapView.context, activeColor.toArgb(), bearing)
                                setInfoWindow(null)
                            }
                            mapView.overlays.add(arrowMarker)
                        }
                    }
                    idx += arrowStep
                }
            }

            if (mapView.tag != branchKey) {
                mapView.tag = branchKey
                val center = if (geoPoints.isNotEmpty()) {
                    GeoPoint(
                        geoPoints.map { it.latitude }.average(),
                        geoPoints.map { it.longitude }.average()
                    )
                } else {
                    GeoPoint(
                        AppConstants.Defaults.MDP_CENTER_LAT,
                        AppConstants.Defaults.MDP_CENTER_LON
                    )
                }
                mapView.setExpectedCenter(center)
                mapView.controller.setZoom(13.5)
                mapView.controller.setCenter(center)
                if (geoPoints.size >= 2) {
                    val box = BoundingBox.fromGeoPoints(geoPoints)
                    mapView.post {
                        if (mapView.width > 0 && mapView.height > 0) {
                            mapView.zoomToBoundingBox(box, false, 64)
                        }
                    }
                }
            }

            val stopDrawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setSize(20, 20)
                setColor(MgpColors.TransitGold.toArgb())
                setStroke(3, MgpColors.DeepOcean.toArgb())
            }
            activeStops.forEach { st ->
                val stopMarker = Marker(mapView).apply {
                    position = GeoPoint(st.lat, st.lon)
                    title = st.label ?: "Parada"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = stopDrawable
                }
                mapView.overlays.add(stopMarker)
            }

            if (selectedStop?.lat != null && selectedStop.lon != null &&
                selectedStop.lat != 0.0 && selectedStop.lon != 0.0
            ) {
                val targetMarker = Marker(mapView).apply {
                    position = GeoPoint(selectedStop.lat, selectedStop.lon)
                    title = "${selectedStop.id} · ${selectedStop.name}"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setSize(32, 32)
                        setColor(MgpColors.SeafoamGreen.toArgb())
                        setStroke(5, MgpColors.DeepOcean.toArgb())
                    }
                }
                mapView.overlays.add(targetMarker)
            }

            val busIcon = createBusMarkerDrawable(mapView.context, activeColor.toArgb())
            busPositions.forEach { (label, busPos) ->
                val busMarker = Marker(mapView).apply {
                    position = GeoPoint(busPos.lat, busPos.lon)
                    title = "${AppConstants.Messages.ROUTES_BUS_MARKER_TITLE} · $label"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = busIcon
                }
                mapView.overlays.add(busMarker)
            }
            mapView.invalidate()
        }
    )
}

private fun createArrowDrawable(
    context: Context,
    colorArgb: Int,
    bearingDegrees: Float
): BitmapDrawable {
    val size = 36
    val bmp = createBitmap(size, size)
    val canvas = AndroidCanvas(bmp)
    canvas.save()
    canvas.rotate(bearingDegrees, size * 0.5f, size * 0.5f)
    val path = AndroidPath().apply {
        moveTo(size * 0.5f, size * 0.14f)
        lineTo(size * 0.84f, size * 0.82f)
        lineTo(size * 0.5f, size * 0.64f)
        lineTo(size * 0.16f, size * 0.82f)
        close()
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.DeepOcean.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.FILL
    }
    canvas.drawPath(path, strokePaint)
    canvas.drawPath(path, fillPaint)
    canvas.restore()
    return bmp.toDrawable(context.resources)
}

private fun createBusMarkerDrawable(context: Context, accentArgb: Int): BitmapDrawable {
    val size = 56
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.DeepOcean.toArgb()
        style = Paint.Style.FILL
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.TransitGold.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentArgb
        style = Paint.Style.FILL
    }
    val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE0F7FA.toInt()
        style = Paint.Style.FILL
    }
    val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MgpColors.TransitGold.toArgb()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.44f, bgPaint)
    canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.44f, ringPaint)
    canvas.drawRoundRect(15f, 14f, 41f, 39f, 6f, 6f, bodyPaint)
    canvas.drawRoundRect(18f, 17f, 38f, 27f, 3f, 3f, glassPaint)
    canvas.drawCircle(20f, 33f, 2.5f, lightPaint)
    canvas.drawCircle(36f, 33f, 2.5f, lightPaint)
    canvas.drawRoundRect(18f, 39f, 23f, 43f, 2f, 2f, lightPaint)
    canvas.drawRoundRect(33f, 39f, 38f, 43f, 2f, 2f, lightPaint)
    return bmp.toDrawable(context.resources)
}

private fun computeBearingDegrees(from: GeoPoint, to: GeoPoint): Float {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
}

private const val LIVE_POLL_INTERVAL_MS = 15_000L
private const val URBAN_BUS_SPEED_MPS = 5.5
private const val EARTH_RADIUS_METERS = 6_371_000.0

private fun computeLiveBusPositions(
    activePoints: List<RoutePoint>,
    selectedStop: StopOption?,
    arrivals: List<ArrivalInfo>,
    elapsedSeconds: Long,
    fallbackProgress: Float
): List<Pair<String, RoutePoint>> {
    if (arrivals.isEmpty()) return emptyList()

    val targetIdx = if (selectedStop?.lat != null && selectedStop.lon != null && activePoints.isNotEmpty()) {
        findClosestPointIndex(activePoints, selectedStop.lat, selectedStop.lon)
    } else {
        (activePoints.size - 1).coerceAtLeast(0)
    }

    return arrivals.take(6).mapIndexedNotNull { idx, arrival ->
        val label = buildString {
            append(arrival.unitId ?: "Unidad ${idx + 1}")
            append(" · ")
            append(arrival.branchName ?: arrival.destination)
            append(" · ")
            append(arrival.etaText)
        }
        if (arrival.lat != null && arrival.lon != null) {
            label to RoutePoint(arrival.lat, arrival.lon)
        } else if (activePoints.isNotEmpty()) {
            val baseMeters = arrival.distanceMeters?.toDouble()
                ?: arrival.etaMinutes?.let { it * 60.0 * URBAN_BUS_SPEED_MPS }
            val point = if (baseMeters != null) {
                val remainingMeters = (baseMeters - elapsedSeconds * URBAN_BUS_SPEED_MPS).coerceAtLeast(0.0)
                stepBackAlongRouteMeters(activePoints, targetIdx, remainingMeters)
            } else {
                val offsetProgress = (fallbackProgress + (idx.toFloat() / arrivals.size.coerceAtLeast(1))) % 1f
                interpolateAlongRoute(activePoints, offsetProgress)
            }
            label to point
        } else {
            null
        }
    }
}

private fun findClosestPointIndex(points: List<RoutePoint>, lat: Double, lon: Double): Int {
    var bestIdx = 0
    var bestDist = Double.MAX_VALUE
    points.forEachIndexed { idx, pt ->
        val d = haversineMeters(pt.lat, pt.lon, lat, lon)
        if (d < bestDist) {
            bestDist = d
            bestIdx = idx
        }
    }
    return bestIdx
}

private fun stepBackAlongRouteMeters(
    points: List<RoutePoint>,
    targetIdx: Int,
    distanceMeters: Double
): RoutePoint {
    if (points.size <= 1 || targetIdx <= 0 || distanceMeters <= 0.0) {
        return points.getOrElse(targetIdx.coerceIn(0, points.lastIndex)) { points.first() }
    }
    var remaining = distanceMeters
    var idx = targetIdx.coerceIn(1, points.lastIndex)
    while (idx > 0) {
        val curr = points[idx]
        val prev = points[idx - 1]
        val seg = haversineMeters(prev.lat, prev.lon, curr.lat, curr.lon)
        if (seg >= remaining && seg > 0.0) {
            val t = remaining / seg
            return RoutePoint(
                lat = curr.lat + (prev.lat - curr.lat) * t,
                lon = curr.lon + (prev.lon - curr.lon) * t
            )
        }
        remaining -= seg
        idx--
    }
    return points.first()
}

private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_METERS * c
}

private fun interpolateAlongRoute(points: List<RoutePoint>, progress: Float): RoutePoint {
    if (points.size <= 1) return points.first()
    val scaled = progress.coerceIn(0f, 0.9999f) * (points.size - 1)
    val index = floor(scaled).toInt().coerceIn(0, points.size - 2)
    val localT = scaled - index
    val a = points[index]
    val b = points[index + 1]
    return RoutePoint(
        lat = a.lat + (b.lat - a.lat) * localT,
        lon = a.lon + (b.lon - a.lon) * localT
    )
}
