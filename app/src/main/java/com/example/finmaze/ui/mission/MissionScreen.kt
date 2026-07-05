package com.example.finmaze.ui.mission

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.finmaze.R
import com.example.finmaze.domain.MissionPartRepository

private enum class MissionStage { INTRO, TITLE, VIDEO, CARD }

@Composable
fun MissionScreen(
    partId: String,
    onAnswer: (partId: String) -> Unit,
) {
    val part = remember(partId) { MissionPartRepository.defaultParts().first { it.id == partId } }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var stage by remember(partId) { mutableStateOf(MissionStage.INTRO) }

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

    Box(modifier = Modifier.fillMaxSize()) {
        // SPEC §9:拒絕相機權限時,任務頁背景改系統色,流程不阻斷。
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                onRelease = { ProcessCameraProvider.getInstance(context).get().unbindAll() },
            )
        }

        when (stage) {
            MissionStage.INTRO -> IntroStage(introLine = part.introLine, onContinue = { stage = MissionStage.TITLE })
            MissionStage.TITLE -> TitleStage(titleAsset = part.titleAsset, onStart = { stage = MissionStage.VIDEO })
            MissionStage.VIDEO -> VideoStage(videoAsset = part.videoAsset, onPlaybackEnded = { stage = MissionStage.CARD })
            MissionStage.CARD -> CardStage(quaAsset = part.quaAsset, onAnswer = { onAnswer(partId) })
        }
    }
}

@Composable
private fun IntroStage(introLine: String, onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card {
            Text(introLine, modifier = Modifier.padding(24.dp), style = MaterialTheme.typography.titleMedium)
        }
        Button(onClick = onContinue, modifier = Modifier.padding(top = 24.dp)) { Text("繼續") }
    }
}

@Composable
private fun TitleStage(titleAsset: String, onStart: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "start_btn_breathing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "start_btn_scale",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = titleAssetResId(titleAsset)),
            contentDescription = "關卡標題",
            modifier = Modifier.scale(2f),
        )
        Box(modifier = Modifier.padding(top = 48.dp)) {
            Image(
                painter = painterResource(id = R.drawable.start_btn),
                contentDescription = "開始",
                modifier = Modifier
                    .scale(scale * 2f)
                    .clickable { onStart() },
            )
        }
    }
}

@Composable
private fun VideoStage(videoAsset: String, onPlaybackEnded: () -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/${videoAssetResId(videoAsset)}"))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    exoPlayer.pause()
                    onPlaybackEnded()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = false } },
    )
}

@Composable
private fun CardStage(quaAsset: String, onAnswer: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(12.dp)) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(id = quaAssetResId(quaAsset)),
                    contentDescription = "情境圖",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth,
                )
                Button(onClick = onAnswer, modifier = Modifier.fillMaxWidth()) { Text("作答") }
            }
        }
    }
}

private fun titleAssetResId(assetName: String): Int = when (assetName) {
    "part1_title" -> R.drawable.part1_title
    "part2_title" -> R.drawable.part2_title
    "part3_title" -> R.drawable.part3_title
    else -> R.drawable.part1_title
}

private fun quaAssetResId(assetName: String): Int = when (assetName) {
    "part1_qua" -> R.drawable.part1_qua
    "part2_qua" -> R.drawable.part2_qua
    "part3_qua" -> R.drawable.part3_qua
    else -> R.drawable.part1_qua
}

private fun videoAssetResId(assetName: String): Int = when (assetName) {
    "part1_video" -> R.raw.part1_video
    "part2_video" -> R.raw.part2_video
    "part3_video" -> R.raw.part3_video
    else -> R.raw.part1_video
}
