package com.lumapro.camera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwitchCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { MaterialTheme { PixelCameraScreen() } }
    }
}

private enum class CaptureMode(val title: String) {
    NIGHT("Night Sight"), PORTRAIT("Portrait"), CAMERA("Camera"), VIDEO("Video")
}

@Composable
private fun PixelCameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor: Executor = remember { ContextCompat.getMainExecutor(context) }
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it)) }
    }
    var mode by remember { mutableStateOf(CaptureMode.CAMERA) }
    var flashOn by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var lens by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(hasPermission, lens, mode, previewView) {
        if (!hasPermission) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build()
            val still = ImageCapture.Builder()
                .setCaptureMode(if (mode == CaptureMode.NIGHT) ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY else ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setJpegQuality(96)
                .build()
            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.FHD, androidx.camera.video.FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)))
                .build()
            val video = VideoCapture.withOutput(recorder)
            val selector = CameraSelector.Builder().requireLensFacing(lens).build()
            try {
                provider.unbindAll()
                preview.setSurfaceProvider(previewView?.surfaceProvider)
                camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, still, video)
                imageCapture = still
                videoCapture = video
                camera?.cameraControl?.setZoomRatio(zoom)
            } catch (t: Throwable) {
                Toast.makeText(context, "Camera unavailable: ${t.message}", Toast.LENGTH_LONG).show()
            }
        }, executor)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        previewView = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = { previewView = it }
            )
            // Subtle top scrim keeps Pixel-style controls readable over bright scenes.
            Box(Modifier.fillMaxWidth().height(116.dp).align(Alignment.TopCenter)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = .48f), Color.Transparent))))
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopCircleButton(if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff, "Flash") {
                    flashOn = !flashOn
                    imageCapture?.flashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                }
                Spacer(Modifier.width(42.dp))
                TopCircleButton(Icons.Default.Settings, "Settings") { showSettings = !showSettings }
            }
            if (showSettings) {
                Column(Modifier.align(Alignment.TopCenter).padding(top = 100.dp).clip(RoundedCornerShape(20.dp))
                    .background(Color(0xEE24252A)).padding(18.dp)) {
                    Text("Camera settings", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Grid • Timer • Ratio • More controls", color = Color.LightGray, modifier = Modifier.padding(top = 8.dp))
                    Text("Done", color = Color(0xFFB9D5FF), modifier = Modifier.align(Alignment.End).clickable { showSettings = false }.padding(top = 14.dp))
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Color(0xF20B0B0D)).navigationBarsPadding().padding(bottom = 10.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    listOf(0.6f, 1f, 2f).forEach { factor ->
                        val label = if (factor == 0.6f) ".6" else factor.toInt().toString()
                        Box(Modifier.padding(horizontal = 10.dp).size(42.dp).clip(CircleShape)
                            .background(if (kotlin.math.abs(zoom-factor)<.05f) Color(0xFF3C4654) else Color.Transparent)
                            .clickable {
                                zoom = factor
                                camera?.cameraControl?.setZoomRatio(factor)
                            }, contentAlignment = Alignment.Center) {
                            Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    CaptureMode.entries.forEach { item ->
                        Column(Modifier.clickable(enabled = !isRecording) { mode = item }.padding(horizontal = 5.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(item.title, color = if (mode == item) Color(0xFFFFD66B) else Color(0xFFE1E1E1),
                                fontSize = 12.sp, fontWeight = if (mode == item) FontWeight.Bold else FontWeight.Normal)
                            if (mode == item) Box(Modifier.padding(top = 5.dp).width(18.dp).height(2.dp).clip(CircleShape).background(Color(0xFFFFD66B)))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF34363A)).clickable { galleryLauncher.launch("image/*") }) {
                        Text("▧", color = Color.White, fontSize = 24.sp, modifier = Modifier.align(Alignment.Center))
                    }
                    Box(Modifier.size(78.dp).clip(CircleShape).background(if (isRecording) Color(0xFFFF4545) else Color.White).clickable {
                        if (isRecording) {
                            recording?.stop()
                        } else if (mode == CaptureMode.VIDEO) {
                            val useCase = videoCapture ?: return@clickable
                            val name = "Luma_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
                            val values = ContentValues().apply {
                                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Luma Camera")
                            }
                            val output = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                                .setContentValues(values).build()
                            recording = useCase.output.prepareRecording(context, output).start(executor) { event ->
                                if (event is VideoRecordEvent.Start) isRecording = true
                                if (event is VideoRecordEvent.Finalize) {
                                    isRecording = false
                                    recording = null
                                    Toast.makeText(context, if (event.hasError()) "Video failed" else "Video saved", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            val capture = imageCapture ?: return@clickable
                            val name = "Luma_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
                            val values = ContentValues().apply {
                                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Luma Camera")
                            }
                            val output = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values).build()
                            capture.flashMode = if (flashOn && mode != CaptureMode.NIGHT) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                            capture.takePicture(output, executor, object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    Toast.makeText(context, if (mode == CaptureMode.NIGHT) "Night photo saved (quality-priority capture)" else "Photo saved", Toast.LENGTH_SHORT).show()
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    Toast.makeText(context, "Capture failed: ${exception.message}", Toast.LENGTH_LONG).show()
                                }
                            })
                        }
                    }) {
                        Box(Modifier.padding(5.dp).fillMaxSize().clip(CircleShape).background(Color.White))
                    }
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF34363A)).clickable {
                        if (!isRecording) lens = if (lens == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                    }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SwitchCamera, contentDescription = "Switch camera", tint = Color.White)
                    }
                }
                if (isRecording) Text("● REC", color = Color(0xFFFF5555), modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        } else {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Luma Camera", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Camera permission is required", color = Color.LightGray, modifier = Modifier.padding(12.dp))
                Text("ALLOW CAMERA", color = Color(0xFFB9D5FF), modifier = Modifier.clickable { permissionLauncher.launch(Manifest.permission.CAMERA) }.padding(12.dp))
            }
        }
    }
}

@Composable
private fun TopCircleButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = .30f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = Color.White)
    }
}
