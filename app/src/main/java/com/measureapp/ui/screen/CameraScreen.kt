package com.measureapp.ui.screen

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.isGranted
import com.measureapp.util.CameraManager
import com.measureapp.util.CaptureState
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    measureId: Long,
    isFollowUp: Boolean,
    onImageCaptured: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val cameraManager = remember { CameraManager(context) }
    val captureState by cameraManager.captureState.collectAsState()
    
    var previewView: PreviewView? = null
    
    val outputDirectory = File(context.getExternalFilesDir(null), "images")
    outputDirectory.mkdirs()

    LaunchedEffect(Unit) {
        if (cameraPermissionState.status.isGranted) {
            previewView?.let { cameraManager.initializeCamera(it, lifecycleOwner) }
        } else {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    LaunchedEffect(captureState) {
        when (val state = captureState) {
            is CaptureState.Success -> {
                val imagePath = state.uri.path ?: return@LaunchedEffect
                onImageCaptured(imagePath)
            }
            is CaptureState.Error -> {
                // Error handling
            }
            else -> {}
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraManager.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isFollowUp) "Follow-up Photo" else "Take Photo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (cameraPermissionState.status.isGranted) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).also {
                            previewView = it
                            scope.launch {
                                if (cameraPermissionState.status.isGranted) {
                                    cameraManager.initializeCamera(it, lifecycleOwner)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Camera permission is required")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                        Text("Grant Permission")
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    if (captureState !is CaptureState.Capturing) {
                        scope.launch {
                            cameraManager.captureImage(outputDirectory)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                if (captureState is CaptureState.Capturing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Default.Camera, contentDescription = "Capture")
                }
            }
        }
    }
}
