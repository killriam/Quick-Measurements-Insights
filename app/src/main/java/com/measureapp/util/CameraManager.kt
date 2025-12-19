package com.measureapp.util

import android.content.Context
import android.net.Uri
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraManager(private val context: Context) {
    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    
    private val _captureState = MutableStateFlow<CaptureState>(CaptureState.Idle)
    val captureState: StateFlow<CaptureState> = _captureState.asStateFlow()

    suspend fun initializeCamera(previewView: PreviewView, lifecycleOwner: LifecycleOwner): Boolean {
        return try {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProvider = cameraProviderFuture.await()
            
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider?.unbindAll()
            cameraProvider?.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )
            true
        } catch (e: Exception) {
            _captureState.value = CaptureState.Error(e.message ?: "Camera initialization failed")
            false
        }
    }

    suspend fun captureImage(outputDirectory: File): Uri? {
        val imageCapture = imageCapture ?: return null
        
        _captureState.value = CaptureState.Capturing
        
        return try {
            val photoFile = File(
                outputDirectory,
                SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
                    .format(System.currentTimeMillis()) + ".jpg"
            )

            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
            
            imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        _captureState.value = CaptureState.Success(Uri.fromFile(photoFile))
                    }

                    override fun onError(exception: ImageCaptureException) {
                        _captureState.value = CaptureState.Error(exception.message ?: "Capture failed")
                    }
                }
            )
            
            // Wait for capture to complete
            var result: Uri? = null
            var attempts = 0
            while (attempts < 50 && _captureState.value !is CaptureState.Success && _captureState.value !is CaptureState.Error) {
                kotlinx.coroutines.delay(100)
                attempts++
            }
            
            if (_captureState.value is CaptureState.Success) {
                result = (_captureState.value as CaptureState.Success).uri
            }
            
            result
        } catch (e: Exception) {
            _captureState.value = CaptureState.Error(e.message ?: "Capture failed")
            null
        }
    }

    fun shutdown() {
        cameraExecutor.shutdown()
    }
}

sealed class CaptureState {
    object Idle : CaptureState()
    object Capturing : CaptureState()
    data class Success(val uri: Uri) : CaptureState()
    data class Error(val message: String) : CaptureState()
}
