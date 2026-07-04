package com.example.finmaze.ui.map

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.state.SessionViewModel
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    sessionViewModel: SessionViewModel,
    onOpenScenario: (String) -> Unit,
    onOpenBackpack: () -> Unit,
    onOpenReport: () -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locationProvider = remember { PlayerLocationProvider(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    var playerLocation by remember { mutableStateOf<Location?>(null) }
    var lockedNodeMessage by remember { mutableStateOf<String?>(null) }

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
        // 使用者同意或拒絕都不阻斷主流程(SPEC §4.4);同意才嘗試讀取一次位置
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

    val completedCount = state.nodes.count { it.status == NodeStatus.COMPLETED }
    val allCompleted = completedCount == state.nodes.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("冒險者小隊 · 已完成 $completedCount/${state.nodes.size}") }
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
                        controller.setZoom(16.5)
                        controller.setCenter(GeoPoint(24.1793, 120.6472))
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
                    state.nodes.forEach { nodeState ->
                        mapView.overlays.add(
                            NodeMarkerRenderer.buildMarker(mapView, nodeState) {
                                when (nodeState.status) {
                                    NodeStatus.LOCKED -> lockedNodeMessage = "請先完成前一個任務"
                                    NodeStatus.UNLOCKED, NodeStatus.COMPLETED -> onOpenScenario(nodeState.node.id)
                                }
                            }
                        )
                    }
                    mapView.invalidate()
                },
                onRelease = { it.onDetach() },
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                FilledTonalButton(onClick = onOpenBackpack) { Text("背包") }
                Button(onClick = onOpenReport, enabled = allCompleted) { Text("素養報告") }
            }
        }
    }

    lockedNodeMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { lockedNodeMessage = null },
            confirmButton = {
                TextButton(onClick = { lockedNodeMessage = null }) { Text("知道了") }
            },
            text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}
