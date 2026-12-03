package com.mibondimgp.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.domain.routing.ConnectionPlan
import com.mibondimgp.app.domain.routing.GraphEdge
import com.mibondimgp.app.ui.theme.MgpColors
import com.mibondimgp.app.ui.viewmodel.MainUiState
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

// Sección Conexión: selección de origen/destino en mapa, AGM Kruskal y ruta óptima con Dijkstra.
@Composable
fun ConnectionScreen(
    state: MainUiState,
    onEnsureNetworkReady: () -> Unit,
    onSelectOrigin: (RoutePoint) -> Unit,
    onSelectDestination: (RoutePoint) -> Unit,
    onSelectPlan: (Int) -> Unit,
    onClearPoints: () -> Unit,
    onOpenCloudflare: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pickingOrigin by remember { mutableStateOf(true) }
    var showMstBackbone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onEnsureNetworkReady()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MgpColors.DeepOcean)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppConstants.Messages.PLANNER_TITLE,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MgpColors.TextPrimary
                )
                Text(
                    text = AppConstants.Messages.PLANNER_SUBTITLE,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MgpColors.TextSecondary
                )
            }
            if (state.connectionOrigin != null || state.connectionDestination != null) {
                IconButton(onClick = {
                    pickingOrigin = true
                    onClearPoints()
                }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppConstants.Messages.PLANNER_CLEAR,
                        tint = MgpColors.TextSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlannerModeChip(
                label = AppConstants.Messages.PLANNER_PICK_ORIGIN,
                selected = pickingOrigin,
                accentColor = MgpColors.SeafoamGreen,
                onClick = { pickingOrigin = true },
                modifier = Modifier.weight(1f)
            )
            PlannerModeChip(
                label = AppConstants.Messages.PLANNER_PICK_DESTINATION,
                selected = !pickingOrigin,
                accentColor = MgpColors.CoralAlert,
                onClick = { pickingOrigin = false },
                modifier = Modifier.weight(1f)
            )
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showMstBackbone = !showMstBackbone }
                    .border(
                        width = if (showMstBackbone) 1.5.dp else 1.dp,
                        color = if (showMstBackbone) MgpColors.AtlanticCyan else MgpColors.BorderSubtle,
                        shape = RoundedCornerShape(14.dp)
                    ),
                color = if (showMstBackbone) MgpColors.AtlanticCyan.copy(alpha = 0.2f) else MgpColors.OceanCard
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = null,
                        tint = if (showMstBackbone) MgpColors.AtlanticCyan else MgpColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = AppConstants.Messages.PLANNER_SHOW_MST,
                        color = MgpColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MgpColors.OceanCard,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(22.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ConnectionMap(
                    origin = state.connectionOrigin,
                    destination = state.connectionDestination,
                    plan = state.connectionPlan,
                    mstEdges = if (showMstBackbone) state.networkMstEdges else emptyList(),
                    onMapTap = { pt ->
                        if (pickingOrigin) {
                            onSelectOrigin(pt)
                            pickingOrigin = false
                        } else {
                            onSelectDestination(pt)
                        }
                    }
                )

                if (state.isBuildingNetworkGraph) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MgpColors.DeepOcean.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp)
                            .border(1.dp, MgpColors.AtlanticCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MgpColors.AtlanticCyan,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = AppConstants.Messages.PLANNER_LOADING,
                                color = MgpColors.TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        ConnectionResultCard(
            state = state,
            onSelectPlan = onSelectPlan,
            onOpenCloudflare = onOpenCloudflare
        )
    }
}

@Composable
private fun ConnectionResultCard(
    state: MainUiState,
    onSelectPlan: (Int) -> Unit,
    onOpenCloudflare: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MgpColors.OceanCard,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .border(1.dp, MgpColors.BorderSubtle, RoundedCornerShape(20.dp))
    ) {
        val plans = state.connectionPlans
        when {
            plans.isNotEmpty() -> {
                LazyColumn(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(plans) { index, plan ->
                        val isSelected = index == state.selectedConnectionIndex
                        val primaryColor = Color(plan.legs.first().colorHex)
                        val busCountLabel = if (plan.legs.size == 1) {
                            "1 bondi · Directo"
                        } else {
                            "${plan.legs.size} bondis · ${plan.transfersCount} transbordo(s)"
                        }
                        val lineSequence = plan.legs.joinToString(" → ") { it.lineName }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MgpColors.OceanElevated else MgpColors.OceanSurface
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) primaryColor else MgpColors.BorderSubtle,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectPlan(index) }
                                .animateContentSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$busCountLabel · $lineSequence",
                                        color = if (isSelected) primaryColor else MgpColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "~${plan.totalMinutes} min · Caminata ${plan.originWalkMeters + plan.destinationWalkMeters} m",
                                        color = MgpColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isSelected,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    plan.legs.forEach { leg ->
                                        val legColor = Color(leg.colorHex)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MgpColors.DeepOcean.copy(alpha = 0.55f))
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(legColor.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DirectionsBus,
                                                    contentDescription = null,
                                                    tint = legColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Línea ${leg.lineName} · ${leg.branchName}",
                                                    color = MgpColors.TextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Text(
                                                    text = "Subí: ${leg.boardStopName} → Bajate: ${leg.alightStopName}",
                                                    color = MgpColors.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Text(
                                                text = "${leg.estimatedMinutes} min",
                                                color = legColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            state.cloudflareRequired && !state.demoMode && state.networkMstEdges.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppConstants.Messages.CLOUDFLARE_TITLE,
                        color = MgpColors.CoralAlert,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MgpColors.AtlanticCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCloudflare)
                    ) {
                        Text(
                            text = AppConstants.Messages.CLOUDFLARE_ACTION_VALIDATE,
                            color = MgpColors.DeepOcean,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            state.connectionSearched && !state.isBuildingNetworkGraph -> {
                Text(
                    text = AppConstants.Messages.PLANNER_NO_CONNECTION,
                    color = MgpColors.CoralAlert,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
            else -> {
                Text(
                    text = AppConstants.Messages.PLANNER_HINT,
                    color = MgpColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PlannerModeChip(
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
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = " $label",
                color = MgpColors.TextPrimary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@SuppressLint("ClickableViewAccessibility", "MissingPermission")
@Composable
private fun ConnectionMap(
    origin: RoutePoint?,
    destination: RoutePoint?,
    plan: ConnectionPlan?,
    mstEdges: List<GraphEdge>,
    onMapTap: (RoutePoint) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasLocationPermission by remember { mutableStateOf(hasLocationPermission(context)) }
    var userLocation by remember { mutableStateOf(getLastKnownUserLocation(context)) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var centeredOnceOnUser by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted || hasLocationPermission(context)
        if (hasLocationPermission) {
            userLocation = getLastKnownUserLocation(context)
            recenterTrigger++
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(lifecycleOwner, hasLocationPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocationPermission = hasLocationPermission(context)
                if (hasLocationPermission) {
                    getLastKnownUserLocation(context)?.let { loc ->
                        userLocation = loc
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val listener = LocationListener { loc ->
            userLocation = loc
        }
        if (hasLocationPermission && lm != null) {
            runCatching {
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4_000L, 10f, listener, Looper.getMainLooper())
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4_000L, 10f, listener, Looper.getMainLooper())
                }
            }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { lm?.removeUpdates(listener) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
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
                    val initialCenter = if (userLocation != null) {
                        centeredOnceOnUser = true
                        GeoPoint(userLocation!!.latitude, userLocation!!.longitude)
                    } else {
                        GeoPoint(
                            AppConstants.Defaults.MDP_CENTER_LAT,
                            AppConstants.Defaults.MDP_CENTER_LON
                        )
                    }
                    setExpectedCenter(initialCenter)
                    controller.setZoom(if (userLocation != null) 15.0 else AppConstants.Defaults.MAP_DEFAULT_ZOOM)
                    controller.setCenter(initialCenter)
                    onResume()
                }
            },
            update = { mapView ->
                mapView.overlays.clear()

                val tapReceiver = object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        if (p != null) {
                            onMapTap(RoutePoint(p.latitude, p.longitude))
                        }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                }
                mapView.overlays.add(MapEventsOverlay(tapReceiver))

                mstEdges.forEach { edge ->
                    if (edge.segmentPoints.size >= 2) {
                        val mstLine = Polyline().apply {
                            setPoints(edge.segmentPoints.map { GeoPoint(it.lat, it.lon) })
                            outlinePaint.color = MgpColors.AtlanticCyan.copy(alpha = 0.35f).toArgb()
                            outlinePaint.strokeWidth = 4f
                        }
                        mapView.overlays.add(mstLine)
                    }
                }

                plan?.legs?.forEachIndexed { legIndex, leg ->
                    val geo = leg.segmentPoints.map { GeoPoint(it.lat, it.lon) }
                    if (geo.size >= 2) {
                        val outline = Polyline().apply {
                            setPoints(geo)
                            outlinePaint.color = MgpColors.DeepOcean.toArgb()
                            outlinePaint.strokeWidth = 15f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                            outlinePaint.strokeJoin = Paint.Join.ROUND
                        }
                        val legLine = Polyline().apply {
                            setPoints(geo)
                            outlinePaint.color = Color(leg.colorHex).toArgb()
                            outlinePaint.strokeWidth = 10f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                            outlinePaint.strokeJoin = Paint.Join.ROUND
                        }
                        mapView.overlays.add(outline)
                        mapView.overlays.add(legLine)
                    }
                    if (legIndex < plan.legs.lastIndex && geo.isNotEmpty()) {
                        val nextGeo = plan.legs[legIndex + 1].segmentPoints
                        if (nextGeo.isNotEmpty()) {
                            val alightPt = geo.last()
                            val boardNextPt = GeoPoint(nextGeo.first().lat, nextGeo.first().lon)
                            val walkLine = Polyline().apply {
                                setPoints(listOf(alightPt, boardNextPt))
                                outlinePaint.color = MgpColors.TransitGold.toArgb()
                                outlinePaint.strokeWidth = 6f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                            }
                            mapView.overlays.add(walkLine)
                            val transferMarker = Marker(mapView).apply {
                                position = alightPt
                                title = "Transbordo · ${leg.alightStopName}"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setSize(24, 24)
                                    setColor(MgpColors.TransitGold.toArgb())
                                    setStroke(4, MgpColors.DeepOcean.toArgb())
                                }
                            }
                            mapView.overlays.add(transferMarker)
                        }
                    }
                }

                if (userLocation != null) {
                    val uGeo = GeoPoint(userLocation!!.latitude, userLocation!!.longitude)
                    val userMarker = Marker(mapView).apply {
                        position = uGeo
                        title = AppConstants.Messages.MINI_MAP_USER_LOCATION
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setSize(26, 26)
                            setColor(MgpColors.AtlanticCyan.toArgb())
                            setStroke(4, MgpColors.DeepOcean.toArgb())
                        }
                    }
                    mapView.overlays.add(userMarker)

                    val recenterTag = "recenter_$recenterTrigger"
                    if ((!centeredOnceOnUser && origin == null && destination == null) ||
                        (recenterTrigger > 0 && mapView.tag != recenterTag)
                    ) {
                        centeredOnceOnUser = true
                        mapView.tag = recenterTag
                        mapView.controller.setZoom(15.2)
                        mapView.controller.animateTo(uGeo)
                    }
                }

                origin?.let { o ->
                    val oGeo = GeoPoint(o.lat, o.lon)
                    val radiusCircle = Polygon().apply {
                        points = Polygon.pointsAsCircle(oGeo, AppConstants.Routing.MAX_WALK_RADIUS_METERS)
                        fillPaint.color = MgpColors.SeafoamGreen.copy(alpha = 0.12f).toArgb()
                        outlinePaint.color = MgpColors.SeafoamGreen.copy(alpha = 0.5f).toArgb()
                        outlinePaint.strokeWidth = 2f
                    }
                    mapView.overlays.add(radiusCircle)
                    val marker = Marker(mapView).apply {
                        position = oGeo
                        title = "Origen"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setSize(32, 32)
                            setColor(MgpColors.SeafoamGreen.toArgb())
                            setStroke(5, MgpColors.DeepOcean.toArgb())
                        }
                    }
                    mapView.overlays.add(marker)
                }

                destination?.let { d ->
                    val dGeo = GeoPoint(d.lat, d.lon)
                    val radiusCircle = Polygon().apply {
                        points = Polygon.pointsAsCircle(dGeo, AppConstants.Routing.MAX_WALK_RADIUS_METERS)
                        fillPaint.color = MgpColors.CoralAlert.copy(alpha = 0.12f).toArgb()
                        outlinePaint.color = MgpColors.CoralAlert.copy(alpha = 0.5f).toArgb()
                        outlinePaint.strokeWidth = 2f
                    }
                    mapView.overlays.add(radiusCircle)
                    val marker = Marker(mapView).apply {
                        position = dGeo
                        title = "Destino"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setSize(32, 32)
                            setColor(MgpColors.CoralAlert.toArgb())
                            setStroke(5, MgpColors.DeepOcean.toArgb())
                        }
                    }
                    mapView.overlays.add(marker)
                }

                val zoomKey = "${origin?.lat}_${destination?.lat}_${plan?.totalMinutes}"
                if (mapView.tag != zoomKey && origin != null && destination != null) {
                    mapView.tag = zoomKey
                    val allPoints = buildList {
                        add(GeoPoint(origin.lat, origin.lon))
                        add(GeoPoint(destination.lat, destination.lon))
                        plan?.legs?.forEach { leg ->
                            leg.segmentPoints.forEach { add(GeoPoint(it.lat, it.lon)) }
                        }
                    }
                    if (allPoints.size >= 2) {
                        val box = BoundingBox.fromGeoPoints(allPoints)
                        mapView.post {
                            if (mapView.width > 0 && mapView.height > 0) {
                                mapView.zoomToBoundingBox(box, false, 72)
                            }
                        }
                    }
                }

                mapView.invalidate()
            }
        )

        Surface(
            shape = CircleShape,
            color = MgpColors.DeepOcean.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .border(1.dp, MgpColors.AtlanticCyan.copy(alpha = 0.7f), CircleShape)
        ) {
            IconButton(
                onClick = {
                    if (!hasLocationPermission(context)) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    } else {
                        userLocation = getLastKnownUserLocation(context) ?: userLocation
                        recenterTrigger++
                    }
                },
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = AppConstants.Messages.MINI_MAP_USER_LOCATION,
                    tint = MgpColors.AtlanticCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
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
