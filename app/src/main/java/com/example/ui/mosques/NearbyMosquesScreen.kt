package com.example.ui.mosques

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.PlusJakartaFamily
import com.example.domain.mosque.MosqueViewTab
import com.example.domain.mosque.NearbyMosque
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.Locale

private const val OPENFREEMAP_FIORD_DARK_STYLE = "https://tiles.openfreemap.org/styles/fiord"
private const val SRC_ROUTE = "islam-route-src"
private const val SRC_MOSQUES = "islam-mosques-src"
private const val SRC_USER = "islam-user-src"
private const val LAYER_ROUTE = "islam-route-layer"
private const val LAYER_MOSQUES = "islam-mosques-layer"
private const val LAYER_USER_HALO = "islam-user-halo"
private const val LAYER_USER_RING = "islam-user-ring"
private const val LAYER_USER_DOT = "islam-user-dot"
private const val IMG_PIN_REGULAR = "mosque-pin-regular"
private const val IMG_PIN_HIGHLIGHT = "mosque-pin-highlight"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyMosquesScreen(
    viewModel: NearbyMosquesViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var sheetMosque by remember { mutableStateOf<NearbyMosque?>(null) }

    DisposableEffect(viewModel) {
        viewModel.startLiveTracking()
        onDispose { viewModel.stopLiveTracking() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            viewModel.onGpsPermissionGranted()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MosquesHeaderRow(
                mosqueCount = state.mosques.size,
                isLoading = state.isLoading,
                onBack = onBack,
                onRefresh = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.refresh()
                }
            )

            MosquesSegmentedSwitcher(
                activeTab = state.activeTab,
                onSelectTab = { tab ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectTab(tab)
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (state.usingGps) {
                        stringResource(R.string.mosques_using_gps)
                    } else {
                        stringResource(R.string.mosques_using_city, state.cityName)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (!state.hasLocationPermission) {
                    TextButton(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("mosques_allow_gps_button")
                    ) {
                        Text(
                            text = stringResource(R.string.grant_location),
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            when (state.activeTab) {
                MosqueViewTab.LIST -> {
                    when {
                        state.isLoading && state.mosques.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = stringResource(R.string.mosques_searching),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        state.errorOccurred && state.mosques.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_mosque),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.mosques_offline_error),
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { viewModel.refresh() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            ),
                                            modifier = Modifier.testTag("mosques_retry_button")
                                        ) {
                                            Text(stringResource(R.string.mosques_retry))
                                        }
                                    }
                                }
                            }
                        }

                        state.mosques.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.mosques_empty, 35),
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center
                                        )
                                        OutlinedButton(onClick = { viewModel.refresh() }) {
                                            Text(stringResource(R.string.mosques_retry))
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.mosques, key = { it.id }) { mosque ->
                                    MosqueRowCard(
                                        mosque = mosque,
                                        onClick = { sheetMosque = mosque }
                                    )
                                }
                            }
                        }
                    }
                }

                MosqueViewTab.MAP -> {
                    RealDarkMosqueMap(
                        state = state,
                        onSelectMosque = { mosque ->
                            viewModel.selectMosque(mosque)
                        },
                        onGoogleMapsClick = { mosque ->
                            openGoogleMapsDirections(context, mosque)
                        },
                        onWazeClick = { mosque ->
                            openWazeDirections(context, mosque)
                        },
                        onRecenter = {
                            viewModel.refresh()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    sheetMosque?.let { mosque ->
        ModalBottomSheet(
            onDismissRequest = { sheetMosque = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            MosqueDetailSheetContent(
                mosque = mosque,
                onGoogleMapsClick = { openGoogleMapsDirections(context, mosque) },
                onWazeClick = { openWazeDirections(context, mosque) }
            )
        }
    }
}

@Composable
private fun RealDarkMosqueMap(
    state: NearbyMosquesUiState,
    onSelectMosque: (NearbyMosque?) -> Unit,
    onGoogleMapsClick: (NearbyMosque) -> Unit,
    onWazeClick: (NearbyMosque) -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pinGoldColor = MaterialTheme.colorScheme.secondary
    val activeHaloColor = MaterialTheme.colorScheme.primary
    val defaultMosqueName = stringResource(R.string.mosque_default_name)
    val nearestMosque = state.mosques.firstOrNull()
    val latestState by rememberUpdatedState(state)

    var followUser by remember { mutableStateOf(true) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapStyle by remember { mutableStateOf<Style?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
            setBackgroundColor(android.graphics.Color.parseColor("#141E2B"))
        }
    }

    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Update GeoJSON data whenever live GPS, mosques list, or selection changes
    LaunchedEffect(
        styleReady,
        state.userLatitude,
        state.userLongitude,
        state.mosques,
        state.selectedMosque?.id
    ) {
        val style = mapStyle ?: return@LaunchedEffect
        if (!styleReady || !style.isFullyLoaded) return@LaunchedEffect

        updateMapSources(
            style = style,
            userLat = state.userLatitude,
            userLon = state.userLongitude,
            mosques = state.mosques,
            selectedId = state.selectedMosque?.id,
            defaultName = defaultMosqueName
        )

        if (followUser) {
            val map = mapLibreMap ?: return@LaunchedEffect
            val target = LatLng(state.userLatitude, state.userLongitude)
            val currentZoom = map.cameraPosition.zoom.takeIf { it > 4.0 } ?: 14.8
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, currentZoom), 650)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF141E2B))
            .clipToBounds()
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapLibreMap = map
                        map.uiSettings.apply {
                            isAttributionEnabled = false
                            isLogoEnabled = false
                            isCompassEnabled = true
                            isRotateGesturesEnabled = true
                            isTiltGesturesEnabled = true
                            setCompassMargins(28, 175, 28, 0)
                        }
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(state.userLatitude, state.userLongitude))
                            .zoom(14.8)
                            .build()

                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                followUser = false
                            }
                        }

                        map.addOnMapClickListener { latLng ->
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val hitBox = RectF(
                                screenPoint.x - 32f,
                                screenPoint.y - 32f,
                                screenPoint.x + 32f,
                                screenPoint.y + 32f
                            )
                            val hit = map.queryRenderedFeatures(hitBox, LAYER_MOSQUES).firstOrNull()
                            val clickedId = hit?.getStringProperty("id")
                            if (clickedId != null) {
                                val found = latestState.mosques.firstOrNull { it.id == clickedId }
                                if (found != null) {
                                    followUser = false
                                    onSelectMosque(found)
                                    map.animateCamera(
                                        CameraUpdateFactory.newLatLng(LatLng(found.latitude, found.longitude)),
                                        500
                                    )
                                    return@addOnMapClickListener true
                                }
                            }
                            false
                        }

                        map.setStyle(Style.Builder().fromUri(OPENFREEMAP_FIORD_DARK_STYLE)) { style ->
                            mapStyle = style
                            style.addImage(
                                IMG_PIN_REGULAR,
                                createMosquePinBitmap(
                                    context = context,
                                    circleColor = android.graphics.Color.parseColor("#102A25"),
                                    borderColor = pinGoldColor.toArgb(),
                                    sizeDp = 38f
                                )
                            )
                            style.addImage(
                                IMG_PIN_HIGHLIGHT,
                                createMosquePinBitmap(
                                    context = context,
                                    circleColor = pinGoldColor.toArgb(),
                                    borderColor = android.graphics.Color.WHITE,
                                    sizeDp = 44f
                                )
                            )

                            style.addSource(GeoJsonSource(SRC_ROUTE, FeatureCollection.fromFeatures(emptyArray())))
                            style.addLayer(
                                LineLayer(LAYER_ROUTE, SRC_ROUTE).withProperties(
                                    PropertyFactory.lineColor(pinGoldColor.toArgb()),
                                    PropertyFactory.lineWidth(3f),
                                    PropertyFactory.lineDasharray(arrayOf(2.5f, 2f)),
                                    PropertyFactory.lineOpacity(0.8f)
                                )
                            )

                            style.addSource(GeoJsonSource(SRC_MOSQUES, FeatureCollection.fromFeatures(emptyArray())))
                            style.addLayer(
                                SymbolLayer(LAYER_MOSQUES, SRC_MOSQUES).withProperties(
                                    PropertyFactory.iconImage(Expression.get("icon")),
                                    PropertyFactory.iconAllowOverlap(true),
                                    PropertyFactory.iconIgnorePlacement(true),
                                    PropertyFactory.textField(Expression.get("name")),
                                    PropertyFactory.textSize(12f),
                                    PropertyFactory.textColor(android.graphics.Color.WHITE),
                                    PropertyFactory.textHaloColor(android.graphics.Color.parseColor("#D808141E")),
                                    PropertyFactory.textHaloWidth(2.2f),
                                    PropertyFactory.textOffset(arrayOf(0f, 1.9f)),
                                    PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                                    PropertyFactory.textOptional(true)
                                )
                            )

                            style.addSource(GeoJsonSource(SRC_USER, FeatureCollection.fromFeatures(emptyArray())))
                            style.addLayer(
                                CircleLayer(LAYER_USER_HALO, SRC_USER).withProperties(
                                    PropertyFactory.circleRadius(22f),
                                    PropertyFactory.circleColor("#2196F3"),
                                    PropertyFactory.circleOpacity(0.24f)
                                )
                            )
                            style.addLayer(
                                CircleLayer(LAYER_USER_RING, SRC_USER).withProperties(
                                    PropertyFactory.circleRadius(10f),
                                    PropertyFactory.circleColor("#FFFFFF")
                                )
                            )
                            style.addLayer(
                                CircleLayer(LAYER_USER_DOT, SRC_USER).withProperties(
                                    PropertyFactory.circleRadius(7f),
                                    PropertyFactory.circleColor("#2196F3")
                                )
                            )

                            styleReady = true
                            updateMapSources(
                                style = style,
                                userLat = latestState.userLatitude,
                                userLon = latestState.userLongitude,
                                mosques = latestState.mosques,
                                selectedId = latestState.selectedMosque?.id,
                                defaultName = defaultMosqueName
                            )
                        }
                    }
                }
            }
        )

        // Top Floating Nearest Mosque Pill or Status Pill
        when {
            nearestMosque != null -> {
                Surface(
                    onClick = {
                        followUser = false
                        onSelectMosque(nearestMosque)
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(nearestMosque.latitude, nearestMosque.longitude),
                                15.8
                            ),
                            600
                        )
                    },
                    shape = RoundedCornerShape(50),
                    color = Color(0xE6081620),
                    border = BorderStroke(1.dp, pinGoldColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("map_nearest_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pinGoldColor.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, pinGoldColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = stringResource(R.string.mosque_nearest),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = pinGoldColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = nearestMosque.name.ifBlank { defaultMosqueName },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "· ${formatMosqueDistance(nearestMosque.distanceMeters)}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = pinGoldColor
                        )
                    }
                }
            }

            state.isLoading -> {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xE6081620),
                    border = BorderStroke(1.dp, pinGoldColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = pinGoldColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.mosques_searching),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            state.errorOccurred -> {
                Surface(
                    onClick = onRecenter,
                    shape = RoundedCornerShape(50),
                    color = Color(0xE6081620),
                    border = BorderStroke(1.dp, pinGoldColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mosques_retry),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = pinGoldColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // Zoom In / Zoom Out / Live Recenter buttons
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapControlCircle(label = "+", testTag = "map_zoom_in") {
                mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn(), 300)
            }
            MapControlCircle(label = "−", testTag = "map_zoom_out") {
                mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut(), 300)
            }
            Surface(
                onClick = {
                    followUser = true
                    mapLibreMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(state.userLatitude, state.userLongitude),
                            15.2
                        ),
                        550
                    )
                    onRecenter()
                },
                shape = CircleShape,
                color = if (followUser) pinGoldColor else Color(0xE6081620),
                border = BorderStroke(1.dp, pinGoldColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("map_recenter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ms_my_location),
                        contentDescription = stringResource(R.string.use_current_gps),
                        tint = if (followUser) Color(0xFF1A1403) else pinGoldColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Attribution chip when no bottom card is shown
        if (state.selectedMosque == null) {
            Text(
                text = "© OpenStreetMap · OpenFreeMap",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }

        // Bottom Selected Mosque Card with Google Maps + Waze + Close
        AnimatedVisibility(
            visible = state.selectedMosque != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
        ) {
            state.selectedMosque?.let { mosque ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xEC081620),
                        border = BorderStroke(1.dp, pinGoldColor.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_selected_mosque_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(pinGoldColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ms_mosque),
                                        contentDescription = null,
                                        tint = pinGoldColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = mosque.name.ifBlank { defaultMosqueName },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = mosque.streetName ?: stringResource(R.string.mosque_street_unknown),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                        color = activeHaloColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_near_me),
                                            contentDescription = null,
                                            tint = pinGoldColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = formatMosqueDistance(mosque.distanceMeters),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = pinGoldColor
                                        )
                                        if (mosque.isNearest) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = pinGoldColor.copy(alpha = 0.2f),
                                                border = BorderStroke(0.7.dp, pinGoldColor.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.mosque_nearest),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                                    color = pinGoldColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { onSelectMosque(null) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("map_close_selected_card")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_back),
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = { onGoogleMapsClick(mosque) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF102A25),
                                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("map_btn_google_maps")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_directions),
                                            contentDescription = null,
                                            tint = activeHaloColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Google Maps",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { onWazeClick(mosque) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF102A25),
                                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("map_btn_waze")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ms_near_me),
                                            contentDescription = null,
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Waze",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "© OpenStreetMap · OpenFreeMap",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

private fun updateMapSources(
    style: Style,
    userLat: Double,
    userLon: Double,
    mosques: List<NearbyMosque>,
    selectedId: String?,
    defaultName: String
) {
    style.getSourceAs<GeoJsonSource>(SRC_USER)?.setGeoJson(
        Feature.fromGeometry(Point.fromLngLat(userLon, userLat))
    )

    val mosqueFeatures = mosques.map { m ->
        val isHighlighted = m.id == selectedId || (selectedId == null && m.isNearest) || m.isNearest
        Feature.fromGeometry(Point.fromLngLat(m.longitude, m.latitude)).apply {
            addStringProperty("id", m.id)
            addStringProperty("name", m.name.ifBlank { defaultName })
            addStringProperty("icon", if (isHighlighted) IMG_PIN_HIGHLIGHT else IMG_PIN_REGULAR)
        }
    }
    style.getSourceAs<GeoJsonSource>(SRC_MOSQUES)?.setGeoJson(
        FeatureCollection.fromFeatures(mosqueFeatures)
    )

    val sel = selectedId?.let { id -> mosques.firstOrNull { it.id == id } }
    val routeFeatures = if (sel != null) {
        listOf(
            Feature.fromGeometry(
                LineString.fromLngLats(
                    listOf(
                        Point.fromLngLat(userLon, userLat),
                        Point.fromLngLat(sel.longitude, sel.latitude)
                    )
                )
            )
        )
    } else {
        emptyList()
    }
    style.getSourceAs<GeoJsonSource>(SRC_ROUTE)?.setGeoJson(
        FeatureCollection.fromFeatures(routeFeatures)
    )
}

private fun createMosquePinBitmap(
    context: Context,
    circleColor: Int,
    borderColor: Int,
    sizeDp: Float
): Bitmap {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = circleColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
    }
    canvas.drawCircle(cx, cy, radius, fillPaint)
    canvas.drawCircle(cx, cy, radius, strokePaint)

    ContextCompat.getDrawable(context, R.drawable.ms_mosque)?.let { raw ->
        val wrapped = DrawableCompat.wrap(raw.mutate())
        DrawableCompat.setTint(wrapped, android.graphics.Color.WHITE)
        val iconPad = (sizePx * 0.27f).toInt()
        wrapped.setBounds(iconPad, iconPad, sizePx - iconPad, sizePx - iconPad)
        wrapped.draw(canvas)
    }
    return bitmap
}

@Composable
private fun MosquesHeaderRow(
    mosqueCount: Int,
    isLoading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (isLoading) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_angle"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onBack,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .height(46.dp)
                .testTag("mosques_back_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.cd_back),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.mosques_nearby_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.mosques_count, mosqueCount),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Surface(
            onClick = onRefresh,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
            modifier = Modifier
                .size(48.dp)
                .testTag("mosques_refresh_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ms_refresh),
                    contentDescription = stringResource(R.string.mosques_refresh),
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (isLoading) spinAngle else 0f)
                )
            }
        }
    }
}

@Composable
private fun MosquesSegmentedSwitcher(
    activeTab: MosqueViewTab,
    onSelectTab: (MosqueViewTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentButton(
                selected = activeTab == MosqueViewTab.LIST,
                label = stringResource(R.string.mosques_tab_list),
                iconRes = R.drawable.ms_list,
                testTag = "mosques_tab_list",
                onClick = { onSelectTab(MosqueViewTab.LIST) },
                modifier = Modifier.weight(1f)
            )
            SegmentButton(
                selected = activeTab == MosqueViewTab.MAP,
                label = stringResource(R.string.mosques_tab_map),
                iconRes = R.drawable.ms_map,
                testTag = "mosques_tab_map",
                onClick = { onSelectTab(MosqueViewTab.MAP) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentButton(
    selected: Boolean,
    label: String,
    iconRes: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f)
    } else {
        Color.Transparent
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
    } else {
        null
    }
    val tint = if (selected) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border,
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = tint
            )
        }
    }
}

@Composable
private fun MosqueRowCard(
    mosque: NearbyMosque,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val accentGradient = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        )
    )
    val borderColor = if (mosque.isNearest) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (mosque.isNearest) Modifier.background(accentGradient) else Modifier)
            .border(
                width = if (mosque.isNearest) 1.3.dp else 0.85.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("mosque_card_${mosque.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (mosque.isNearest) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_mosque),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = mosque.name.ifBlank { stringResource(R.string.mosque_default_name) },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = if (mosque.isNearest) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = mosque.streetName ?: stringResource(R.string.mosque_street_unknown),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = if (!mosque.streetName.isNullOrBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_near_me),
                        contentDescription = null,
                        tint = if (mosque.isNearest) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatMosqueDistance(mosque.distanceMeters),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (mosque.isNearest) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (mosque.isNearest) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = stringResource(R.string.mosque_nearest),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                painter = painterResource(R.drawable.ms_chevron_right),
                contentDescription = null,
                tint = if (mosque.isNearest) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MapControlCircle(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xE6081620),
        border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.24f)),
        modifier = Modifier
            .size(46.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun MosqueDetailSheetContent(
    mosque: NearbyMosque,
    onGoogleMapsClick: () -> Unit,
    onWazeClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_mosque),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mosque.name.ifBlank { stringResource(R.string.mosque_default_name) },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = mosque.streetName ?: stringResource(R.string.mosque_street_unknown),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ms_near_me),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = formatMosqueDistance(mosque.distanceMeters),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlusJakartaFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text(
                    text = "${"%.4f".format(Locale.US, mosque.latitude)}, ${"%.4f".format(Locale.US, mosque.longitude)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onGoogleMapsClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("mosque_directions_button")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_directions),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Google Maps",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = onWazeClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("mosque_waze_button")
            ) {
                Icon(
                    painter = painterResource(R.drawable.ms_near_me),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Waze",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun formatMosqueDistance(distanceMeters: Int): String {
    return if (distanceMeters < 1000) {
        stringResource(R.string.distance_meters, distanceMeters)
    } else {
        val km = String.format(Locale.US, "%.1f", distanceMeters / 1000.0)
        stringResource(R.string.distance_km, km)
    }
}

private fun openGoogleMapsDirections(context: Context, mosque: NearbyMosque) {
    val label = Uri.encode(mosque.name.ifBlank { "Mosque" })
    val navUri = Uri.parse("google.navigation:q=${mosque.latitude},${mosque.longitude}")
    val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val geoFallback = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}($label)")
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

    runCatching { context.startActivity(mapsIntent) }.onFailure {
        runCatching { context.startActivity(geoFallback) }.onFailure {
            Toast.makeText(context, context.getString(R.string.mosques_open_maps_failed), Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openWazeDirections(context: Context, mosque: NearbyMosque) {
    val wazeUri = Uri.parse("https://waze.com/ul?ll=${mosque.latitude},${mosque.longitude}&navigate=yes")
    val wazeIntent = Intent(Intent.ACTION_VIEW, wazeUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(wazeIntent) }.onFailure {
        openGoogleMapsDirections(context, mosque)
    }
}
