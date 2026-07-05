package com.example.finmaze.ui.map

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.state.SessionViewModel
import kotlinx.coroutines.launch
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    sessionViewModel: SessionViewModel,
    onOpenArNav: (partId: String) -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locationProvider = remember { PlayerLocationProvider(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    var playerLocation by remember { mutableStateOf<Location?>(null) }
    var lockedPartMessage by remember { mutableStateOf<String?>(null) }
    var zoomLevel by remember { mutableDoubleStateOf(PartMarkerRenderer.BASE_ZOOM) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // 使用者同意或拒絕都不阻斷主流程(SPEC §9);同意才嘗試讀取一次位置
        coroutineScope.launch { playerLocation = locationProvider.getLastKnownLocation() }
    }

    LaunchedEffect(Unit) {
        if (locationProvider.hasLocationPermission()) {
            playerLocation = locationProvider.getLastKnownLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val completedCount = state.parts.count { it.status == PartStatus.COMPLETED }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("已完成 $completedCount/${state.parts.size}") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(zoomLevel)
                        controller.setCenter(GeoPoint(24.1793, 120.6480))
                        addMapListener(object : MapListener {
                            override fun onScroll(event: ScrollEvent?): Boolean = false
                            override fun onZoom(event: ZoomEvent?): Boolean {
                                zoomLevel = event?.zoomLevel ?: zoomLevel
                                return false
                            }
                        })
                    }.also { mapViewRef.value = it }
                },
                update = { mapView ->
                    mapView.overlays.clear()
                    playerLocation?.let { location ->
                        mapView.overlays.add(
                            Marker(mapView).apply {
                                position = GeoPoint(location.latitude, location.longitude)
                                title = "你的位置"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            }
                        )
                    }
                    state.parts.forEach { partState ->
                        mapView.overlays.add(
                            PartMarkerRenderer.buildMarker(mapView, partState, zoomLevel) {
                                when (partState.status) {
                                    PartStatus.LOCKED -> lockedPartMessage = "請先完成前一個地點"
                                    PartStatus.TARGET -> onOpenArNav(partState.part.id)
                                    PartStatus.COMPLETED -> lockedPartMessage = "這個地點已經完成了"
                                }
                            }
                        )
                    }
                    mapView.invalidate()
                },
                onRelease = { it.onDetach() },
            )
        }
    }

    lockedPartMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { lockedPartMessage = null },
            confirmButton = {
                TextButton(onClick = { lockedPartMessage = null }) { Text("知道了") }
            },
            text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}
