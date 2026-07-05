package com.example.finmaze.ui.arnav

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.BuildConfig
import com.example.finmaze.R
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.data.sensor.OrientationProvider
import com.example.finmaze.domain.MissionPartRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ARNavScreen(
    partId: String,
    onArrived: (partId: String) -> Unit,
    onBackToMap: () -> Unit,
) {
    val part = remember(partId) { MissionPartRepository.defaultParts().first { it.id == partId } }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val viewModel = viewModel<ArNavViewModel>(
        key = partId,
        factory = viewModelFactory {
            initializer {
                ArNavViewModel(
                    part = part,
                    locationProvider = PlayerLocationProvider(context),
                    orientationProvider = OrientationProvider(context),
                )
            }
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(uiState.hasArrived) {
        if (uiState.hasArrived) onArrived(partId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("前往:${part.locationLabel}") },
                navigationIcon = { TextButton(onClick = onBackToMap) { Text("← 返回地圖") } },
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // SPEC §9:拒絕相機權限時,AR 導航頁改以純色背景 + 箭頭(方位仍可用感測器)。
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    onRelease = { ProcessCameraProvider.getInstance(context).get().unbindAll() },
                )
            }

            Image(
                painter = painterResource(id = R.drawable.arrow),
                contentDescription = "導航箭頭",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 160.dp)
                    .scale(2f)
                    .rotate(uiState.arrowRotationDeg),
            )

            uiState.distanceMeters?.let { distance ->
                Text(
                    "距離約 ${distance.toInt()} 公尺",
                    modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            if (BuildConfig.DEBUG) {
                Button(
                    onClick = viewModel::simulateArrival,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                ) {
                    Text("模擬抵達")
                }
            }
        }
    }
}
