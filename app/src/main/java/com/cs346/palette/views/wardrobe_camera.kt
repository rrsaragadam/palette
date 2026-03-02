package com.cs346.palette.views

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.Surface
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cs346.palette.ui.theme.PaletteTheme
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import androidx.compose.ui.draw.clipToBounds
import androidx.navigation.NavController
import androidx.navigation.NavHost
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
// Jar
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import java.io.File

@Composable
// top 70% is camera
// lower 30% is controls
fun WardrobeCameraScreen(
    onTakePhoto: (String) -> Unit = {}, // Temp image path to cache
    onOpenGallery: () -> Unit = {}
) {
    val context = LocalContext.current

    // xx Safe to delete if not using android studio
    // True only when rendered in android studio preview
    val isInPreview = LocalInspectionMode.current

    // Tracks camera permission
    // isInPreview will be true if in android studio preview
    var hasCameraPermission by remember {
        mutableStateOf(
            isInPreview ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    // Permission request launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Ask permission once at runtime (not in Preview mode)
    LaunchedEffect(Unit) {
        if (!isInPreview && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Front/back state
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    // Jar, Stores the image capture before convert to bitmap
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        // 1) Camera preview area - 70%
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.70f)
                .clipToBounds(), // keep preview from drawing weird/outside bounds
            contentAlignment = Alignment.Center
        ) {
            // xx For previewing in android studio
            when {
                isInPreview -> PlaceholderCamera()

                !hasCameraPermission -> PermissionPlaceholder(
                    onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )

                else -> CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    lensFacing = lensFacing,
                    // Jar,
                    onImageCaptureReady = { imageCapture = it }
                )
            }
        }

        // 2) Control area - 20%
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.20f)
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Flip icon (top-right)
            IconButton(
                onClick = {
                    lensFacing =
                        if (lensFacing == CameraSelector.LENS_FACING_BACK)
                            CameraSelector.LENS_FACING_FRONT
                        else
                            CameraSelector.LENS_FACING_BACK
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.onBackground,
                        RoundedCornerShape(14.dp)
                    )
            ) {
                Icon(
                    tint = MaterialTheme.colorScheme.background,
                    imageVector = Icons.Outlined.FlipCameraAndroid,
                    contentDescription = "Flip camera"
                )
            }

            // Shutter button centered
            //
            TakePhotoButton(
                modifier = Modifier.align(Alignment.Center),
                onClick = {
                    val capture = imageCapture ?: return@TakePhotoButton

                    val tempFile = File.createTempFile("capture_", ".png", context.cacheDir)
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

                    capture.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                onTakePhoto(tempFile.absolutePath)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                // TODO: show Toast/Snackbar if you want
                            }
                        }
                    )
                }
            )
        }

        // 3) Bottom gallery bar - 10% (button instead of swipe)
        OpenGalleryBar(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.10f),
            onClick = {
                // Debug option: uncomment if you want visible confirmation
                // android.widget.Toast.makeText(context, "Open Gallery clicked", android.widget.Toast.LENGTH_SHORT).show()
                onOpenGallery()
            }
        )
    }
}

@Composable
// For andriod studio preview
private fun PlaceholderCamera() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Camera Preview (placeholder)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
// Camera permission page
private fun PermissionPlaceholder(onRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Camera permission required",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRequest) { Text("Grant") }
        }
    }
}

@Composable
// Button for taking photo
private fun TakePhotoButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.size(84.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text(
            text = "●",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.background,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
// Open gallery button
private fun OpenGalleryBar(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(
                text = "Open Gallery",
                color = MaterialTheme.colorScheme.background,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
// Using camera X to fake a preview
private fun CameraPreview(
    modifier: Modifier = Modifier,
    lensFacing: Int,
    onImageCaptureReady: (ImageCapture) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val localView = LocalView.current

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            // ✅ COMPATIBLE fixes the "tiny preview stuck top-left" issue on some emulators/devices
            // PERFORMANCE uses SurfaceView and can behave weird with scaling inside Compose layouts
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE

            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    LaunchedEffect(lensFacing) {
        val cameraProvider = cameraProviderFuture.await(context)
        cameraProvider.unbindAll()

        val rotation = localView.display?.rotation ?: Surface.ROTATION_0

        val previewUseCase = CameraXPreview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setTargetRotation(rotation)
            .build()
            .apply { setSurfaceProvider(previewView.surfaceProvider) }

        // Jar
        val imageCaptureUseCase = ImageCapture.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setTargetRotation(rotation)
            .build()

        onImageCaptureReady(imageCaptureUseCase)

        val selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        cameraProvider.bindToLifecycle(
            lifecycleOwner,
            selector,
            previewUseCase,
            imageCaptureUseCase
        )
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

private suspend fun <T> ListenableFuture<T>.await(context: Context): T =
    suspendCancellableCoroutine { cont ->
        addListener(
            {
                try {
                    cont.resume(get())
                } catch (e: Exception) {
                    cont.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

// xx Android Studio preview only.
// Not used at runtime. Safe to delete if not using android studio
@Preview(showBackground = true)
@Composable
private fun WardrobeCameraScreenPreview() {
    PaletteTheme {
        WardrobeCameraScreen()
    }
}
