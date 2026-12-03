package com.lumapro.camera

import android.Manifest
import android.hardware.camera2.CameraCharacteristics
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CaptureRequest
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.exifinterface.media.ExifInterface
import android.media.MediaFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMuxer
import java.nio.ByteBuffer
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.homesoft.photo.libraw.LibRaw
import androidx.activity.result.IntentSenderRequest
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.UseCaseGroup
import androidx.camera.media3.effect.Media3Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.camera.core.CameraSelector
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.ImageCapture
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.Preview
import androidx.camera.video.VideoCapture
import androidx.camera.video.Recorder
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Recording
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.VideoRecordEvent
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import kotlin.math.roundToInt
import kotlin.math.exp
import kotlin.math.ln
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    var volumeKeyAction: ((Int) -> Boolean)? = null

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            val action = volumeKeyAction
            if (action != null && action(keyCode)) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        @Suppress("DEPRECATION")
        run { window.decorView.systemUiVisibility = 0 }
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    LumaCameraScreen()
                }
            }
        }
    }
}

private data class GalleryPhoto(val uri: Uri, val name: String)


@Composable
private fun MiuiSettingsSection(title: String) {
    Text(title, color = Color(0xFF9296A3), fontSize = 13.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
}

@Composable
private fun MiuiSettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onCheckedChange(!checked) }.padding(vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(title, color = if (enabled) Color(0xFF171717) else Color(0xFF888888), fontSize = 17.sp)
            if (subtitle != null) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Color(0xFF888888), fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
        androidx.compose.material3.Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MiuiSettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    Column(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 17.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = if (enabled) Color(0xFF171717) else Color(0xFF888888), fontSize = 17.sp, modifier = Modifier.weight(1f))
            if (value.isNotEmpty()) Text(value, color = Color(0xFF929292), fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End)
            if (enabled) Text("›", color = Color(0xFFB5B5B5), fontSize = 26.sp, modifier = Modifier.padding(start = 10.dp))
        }
        if (subtitle != null) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = Color(0xFF777777), fontSize = 13.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun LumaCameraScreen() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showGallery by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showQuickControls by remember { mutableStateOf(false) }
    var showAdjustments by remember { mutableStateOf(false) }
    var showProControls by remember { mutableStateOf(false) }
    var superResolutionMode by remember { mutableStateOf(false) }
    val miuiPrefs = remember(context) { context.getSharedPreferences("miui_camera_settings", Context.MODE_PRIVATE) }
    var settingsChooser by remember { mutableStateOf<String?>(null) }
    var notifyOrientation by remember { mutableStateOf(miuiPrefs.getBoolean("notify_orientation", false)) }
    var mirrorFrontCamera by remember { mutableStateOf(miuiPrefs.getBoolean("mirror_front_camera", true)) }
    var tapToTakePhoto by remember { mutableStateOf(miuiPrefs.getBoolean("tap_to_take_photo", false)) }
    var autoFrameRate by remember { mutableStateOf(miuiPrefs.getBoolean("auto_frame_rate", true)) }
    var volumeButtonFunction by remember { mutableStateOf(miuiPrefs.getString("volume_button_function", "Timer (2s)") ?: "Timer (2s)") }
    var shootWithScreenOff by remember { mutableStateOf(miuiPrefs.getBoolean("shoot_with_screen_off", false)) }
    var preserveSettings by remember { mutableStateOf(miuiPrefs.getBoolean("preserve_settings", true)) }
    var saveLocationInfo by remember { mutableStateOf(miuiPrefs.getBoolean("save_location_info", true)) }
    var shutterSoundEnabled by remember { mutableStateOf(miuiPrefs.getBoolean("shutter_sound", true)) }
    var antiBanding by remember { mutableStateOf(miuiPrefs.getString("anti_banding", "50 Hz") ?: "50 Hz") }
    var pictureQuality by remember { mutableStateOf(miuiPrefs.getString("picture_quality", "High") ?: "High") }
    var videoEncoder by remember { mutableStateOf(miuiPrefs.getString("video_encoder", "H.264 High compatibility") ?: "H.264 High compatibility") }
    val stockModeRailScroll = rememberScrollState()
    var focusedAdjustment by remember { mutableStateOf<String?>(null) }
    var galleryPhotos by remember { mutableStateOf<List<GalleryPhoto>>(emptyList()) }
    var galleryRefreshToken by remember { mutableIntStateOf(0) }
    var selectedPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
    var selectedPhotoUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val deletePhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            selectedPhoto = null
            galleryRefreshToken++
            showGallery = false
            showGallery = true
            Toast.makeText(context, "Photo deleted", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(showGallery, galleryRefreshToken) {
        galleryPhotos = withContext(Dispatchers.IO) {
            val photos = mutableListOf<GalleryPhoto>()
            val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                arrayOf("Luma_%"),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Photo"
                    val uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
                    photos.add(GalleryPhoto(uri, name))
                }
            }
            photos
        }
    }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var videoMode by remember { mutableStateOf(false) }
    var timeLapseMode by remember { mutableStateOf(false) }
    var nightMode by remember { mutableStateOf(false) }
    var nightExtensionActive by remember { mutableStateOf(false) }
    var hdrExtensionActive by remember { mutableStateOf(false) }
    var portraitMode by remember { mutableStateOf(false) }
    var isRecordingVideo by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var hasAudioPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var audioPermissionAsked by remember { mutableStateOf(hasAudioPermission) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPermission = granted
        audioPermissionAsked = true
        Toast.makeText(context, if (granted) "Microphone enabled for video" else "Microphone denied — silent video is available", Toast.LENGTH_SHORT).show()
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var showCaptureFlash by remember { mutableStateOf(false) }
    var captureTimerSeconds by remember { mutableIntStateOf(0) }
    var jpegQuality by remember { mutableIntStateOf(when (pictureQuality) { "Low" -> 80; "Standard" -> 90; "High" -> 95; "Super" -> 100; else -> 95 }) }
    var maximizeQuality by remember { mutableStateOf(true) }
    var aspectRatioWide by remember { mutableStateOf(false) }
    var fullResolutionEnabled by remember { mutableStateOf(false) }
    var standardPhotoModeLabel by remember { mutableStateOf<String?>(null) }
    var fullResolutionModeLabel by remember { mutableStateOf<String?>(null) }
    var hardwareDiagnosticReport by remember { mutableStateOf("Reading camera hardware…") }
    var timerCountdown by remember { mutableIntStateOf(0) }
    val cameraScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(isRecordingVideo) { if (isRecordingVideo) { recordingSeconds = 0; while (isRecordingVideo) { delay(1000); recordingSeconds += 1 } } else recordingSeconds = 0 }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var exposureMin by remember { mutableIntStateOf(0) }
    var exposureMax by remember { mutableIntStateOf(0) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var liveBrightness by remember { mutableFloatStateOf(0f) }
    var liveContrast by remember { mutableFloatStateOf(0f) }
    var liveSaturation by remember { mutableFloatStateOf(0f) }
    var liveWarmth by remember { mutableFloatStateOf(0f) }
    var liveTint by remember { mutableFloatStateOf(0f) }
    var liveDenoise by remember { mutableFloatStateOf(0f) }
    var liveColorNoiseReduction by remember { mutableFloatStateOf(0f) }
    var liveWhites by remember { mutableFloatStateOf(0f) }
    var liveBlacks by remember { mutableFloatStateOf(0f) }
    var liveSharpening by remember { mutableFloatStateOf(0f) }
    var liveClarity by remember { mutableFloatStateOf(0f) }
    var liveTexture by remember { mutableFloatStateOf(0f) }
    var liveHighlights by remember { mutableFloatStateOf(0f) }
    var liveShadows by remember { mutableFloatStateOf(0f) }
    var hdrMode by remember { mutableIntStateOf(0) } // 0=off, 1=HDR, 2=HDR+
    val hdrStrength = when (hdrMode) { 1 -> 0.30f; 2 -> 0.55f; else -> 0f }
    val effectiveHdrStrength = if (hdrExtensionActive) 0f else hdrStrength
    var selectedLiveLook by remember { mutableStateOf("STANDARD") }
    var zoomRatio by remember { mutableStateOf(1f) }
    var minZoomRatio by remember { mutableStateOf(1f) }
    var maxZoomRatio by remember { mutableStateOf(1f) }
    var flashAvailable by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var gridEnabled by remember { mutableStateOf(false) }
    var histogramEnabled by remember { mutableStateOf(false) }
    var liveHistogram by remember { mutableStateOf(List(32) { 0f }) }
    var highlightClipping by remember { mutableFloatStateOf(0f) }
    var zebraEnabled by remember { mutableStateOf(false) }
    var peakingEnabled by remember { mutableStateOf(false) }
    var zebraPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var peakingPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var levelEnabled by remember { mutableStateOf(false) }
    var focusLockEnabled by remember { mutableStateOf(false) }
    var rollDegrees by remember { mutableFloatStateOf(0f) }
    var deviceParallelToGround by remember { mutableStateOf(false) }
    var rawJpegSupported by remember { mutableStateOf(false) }
    var rawCaptureEnabled by remember { mutableStateOf(false) }
    var rawDeveloping by remember { mutableStateOf(false) }
    var cameraRestartToken by remember { mutableIntStateOf(0) }
    var manualSensorSupported by remember { mutableStateOf(false) }
    var manualExposureEnabled by remember { mutableStateOf(false) }
    var isoMin by remember { mutableIntStateOf(100) }
    var isoMax by remember { mutableIntStateOf(3200) }
    var isoValue by remember { mutableIntStateOf(200) }
    var shutterMinNs by remember { mutableLongStateOf(125_000L) }
    var shutterMaxNs by remember { mutableLongStateOf(1_000_000_000L) }
    var shutterValueNs by remember { mutableLongStateOf(8_333_333L) }
    var manualFocusSupported by remember { mutableStateOf(false) }
    var focusDistanceMax by remember { mutableStateOf(0f) }
    var focusDistance by remember { mutableStateOf(0f) }
    var manualFocusEnabled by remember { mutableStateOf(false) }
    var supportedWbModes by remember { mutableStateOf(listOf(CaptureRequest.CONTROL_AWB_MODE_AUTO)) }
    var selectedWbMode by remember { mutableIntStateOf(CaptureRequest.CONTROL_AWB_MODE_AUTO) }

    LaunchedEffect(lensFacing) {
        manualExposureEnabled = false
        manualFocusEnabled = false
        selectedWbMode = CaptureRequest.CONTROL_AWB_MODE_AUTO
        focusDistance = 0f
        exposureIndex = 0
    }

    var cameraModeRestored by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (preserveSettings) {
            when (miuiPrefs.getString("last_camera_mode", "Photo")) {
                "Video" -> { videoMode = true; timeLapseMode = false; nightMode = false; superResolutionMode = false; portraitMode = false }
                "Time-lapse" -> { videoMode = true; timeLapseMode = true; nightMode = false; superResolutionMode = false; portraitMode = false }
                "Night" -> { videoMode = false; timeLapseMode = false; nightMode = true; superResolutionMode = false; portraitMode = false }
                "50MP" -> { videoMode = false; timeLapseMode = false; nightMode = false; superResolutionMode = true; portraitMode = false }
                "Portrait" -> { videoMode = false; timeLapseMode = false; nightMode = false; superResolutionMode = false; portraitMode = true }
                else -> { videoMode = false; timeLapseMode = false; nightMode = false; superResolutionMode = false; portraitMode = false }
            }
        }
        cameraModeRestored = true
    }
    LaunchedEffect(cameraModeRestored, preserveSettings, videoMode, timeLapseMode, nightMode, superResolutionMode, portraitMode) {
        if (!cameraModeRestored) return@LaunchedEffect
        if (preserveSettings) {
            val currentMode = when {
                portraitMode -> "Portrait"
                timeLapseMode -> "Time-lapse"
                videoMode -> "Video"
                nightMode -> "Night"
                superResolutionMode -> "50MP"
                else -> "Photo"
            }
            miuiPrefs.edit().putString("last_camera_mode", currentMode).apply()
        } else {
            miuiPrefs.edit().remove("last_camera_mode").apply()
        }
    }

    LaunchedEffect(superResolutionMode, stockModeRailScroll.maxValue) {
        if (superResolutionMode) stockModeRailScroll.scrollTo(stockModeRailScroll.maxValue)
    }

    val rawDevelopLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !rawDeveloping) {
            rawDeveloping = true
            cameraScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { developDngToJpeg(context, uri, liveDenoise, liveBrightness, liveContrast, liveSaturation, liveWarmth, liveTint, liveSharpening, liveClarity, liveTexture, liveHighlights, liveShadows, liveColorNoiseReduction, liveWhites, liveBlacks, hdrStrength, jpegQuality) }
                }
                rawDeveloping = false
                // The system document picker backgrounds the Activity. Always recreate the
                // CameraX session, including when RAW decoding fails.
                cameraRestartToken++
                result.onSuccess {
                    Toast.makeText(context, "RAW developed: DCIM/Camera", Toast.LENGTH_LONG).show()
                }.onFailure {
                    android.util.Log.e("LumaProCamera", "RAW development failed", it)
                    Toast.makeText(context, "RAW development failed: ${it.message ?: it.javaClass.simpleName}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val importConfigLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { JSONObject(it.readText()) }
                ?: error("Cannot read configuration")
            fun number(key: String, fallback: Float, min: Float, max: Float): Float =
                json.optDouble(key, fallback.toDouble()).toFloat().takeIf { it.isFinite() }?.coerceIn(min, max) ?: fallback
            liveBrightness = number("brightness", 0f, -1f, 1f)
            liveContrast = number("contrast", 0f, -1f, 1f)
            liveSaturation = number("saturation", 0f, -1f, 1f)
            liveWarmth = number("warmth", 0f, -1f, 1f)
            liveTint = number("tint", 0f, -1f, 1f)
            liveDenoise = number("denoise", 0f, 0f, 1f)
            liveColorNoiseReduction = number("colorNoiseReduction", 0f, 0f, 1f)
            liveWhites = number("whites", 0f, -1f, 1f)
            liveBlacks = number("blacks", 0f, -1f, 1f)
            liveSharpening = number("sharpening", 0f, 0f, 1f)
            liveClarity = number("clarity", 0f, 0f, 1f)
            liveTexture = number("texture", 0f, 0f, 1f)
            liveHighlights = number("highlights", liveHighlights, 0f, 1f)
            liveShadows = number("shadows", liveShadows, 0f, 1f)
            hdrMode = json.optInt("hdrMode", hdrMode).coerceIn(0, 2)
            selectedLiveLook = json.optString("name", "IMPORTED").take(32)
            Toast.makeText(context, "Camera configuration imported", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Invalid Luma configuration", Toast.LENGTH_LONG).show()
        }
    }
    val exportConfigLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val json = JSONObject().apply {
                put("format", "luma-camera-config")
                put("version", 1)
                put("name", selectedLiveLook)
                put("brightness", liveBrightness.toDouble())
                put("contrast", liveContrast.toDouble())
                put("saturation", liveSaturation.toDouble())
                put("warmth", liveWarmth.toDouble())
                put("tint", liveTint.toDouble())
                put("denoise", liveDenoise.toDouble())
                put("colorNoiseReduction", liveColorNoiseReduction.toDouble())
                put("whites", liveWhites.toDouble())
                put("blacks", liveBlacks.toDouble())
                put("sharpening", liveSharpening.toDouble())
                put("clarity", liveClarity.toDouble())
                put("texture", liveTexture.toDouble())
                put("highlights", liveHighlights.toDouble())
                put("shadows", liveShadows.toDouble())
                put("hdrMode", hdrMode)
            }
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toString(2).toByteArray(Charsets.UTF_8)) }
                ?: error("Cannot write configuration")
            Toast.makeText(context, "Configuration exported", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Could not export configuration", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(levelEnabled, notifyOrientation) {
        if (!levelEnabled && !notifyOrientation) {
            deviceParallelToGround = false
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values.getOrElse(2) { 0f }
                    val gravityMagnitude = kotlin.math.sqrt(x * x + y * y + z * z)
                    if (gravityMagnitude > 1f) {
                        deviceParallelToGround = kotlin.math.abs(z) / gravityMagnitude >= 0.94f
                    }
                    if (levelEnabled) {
                        val measured = Math.toDegrees(kotlin.math.atan2(x.toDouble(), y.toDouble())).toFloat()
                        rollDegrees = (rollDegrees * 0.82f) + (measured * 0.18f)
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accelerometer != null) {
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        saveLocationInfo = granted
        miuiPrefs.edit().putBoolean("save_location_info", granted).apply()
        Toast.makeText(
            context,
            if (granted) "Location info will be saved with photos" else "Location permission denied; photos will not be geotagged",
            Toast.LENGTH_LONG
        ).show()
    }

    val performCapture: (Int) -> Unit = { timerOverrideSeconds ->
        val capture = imageCapture
        if (!isCapturing && superResolutionMode && !videoMode && !nightMode) {
            isCapturing = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            cameraScope.launch {
                timerCountdown = if (timerOverrideSeconds >= 0) timerOverrideSeconds else captureTimerSeconds
                while (timerCountdown > 0) {
                    delay(1000)
                    timerCountdown -= 1
                }
                val captureLocation = if (saveLocationInfo) getLastKnownCameraLocation(context) else null
                captureRedmi13C50Mp(context, flashEnabled, captureLocation, antiBanding, jpegQuality) { result ->
                    isCapturing = false
                    cameraRestartToken++
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    result.onSuccess {
                        galleryRefreshToken++
                        showCaptureFlash = true
                        cameraScope.launch { delay(110); showCaptureFlash = false }
                        Toast.makeText(context, "50MP photo saved to DCIM/Camera", Toast.LENGTH_LONG).show()
                    }.onFailure { error ->
                        Toast.makeText(context, "50MP capture unavailable: ${error.message ?: "Camera HAL rejected the super-resolution stream"}", Toast.LENGTH_LONG).show()
                        android.util.Log.e("LumaProCamera", "MIUI 50MP super-resolution capture failed", error)
                    }
                }
            }
        } else if (capture != null && !isCapturing) {
            isCapturing = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            cameraScope.launch {
                timerCountdown = if (timerOverrideSeconds >= 0) timerOverrideSeconds else captureTimerSeconds
                while (timerCountdown > 0) {
                    delay(1000)
                    timerCountdown -= 1
                }
                val complete: (Boolean) -> Unit = { success ->
                    isCapturing = false
                    if (success) {
                        galleryRefreshToken++
                        showCaptureFlash = true
                        cameraScope.launch { delay(110); showCaptureFlash = false }
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    Toast.makeText(context,
                        if (success) if (nightMode) "Night photo saved to DCIM/Camera" else "Photo saved to DCIM/Camera"
                        else "Capture failed. Try again.", Toast.LENGTH_SHORT).show()
                }
                val captureLocation = if (saveLocationInfo) getLastKnownCameraLocation(context) else null
                val reverseHorizontal = lensFacing == CameraSelector.LENS_FACING_FRONT && mirrorFrontCamera
                if (nightMode && !videoMode && !nightExtensionActive) {
                    captureNightPhoto(
                        context, capture, ContextCompat.getMainExecutor(context),
                        captureLocation, reverseHorizontal,
                        PhotoProcessingSettings(
                            brightness = liveBrightness, contrast = liveContrast,
                            saturation = liveSaturation, warmth = liveWarmth, tint = liveTint,
                            denoise = liveDenoise, colorNoiseReduction = liveColorNoiseReduction,
                            sharpening = liveSharpening, clarity = liveClarity, texture = liveTexture,
                            highlights = liveHighlights, shadows = liveShadows,
                            whites = liveWhites, blacks = liveBlacks, hdrStrength = effectiveHdrStrength,
                            jpegQuality = jpegQuality
                        ),
                        complete
                    )
                } else capturePhoto(
                    context, capture, ContextCompat.getMainExecutor(context),
                    rawCaptureEnabled && rawJpegSupported,
                    captureLocation, reverseHorizontal,
                    PhotoProcessingSettings(
                        brightness = liveBrightness, contrast = liveContrast,
                        saturation = liveSaturation, warmth = liveWarmth, tint = liveTint,
                        denoise = liveDenoise, colorNoiseReduction = liveColorNoiseReduction,
                        sharpening = liveSharpening, clarity = liveClarity, texture = liveTexture,
                        highlights = liveHighlights, shadows = liveShadows,
                        whites = liveWhites, blacks = liveBlacks, hdrStrength = effectiveHdrStrength,
                        jpegQuality = jpegQuality
                    ),
                    complete
                )
            }
        }
    }
    LaunchedEffect(camera, antiBanding) {
        val activeCamera = camera
        if (activeCamera != null) {
            val mode = when (antiBanding) {
                "Off" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_OFF
                "50 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ
                "60 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_60HZ
                else -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO
            }
            runCatching {
                Camera2CameraControl.from(activeCamera.cameraControl).setCaptureRequestOptions(
                    CaptureRequestOptions.Builder()
                        .setCaptureRequestOption(CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, mode)
                        .build()
                )
            }.onFailure {
                android.util.Log.w("LumaProCamera", "Could not apply anti-banding mode", it)
            }
        }
    }
    SideEffect {
        (context as? MainActivity)?.volumeKeyAction =
            if (!hasPermission || volumeButtonFunction == "Volume") null
            else { keyCode ->
                when (volumeButtonFunction) {
                    "Zoom" -> {
                        val activeCamera = camera
                        if (activeCamera == null) false else {
                            val factor = if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) 1.12f else 0.89f
                            val nextZoom = (zoomRatio * factor).coerceIn(minZoomRatio, maxZoomRatio)
                            activeCamera.cameraControl.setZoomRatio(nextZoom)
                            zoomRatio = nextZoom
                            true
                        }
                    }
                    "Shutter" -> { performCapture(-1); true }
                    else -> { performCapture(2); true }
                }
            }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val stockTopHeight = 82.dp
        val stockBottomHeight = 216.dp
        val stockPreviewHeight = (maxHeight - stockTopHeight - stockBottomHeight).coerceAtLeast(180.dp)
        val stockPreviewBounds = Modifier
            .fillMaxWidth()
            .height(stockPreviewHeight)
            .align(Alignment.TopCenter)
            .offset(y = stockTopHeight)

        if (hasPermission) {
            // MIUI stock-style top toolbar: flash, expandable controls, and HDR.
            Row(
                modifier = Modifier.align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(stockTopHeight)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp).clickable(enabled = flashAvailable) {
                        flashEnabled = !flashEnabled
                        if (videoMode) {
                            camera?.cameraControl?.enableTorch(flashEnabled)
                        } else {
                            imageCapture?.flashMode =
                                if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        }
                    },
                    color = Color.Transparent,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = if (flashEnabled) "Flash on" else "Flash off",
                            tint = if (flashAvailable) Color.White else Color(0xFF777777),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    modifier = Modifier.size(width = 38.dp, height = 27.dp)
                        .clickable { showQuickControls = true },
                    color = Color(0xFF292929),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("⌄", color = Color.White, fontSize = 25.sp, lineHeight = 25.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    modifier = Modifier.size(width = 48.dp, height = 36.dp)
                        .clickable(enabled = !isCapturing && !isRecordingVideo) {
                            hdrMode = when (hdrMode) { 0 -> 1; 1 -> 2; else -> 0 }
                        },
                    color = if (hdrMode == 0) Color.Transparent else Color(0xFF3A3320),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            if (hdrMode == 2) "HDR+" else "HDR",
                            color = if (hdrMode == 0) Color.White else Color(0xFFFFD54F),
                            fontSize = 12.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }
                }
            }
            CameraPreview(
                modifier = stockPreviewBounds,
                lensFacing = lensFacing,
                videoMode = videoMode,
                nightMode = nightMode,
                hdrRequested = hdrMode != 0,
                onHdrExtensionAvailabilityChanged = { available ->
                    hdrExtensionActive = available
                    if (hdrMode != 0 && available) {
                        Toast.makeText(context, "OEM HDR enabled", Toast.LENGTH_SHORT).show()
                    }
                },
                onNightExtensionAvailabilityChanged = { available ->
                    nightExtensionActive = available
                    if (nightMode && available) {
                        Toast.makeText(context, "OEM Night mode enabled", Toast.LENGTH_SHORT).show()
                    }
                },
                portraitMode = portraitMode,
                onPortraitExtensionAvailabilityChanged = { available ->
                    if (portraitMode && !available) {
                        portraitMode = false
                        if (preserveSettings) miuiPrefs.edit().putString("last_camera_mode", "Photo").apply()
                        Toast.makeText(context, "Portrait is unavailable: this camera does not expose OEM Bokeh support", Toast.LENGTH_LONG).show()
                    } else if (portraitMode && available) {
                        Toast.makeText(context, "OEM Portrait/Bokeh enabled", Toast.LENGTH_SHORT).show()
                    }
                },
                cameraRestartToken = cameraRestartToken,
                liveBrightness = liveBrightness,
                liveContrast = liveContrast,
                liveSaturation = liveSaturation,
                liveWarmth = liveWarmth,
                liveTint = liveTint,
                liveDenoise = liveDenoise,
                liveColorNoiseReduction = liveColorNoiseReduction,
                liveWhites = liveWhites,
                liveBlacks = liveBlacks,
                liveSharpening = liveSharpening,
                liveClarity = liveClarity,
                liveTexture = liveTexture,
                liveHighlights = liveHighlights,
                liveShadows = liveShadows,
                hdrStrength = effectiveHdrStrength,
                liveProcessingEnabled = (kotlin.math.abs(liveBrightness) > 0.001f || kotlin.math.abs(liveContrast) > 0.001f || kotlin.math.abs(liveSaturation) > 0.001f || kotlin.math.abs(liveWarmth) > 0.001f || kotlin.math.abs(liveTint) > 0.001f || liveDenoise > 0.001f || liveColorNoiseReduction > 0.001f || kotlin.math.abs(liveWhites) > 0.001f || kotlin.math.abs(liveBlacks) > 0.001f || liveSharpening > 0.001f || liveClarity > 0.001f || liveTexture > 0.001f || liveHighlights > 0.001f || liveShadows > 0.001f || effectiveHdrStrength > 0.001f),
                jpegQuality = jpegQuality,
                antiBanding = antiBanding,
                autoFrameRate = autoFrameRate,
                manualExposureEnabled = manualExposureEnabled,
                manualIso = isoValue,
                manualShutterNs = shutterValueNs,
                manualFocusEnabled = manualFocusEnabled,
                manualFocusDistance = focusDistance,
                selectedWbMode = selectedWbMode,
                videoEncoder = videoEncoder,
                maximizeQuality = maximizeQuality,
                rawCaptureEnabled = rawCaptureEnabled,
                aspectRatioWide = aspectRatioWide,
                fullResolutionEnabled = fullResolutionEnabled,
                analysisEnabled = histogramEnabled || zebraEnabled || peakingEnabled,
                onAnalysis = { bins, clipping, zebras, peaks -> liveHistogram = bins; highlightClipping = clipping; zebraPoints = zebras; peakingPoints = peaks },
                onHardwareInfoChanged = { report -> hardwareDiagnosticReport = report },
                onPhotoModesChanged = { standardLabel, fullLabel ->
                    standardPhotoModeLabel = standardLabel
                    fullResolutionModeLabel = fullLabel
                    if (fullLabel == null) fullResolutionEnabled = false
                },
                onCameraReady = { readyCamera, readyCapture, readyVideoCapture ->
                    camera = readyCamera
                    imageCapture = readyCapture
                    videoCapture = readyVideoCapture
                    manualSensorSupported = false
                    manualFocusSupported = false
                    if (readyCamera != null) {
                        flashAvailable = readyCamera.cameraInfo.hasFlashUnit()
                        flashEnabled = false
                        readyCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
                        runCatching { readyCamera.cameraControl.enableTorch(false) }
                        val range = readyCamera.cameraInfo.exposureState.exposureCompensationRange
                        exposureMin = range.lower
                        exposureMax = range.upper
                        exposureIndex = exposureIndex.coerceIn(range.lower, range.upper)
                        zoomRatio = 1f
                        val zoomState = readyCamera.cameraInfo.zoomState.value
                        minZoomRatio = zoomState?.minZoomRatio ?: 1f
                        maxZoomRatio = zoomState?.maxZoomRatio ?: 1f
                        runCatching {
                            val info = Camera2CameraInfo.from(readyCamera.cameraInfo)
                            val minFocus = info.getCameraCharacteristic(
                                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                            ) ?: 0f
                            focusDistanceMax = minFocus
                            manualFocusSupported = minFocus > 0f
                            if (!manualFocusEnabled) focusDistance = 0f
                            val afModes = info.getCameraCharacteristic(
                                CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES
                            )
                            manualFocusSupported = manualFocusSupported &&
                                afModes?.contains(CaptureRequest.CONTROL_AF_MODE_OFF) == true
                            val awbModes = info.getCameraCharacteristic(
                                CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES
                            )
                            supportedWbModes = awbModes?.toList()
                                ?: listOf(CaptureRequest.CONTROL_AWB_MODE_AUTO)
                            if (!supportedWbModes.contains(CaptureRequest.CONTROL_AWB_MODE_AUTO)) {
                                supportedWbModes = listOf(CaptureRequest.CONTROL_AWB_MODE_AUTO) + supportedWbModes
                            }
                            val capabilities = info.getCameraCharacteristic(
                                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
                            )
                            manualSensorSupported = capabilities?.contains(
                                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
                            ) == true
                            val isoRange = info.getCameraCharacteristic(
                                CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
                            )
                            val shutterRange = info.getCameraCharacteristic(
                                CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
                            )
                            if (isoRange != null && shutterRange != null && manualSensorSupported) {
                                isoMin = isoRange.lower
                                isoMax = isoRange.upper
                                if (!manualExposureEnabled) {
                                    isoValue = 200.coerceIn(isoMin, isoMax)
                                    shutterValueNs = 8_333_333L.coerceIn(shutterRange.lower, shutterRange.upper)
                                }
                                shutterMinNs = shutterRange.lower
                                shutterMaxNs = shutterRange.upper
                            } else {
                                manualSensorSupported = false
                            }
                        }.onFailure { manualSensorSupported = false }
                        if (!manualSensorSupported && manualExposureEnabled) manualExposureEnabled = false
                        if (!manualFocusSupported && manualFocusEnabled) manualFocusEnabled = false
                        if (manualExposureEnabled && manualSensorSupported) {
                            setManualExposure(readyCamera, true, isoValue, shutterValueNs)
                        } else {
                            setStockAutoCameraDefaults(readyCamera, range.lower, range.upper)
                            readyCamera.cameraControl.setExposureCompensationIndex(
                                exposureIndex.coerceIn(range.lower, range.upper)
                            )
                        }
                        if (manualFocusEnabled && manualFocusSupported) {
                            setManualFocus(readyCamera, focusDistance)
                        } else {
                            setAutoFocus(readyCamera)
                        }
                        setWhiteBalance(readyCamera, selectedWbMode)
                    }
                },
                onRawCapabilityChanged = { supported ->
                    rawJpegSupported = supported
                    // Keep normal PHOTO capture on the fast JPEG path.
                    // RAW + JPEG remains an explicit opt-in in Pro settings.
                    if (!supported) rawCaptureEnabled = false
                },
                onTapFocus = {
                    if (tapToTakePhoto && !videoMode) performCapture(-1)
                    if (manualFocusEnabled) {
                        manualFocusEnabled = false
                        focusDistance = 0f
                        setAutoFocus(camera)
                    }
                }
            )
            if (gridEnabled) RuleOfThirdsGrid(stockPreviewBounds)
            if (histogramEnabled) LiveHistogramOverlay(
                liveHistogram,
                highlightClipping,
                Modifier.size(156.dp, 104.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-12).dp, y = stockTopHeight + stockPreviewHeight - 116.dp)
            )
            if (zebraEnabled) AnalysisPointOverlay(zebraPoints, Color(0xFFFFD740), stockPreviewBounds)
            if (peakingEnabled) AnalysisPointOverlay(peakingPoints, Color(0xFF00E676), stockPreviewBounds)
            if (levelEnabled) {
                Canvas(
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = stockTopHeight + (stockPreviewHeight - 36.dp) / 2).size(width = 150.dp, height = 36.dp)
                ) {
                    rotate(-rollDegrees, pivot = center) {
                        val lineY = center.y
                        drawLine(Color.White.copy(alpha = 0.9f), Offset(0f, lineY), Offset(size.width, lineY), 3.dp.toPx())
                        drawCircle(Color.White, radius = 5.dp.toPx(), center = center)
                        drawCircle(Color.Black, radius = 2.dp.toPx(), center = center)
                    }
                }
            }
            if (notifyOrientation && deviceParallelToGround) {
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .offset(y = stockTopHeight + 14.dp),
                    color = Color(0xCC222222),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        "DEVICE PARALLEL TO GROUND",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            if (showCaptureFlash) {
                Box(modifier = stockPreviewBounds.background(Color.White.copy(alpha = 0.72f)))
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Camera permission is required.", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow camera")
                }
            }
        }

        // Focused single-control adjustment: show only the selected slider over the live viewfinder.
        val focusedKey = focusedAdjustment
        if (hasPermission && focusedKey != null) {
            val focusLabel = when (focusedKey) {
                "brightness" -> "Brightness"
                "contrast" -> "Contrast"
                "saturation" -> "Saturation"
                "denoise" -> "Denoise"
                "colorNoiseReduction" -> "Color Noise Reduction"
                "clarity" -> "Clarity"
                "texture" -> "Texture"
                "whites" -> "Whites"
                "blacks" -> "Blacks"
                else -> "Adjustment"
            }
            val focusValue = when (focusedKey) {
                "brightness" -> liveBrightness
                "contrast" -> liveContrast
                "saturation" -> liveSaturation
                "denoise" -> liveDenoise
                "colorNoiseReduction" -> liveColorNoiseReduction
                "clarity" -> liveClarity
                "texture" -> liveTexture
                "whites" -> liveWhites
                else -> liveBlacks
            }
            val signedAdjustment = focusedKey in setOf(
                "brightness", "contrast", "saturation", "whites", "blacks"
            )
            val focusRange = if (signedAdjustment) -1f..1f else 0f..1f

            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = stockBottomHeight + 10.dp
                    )
                    .zIndex(1f)
                    .background(Color(0xE9161920), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            focusLabel.uppercase(Locale.US),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            if (signedAdjustment) String.format(Locale.US, "%+.0f%%", focusValue * 100f)
                            else "${(focusValue * 100f).roundToInt()}%",
                            color = Color(0xFFFFD54F),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    QuickCameraChip("CONTROLS", true) {
                        focusedAdjustment = null
                        showAdjustments = true
                    }
                    Spacer(Modifier.width(7.dp))
                    QuickCameraChip("DONE", true) {
                        focusedAdjustment = null
                    }
                }
                Slider(
                    value = focusValue.coerceIn(focusRange.start, focusRange.endInclusive),
                    onValueChange = { next ->
                        when (focusedKey) {
                            "brightness" -> liveBrightness = next
                            "contrast" -> liveContrast = next
                            "saturation" -> liveSaturation = next
                            "denoise" -> liveDenoise = next
                            "colorNoiseReduction" -> liveColorNoiseReduction = next
                            "clarity" -> liveClarity = next
                            "texture" -> liveTexture = next
                            "whites" -> liveWhites = next
                            "blacks" -> liveBlacks = next
                        }
                    },
                    valueRange = focusRange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFFD54F),
                        activeTrackColor = Color(0xFFFFD54F),
                        inactiveTrackColor = Color(0xFF555D68)
                    )
                )
            }
        }

            Row(
                modifier = Modifier.align(Alignment.TopCenter)
                    .offset(y = stockTopHeight + stockPreviewHeight - 49.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(1f, 2f).filter { it == 1f || (!superResolutionMode && maxZoomRatio >= 1.95f) }
                    .forEach { preset ->
                        val selected = kotlin.math.abs(zoomRatio - preset) < 0.14f
                        Surface(
                            modifier = Modifier.size(42.dp).clickable {
                                val target = preset.coerceIn(minZoomRatio, maxZoomRatio)
                                camera?.cameraControl?.setZoomRatio(target)
                                zoomRatio = target
                            },
                            color = if (selected) Color(0xFFFFD54F) else Color(0x44000000),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp, if (selected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.48f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${preset.toInt()}X",
                                    color = if (selected) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                )
                            }
                        }
                    }
            }
            Surface(
                modifier = Modifier.align(Alignment.TopEnd)
                    .offset(x = (-25).dp, y = stockTopHeight + stockPreviewHeight - 49.dp)
                    .size(34.dp)
                    .clickable {
                        showAdjustments = false
                        focusedAdjustment = focusedAdjustment ?: "brightness"
                    },
                color = Color(0x44000000),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(20.dp)) {
                        val radius = size.minDimension * 0.22f
                        val line = androidx.compose.ui.graphics.drawscope.Stroke(size.minDimension * 0.075f)
                        drawCircle(Color.White, radius, Offset(size.width * 0.50f, size.height * 0.34f), style = line)
                        drawCircle(Color.White, radius, Offset(size.width * 0.35f, size.height * 0.63f), style = line)
                        drawCircle(Color.White, radius, Offset(size.width * 0.65f, size.height * 0.63f), style = line)
                    }
                }
            }

            if (isRecordingVideo) {
                Text(
                    "● REC • " + recordingSeconds + "s",
                    color = Color(0xFFFF5252),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = stockBottomHeight - 180.dp)
                )
            }

        if (showQuickControls) {
            // Keep the expanded quick-controls scrim confined to the top toolbar area;
            // it must never cover the mode rail, gallery thumbnail, or shutter button.
            Box(
                modifier = Modifier.align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(stockTopHeight + 125.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.12f))
                        .clickable { showQuickControls = false }
                )
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = stockTopHeight)
                        .background(
                            Color(0xD9161616),
                            RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickCameraChip(if (flashEnabled) "FLASH ON" else "FLASH OFF", flashAvailable, flashEnabled) {
                            flashEnabled = !flashEnabled
                            if (videoMode) {
                                camera?.cameraControl?.enableTorch(flashEnabled)
                            } else {
                                imageCapture?.flashMode = if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                            }
                        }
                        QuickCameraChip(
                            when (hdrMode) { 0 -> "HDR OFF"; 1 -> "HDR"; else -> "HDR+" },
                            !isRecordingVideo && !isCapturing, hdrMode != 0
                        ) {
                            hdrMode = when (hdrMode) { 0 -> 1; 1 -> 2; else -> 0 }
                        }
                        QuickCameraChip(if (gridEnabled) "GRID ON" else "GRID", true, gridEnabled) {
                            gridEnabled = !gridEnabled
                        }
                        QuickCameraChip("TUNE", true, focusedAdjustment != null || showAdjustments) {
                            showQuickControls = false
                            showAdjustments = false
                            focusedAdjustment = focusedAdjustment ?: "brightness"
                        }
                        QuickCameraChip("SETTINGS", !isRecordingVideo) {
                            showQuickControls = false
                            showSettings = true
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickCameraChip(if (aspectRatioWide) "16:9" else "4:3", !isCapturing && !isRecordingVideo) {
                            if (!isCapturing) aspectRatioWide = !aspectRatioWide
                        }
                        QuickCameraChip(
                            if (captureTimerSeconds == 0) "TIMER OFF" else "TIMER ${captureTimerSeconds}s",
                            !isCapturing && !isRecordingVideo
                        ) {
                            captureTimerSeconds = when (captureTimerSeconds) { 0 -> 3; 3 -> 5; 5 -> 10; else -> 0 }
                        }
                        QuickCameraChip(if (videoMode) "VIDEO" else "PHOTO", !isRecordingVideo, true) {
                            videoMode = !videoMode
                            timeLapseMode = false
                            portraitMode = false
                            nightMode = false
                            superResolutionMode = false
                        }
                        QuickCameraChip("PRO", !isRecordingVideo) {
                            showQuickControls = false
                            showProControls = true
                        }
                        QuickCameraChip("GALLERY", true) {
                            showQuickControls = false
                            showGallery = true
                        }
                    }
                }
            }
        }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(stockBottomHeight)
                    .background(Color.Black)
                    // Render the camera dock last and above the preview/expanded controls.
                    .zIndex(20f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .height(58.dp)
                        .horizontalScroll(stockModeRailScroll)
                        .padding(horizontal = 17.dp),
                    horizontalArrangement = Arrangement.spacedBy(29.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Time-lapse", "Video", "Photo", "Portrait", "Night", "50MP").forEach { mode ->
                        val selected = when (mode) {
                            "Night" -> nightMode && !videoMode
                            "Photo" -> !videoMode && !nightMode && !superResolutionMode && !portraitMode
                            "Portrait" -> portraitMode
                            "Video" -> videoMode
                            "50MP" -> superResolutionMode
                            "Time-lapse" -> timeLapseMode
                            else -> false
                        }
                        Column(
                            modifier = Modifier.clickable(
                                enabled = !isRecordingVideo &&
                                    (mode !in setOf("50MP", "Night", "Portrait") ||
                                        lensFacing == CameraSelector.LENS_FACING_BACK)
                            ) {
                                when (mode) {
                                    "Night" -> {
                                        videoMode = false
                                        timeLapseMode = false
                                        portraitMode = false
                                        superResolutionMode = false
                                        nightMode = !nightMode
                                    }
                                    "Photo" -> {
                                        videoMode = false
                                        timeLapseMode = false
                                        portraitMode = false
                                        nightMode = false
                                        superResolutionMode = false
                                    }
                                    "Video" -> {
                                        videoMode = true
                                        timeLapseMode = false
                                        portraitMode = false
                                        nightMode = false
                                        superResolutionMode = false
                                    }
                                    "Time-lapse" -> {
                                        videoMode = true
                                        timeLapseMode = true
                                        portraitMode = false
                                        nightMode = false
                                        superResolutionMode = false
                                    }
                                    "50MP" -> {
                                        videoMode = false
                                        timeLapseMode = false
                                        portraitMode = false
                                        nightMode = false
                                        superResolutionMode = !superResolutionMode
                                        if (superResolutionMode) fullResolutionEnabled = false
                                    }
                                    "Portrait" -> {
                                        videoMode = false
                                        timeLapseMode = false
                                        nightMode = false
                                        superResolutionMode = false
                                        portraitMode = !portraitMode
                                    }
                                }
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                mode,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold
                                    else androidx.compose.ui.text.font.FontWeight.Normal
                            )
                            Spacer(Modifier.height(5.dp))
                            if (selected) {
                                Box(Modifier.size(6.dp).background(Color(0xFFFFC928), CircleShape))
                            } else {
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Box(modifier = Modifier.fillMaxWidth().height(82.dp)) {
                    Surface(
                        modifier = Modifier.align(Alignment.CenterStart)
                            .padding(start = 24.dp)
                            .size(36.dp)
                            .clickable { showGallery = true },
                        color = Color(0xFF222222),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val latest = galleryPhotos.firstOrNull()
                            if (latest != null) {
                                AsyncImage(
                                    model = latest.uri,
                                    contentDescription = "Latest photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Filled.PhotoLibrary,
                                    contentDescription = "Open gallery",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Button(
                        modifier = Modifier.align(Alignment.Center).size(70.dp),
                        enabled = if (videoMode) videoCapture != null
                            else imageCapture != null && !isCapturing && !isRecordingVideo,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecordingVideo) Color(0xFFE53935) else Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.Gray
                        ),
                        onClick = {
                            if (!videoMode) performCapture(-1)
                            else if (isRecordingVideo) {
                                activeRecording?.stop()
                                activeRecording = null
                            } else {
                                val useCase = videoCapture ?: return@Button
                                val name = "Luma_Video_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
                                val values = ContentValues().apply {
                                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Luma Pro Camera")
                                    }
                                }
                                val output = MediaStoreOutputOptions.Builder(
                                    context.contentResolver,
                                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                                ).setContentValues(values).build()
                                if (!timeLapseMode && !hasAudioPermission && !audioPermissionAsked) {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else runCatching {
                                    val recordingAsTimeLapse = timeLapseMode
                                    val pending = useCase.output.prepareRecording(context, output)
                                    val configured = if (hasAudioPermission && !recordingAsTimeLapse) pending.withAudioEnabled() else pending
                                    activeRecording = configured.start(ContextCompat.getMainExecutor(context)) { event ->
                                        when (event) {
                                            is VideoRecordEvent.Start -> isRecordingVideo = true
                                            is VideoRecordEvent.Finalize -> {
                                                isRecordingVideo = false
                                                activeRecording = null
                                                if (event.hasError()) {
                                                    Toast.makeText(context, "Video recording failed", Toast.LENGTH_SHORT).show()
                                                } else if (recordingAsTimeLapse && event.outputResults.outputUri != Uri.EMPTY) {
                                                    Toast.makeText(context, "Creating 8× time-lapse video…", Toast.LENGTH_SHORT).show()
                                                    Thread({
                                                        val result = createAcceleratedTimeLapse(
                                                            context,
                                                            event.outputResults.outputUri,
                                                            speedMultiplier = 8
                                                        )
                                                        ContextCompat.getMainExecutor(context).execute {
                                                            result.onSuccess {
                                                                Toast.makeText(context, "Time-lapse saved to Movies/Luma Pro Camera", Toast.LENGTH_LONG).show()
                                                            }.onFailure { error ->
                                                                android.util.Log.e("LumaProCamera", "Time-lapse processing failed", error)
                                                                Toast.makeText(context, "Time-lapse processing failed: ${error.message ?: error.javaClass.simpleName}", Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    }, "LumaTimeLapse").start()
                                                } else {
                                                    Toast.makeText(context, "Video saved to Movies/Luma Pro Camera", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                }.onFailure { error ->
                                    isRecordingVideo = false
                                    Toast.makeText(
                                        context,
                                        "Video start failed: " + (error.localizedMessage ?: error.javaClass.simpleName),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    android.util.Log.e("LumaProCamera", "Unable to start video recording", error)
                                }
                            }
                        }
                    ) {
                        Text(
                            if (videoMode) {
                                if (isRecordingVideo) "■" else "●"
                            } else if (timerCountdown > 0) {
                                timerCountdown.toString()
                            } else if (isCapturing) {
                                "…"
                            } else {
                                "●"
                            },
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Surface(
                        modifier = Modifier.align(Alignment.CenterEnd)
                            .padding(end = 24.dp)
                            .size(48.dp)
                            .clickable(enabled = !isRecordingVideo) {
                                if (!isRecordingVideo) {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                                        CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                                    portraitMode = false
                                }
                            },
                        color = Color(0xFF222222),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("↻", color = Color.White, fontSize = 25.sp)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))
            }

        if (showAdjustments) {
            Dialog(onDismissRequest = { showAdjustments = false }) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 700.dp)
                        .background(Color(0xFF171717), RoundedCornerShape(22.dp))
                        .padding(18.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("IMAGE CONTROLS", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        QuickCameraChip("DONE", true) { showAdjustments = false }
                    }
                    Text(
                        "Choose a control. Its slider opens by itself over the live viewfinder.",
                        color = Color(0xFFB8BEC8),
                        style = MaterialTheme.typography.bodySmall
                    )
                    AdjustmentSettingRow(
                        "Brightness", "Tune while watching the live preview",
                        String.format(Locale.US, "%+.0f%%", liveBrightness * 100f)
                    ) { focusedAdjustment = "brightness"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Contrast", "Tune while watching the live preview",
                        String.format(Locale.US, "%+.0f%%", liveContrast * 100f)
                    ) { focusedAdjustment = "contrast"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Saturation", "Tune while watching the live preview",
                        String.format(Locale.US, "%+.0f%%", liveSaturation * 100f)
                    ) { focusedAdjustment = "saturation"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Denoise", "Tune while watching the live preview",
                        "${(liveDenoise * 100f).roundToInt()}%"
                    ) { focusedAdjustment = "denoise"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Color Noise Reduction", "Tune while watching the live preview",
                        "${(liveColorNoiseReduction * 100f).roundToInt()}%"
                    ) { focusedAdjustment = "colorNoiseReduction"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Clarity", "Tune while watching the live preview",
                        "${(liveClarity * 100f).roundToInt()}%"
                    ) { focusedAdjustment = "clarity"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Texture", "Tune while watching the live preview",
                        "${(liveTexture * 100f).roundToInt()}%"
                    ) { focusedAdjustment = "texture"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Whites", "Tune while watching the live preview",
                        String.format(Locale.US, "%+.0f%%", liveWhites * 100f)
                    ) { focusedAdjustment = "whites"; showAdjustments = false }
                    AdjustmentSettingRow(
                        "Blacks", "Tune while watching the live preview",
                        String.format(Locale.US, "%+.0f%%", liveBlacks * 100f)
                    ) { focusedAdjustment = "blacks"; showAdjustments = false }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("HDR", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text("Single-frame tone mapping", color = Color(0xFFB8BEC8), style = MaterialTheme.typography.labelSmall)
                        }
                        QuickCameraChip(if (hdrMode == 0) "OFF" else "ON", true, hdrMode != 0) { hdrMode = if (hdrMode == 0) 1 else 0 }
                    }
                }
            }
        }
        if (!hasPermission) {
            Column(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.96f)).padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("LUMA CAMERA", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Text("Camera access is needed to show the viewfinder and take photos or videos.", color = Color.LightGray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("ALLOW CAMERA") }
            }
        }
        if (showProControls) {
            val safeIsoMin = isoMin.coerceAtLeast(1)
            val safeIsoMax = isoMax.coerceAtLeast(safeIsoMin + 1)
            val safeShutterMin = shutterMinNs.coerceAtLeast(1L)
            val safeShutterMax = shutterMaxNs.coerceAtLeast(safeShutterMin + 1L)
            val shutterDenominator = (1_000_000_000L / shutterValueNs.coerceAtLeast(1L)).coerceAtLeast(1L)
            val shutterLabel = if (shutterValueNs >= 1_000_000_000L) {
                String.format(Locale.US, "%.2fs", shutterValueNs / 1_000_000_000f)
            } else {
                "1/" + shutterDenominator + "s"
            }
            Dialog(onDismissRequest = { showProControls = false }) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 720.dp)
                        .background(Color(0xFF171717), RoundedCornerShape(20.dp))
                        .padding(18.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("PRO CONTROLS", color = Color.White, style = MaterialTheme.typography.titleLarge)
                            Text("Camera2 controls supported by this lens", color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall)
                        }
                        QuickCameraChip("DONE", true) { showProControls = false }
                    }

                    Text("EXPOSURE COMPENSATION", color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("EV index: $exposureIndex", color = Color.White, modifier = Modifier.weight(1f))
                        QuickCameraChip("RESET", true) {
                            exposureIndex = 0.coerceIn(exposureMin, exposureMax)
                            camera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
                        }
                    }
                    Slider(
                        value = exposureIndex.toFloat().coerceIn(exposureMin.toFloat(), exposureMax.toFloat()),
                        onValueChange = {
                            exposureIndex = it.roundToInt().coerceIn(exposureMin, exposureMax)
                            camera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
                        },
                        valueRange = exposureMin.toFloat()..exposureMax.coerceAtLeast(exposureMin + 1).toFloat(),
                        enabled = camera != null && !manualExposureEnabled && exposureMax > exposureMin && !isRecordingVideo
                    )

                    Divider(color = Color(0xFF3A3A3A))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("MANUAL ISO / SHUTTER", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (manualSensorSupported) "ISO $isoValue • $shutterLabel"
                                else "Manual sensor capture is not advertised by this camera",
                                color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = manualExposureEnabled,
                            enabled = manualSensorSupported && !isCapturing && !isRecordingVideo,
                            onCheckedChange = { enabled ->
                                manualExposureEnabled = enabled
                                if (enabled) {
                                    setManualExposure(camera, true, isoValue, shutterValueNs)
                                } else {
                                    setManualExposure(camera, false, isoValue, shutterValueNs)
                                    camera?.let { setStockAutoCameraDefaults(it, exposureMin, exposureMax) }
                                }
                            }
                        )
                    }
                    Text("ISO $isoValue", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = isoValue.coerceIn(safeIsoMin, safeIsoMax).toFloat(),
                        onValueChange = {
                            isoValue = it.roundToInt().coerceIn(safeIsoMin, safeIsoMax)
                            if (manualExposureEnabled) setManualExposure(camera, true, isoValue, shutterValueNs)
                        },
                        valueRange = safeIsoMin.toFloat()..safeIsoMax.toFloat(),
                        enabled = manualSensorSupported && manualExposureEnabled && !isRecordingVideo,
                        onValueChangeFinished = { cameraRestartToken++ }
                    )
                    Text("Shutter $shutterLabel", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = shutterToFraction(shutterValueNs, safeShutterMin, safeShutterMax),
                        onValueChange = {
                            shutterValueNs = fractionToShutter(it, safeShutterMin, safeShutterMax)
                            if (manualExposureEnabled) setManualExposure(camera, true, isoValue, shutterValueNs)
                        },
                        valueRange = 0f..1f,
                        enabled = manualSensorSupported && manualExposureEnabled && !isRecordingVideo,
                        onValueChangeFinished = { cameraRestartToken++ }
                    )

                    Divider(color = Color(0xFF3A3A3A))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("MANUAL FOCUS", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (manualFocusSupported) String.format(Locale.US, "%.2f diopters", focusDistance)
                                else "Manual focus is not supported by this lens",
                                color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = manualFocusEnabled,
                            enabled = manualFocusSupported && !isCapturing && !isRecordingVideo,
                            onCheckedChange = { enabled ->
                                manualFocusEnabled = enabled
                                if (enabled) setManualFocus(camera, focusDistance) else setAutoFocus(camera)
                            }
                        )
                    }
                    Slider(
                        value = focusDistance.coerceIn(0f, focusDistanceMax.coerceAtLeast(0.01f)),
                        onValueChange = {
                            focusDistance = it
                            if (manualFocusEnabled) setManualFocus(camera, focusDistance)
                        },
                        valueRange = 0f..focusDistanceMax.coerceAtLeast(0.01f),
                        enabled = manualFocusSupported && manualFocusEnabled && !isRecordingVideo,
                        onValueChangeFinished = { cameraRestartToken++ }
                    )

                    Divider(color = Color(0xFF3A3A3A))
                    Text("WHITE BALANCE", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        supportedWbModes.distinct().forEach { mode ->
                            QuickCameraChip(
                                whiteBalanceName(mode), !isRecordingVideo, selectedWbMode == mode
                            ) {
                                selectedWbMode = mode
                                setWhiteBalance(camera, mode)
                                cameraRestartToken++
                            }
                        }
                    }

                    Divider(color = Color(0xFF3A3A3A))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("RAW + JPEG", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (rawJpegSupported) "Save DNG and camera JPEG together"
                                else "RAW+JPEG is not supported by the active camera",
                                color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = rawCaptureEnabled,
                            enabled = rawJpegSupported && !isCapturing && !isRecordingVideo,
                            onCheckedChange = {
                                rawCaptureEnabled = it
                                cameraRestartToken++
                            }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("HIGHER RESOLUTION", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text(
                                fullResolutionModeLabel ?: "No higher-resolution JPEG stream reported",
                                color = Color(0xFFADB5C2), style = MaterialTheme.typography.labelSmall
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = fullResolutionEnabled,
                            enabled = fullResolutionModeLabel != null && !isCapturing && !isRecordingVideo,
                            onCheckedChange = {
                                fullResolutionEnabled = it
                                cameraRestartToken++
                            }
                        )
                    }

                    Divider(color = Color(0xFF3A3A3A))
                    Text("CAMERA HARDWARE REPORT", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(
                        hardwareDiagnosticReport,
                        color = Color(0xFFADB5C2),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        if (showSettings) {
            Dialog(onDismissRequest = { showSettings = false }) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp)
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹", color = Color(0xFF202124), fontSize = 34.sp,
                            modifier = Modifier.clickable { showSettings = false }.padding(end = 20.dp))
                        Text("Camera settings", color = Color(0xFF202124), fontSize = 25.sp)
                    }
                    Spacer(Modifier.height(30.dp))
                    MiuiSettingsSection("CAMERA")
                    MiuiSettingsValueRow(
                        "Smart suggestions", "Unavailable", onClick = {},
                        subtitle = "Scene-aware suggestions are not implemented in this standalone camera app",
                        enabled = false
                    )
                    MiuiSettingsToggleRow("Notify about orientation",
                        "Get a directional prompt when your device is parallel to the ground",
                        notifyOrientation) {
                        notifyOrientation = it
                        miuiPrefs.edit().putBoolean("notify_orientation", it).apply()
                    }
                    MiuiSettingsValueRow("Picture quality", pictureQuality, onClick = { settingsChooser = "quality" })
                    MiuiSettingsToggleRow("Mirror front camera", null, mirrorFrontCamera) {
                        mirrorFrontCamera = it
                        miuiPrefs.edit().putBoolean("mirror_front_camera", it).apply()
                    }
                    MiuiSettingsToggleRow("Tap to take a photo", "Tap the preview screen to take a photo",
                        tapToTakePhoto) {
                        tapToTakePhoto = it
                        miuiPrefs.edit().putBoolean("tap_to_take_photo", it).apply()
                    }
                    Spacer(Modifier.height(20.dp))
                    MiuiSettingsSection("VIDEO")
                    MiuiSettingsToggleRow("Auto frame rate",
                        "Reduce frame rate for videos in low light or high temperature environments automatically",
                        autoFrameRate) {
                        autoFrameRate = it
                        miuiPrefs.edit().putBoolean("auto_frame_rate", it).apply()
                    }
                    MiuiSettingsValueRow("Video encoder", videoEncoder, onClick = { settingsChooser = "encoder" })
                    Spacer(Modifier.height(22.dp))
                    Divider(color = Color(0xFFE8E8E8), thickness = 1.dp)
                    Spacer(Modifier.height(22.dp))
                    MiuiSettingsSection("GENERAL SETTINGS")
                    MiuiSettingsValueRow("Volume buttons function", volumeButtonFunction,
                        onClick = { settingsChooser = "volume" })
                    MiuiSettingsToggleRow(
                        "Shoot with screen off",
                        "Not supported while the standalone camera preview is active",
                        shootWithScreenOff,
                        enabled = false
                    ) { }
                    MiuiSettingsValueRow("Preserve settings",
                        if (preserveSettings) "On" else "Off", onClick = { settingsChooser = "preserve" },
                        subtitle = "Preserve the previously used mode rather than automatically reset to default preferences")
                    MiuiSettingsValueRow(
                        "Custom shutter sound", "Unavailable", onClick = {},
                        subtitle = "Xiaomi's custom shutter sound profiles are not exposed to this app",
                        enabled = false
                    )
                    MiuiSettingsToggleRow("Save location info", null, saveLocationInfo) {
                        if (!it) {
                            saveLocationInfo = false
                            miuiPrefs.edit().putBoolean("save_location_info", false).apply()
                        } else {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                saveLocationInfo = true
                                miuiPrefs.edit().putBoolean("save_location_info", true).apply()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            }
                        }
                    }
                    MiuiSettingsToggleRow(
                        "Shutter sound", "Controlled by Android / device camera policy",
                        shutterSoundEnabled, enabled = false
                    ) { }
                    MiuiSettingsValueRow("Anti banding", antiBanding, onClick = { settingsChooser = "banding" })
                    MiuiSettingsValueRow("Restore default settings", "", onClick = {
                        miuiPrefs.edit().clear().apply()
                        notifyOrientation = false
                        mirrorFrontCamera = true
                        tapToTakePhoto = false
                        autoFrameRate = true
                        volumeButtonFunction = "Timer (2s)"
                        shootWithScreenOff = false
                        preserveSettings = true
                        saveLocationInfo = true
                        shutterSoundEnabled = true
                        antiBanding = "50 Hz"
                        pictureQuality = "High"
                        videoEncoder = "H.264 High compatibility"
                        jpegQuality = 95
                        flashEnabled = false
                        gridEnabled = false
                        liveBrightness = 0f
                        liveContrast = 0f
                        liveSaturation = 0f
                        liveWarmth = 0f
                        liveTint = 0f
                        liveDenoise = 0f
                        liveColorNoiseReduction = 0f
                        liveSharpening = 0f
                        liveClarity = 0f
                        liveTexture = 0f
                        liveHighlights = 0f
                        liveShadows = 0f
                        liveWhites = 0f
                        liveBlacks = 0f
                        hdrMode = 0
                        captureTimerSeconds = 0
                        aspectRatioWide = false
                        fullResolutionEnabled = false
                        rawCaptureEnabled = false
                        videoMode = false
                        timeLapseMode = false
                        portraitMode = false
                        nightMode = false
                        histogramEnabled = false
                        zebraEnabled = false
                        peakingEnabled = false
                        levelEnabled = false
                        focusLockEnabled = false
                        exposureIndex = 0
                        manualExposureEnabled = false
                        manualFocusEnabled = false
                        focusDistance = 0f
                        selectedWbMode = CaptureRequest.CONTROL_AWB_MODE_AUTO
                        camera?.let { setStockAutoCameraDefaults(it, exposureMin, exposureMax) }
                        setAutoFocus(camera)
                        setWhiteBalance(camera, CaptureRequest.CONTROL_AWB_MODE_AUTO)
                        imageCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
                        Toast.makeText(context, "Camera settings restored", Toast.LENGTH_SHORT).show()
                    })
                    Spacer(Modifier.height(18.dp))
                    Text("Luma Pro Camera • MIUI 14 settings layout reference",
                        color = Color(0xFF929292), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (settingsChooser != null) {
            val key = settingsChooser
            val options = when (key) {
                "quality" -> listOf("Low", "Standard", "High", "Super")
                "encoder" -> listOf("H.264 High compatibility", "H.265 High performance")
                "volume" -> listOf("Shutter", "Timer (2s)", "Zoom", "Volume")
                "preserve" -> listOf("On", "Off")
                "banding" -> listOf("Off", "50 Hz", "60 Hz", "Auto")
                else -> emptyList()
            }
            Dialog(onDismissRequest = { settingsChooser = null }) {
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(18.dp)) {
                    Text(when (key) {
                        "quality" -> "Picture quality"
                        "encoder" -> "Video encoder"
                        "volume" -> "Volume buttons function"
                        "preserve" -> "Preserve settings"
                        else -> "Anti banding"
                    }, color = Color(0xFF202124), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    options.forEach { option ->
                        Surface(Modifier.fillMaxWidth().clickable {
                            when (key) {
                                "quality" -> {
                                    pictureQuality = option
                                    jpegQuality = when (option) { "Low" -> 80; "Standard" -> 90; "High" -> 95; else -> 100 }
                                    miuiPrefs.edit().putString("picture_quality", option).apply()
                                }
                                "encoder" -> { videoEncoder = option; miuiPrefs.edit().putString("video_encoder", option).apply() }
                                "volume" -> { volumeButtonFunction = option; miuiPrefs.edit().putString("volume_button_function", option).apply() }
                                "preserve" -> { preserveSettings = option == "On"; miuiPrefs.edit().putBoolean("preserve_settings", preserveSettings).apply() }
                                "banding" -> { antiBanding = option; miuiPrefs.edit().putString("anti_banding", option).apply() }
                            }
                            settingsChooser = null
                        }, color = Color.White) {
                            Text(option, color = Color(0xFF202124), modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp))
                        }
                        Divider(color = Color(0xFFEDEDED))
                    }
                }
            }
        }
        if (showGallery) {
            Dialog(onDismissRequest = { showGallery = false }) {
                Column(
                    modifier = Modifier.fillMaxSize().background(Color(0xFF101010)).padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Luma Gallery", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { showGallery = false }) { Text("Close") }
                    }
                    Text("${galleryPhotos.size} photos • ${selectedPhotoUris.size} selected", color = Color.LightGray)
                    if (selectedPhotoUris.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val uris = galleryPhotos.filter { selectedPhotoUris.contains(it.uri.toString()) }.map { it.uri }
                                val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                    type = "image/*"
                                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share photos"))
                            }) { Text("Share ${selectedPhotoUris.size}") }
                            Button(onClick = { selectedPhotoUris = emptySet(); selectedPhoto = null }) { Text("Clear") }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (selectedPhoto != null) {
                    Text("Selected: ${selectedPhoto?.name}", color = Color.White, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val photo = selectedPhoto ?: return@Button
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(photo.uri, "image/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(intent) }
                        }) { Text("Open") }
                        Button(onClick = {
                            val photo = selectedPhoto ?: return@Button
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/jpeg"
                                putExtra(Intent.EXTRA_STREAM, photo.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share photo"))
                        }) { Text("Share") }
                        Button(onClick = { showDeleteConfirmation = true }) { Text("Delete") }
                    }
                }
                if (galleryPhotos.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No Luma photos yet", color = Color.White)
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(galleryPhotos, key = { it.uri.toString() }) { photo ->
                                AsyncImage(
                                    model = photo.uri,
                                    contentDescription = photo.name,
                                    modifier = Modifier.fillMaxWidth().height(116.dp).clickable {
                                        val key = photo.uri.toString()
                                        selectedPhotoUris = if (selectedPhotoUris.contains(key)) selectedPhotoUris - key else selectedPhotoUris + key
                                        selectedPhoto = if (selectedPhoto?.uri == photo.uri) null else photo
                                    }.background(if (selectedPhotoUris.contains(photo.uri.toString())) Color(0xFF526BFF) else Color.Transparent),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
            if (showDeleteConfirmation) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showDeleteConfirmation = false },
                    title = { Text("Delete photo?") },
                    text = { Text("This photo will be removed from your Luma gallery.") },
                    confirmButton = {
                        Button(onClick = {
                            val photo = selectedPhoto
                            showDeleteConfirmation = false
                            if (photo != null) {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                                    runCatching {
                                        val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(photo.uri))
                                        deletePhotoLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                                    }.onFailure {
                                        Toast.makeText(context, "Unable to request deletion", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    val deleted = runCatching { context.contentResolver.delete(photo.uri, null, null) > 0 }.getOrDefault(false)
                                    if (deleted) {
                                        selectedPhoto = null
                                        showGallery = false
                                        showGallery = true
                                        Toast.makeText(context, "Photo deleted", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Unable to delete photo", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }) { Text("Delete") }
                    },
                    dismissButton = {
                        Button(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}



@Composable
private fun LumaControlSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    signed: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (signed) String.format(Locale.US, "%+.0f%%", value * 100f) else "${(value * 100f).roundToInt()}%",
                color = Color(0xFFFFD54F), style = MaterialTheme.typography.labelLarge
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD54F), activeTrackColor = Color(0xFFFFD54F), inactiveTrackColor = Color(0xFF555D68)))
    }
}

@Composable
private fun AdjustmentSettingRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Color(0xFF20252E),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, color = Color(0xFFADB5C2), style = MaterialTheme.typography.bodySmall)
            }
            Text(value, color = Color(0xFFFFD54F), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.size(8.dp))
            Icon(Icons.Filled.ChevronRight, contentDescription = "Adjust $title", tint = Color(0xFFADB5C2))
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun QuickCameraChip(label: String, enabled: Boolean = true, selected: Boolean = false, onClick: () -> Unit) {
    Surface(        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
        color = if (selected) Color(0xFFFFD54F) else if (enabled) Color(0x66383838) else Color(0x33222222),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(label, color = if (selected) Color.Black else if (enabled) Color.White else Color(0xFF777777),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun AnalysisPointOverlay(points: List<Offset>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        points.forEach { point -> drawCircle(color.copy(alpha = 0.82f), 1.8.dp.toPx(), Offset(point.x * size.width, point.y * size.height)) }
    }
}


@Composable
private fun LiveHistogramOverlay(
    bins: List<Float>,
    clipping: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.End
    ) {
        Canvas(modifier = Modifier.size(width = 150.dp, height = 62.dp)) {
            val barWidth = size.width / bins.size
            bins.forEachIndexed { index, value ->
                val barHeight = value.coerceIn(0f, 1f) * size.height
                drawRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(index * barWidth, size.height - barHeight),
                    size = androidx.compose.ui.geometry.Size((barWidth - 1f).coerceAtLeast(1f), barHeight)
                )
            }
        }
        Text(
            text = if (clipping >= 0.02f) "HIGHLIGHTS CLIPPING " + (clipping * 100).roundToInt() + "%"
                   else "LIVE HISTOGRAM",
            color = if (clipping >= 0.02f) Color(0xFFFFB74D) else Color.White,
            style = MaterialTheme.typography.labelSmall
        )
    }
}


@Composable
private fun RuleOfThirdsGrid(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineColor = Color.White.copy(alpha = 0.48f)
        val stroke = 1.dp.toPx()
        val verticalOne = size.width / 3f
        val verticalTwo = size.width * 2f / 3f
        val horizontalOne = size.height / 3f
        val horizontalTwo = size.height * 2f / 3f
        drawLine(lineColor, Offset(verticalOne, 0f), Offset(verticalOne, size.height), stroke)
        drawLine(lineColor, Offset(verticalTwo, 0f), Offset(verticalTwo, size.height), stroke)
        drawLine(lineColor, Offset(0f, horizontalOne), Offset(size.width, horizontalOne), stroke)
        drawLine(lineColor, Offset(0f, horizontalTwo), Offset(size.width, horizontalTwo), stroke)
    }
}



private fun setManualFocus(camera: Camera?, distance: Float) {
    val activeCamera = camera ?: return
    runCatching {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            .setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, distance)
            .build()
        Camera2CameraControl.from(activeCamera.cameraControl).setCaptureRequestOptions(options)
    }
}

private fun setAutoFocus(camera: Camera?) {
    val activeCamera = camera ?: return
    runCatching {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            .build()
        Camera2CameraControl.from(activeCamera.cameraControl).setCaptureRequestOptions(options)
    }
}

private fun setFocusLock(camera: Camera?, locked: Boolean) {
    val activeCamera = camera ?: return
    runCatching {
        val builder = CaptureRequestOptions.Builder()
        builder.setCaptureRequestOption(
            CaptureRequest.CONTROL_AE_LOCK,
            locked
        )
        builder.setCaptureRequestOption(
            CaptureRequest.CONTROL_AWB_LOCK,
            locked
        )
        builder.setCaptureRequestOption(
            CaptureRequest.CONTROL_AF_MODE,
            if (locked) CaptureRequest.CONTROL_AF_MODE_AUTO
            else CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
        )
        if (locked) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_TRIGGER,
                CaptureRequest.CONTROL_AF_TRIGGER_START
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_TRIGGER,
                CaptureRequest.CONTROL_AF_TRIGGER_CANCEL
            )
        }
        Camera2CameraControl.from(activeCamera.cameraControl)
            .setCaptureRequestOptions(builder.build())
    }
}

private fun setStockAutoCameraDefaults(camera: Camera, exposureMin: Int, exposureMax: Int) {
    runCatching {
        val info = Camera2CameraInfo.from(camera.cameraInfo)
        val builder = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, false)
            .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, false)
            .setCaptureRequestOption(CaptureRequest.CONTROL_SCENE_MODE, CaptureRequest.CONTROL_SCENE_MODE_DISABLED)
            .setCaptureRequestOption(CaptureRequest.CONTROL_EFFECT_MODE, CaptureRequest.CONTROL_EFFECT_MODE_OFF)

        // Request the camera HAL's own high-quality still-image ISP paths when supported.
        // This preserves sensor-native processing instead of adding artificial GPU sharpening.
        val edgeModes = info.getCameraCharacteristic(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
        if (edgeModes?.contains(CaptureRequest.EDGE_MODE_HIGH_QUALITY) == true) {
            builder.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
        }
        val noiseModes = info.getCameraCharacteristic(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
        if (noiseModes?.contains(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY) == true) {
            builder.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
        }
        val hotPixelModes = info.getCameraCharacteristic(CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES)
        if (hotPixelModes?.contains(CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY) == true) {
            builder.setCaptureRequestOption(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY)
        }
        val toneMapModes = info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)
        if (toneMapModes?.contains(CaptureRequest.TONEMAP_MODE_HIGH_QUALITY) == true) {
            builder.setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_HIGH_QUALITY)
        }

        val afModes = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
        if (afModes?.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) == true) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
        }
        Camera2CameraControl.from(camera.cameraControl).setCaptureRequestOptions(builder.build())
        camera.cameraControl.setExposureCompensationIndex(0.coerceIn(exposureMin, exposureMax))
        android.util.Log.i("LumaProCamera", "Stock-style auto controls applied: AE/AWB auto, EV 0, supported high-quality ISP modes requested")
    }.onFailure {
        android.util.Log.w("LumaProCamera", "Could not apply all stock-style auto controls", it)
    }
}

private fun setWhiteBalance(camera: Camera?, mode: Int) {
    val activeCamera = camera ?: return
    runCatching {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, mode)
            .build()
        Camera2CameraControl.from(activeCamera.cameraControl).setCaptureRequestOptions(options)
    }
}

private fun whiteBalanceName(mode: Int): String = when (mode) {
    CaptureRequest.CONTROL_AWB_MODE_AUTO -> "Auto"
    CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT -> "Incandescent"
    CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT -> "Fluorescent"
    CaptureRequest.CONTROL_AWB_MODE_WARM_FLUORESCENT -> "Warm"
    CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT -> "Daylight"
    CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "Cloudy"
    CaptureRequest.CONTROL_AWB_MODE_TWILIGHT -> "Twilight"
    CaptureRequest.CONTROL_AWB_MODE_SHADE -> "Shade"
    else -> "WB $mode"
}

private fun shutterToFraction(value: Long, min: Long, max: Long): Float {
    if (max <= min || min <= 0L) return 0f
    return ((ln(value.coerceIn(min, max).toDouble()) - ln(min.toDouble())) /
        (ln(max.toDouble()) - ln(min.toDouble()))).toFloat().coerceIn(0f, 1f)
}

private fun fractionToShutter(fraction: Float, min: Long, max: Long): Long {
    if (max <= min || min <= 0L) return min
    val logValue = ln(min.toDouble()) +
        (ln(max.toDouble()) - ln(min.toDouble())) * fraction.coerceIn(0f, 1f)
    return exp(logValue).toLong().coerceIn(min, max)
}

private fun setManualExposure(camera: Camera?, enabled: Boolean, iso: Int, shutterNs: Long) {
    val activeCamera = camera ?: return
    runCatching {
        val builder = CaptureRequestOptions.Builder()
        if (enabled) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutterNs)
        } else {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        }
        Camera2CameraControl.from(activeCamera.cameraControl).setCaptureRequestOptions(builder.build())
    }
}

private fun applyChromaNoiseReduction(
    source: Bitmap,
    destination: Bitmap,
    strength: Float = 0.65f,
    sharpening: Float = 0f,
    clarity: Float = 0f,
    texture: Float = 0f,
    highlights: Float = 0f,
    shadows: Float = 0f,
    colorNoiseReduction: Float = 0f,
    whites: Float = 0f,
    blacks: Float = 0f,
    hdrStrength: Float = 0f
) {
    require(source.width == destination.width && source.height == destination.height)
    require(source !== destination) { "RAW denoiser requires separate source and destination bitmaps" }

    val width = source.width
    val height = source.height
    val top = IntArray(width)
    val middle = IntArray(width)
    val bottom = IntArray(width)
    val outputRow = IntArray(width)
    val amount = strength.coerceIn(0f, 1f)

    // A 3x3 edge-aware bilateral pass treats luminance denoise and chroma-noise
    // reduction as separate strengths. Neighbours are weighted by luma similarity
    // so strong edges are not averaged together.
    val noiseSigma = 7f + amount * 20f
    val lumaBlend = amount * 0.75f
    val chromaBlend = colorNoiseReduction.coerceIn(0f, 1f) * 0.88f
    val sigmaSquared = noiseSigma * noiseSigma

    fun luma(pixel: Int): Float {
        val r = ((pixel ushr 16) and 0xff).toFloat()
        val g = ((pixel ushr 8) and 0xff).toFloat()
        val b = (pixel and 0xff).toFloat()
        return 0.299f * r + 0.587f * g + 0.114f * b
    }

    source.getPixels(top, 0, width, 0, 0, width, 1)
    System.arraycopy(top, 0, middle, 0, width)
    source.getPixels(bottom, 0, width, 0, minOf(1, height - 1), width, 1)

    for (y in 0 until height) {
        for (x in 0 until width) {
            val center = middle[x]
            val alpha = (center ushr 24) and 0xff
            val r = ((center ushr 16) and 0xff).toFloat()
            val g = ((center ushr 8) and 0xff).toFloat()
            val b = (center and 0xff).toFloat()
            val centerY = 0.299f * r + 0.587f * g + 0.114f * b
            val centerCb = 128f - 0.168736f * r - 0.331264f * g + 0.5f * b
            val centerCr = 128f + 0.5f * r - 0.418688f * g - 0.081312f * b

            var sumY = centerY * 2.5f
            var sumCb = centerCb * 2.5f
            var sumCr = centerCr * 2.5f
            var sumWeight = 2.5f
            var neighbourLuma = 0f
            var neighbourCount = 0

            fun addNeighbour(pixel: Int, spatialWeight: Float) {
                val nr = ((pixel ushr 16) and 0xff).toFloat()
                val ng = ((pixel ushr 8) and 0xff).toFloat()
                val nb = (pixel and 0xff).toFloat()
                val ny = 0.299f * nr + 0.587f * ng + 0.114f * nb
                val diff = ny - centerY
                val rangeWeight = 1f / (1f + (diff * diff / sigmaSquared))
                val weight = spatialWeight * rangeWeight
                sumY += ny * weight
                sumCb += (128f - 0.168736f * nr - 0.331264f * ng + 0.5f * nb) * weight
                sumCr += (128f + 0.5f * nr - 0.418688f * ng - 0.081312f * nb) * weight
                sumWeight += weight
                neighbourLuma += ny
                neighbourCount++
            }

            val left = (x - 1).coerceAtLeast(0)
            val right = (x + 1).coerceAtMost(width - 1)
            addNeighbour(middle[left], 1.0f)
            addNeighbour(middle[right], 1.0f)
            addNeighbour(top[x], 1.0f)
            addNeighbour(bottom[x], 1.0f)
            addNeighbour(top[left], 0.70f)
            addNeighbour(top[right], 0.70f)
            addNeighbour(bottom[left], 0.70f)
            addNeighbour(bottom[right], 0.70f)

            val averageY = sumY / sumWeight
            val filteredY = centerY + (averageY - centerY) * lumaBlend
            val filteredCb = centerCb + (sumCb / sumWeight - centerCb) * chromaBlend
            val filteredCr = centerCr + (sumCr / sumWeight - centerCr) * chromaBlend

            // Restore local edge detail after denoising, rather than sharpening
            // the original noisy pixels before smoothing.
            val localAverage = neighbourLuma / neighbourCount.coerceAtLeast(1)
            val edgeDetail = centerY - localAverage
            val detailAmount = (
                sharpening.coerceIn(0f, 1f) * 0.48f +
                texture.coerceIn(0f, 1f) * 0.24f +
                clarity.coerceIn(0f, 1f) * 0.20f
            ).coerceAtMost(0.72f)
            var finalY = filteredY + edgeDetail * detailAmount

            // Restrained single-frame tone shaping. Clipped highlights cannot be
            // reconstructed from one exposure; avoid aggressive shadow amplification.
            val normalizedY = (finalY / 255f).coerceIn(0f, 1f)
            val shadowMask = 1f - ((normalizedY - 0.08f) / 0.58f).coerceIn(0f, 1f)
            val highlightMask = ((normalizedY - 0.34f) / 0.58f).coerceIn(0f, 1f)
            val shadowLift = shadowMask * (shadows.coerceIn(0f, 1f) * 0.18f +
                blacks.coerceIn(0f, 1f) * 0.16f + hdrStrength.coerceIn(0f, 1f) * 0.12f)
            val blackCrush = shadowMask * (-blacks).coerceIn(0f, 1f) * 0.14f
            val highlightPull = highlightMask * (highlights.coerceIn(0f, 1f) * 0.22f +
                (-whites).coerceIn(0f, 1f) * 0.18f + hdrStrength.coerceIn(0f, 1f) * 0.20f)
            val whiteLift = highlightMask * whites.coerceIn(0f, 1f) * 0.14f
            val mappedY = (normalizedY + shadowLift * (1f - normalizedY) -
                highlightPull * normalizedY + whiteLift * (1f - normalizedY) -
                blackCrush * normalizedY).coerceIn(0f, 1f)
            finalY = (mappedY * 255f).coerceIn(0f, 255f)

            val outR = (finalY + 1.402f * (filteredCr - 128f)).toInt().coerceIn(0, 255)
            val outG = (finalY - 0.344136f * (filteredCb - 128f) -
                0.714136f * (filteredCr - 128f)).toInt().coerceIn(0, 255)
            val outB = (finalY + 1.772f * (filteredCb - 128f)).toInt().coerceIn(0, 255)
            outputRow[x] = (alpha shl 24) or (outR shl 16) or (outG shl 8) or outB
        }

        destination.setPixels(outputRow, 0, width, 0, y, width, 1)
        if (y < height - 1) {
            System.arraycopy(middle, 0, top, 0, width)
            System.arraycopy(bottom, 0, middle, 0, width)
            source.getPixels(bottom, 0, width, 0, minOf(y + 2, height - 1), width, 1)
        }
    }
}

private fun developDngToJpeg(
    context: Context,
    sourceUri: Uri,
    denoise: Float = 0.55f,
    brightness: Float = 0f,
    contrast: Float = 0f,
    saturation: Float = 0f,
    warmth: Float = 0f,
    tint: Float = 0f,
    sharpening: Float = 0f,
    clarity: Float = 0f,
    texture: Float = 0f,
    highlights: Float = 0f,
    shadows: Float = 0f,
    colorNoiseReduction: Float = 0f,
    whites: Float = 0f,
    blacks: Float = 0f,
    hdrStrength: Float = 0f,
    jpegQuality: Int = 95
) {
    // DNG orientation is stored in TIFF/EXIF metadata. LibRaw's Android bitmap
    // path can return sensor-native orientation, so retain the display rotation.
    val rotationDegrees = runCatching {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)
    val bitmap = context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { descriptor ->
        LibRaw().use { raw ->
            // AndroidLibRaw's native openFd() wraps the supplied FD with fdopen()
            // and closes it with fclose() before returning. Never pass the FD owned
            // by this ParcelFileDescriptor: .use{} would close that same FD again
            // and Android fdsan aborts the process for the double ownership.
            // Duplicate it, then detach so native LibRaw is its sole owner.
            val libRawFd = android.os.ParcelFileDescriptor
                .dup(descriptor.fileDescriptor)
                .detachFd()
            val openResult = raw.openFd(libRawFd)
            check(openResult == 0) { "LibRaw could not open this DNG (code $openResult)" }
            // DCB demosaicing (quality 4) is a higher-detail interpolation than AHD (3).
            // Keep full Bayer-domain FBDD enabled before demosaicing to suppress sensor noise.
            raw.setQuality(4)
            raw.setCameraWhiteBalance(true)
            raw.setUseCameraMatrix(LibRaw.USE_CAMERA_MATRIX_DEFAULT)
            raw.setOutputColorSpace(LibRaw.COLORSPACE_SRGB)
            raw.setOutputBps(8)
            // Let LibRaw map the sensor-linear RAW data into a usable display range.
            // Keep a modest pre-demosaic lift and highlight preservation; disabling
            // auto-brightness was the main reason developed frames stayed too dark.
            raw.setAutoBrightness(true)
            // Do not apply a second 1.45x lift before demosaicing: at ISO 12800
            // it magnifies sensor grain before the adaptive denoising pass.
            raw.setExposureCorrectionBeforeDemosaic(false, 1.0f, 0.85f)
            raw.setHighlightMode(2)
            raw.setFbddNoiseReduction(2)
            // AndroidLibRaw 2.0.7 returns a HARDWARE bitmap from decodeBitmap()
            // on Android 10+, which cannot be drawn by our software Canvas finishing pass.
            // Run LibRaw explicitly and request a mutable software bitmap instead.
            raw.setHalfSize(false)
            val processResult = raw.dcrawProcess()
            check(processResult == 0) { "LibRaw processing failed (code $processResult)" }
            raw.getMutableBitmap(Bitmap.Config.ARGB_8888)
        }
    } ?: error("Cannot open selected DNG file")

    // LibRaw's display conversion can look flat on this device. Apply a restrained
    // finishing pass: modest contrast/saturation and a slight warm-neutral balance.
    // Keep the source bitmap untouched until the finished bitmap is ready.
    val finishedBitmap = try {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val contrastScale = (1.06f + contrast.coerceIn(-1f, 1f) * 0.35f).coerceIn(0.65f, 1.45f)
        val brightnessOffset = 3f + brightness.coerceIn(-1f, 1f) * 42f
        val warmthShift = warmth.coerceIn(-1f, 1f) * 18f
        val tintShift = tint.coerceIn(-1f, 1f) * 14f
        val colorMatrix = android.graphics.ColorMatrix().apply {
            // Apply these controls to the saved RAW-developed JPEG as well as preview.
            set(floatArrayOf(
                contrastScale, 0f, 0f, 0f, brightnessOffset + warmthShift,
                0f, contrastScale, 0f, 0f, brightnessOffset + tintShift,
                0f, 0f, contrastScale, 0f, brightnessOffset - warmthShift,
                0f, 0f, 0f, 1f, 0f
            ))
            postConcat(android.graphics.ColorMatrix().apply {
                setSaturation((1.06f + saturation.coerceIn(-1f, 1f) * 0.45f).coerceIn(0.4f, 1.5f))
            })
        }
        android.graphics.Canvas(output).drawBitmap(
            bitmap, 0f, 0f,
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(colorMatrix)
                isFilterBitmap = true
            }
        )
        // Smooth chroma speckle while preserving luminance edges and fabric texture.
        // Row buffers keep peak memory low for this 12MP sensor image.
        applyChromaNoiseReduction(
            output, bitmap,
            strength = denoise.coerceIn(0f, 1f),
            sharpening = sharpening,
            clarity = clarity,
            texture = texture,
            highlights = highlights,
            shadows = shadows,
            colorNoiseReduction = colorNoiseReduction,
            whites = whites,
            blacks = blacks,
            hdrStrength = hdrStrength
        )
        // The denoiser writes its result into bitmap (the destination). Return
        // that destination; returning output here would silently discard the
        // denoising pass even though its CPU work had completed.
        if (!output.isRecycled) output.recycle()
        bitmap
    } catch (error: Exception) {
        if (!bitmap.isRecycled) bitmap.recycle()
        throw error
    }

    val orientedBitmap = if (rotationDegrees != 0) {
        val matrix = android.graphics.Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(
            finishedBitmap, 0, 0, finishedBitmap.width, finishedBitmap.height, matrix, true
        ).also { rotated ->
            if (rotated !== finishedBitmap && !finishedBitmap.isRecycled) finishedBitmap.recycle()
        }
    } else {
        finishedBitmap
    }

    try {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Luma_RAW_Developed_$stamp.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
            }
        }
        val outputUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create output JPEG")
        try {
            context.contentResolver.openOutputStream(outputUri, "w")?.use { stream ->
                check(orientedBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(70, 100), stream)) { "JPEG encoding failed" }
                stream.flush()
            } ?: error("Could not write output JPEG")
        } catch (error: Exception) {
            runCatching { context.contentResolver.delete(outputUri, null, null) }
            throw error
        }
    } finally {
        if (!orientedBitmap.isRecycled) orientedBitmap.recycle()
        if (!finishedBitmap.isRecycled) finishedBitmap.recycle()
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}


private fun getLastKnownCameraLocation(context: Context): Location? {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
    val candidates = providers.mapNotNull { provider ->
        if (!fine && provider == LocationManager.GPS_PROVIDER) return@mapNotNull null
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }
    val now = System.currentTimeMillis()
    return candidates
        .filter { location ->
            val age = now - location.time
            age in 0..(30L * 60L * 1000L) && location.latitude.isFinite() && location.longitude.isFinite()
        }
        .maxByOrNull { it.time }
}

private fun captureNightPhoto(
    context: Context,
    capture: ImageCapture,
    mainExecutor: Executor,
    location: Location?,
    reverseHorizontal: Boolean,
    processing: PhotoProcessingSettings,
    onComplete: (Boolean) -> Unit
) {
    val dir = File(context.cacheDir, "luma_night").apply { mkdirs() }
    val frames = (0 until 5).map { File(dir, "frame_$it.jpg").also { file -> file.delete() } }
    val completed = java.util.concurrent.atomic.AtomicBoolean(false)

    fun finish(success: Boolean) {
        if (completed.compareAndSet(false, true)) {
            frames.forEach { it.delete() }
            mainExecutor.execute { onComplete(success) }
        }
    }

    fun chooseSharpestOriginal(): File {
        var bestFile: File? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for (file in frames) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid captured frame" }

            val sample = BitmapFactory.Options().apply {
                inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 320)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, sample) ?: continue
            try {
                val width = bitmap.width
                val height = bitmap.height
                if (width < 8 || height < 8) continue
                val pixels = IntArray(width * height)
                bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

                // Score focus/detail with a Laplacian variance estimate.
                // Penalize very dark and clipped frames so a noisy/overexposed
                // frame is not selected just because it has high contrast.
                var sum = 0.0
                var sumSquares = 0.0
                var count = 0
                var luminanceSum = 0.0
                var clipped = 0
                for (y in 1 until height - 1 step 2) {
                    for (x in 1 until width - 1 step 2) {
                        fun lum(pixel: Int): Int =
                            (77 * ((pixel shr 16) and 255) +
                             150 * ((pixel shr 8) and 255) +
                             29 * (pixel and 255)) shr 8

                        val center = lum(pixels[y * width + x])
                        val laplacian = 4 * center -
                            lum(pixels[y * width + x - 1]) -
                            lum(pixels[y * width + x + 1]) -
                            lum(pixels[(y - 1) * width + x]) -
                            lum(pixels[(y + 1) * width + x])
                        sum += laplacian
                        sumSquares += laplacian.toDouble() * laplacian
                        luminanceSum += center
                        if (center < 4 || center > 250) clipped++
                        count++
                    }
                }
                if (count == 0) continue
                val mean = sum / count
                val variance = (sumSquares / count - mean * mean).coerceAtLeast(0.0)
                val averageLuma = luminanceSum / count
                val clippedRatio = clipped.toDouble() / count
                val exposurePenalty = when {
                    averageLuma < 12.0 -> 0.35
                    averageLuma > 238.0 -> 0.45
                    else -> 1.0
                }
                val score = variance * exposurePenalty * (1.0 - clippedRatio * 0.7)
                if (score > bestScore) {
                    bestScore = score
                    bestFile = file
                }
            } finally {
                bitmap.recycle()
            }
        }
        return bestFile ?: error("No usable Night frame")
    }

    fun saveOriginalFrame(file: File): Uri {
        val displayName = "Luma_Night_" +
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
            }
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ) ?: error("Could not create Night photo")
        try {
            context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            } ?: error("Could not write Night photo")
        } catch (error: Exception) {
            context.contentResolver.delete(uri, null, null)
            throw error
        }
        return uri
    }

    fun captureNext(index: Int) {
        if (index == frames.size) {
            Thread({
                try {
                    val selected = chooseSharpestOriginal()
                    val savedUri = saveOriginalFrame(selected)
                    if (processing.hasAdjustments) {
                        runCatching {
                            processCapturedJpeg(context, savedUri, processing, location, reverseHorizontal)
                        }.onFailure {
                            android.util.Log.e("LumaProCamera", "Night photo enhancement failed; original Night JPEG retained", it)
                        }
                    }
                    finish(true)
                } catch (error: Exception) {
                    android.util.Log.e("LumaProCamera", "Night best-frame selection failed", error)
                    finish(false)
                }
            }, "LumaNightSelect").start()
            return
        }

        val metadata = ImageCapture.Metadata().apply {
            setLocation(location)
            setReversedHorizontal(reverseHorizontal)
        }
        val options = ImageCapture.OutputFileOptions.Builder(frames[index])
            .setMetadata(metadata)
            .build()
        capture.takePicture(options, mainExecutor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                captureNext(index + 1)
            }

            override fun onError(exception: ImageCaptureException) {
                android.util.Log.e("LumaProCamera", "Night frame $index failed", exception)
                finish(false)
            }
        })
    }

    captureNext(0)
}

private data class PhotoProcessingSettings(
    val brightness: Float, val contrast: Float, val saturation: Float,
    val warmth: Float, val tint: Float, val denoise: Float,
    val colorNoiseReduction: Float, val sharpening: Float, val clarity: Float,
    val texture: Float, val highlights: Float, val shadows: Float,
    val whites: Float, val blacks: Float, val hdrStrength: Float,
    val jpegQuality: Int
) {
    val hasAdjustments: Boolean
        get() = listOf(brightness, contrast, saturation, warmth, tint, denoise, colorNoiseReduction,
            sharpening, clarity, texture, highlights, shadows, whites, blacks, hdrStrength)
            .any { kotlin.math.abs(it) > 0.001f }
}

private fun processCapturedJpeg(
    context: Context,
    uri: Uri,
    settings: PhotoProcessingSettings,
    location: Location?,
    reverseHorizontal: Boolean
) {
    val preservedExifAttributes = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val originalExif = ExifInterface(input)
            listOf(
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_EXPOSURE_TIME,
                ExifInterface.TAG_F_NUMBER,
                ExifInterface.TAG_ISO_SPEED_RATINGS,
                ExifInterface.TAG_FLASH,
                ExifInterface.TAG_FOCAL_LENGTH,
                ExifInterface.TAG_WHITE_BALANCE,
                ExifInterface.TAG_EXPOSURE_PROGRAM,
                ExifInterface.TAG_METERING_MODE,
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_GPS_TIMESTAMP
            ).mapNotNull { tag -> originalExif.getAttribute(tag)?.let { tag to it } }.toMap()
        }.orEmpty()
    }.getOrDefault(emptyMap())
    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val source = context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        })
    } ?: error("Could not decode captured JPEG")

    var processed: Bitmap? = null
    var rotated: Bitmap? = null
    val temp = File(context.cacheDir, "luma_processed_${System.nanoTime()}.jpg")
    try {
        val contrastScale = (1f + settings.contrast.coerceIn(-1f, 1f) * 0.35f).coerceIn(0.65f, 1.35f)
        val brightnessOffset = settings.brightness.coerceIn(-1f, 1f) * 42f
        val warmthShift = settings.warmth.coerceIn(-1f, 1f) * 18f
        val tintShift = settings.tint.coerceIn(-1f, 1f) * 14f
        val colorMatrix = android.graphics.ColorMatrix().apply {
            set(floatArrayOf(
                contrastScale, 0f, 0f, 0f, brightnessOffset + warmthShift,
                0f, contrastScale, 0f, 0f, brightnessOffset + tintShift,
                0f, 0f, contrastScale, 0f, brightnessOffset - warmthShift,
                0f, 0f, 0f, 1f, 0f
            ))
            postConcat(android.graphics.ColorMatrix().apply {
                setSaturation((1f + settings.saturation.coerceIn(-1f, 1f) * 0.45f).coerceIn(0.4f, 1.5f))
            })
        }
        processed = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(processed!!).drawBitmap(
            source, 0f, 0f,
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(colorMatrix)
                isFilterBitmap = true
            }
        )
        applyChromaNoiseReduction(
            processed!!, source,
            strength = settings.denoise.coerceIn(0f, 1f),
            sharpening = settings.sharpening,
            clarity = settings.clarity,
            texture = settings.texture,
            highlights = settings.highlights,
            shadows = settings.shadows,
            colorNoiseReduction = settings.colorNoiseReduction,
            whites = settings.whites,
            blacks = settings.blacks,
            hdrStrength = settings.hdrStrength
        )
        // The denoiser reads the color-adjusted bitmap and writes its final pixels into source.
        val outputBitmap = source

        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        rotated = if (rotation != 0f) {
            Bitmap.createBitmap(outputBitmap, 0, 0, outputBitmap.width, outputBitmap.height,
                android.graphics.Matrix().apply { postRotate(rotation) }, true)
        } else outputBitmap

        temp.outputStream().buffered().use { output ->
            check(rotated!!.compress(Bitmap.CompressFormat.JPEG, settings.jpegQuality.coerceIn(70, 100), output)) { "JPEG encoding failed" }
            output.flush()
        }
        context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            temp.inputStream().buffered().use { input -> input.copyTo(output) }
            output.flush()
        } ?: error("Could not replace saved JPEG")
        // Re-attach metadata after pixel processing rewrites the JPEG container.
        context.contentResolver.openFileDescriptor(uri, "rw")?.use { descriptor ->
            val outputExif = ExifInterface(descriptor.fileDescriptor)
            preservedExifAttributes.forEach { (tag, value) ->
                if (tag != ExifInterface.TAG_GPS_LATITUDE &&
                    tag != ExifInterface.TAG_GPS_LATITUDE_REF &&
                    tag != ExifInterface.TAG_GPS_LONGITUDE &&
                    tag != ExifInterface.TAG_GPS_LONGITUDE_REF &&
                    tag != ExifInterface.TAG_GPS_ALTITUDE &&
                    tag != ExifInterface.TAG_GPS_ALTITUDE_REF
                ) {
                    outputExif.setAttribute(tag, value)
                }
            }
            if (location != null) outputExif.setLatLong(location.latitude, location.longitude)
            outputExif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                (if (reverseHorizontal) ExifInterface.ORIENTATION_FLIP_HORIZONTAL else ExifInterface.ORIENTATION_NORMAL).toString()
            )
            outputExif.saveAttributes()
        } ?: error("Could not reopen processed JPEG metadata")
    } finally {
        if (rotated != null && rotated !== source && !rotated!!.isRecycled) rotated!!.recycle()
        if (processed != null && !processed!!.isRecycled) processed!!.recycle()
        if (!source.isRecycled) source.recycle()
        temp.delete()
    }
}

private fun capturePhoto(
    context: android.content.Context,
    imageCapture: ImageCapture,
    executor: Executor,
    saveRawAndJpeg: Boolean,
    location: Location?,
    reverseHorizontal: Boolean,
    processing: PhotoProcessingSettings,
    onComplete: (Boolean) -> Unit
) {
    val fileName = "Luma_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
        }
    }
    val metadata = ImageCapture.Metadata().apply {
        setLocation(location)
        setReversedHorizontal(reverseHorizontal)
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
    ).setMetadata(metadata).build()

    try {
        if (saveRawAndJpeg && imageCapture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW_JPEG) {
            val rawValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName.removeSuffix(".jpg") + ".dng")
                put(MediaStore.Images.Media.MIME_TYPE, "image/x-adobe-dng")
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
                }
            }
            val rawOptions = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, rawValues
            ).setMetadata(metadata).build()
            // CameraX invokes this callback once for RAW_SENSOR and once for JPEG.
            // The order is not guaranteed; identify each result by getImageFormat().
            val completed = java.util.concurrent.atomic.AtomicInteger(0)
            val failed = java.util.concurrent.atomic.AtomicBoolean(false)
            val rawUri = java.util.concurrent.atomic.AtomicReference<Uri?>(null)
            val jpegUri = java.util.concurrent.atomic.AtomicReference<Uri?>(null)
            imageCapture.takePicture(rawOptions, outputOptions, executor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    when (output.imageFormat) {
                        android.graphics.ImageFormat.RAW_SENSOR -> rawUri.set(output.savedUri)
                        android.graphics.ImageFormat.JPEG -> jpegUri.set(output.savedUri)
                        else -> android.util.Log.w(
                            "LumaProCamera",
                            "Unexpected RAW+JPEG output format: ${output.imageFormat}"
                        )
                    }
                    if (completed.incrementAndGet() == 2 && !failed.get()) {
                        val savedRaw = rawUri.get()
                        val savedJpeg = jpegUri.get()
                        Thread({
                            var processedByRawEngine = false
                            if (savedRaw != null) {
                                processedByRawEngine = runCatching {
                                    developDngToJpeg(
                                        context, savedRaw,
                                        denoise = processing.denoise,
                                        brightness = processing.brightness,
                                        contrast = processing.contrast,
                                        saturation = processing.saturation,
                                        warmth = processing.warmth,
                                        tint = processing.tint,
                                        sharpening = processing.sharpening,
                                        clarity = processing.clarity,
                                        texture = processing.texture,
                                        highlights = processing.highlights,
                                        shadows = processing.shadows,
                                        colorNoiseReduction = processing.colorNoiseReduction,
                                        whites = processing.whites,
                                        blacks = processing.blacks,
                                        hdrStrength = processing.hdrStrength,
                                        jpegQuality = processing.jpegQuality
                                    )
                                }.onFailure {
                                    android.util.Log.e("LumaProCamera", "LibRaw development failed; using camera JPEG fallback", it)
                                }.isSuccess
                            }
                            if (!processedByRawEngine && savedJpeg != null && processing.hasAdjustments) {
                                runCatching { processCapturedJpeg(context, savedJpeg, processing, location, reverseHorizontal) }
                                    .onFailure {
                                        android.util.Log.e("LumaProCamera", "JPEG fallback processing failed; original camera JPEG retained", it)
                                    }
                            } else if (processedByRawEngine && savedJpeg != null) {
                                // Keep the original DNG and the LibRaw-developed JPEG.
                                // Remove the redundant in-camera JPEG only after the developed file exists.
                                runCatching { context.contentResolver.delete(savedJpeg, null, null) }
                            }
                            executor.execute { onComplete(savedJpeg != null || savedRaw != null) }
                        }, "LumaRawDevelop").start()
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    android.util.Log.e("LumaProCamera", "RAW+JPEG capture failed", exception)
                    if (failed.compareAndSet(false, true)) onComplete(false)
                }
            })
        } else {
            imageCapture.takePicture(outputOptions, executor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = output.savedUri
                    if (!processing.hasAdjustments || savedUri == null) {
                        onComplete(true)
                    } else {
                        // Return shutter control as soon as the original camera JPEG is saved.
                        // Enhancement runs afterwards and replaces the same MediaStore image.
                        executor.execute { onComplete(true) }
                        Thread({
                            runCatching { processCapturedJpeg(context, savedUri, processing, location, reverseHorizontal) }
                                .onFailure { android.util.Log.e("LumaProCamera", "JPEG enhancement failed; original camera JPEG retained", it) }
                        }, "LumaJpegFinish").start()
                    }
                }
                override fun onError(exception: ImageCaptureException) { onComplete(false) }
            })
        }
    } catch (exception: Exception) {
        onComplete(false)
    }
}

@Suppress("DEPRECATION")
private fun createAcceleratedTimeLapse(
    context: Context,
    sourceUri: Uri,
    speedMultiplier: Int
): Result<Uri> = runCatching {
    require(speedMultiplier in 2..30) { "Invalid time-lapse speed" }
    val extractor = MediaExtractor()
    val tempOutput = File(context.cacheDir, "luma_timelapse_${System.nanoTime()}.mp4")
    var muxer: MediaMuxer? = null
    try {
        extractor.setDataSource(context, sourceUri, null)
        val videoTrack = (0 until extractor.trackCount).firstOrNull { index ->
            runCatching {
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            }.getOrDefault(false)
        } ?: error("Recorded video has no video track")
        val format = extractor.getTrackFormat(videoTrack)
        muxer = MediaMuxer(tempOutput.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val outputTrack = muxer.addTrack(format)
        val rotation = runCatching {
            if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else 0
        }.getOrDefault(0)
        if (rotation in setOf(90, 180, 270)) muxer.setOrientationHint(rotation)
        extractor.selectTrack(videoTrack)
        muxer.start()

        val maxInputSize = runCatching {
            format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(256 * 1024, 12 * 1024 * 1024)
        }.getOrDefault(4 * 1024 * 1024)
        val buffer = ByteBuffer.allocateDirect(maxInputSize)
        val info = MediaCodec.BufferInfo()
        var firstPresentationTime = -1L
        var lastOutputPresentationTime = -1L
        var samplesWritten = 0

        while (true) {
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
            check(sampleSize <= buffer.capacity()) { "Encoded frame exceeds the time-lapse buffer size" }
            val sourceTime = extractor.sampleTime
            if (sourceTime >= 0L) {
                if (firstPresentationTime < 0L) firstPresentationTime = sourceTime
                var outputTime = ((sourceTime - firstPresentationTime).coerceAtLeast(0L)) / speedMultiplier
                if (outputTime <= lastOutputPresentationTime) outputTime = lastOutputPresentationTime + 1L
                info.set(0, sampleSize, outputTime, extractor.sampleFlags)
                muxer.writeSampleData(outputTrack, buffer, info)
                lastOutputPresentationTime = outputTime
                samplesWritten++
            }
            if (!extractor.advance()) break
        }
        check(samplesWritten > 0) { "No video frames could be processed" }
        muxer.stop()
        muxer.release()
        muxer = null
    } finally {
        runCatching { muxer?.stop() }
        runCatching { muxer?.release() }
        extractor.release()
    }

    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "Luma_Timelapse_$stamp.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Luma Pro Camera")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }
    val outputUri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Could not create the time-lapse video")
    try {
        context.contentResolver.openOutputStream(outputUri, "w")?.use { output ->
            tempOutput.inputStream().use { input -> input.copyTo(output) }
            output.flush()
        } ?: error("Could not save the time-lapse video")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val ready = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            context.contentResolver.update(outputUri, ready, null, null)
        }
        runCatching { context.contentResolver.delete(sourceUri, null, null) }
    } catch (error: Throwable) {
        runCatching { context.contentResolver.delete(outputUri, null, null) }
        throw error
    } finally {
        tempOutput.delete()
    }
    outputUri
}

private fun captureRedmi13C50Mp(
    context: Context,
    flashEnabled: Boolean,
    location: Location?,
    antiBanding: String,
    jpegQuality: Int,
    onComplete: (Result<Uri>) -> Unit
) {
    val mainExecutor = ContextCompat.getMainExecutor(context)
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
        val provider = runCatching { providerFuture.get() }.getOrElse {
            mainExecutor.execute { onComplete(Result.failure(it)) }
            return@addListener
        }
        runCatching { provider.unbindAll() }.onFailure {
            mainExecutor.execute { onComplete(Result.failure(it)) }
            return@addListener
        }

        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
        if (manager == null) {
            mainExecutor.execute { onComplete(Result.failure(IllegalStateException("Camera2 manager unavailable"))) }
            return@addListener
        }

        data class SuperResolutionTarget(
            val id: String,
            val characteristics: CameraCharacteristics,
            val requestKey: CaptureRequest.Key<Byte>
        )

        fun findSuperResolutionRequestKey(chars: CameraCharacteristics): CaptureRequest.Key<Byte>? {
            val raw = chars.availableCaptureRequestKeys.firstOrNull {
                it.name.endsWith("superResolution.enabled", ignoreCase = true)
            } ?: return null
            @Suppress("UNCHECKED_CAST")
            return raw as? CaptureRequest.Key<Byte>
        }

        fun supports8160Jpeg(chars: CameraCharacteristics): Boolean {
            val rawKey = chars.keys.firstOrNull {
                it.name.endsWith("availableSuperResolutionStreamConfigurations", ignoreCase = true)
            } ?: return false
            return runCatching {
                @Suppress("UNCHECKED_CAST")
                val key = rawKey as CameraCharacteristics.Key<IntArray>
                val values = chars.get(key) ?: return@runCatching false
                if (values.size < 4) return@runCatching false
                values.indices.filter { it % 4 == 0 && it + 3 < values.size }.any { index ->
                    values[index] == 33 && values[index + 1] == 8160 && values[index + 2] == 6144
                }
            }.getOrDefault(false)
        }

        val target = runCatching {
            manager.cameraIdList.asSequence().mapNotNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) {
                    return@mapNotNull null
                }
                val key = findSuperResolutionRequestKey(chars) ?: return@mapNotNull null
                if (!supports8160Jpeg(chars)) return@mapNotNull null
                SuperResolutionTarget(id, chars, key)
            }.firstOrNull()
        }.getOrElse {
            mainExecutor.execute { onComplete(Result.failure(it)) }
            return@addListener
        }

        if (target == null) {
            mainExecutor.execute {
                onComplete(Result.failure(IllegalStateException(
                    "This camera does not expose both the MIUI superResolution.enabled request key and 8160×6144 JPEG stream"
                )))
            }
            return@addListener
        }

        val thread = android.os.HandlerThread("LumaMiui50Mp").apply { start() }
        val handler = android.os.Handler(thread.looper)
        var cameraDevice: android.hardware.camera2.CameraDevice? = null
        var captureSession: android.hardware.camera2.CameraCaptureSession? = null
        var imageReader: android.media.ImageReader? = null
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)

        fun release() {
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { imageReader?.close() }
            runCatching { thread.quitSafely() }
        }

        fun finish(result: Result<Uri>) {
            if (finished.compareAndSet(false, true)) {
                handler.removeCallbacksAndMessages(null)
                release()
                mainExecutor.execute { onComplete(result) }
            }
        }

        handler.postDelayed({
            finish(Result.failure(java.util.concurrent.TimeoutException("50MP capture timed out")))
        }, 45_000L)

        try {
            imageReader = android.media.ImageReader.newInstance(
                8160, 6144, android.graphics.ImageFormat.JPEG, 2
            )
            imageReader?.setOnImageAvailableListener({ reader ->
                val image = runCatching { reader.acquireNextImage() }.getOrNull() ?: return@setOnImageAvailableListener
                val jpeg = try {
                    val buffer = image.planes.firstOrNull()?.buffer ?: error("JPEG image plane unavailable")
                    ByteArray(buffer.remaining()).also { buffer.get(it) }
                } catch (error: Throwable) {
                    image.close()
                    finish(Result.failure(error))
                    return@setOnImageAvailableListener
                }
                image.close()
                Thread({
                    var inserted: Uri? = null
                    try {
                        val name = "Luma_50MP_" +
                            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
                        val values = ContentValues().apply {
                            put(MediaStore.Images.Media.DISPLAY_NAME, name)
                            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/Camera")
                                put(MediaStore.Images.Media.IS_PENDING, 1)
                            }
                        }
                        inserted = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            ?: error("Could not create the 50MP photo in MediaStore")
                        context.contentResolver.openOutputStream(inserted!!, "w")?.use { stream ->
                            stream.write(jpeg)
                            stream.flush()
                        } ?: error("Could not write the 50MP JPEG")
                        if (location != null) {
                            context.contentResolver.openFileDescriptor(inserted!!, "rw")?.use { descriptor ->
                                val exif = ExifInterface(descriptor.fileDescriptor)
                                exif.setLatLong(location.latitude, location.longitude)
                                exif.saveAttributes()
                            } ?: error("Could not write 50MP GPS metadata")
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                            context.contentResolver.update(inserted!!, ready, null, null)
                        }
                        finish(Result.success(inserted!!))
                    } catch (error: Throwable) {
                        inserted?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                        finish(Result.failure(error))
                    }
                }, "Luma50MpSave").start()
            }, handler)

            manager.openCamera(target.id, object : android.hardware.camera2.CameraDevice.StateCallback() {
                override fun onOpened(device: android.hardware.camera2.CameraDevice) {
                    if (finished.get()) {
                        device.close()
                        return
                    }
                    cameraDevice = device
                    val surface = imageReader?.surface ?: run {
                        finish(Result.failure(IllegalStateException("50MP output surface unavailable")))
                        return
                    }
                    device.createCaptureSession(
                        listOf(surface),
                        object : android.hardware.camera2.CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: android.hardware.camera2.CameraCaptureSession) {
                                if (finished.get()) {
                                    session.close()
                                    return
                                }
                                captureSession = session
                                try {
                                    val request = device.createCaptureRequest(
                                        android.hardware.camera2.CameraDevice.TEMPLATE_STILL_CAPTURE
                                    ).apply {
                                        addTarget(surface)
                                        set(target.requestKey, 1.toByte())
                                        set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                        val aeModes = target.characteristics.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES)
                                        val canUseAutoFlash = flashEnabled &&
                                            target.characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                                            aeModes?.contains(CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH) == true
                                        set(CaptureRequest.CONTROL_AE_MODE,
                                            if (canUseAutoFlash) CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
                                            else CaptureRequest.CONTROL_AE_MODE_ON)
                                        val requestedAntibanding = when (antiBanding) {
                                            "Off" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_OFF
                                            "50 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ
                                            "60 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_60HZ
                                            else -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO
                                        }
                                        val antibandingModes = target.characteristics.get(
                                            CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES
                                        )
                                        val appliedAntibanding = if (antibandingModes?.contains(requestedAntibanding) == true) {
                                            requestedAntibanding
                                        } else {
                                            CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO
                                        }
                                        set(CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, appliedAntibanding)
                                        set(CaptureRequest.CONTROL_AE_LOCK, false)
                                        set(CaptureRequest.CONTROL_AWB_LOCK, false)
                                        set(CaptureRequest.CONTROL_CAPTURE_INTENT,
                                            CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE)
                                        set(CaptureRequest.JPEG_QUALITY, jpegQuality.coerceIn(70, 100).toByte())

                                        val edgeModes = target.characteristics.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
                                        if (edgeModes?.contains(CaptureRequest.EDGE_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                                        }
                                        val noiseModes = target.characteristics.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
                                        if (noiseModes?.contains(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                                        }
                                        val hotPixelModes = target.characteristics.get(CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES)
                                        if (hotPixelModes?.contains(CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY)
                                        }
                                        val toneMapModes = target.characteristics.get(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)
                                        if (toneMapModes?.contains(CaptureRequest.TONEMAP_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_HIGH_QUALITY)
                                        }
                                        val aberrationModes = target.characteristics.get(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES)
                                        if (aberrationModes?.contains(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
                                                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)
                                        }
                                        val shadingModes = target.characteristics.get(CameraCharacteristics.SHADING_AVAILABLE_MODES)
                                        if (shadingModes?.contains(CaptureRequest.SHADING_MODE_HIGH_QUALITY) == true) {
                                            set(CaptureRequest.SHADING_MODE, CaptureRequest.SHADING_MODE_HIGH_QUALITY)
                                        }

                                        val afModes = target.characteristics.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
                                        if (afModes?.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) == true) {
                                            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                        }
                                        val awbModes = target.characteristics.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
                                        if (awbModes?.contains(CaptureRequest.CONTROL_AWB_MODE_AUTO) == true) {
                                            set(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO)
                                        }
                                        val sensorOrientation = target.characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
                                        val rotation = (context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager)
                                            ?.defaultDisplay?.rotation ?: android.view.Surface.ROTATION_0
                                        val deviceDegrees = when (rotation) {
                                            android.view.Surface.ROTATION_90 -> 90
                                            android.view.Surface.ROTATION_180 -> 180
                                            android.view.Surface.ROTATION_270 -> 270
                                            else -> 0
                                        }
                                        set(CaptureRequest.JPEG_ORIENTATION, (sensorOrientation - deviceDegrees + 360) % 360)
                                    }
                                    session.capture(request.build(), object : android.hardware.camera2.CameraCaptureSession.CaptureCallback() {
                                        override fun onCaptureFailed(
                                            session: android.hardware.camera2.CameraCaptureSession,
                                            request: CaptureRequest,
                                            failure: android.hardware.camera2.CaptureFailure
                                        ) {
                                            finish(Result.failure(IllegalStateException(
                                                "Camera HAL rejected the 50MP capture (reason ${failure.reason})"
                                            )))
                                        }

                                        override fun onCaptureSequenceAborted(
                                            session: android.hardware.camera2.CameraCaptureSession,
                                            sequenceId: Int
                                        ) {
                                            finish(Result.failure(IllegalStateException("50MP capture sequence aborted")))
                                        }
                                    }, handler)
                                } catch (error: Throwable) {
                                    finish(Result.failure(error))
                                }
                            }

                            override fun onConfigureFailed(session: android.hardware.camera2.CameraCaptureSession) {
                                finish(Result.failure(IllegalStateException(
                                    "Camera HAL could not configure the advertised 8160×6144 JPEG output"
                                )))
                            }
                        },
                        handler
                    )
                }

                override fun onDisconnected(device: android.hardware.camera2.CameraDevice) {
                    device.close()
                    finish(Result.failure(IllegalStateException("Camera disconnected during 50MP capture")))
                }

                override fun onError(device: android.hardware.camera2.CameraDevice, error: Int) {
                    device.close()
                    finish(Result.failure(IllegalStateException("Camera open failed (error $error)")))
                }
            }, handler)
        } catch (error: Throwable) {
            finish(Result.failure(error))
        }
    }, mainExecutor)
}

@Composable
@OptIn(UnstableApi::class)
private fun CameraPreview(
    modifier: Modifier = Modifier,
    lensFacing: Int,
    videoMode: Boolean,
    nightMode: Boolean,
    hdrRequested: Boolean,
    onHdrExtensionAvailabilityChanged: (Boolean) -> Unit,
    onNightExtensionAvailabilityChanged: (Boolean) -> Unit,
    portraitMode: Boolean,
    onPortraitExtensionAvailabilityChanged: (Boolean) -> Unit,
    cameraRestartToken: Int,
    liveBrightness: Float,
    liveContrast: Float,
    liveSaturation: Float,
    liveWarmth: Float,
    liveTint: Float,
    liveDenoise: Float,
    liveColorNoiseReduction: Float,
    liveWhites: Float,
    liveBlacks: Float,
    liveSharpening: Float,
    liveClarity: Float,
    liveTexture: Float,
    liveHighlights: Float,
    liveShadows: Float,
    hdrStrength: Float,
    liveProcessingEnabled: Boolean,
    jpegQuality: Int,
    antiBanding: String,
    autoFrameRate: Boolean,
    manualExposureEnabled: Boolean,
    manualIso: Int,
    manualShutterNs: Long,
    manualFocusEnabled: Boolean,
    manualFocusDistance: Float,
    selectedWbMode: Int,
    videoEncoder: String,
    maximizeQuality: Boolean,
    rawCaptureEnabled: Boolean,
    aspectRatioWide: Boolean,
    fullResolutionEnabled: Boolean,
    analysisEnabled: Boolean,
    onAnalysis: (List<Float>, Float, List<Offset>, List<Offset>) -> Unit,
    onPhotoModesChanged: (String?, String?) -> Unit,
    onHardwareInfoChanged: (String) -> Unit,
    onCameraReady: (Camera?, ImageCapture?, VideoCapture<Recorder>?) -> Unit,
    onTapFocus: () -> Unit,
    onRawCapabilityChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
        }
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var bokehCameraSelector by remember { mutableStateOf<CameraSelector?>(null) }
    var nightCameraSelector by remember { mutableStateOf<CameraSelector?>(null) }
    var hdrCameraSelector by remember { mutableStateOf<CameraSelector?>(null) }
    var activeMedia3Effect by remember { mutableStateOf<Media3Effect?>(null) }

    LaunchedEffect(lensFacing, portraitMode, nightMode, hdrRequested) {
        if (!portraitMode && !nightMode && !hdrRequested) {
            bokehCameraSelector = null
            nightCameraSelector = null
            hdrCameraSelector = null
            onPortraitExtensionAvailabilityChanged(false)
            onNightExtensionAvailabilityChanged(false)
            onHdrExtensionAvailabilityChanged(false)
        } else if (lensFacing != CameraSelector.LENS_FACING_BACK) {
            bokehCameraSelector = null
            nightCameraSelector = null
            hdrCameraSelector = null
            if (portraitMode) onPortraitExtensionAvailabilityChanged(false)
            if (nightMode) onNightExtensionAvailabilityChanged(false)
            if (hdrRequested) onHdrExtensionAvailabilityChanged(false)
        } else {
            val requestedMode = when {
                portraitMode -> ExtensionMode.BOKEH
                nightMode -> ExtensionMode.NIGHT
                hdrRequested -> ExtensionMode.HDR
                else -> null
            }
            if (requestedMode != null) {
                if (requestedMode != ExtensionMode.BOKEH) onPortraitExtensionAvailabilityChanged(false)
                if (requestedMode != ExtensionMode.NIGHT) onNightExtensionAvailabilityChanged(false)
                if (requestedMode != ExtensionMode.HDR) onHdrExtensionAvailabilityChanged(false)
                val executor = ContextCompat.getMainExecutor(context)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    val provider = runCatching { cameraProviderFuture.get() }.getOrNull()
                    if (provider == null) {
                        if (portraitMode) onPortraitExtensionAvailabilityChanged(false)
                        if (nightMode) onNightExtensionAvailabilityChanged(false)
                        if (hdrRequested) onHdrExtensionAvailabilityChanged(false)
                        bokehCameraSelector = null
                        nightCameraSelector = null
                        hdrCameraSelector = null
                    } else {
                        val extensionsFuture = ExtensionsManager.getInstanceAsync(context, provider)
                        extensionsFuture.addListener({
                            val result = runCatching {
                                val manager = extensionsFuture.get()
                                val baseSelector = CameraSelector.Builder()
                                    .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                                    .build()
                                if (!manager.isExtensionAvailable(baseSelector, requestedMode)) null
                                else manager.getExtensionEnabledCameraSelector(baseSelector, requestedMode)
                            }
                            result.onSuccess { selector ->
                                bokehCameraSelector = if (requestedMode == ExtensionMode.BOKEH) selector else null
                                nightCameraSelector = if (requestedMode == ExtensionMode.NIGHT) selector else null
                                hdrCameraSelector = if (requestedMode == ExtensionMode.HDR) selector else null
                                when (requestedMode) {
                                    ExtensionMode.BOKEH -> onPortraitExtensionAvailabilityChanged(selector != null)
                                    ExtensionMode.NIGHT -> onNightExtensionAvailabilityChanged(selector != null)
                                    ExtensionMode.HDR -> onHdrExtensionAvailabilityChanged(selector != null)
                                }
                            }.onFailure { error ->
                                android.util.Log.w(
                                    "LumaProCamera",
                                    "OEM extension query failed: $requestedMode",
                                    error
                                )
                                bokehCameraSelector = null
                                nightCameraSelector = null
                                hdrCameraSelector = null
                                if (portraitMode) onPortraitExtensionAvailabilityChanged(false)
                                if (nightMode) onNightExtensionAvailabilityChanged(false)
                                if (hdrRequested) onHdrExtensionAvailabilityChanged(false)
                            }
                        }, executor)
                    }
                }, executor)
            }
        }
    }
    LaunchedEffect(activeMedia3Effect, liveProcessingEnabled, liveBrightness, liveContrast, liveSaturation, liveWarmth, liveTint, liveDenoise, liveColorNoiseReduction, liveWhites, liveBlacks, liveSharpening, liveClarity, liveTexture, liveHighlights, liveShadows, hdrStrength) {
        val effects = if (liveProcessingEnabled) {
            listOf(
                Brightness(liveBrightness.coerceIn(-1f, 1f)),
                Contrast(liveContrast.coerceIn(-1f, 1f)),
                HslAdjustment.Builder().adjustSaturation((liveSaturation * 100f).coerceIn(-100f, 100f)).build(),
                RgbAdjustment.Builder()
                    .setRedScale((1f + liveWarmth * 0.16f + liveTint * 0.07f).coerceIn(0.75f, 1.25f))
                    .setGreenScale((1f - liveTint * 0.12f).coerceIn(0.75f, 1.25f))
                    .setBlueScale((1f - liveWarmth * 0.16f + liveTint * 0.07f).coerceIn(0.75f, 1.25f))
                    .build(),
                LiveDetailEffect(liveDenoise, liveColorNoiseReduction, liveWhites, liveBlacks, liveSharpening, liveClarity, liveTexture, liveHighlights, liveShadows, hdrStrength)
            )
        } else emptyList()
        activeMedia3Effect?.setEffects(effects)
    }
    AndroidView(
        modifier = modifier.pointerInput(previewView, lensFacing) {
            detectTapGestures { offset ->
                val activeCamera = boundCamera
                if (activeCamera != null && previewView.width > 0 && previewView.height > 0) {
                    onTapFocus()
                    runCatching {
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point)
                            .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                            .build()
                        activeCamera.cameraControl.startFocusAndMetering(action)
                    }
                }
            }
        },
        factory = { previewView }
    )

    DisposableEffect(previewView, lifecycleOwner, lensFacing, videoMode, nightMode, nightCameraSelector, portraitMode, bokehCameraSelector, hdrRequested, hdrCameraSelector, cameraRestartToken, jpegQuality, antiBanding, autoFrameRate, manualExposureEnabled, manualFocusEnabled, selectedWbMode, videoEncoder, maximizeQuality, rawCaptureEnabled, aspectRatioWide, fullResolutionEnabled, analysisEnabled) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val analysisExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
        val effectExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
        val media3Effect = runCatching {
            Media3Effect(
                context,
                CameraEffect.PREVIEW or
                    (if (videoMode) CameraEffect.VIDEO_CAPTURE else 0),
                effectExecutor
            ) { error ->
                android.util.Log.e("LumaProCamera", "Live GPU effect failed", error)
            }
        }.getOrNull()
        activeMedia3Effect = media3Effect
        val lastAnalysisUpdate = java.util.concurrent.atomic.AtomicLong(0L)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val baseSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                val selector = when {
                    portraitMode && bokehCameraSelector != null -> bokehCameraSelector!!
                    nightMode && nightCameraSelector != null -> nightCameraSelector!!
                    hdrRequested && hdrCameraSelector != null -> hdrCameraSelector!!
                    else -> baseSelector
                }
                val supportedFormats = runCatching {
                    ImageCapture.getImageCaptureCapabilities(cameraProvider.getCameraInfo(selector))
                        .supportedOutputFormats
                }.getOrDefault(setOf(ImageCapture.OUTPUT_FORMAT_JPEG))
                val supportsRawJpeg = supportedFormats.contains(ImageCapture.OUTPUT_FORMAT_RAW_JPEG)
                // Redmi 13C stock camera defaults to a binned ~12.5MP 4:3 photo.
                // Prefer the closest matching JPEG size actually advertised by this device;
                // do not assume every 50MP sensor exposes the same binned output dimensions.
                val camera2Info = Camera2CameraInfo.from(cameraProvider.getCameraInfo(selector))
                val hardwareReport = runCatching {
                    val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
                    cameraManager.cameraIdList.mapNotNull { cameraId ->
                        val chars = cameraManager.getCameraCharacteristics(cameraId)
                        val facing = chars.get(CameraCharacteristics.LENS_FACING)
                        if (facing != CameraCharacteristics.LENS_FACING_BACK) return@mapNotNull null
                        val pixelArray = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                        val activeArray = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                        val physicalSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                        val jpegSizes = map?.getOutputSizes(android.graphics.ImageFormat.JPEG)?.toList().orEmpty()
                            .sortedByDescending { it.width.toLong() * it.height.toLong() }
                        val rawSizes = map?.getOutputSizes(android.graphics.ImageFormat.RAW_SENSOR)?.toList().orEmpty()
                            .sortedByDescending { it.width.toLong() * it.height.toLong() }
                        val depthSizes = if (android.os.Build.VERSION.SDK_INT >= 23) {
                            runCatching { map?.getOutputSizes(android.graphics.ImageFormat.DEPTH16)?.toList().orEmpty() }
                                .getOrDefault(emptyList())
                                .sortedByDescending { it.width.toLong() * it.height.toLong() }
                        } else emptyList()
                        fun formatSizes(sizes: List<android.util.Size>): String =
                            sizes.take(5).joinToString { size ->
                                val mp = size.width.toLong() * size.height.toLong() / 1_000_000.0
                                String.format(Locale.US, "%.1fMP (%dx%d)", mp, size.width, size.height)
                            }.ifBlank { "Not exposed" }
                        val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()
                        val advertisedVendorRequestKeys = chars.availableCaptureRequestKeys
                            .map { it.name }
                            .filter { it.startsWith("com.mediatek.", ignoreCase = true) ||
                                it.startsWith("com.xiaomi.", ignoreCase = true) }
                            .distinct()
                            .sorted()
                        val advertisedVendorCharacteristics = chars.keys
                            .map { it.name }
                            .filter { it.startsWith("com.mediatek.", ignoreCase = true) ||
                                it.startsWith("com.xiaomi.", ignoreCase = true) }
                            .distinct()
                            .sorted()
                        val raw = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
                        val manual = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR)
                        val physicalIds = if (android.os.Build.VERSION.SDK_INT >= 28 &&
                            caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA)
                        ) runCatching { chars.physicalCameraIds.joinToString().ifBlank { "None reported" } }.getOrDefault("Unavailable")
                        else "Not a logical multi-camera"
                        buildString {
                            append("Camera ID: $cameraId\n")
                            append("Sensor pixel array: ${pixelArray?.let { "${it.width}×${it.height}" } ?: "Not reported"}\n")
                            append("Active array: ${activeArray?.let { "${it.width()}×${it.height()}" } ?: "Not reported"}\n")
                            append("Sensor physical size: ${physicalSize?.let { String.format(Locale.US, "%.2f×%.2f mm", it.width, it.height) } ?: "Not reported"}\n")
                            append("JPEG streams: ${formatSizes(jpegSizes)}\n")
                            append("RAW_SENSOR streams: ${if (raw) formatSizes(rawSizes) else "RAW capability not advertised"}\n")
                            append("DEPTH16 streams: ${formatSizes(depthSizes)}\n")
                            append("Depth output capability: ${if (caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT)) "advertised" else "not advertised"}\n")
                            append("Physical camera IDs: $physicalIds\n")
                            append("Manual sensor: ${if (manual) "supported" else "not advertised"}\n")
                            append("Advertised MediaTek/Xiaomi request keys: ${advertisedVendorRequestKeys.joinToString().ifBlank { "None reported" }}\n")
                            append("Advertised MediaTek/Xiaomi characteristic keys: ${advertisedVendorCharacteristics.joinToString().ifBlank { "None reported" }}")
                        }
                    }.joinToString("\n\n").ifBlank { "No rear Camera2 IDs exposed by Android." }
                }.getOrElse { "Could not read camera characteristics: ${it.javaClass.simpleName}" }
                onHardwareInfoChanged(hardwareReport + "\n\nOEM Camera Extensions: checking HDR and Night support…")
                // Query the OEM extension provider without changing the active camera session.
                // Actual HDR/Night activation will be added only after device support is confirmed.
                val extensionsFuture = ExtensionsManager.getInstanceAsync(context, cameraProvider)
                extensionsFuture.addListener({
                    val extensionReport = runCatching {
                        val manager = extensionsFuture.get()
                        val hdrAvailable = manager.isExtensionAvailable(baseSelector, ExtensionMode.HDR)
                        val nightAvailable = manager.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT)
                        val bokehAvailable = manager.isExtensionAvailable(baseSelector, ExtensionMode.BOKEH)
                        "OEM HDR extension: ${if (hdrAvailable) "Available" else "Not available"}\n" +
                            "OEM Night extension: ${if (nightAvailable) "Available" else "Not available"}\n" +
                            "OEM Bokeh/Portrait extension: ${if (bokehAvailable) "Available" else "Not available"}"
                    }.getOrElse { "OEM Camera Extensions: unavailable (${it.javaClass.simpleName})" }
                    onHardwareInfoChanged(hardwareReport + "\\n\\n" + extensionReport)
                }, executor)
                val jpegSizes = runCatching {
                    camera2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                        ?.getOutputSizes(android.graphics.ImageFormat.JPEG)
                        ?.toList()
                        .orEmpty()
                }.getOrDefault(emptyList())
                val targetPhotoArea = if (aspectRatioWide) 9_375_000L else 12_500_000L
                val targetRatio = if (aspectRatioWide) 16f / 9f else 4f / 3f
                val matchingAspectSizes = jpegSizes.filter {
                    kotlin.math.abs(it.width.toFloat() / it.height.toFloat() - targetRatio) < 0.06f
                }
                val stockLikePhotoSize = matchingAspectSizes.minByOrNull { size ->
                    kotlin.math.abs(size.width.toLong() * size.height.toLong() - targetPhotoArea)
                } ?: jpegSizes.minByOrNull { size ->
                    kotlin.math.abs(size.width.toLong() * size.height.toLong() - targetPhotoArea)
                }
                val largestPhotoSize = matchingAspectSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
                fun formatPhotoSize(size: android.util.Size?): String? = size?.let {
                    val megapixels = it.width.toLong() * it.height.toLong() / 1_000_000.0
                    String.format(Locale.US, "%.1fMP · %dx%d", megapixels, it.width, it.height)
                }
                onPhotoModesChanged(formatPhotoSize(stockLikePhotoSize), formatPhotoSize(largestPhotoSize?.takeIf {
                    it.width.toLong() * it.height.toLong() > (stockLikePhotoSize?.width?.toLong() ?: 0L) * (stockLikePhotoSize?.height?.toLong() ?: 0L) * 1.35
                }))
                val resolutionBuilder = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(
                        if (aspectRatioWide) AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                        else AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                    )
                    .setAllowedResolutionMode(
                        if (fullResolutionEnabled) ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE
                        else ResolutionSelector.PREFER_CAPTURE_RATE_OVER_HIGHER_RESOLUTION
                    )
                val requestedPhotoSize = if (fullResolutionEnabled) largestPhotoSize ?: stockLikePhotoSize else stockLikePhotoSize
                if (requestedPhotoSize != null) {
                    resolutionBuilder.setResolutionStrategy(
                        ResolutionStrategy(
                            requestedPhotoSize,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    android.util.Log.i(
                        "LumaProCamera",
                        "${if (fullResolutionEnabled) "Full-resolution" else "Stock-like"} photo target: ${requestedPhotoSize.width}x${requestedPhotoSize.height}"
                    )
                } else {
                    resolutionBuilder.setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    android.util.Log.w("LumaProCamera", "JPEG output sizes unavailable; using CameraX highest available fallback")
                }
                val resolutionSelector = resolutionBuilder.build()
                val captureBuilder = ImageCapture.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setCaptureMode(if (maximizeQuality) ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY else ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setJpegQuality(jpegQuality)

                // Apply the same supported high-quality ISP requests to STILL CAPTURE.
                // CameraControl options alone primarily configure the repeating preview request.
                val stillCaptureInterop = Camera2Interop.Extender(captureBuilder)
                stillCaptureInterop.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    if (manualExposureEnabled) CaptureRequest.CONTROL_AE_MODE_OFF
                    else CaptureRequest.CONTROL_AE_MODE_ON
                )
                if (manualExposureEnabled) {
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, manualIso)
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, manualShutterNs)
                }
                stillCaptureInterop.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AWB_MODE,
                    selectedWbMode
                )
                stillCaptureInterop.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    if (manualFocusEnabled) CaptureRequest.CONTROL_AF_MODE_OFF
                    else CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
                if (manualFocusEnabled) {
                    stillCaptureInterop.setCaptureRequestOption(
                        CaptureRequest.LENS_FOCUS_DISTANCE,
                        manualFocusDistance
                    )
                }
                stillCaptureInterop.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_LOCK,
                    false
                )
                stillCaptureInterop.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AWB_LOCK,
                    false
                )
                val antibandingMode = when (antiBanding) {
                    "Off" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_OFF
                    "50 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ
                    "60 Hz" -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_60HZ
                    else -> CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO
                }
                val supportedAntibanding = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES
                )
                if (supportedAntibanding?.contains(antibandingMode) == true) {
                    stillCaptureInterop.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AE_ANTIBANDING_MODE, antibandingMode
                    )
                }
                val stillEdgeModes = camera2Info.getCameraCharacteristic(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
                if (stillEdgeModes?.contains(CaptureRequest.EDGE_MODE_HIGH_QUALITY) == true) {
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                }
                val stillNoiseModes = camera2Info.getCameraCharacteristic(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
                if (stillNoiseModes?.contains(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY) == true) {
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                }
                val stillHotPixelModes = camera2Info.getCameraCharacteristic(CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES)
                if (stillHotPixelModes?.contains(CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY) == true) {
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY)
                }
                val stillToneMapModes = camera2Info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)
                if (stillToneMapModes?.contains(CaptureRequest.TONEMAP_MODE_HIGH_QUALITY) == true) {
                    stillCaptureInterop.setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CaptureRequest.TONEMAP_MODE_HIGH_QUALITY)
                }

                if (supportsRawJpeg && rawCaptureEnabled) {
                    captureBuilder.setOutputFormat(ImageCapture.OUTPUT_FORMAT_RAW_JPEG)
                }
                val capture = captureBuilder.build()
                // Keep the still-photo session lean. Binding VideoCapture while the user
                // is in PHOTO mode adds another camera stream without providing any benefit.
                // Recreate it only after the user switches to VIDEO mode.
                val video: VideoCapture<Recorder>? = if (videoMode) {
                    val qualitySelector = QualitySelector.from(
                        Quality.UHD,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)
                    )
                    val requestedMime = if (videoEncoder.startsWith("H.265")) {
                        MediaFormat.MIMETYPE_VIDEO_HEVC
                    } else {
                        MediaFormat.MIMETYPE_VIDEO_AVC
                    }
                    val recorder = runCatching {
                        Recorder.Builder()
                            .setQualitySelector(qualitySelector)
                            .setVideoMimeType(requestedMime)
                            .build()
                    }.getOrElse { error ->
                        if (requestedMime != MediaFormat.MIMETYPE_VIDEO_HEVC) throw error
                        android.util.Log.w("LumaProCamera", "H.265 unavailable; falling back to H.264", error)
                        ContextCompat.getMainExecutor(context).execute {
                            Toast.makeText(context, "H.265 unavailable; recording with H.264", Toast.LENGTH_LONG).show()
                        }
                        Recorder.Builder()
                            .setQualitySelector(qualitySelector)
                            .setVideoMimeType(MediaFormat.MIMETYPE_VIDEO_AVC)
                            .build()
                    }
                    val videoBuilder = VideoCapture.Builder(recorder)
                    val fpsRanges = camera2Info.getCameraCharacteristic(
                        CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                    )?.toList().orEmpty()
                    val targetRange = if (autoFrameRate) {
                        fpsRanges.filter { it.upper == 30 && it.lower < 30 }.minByOrNull { it.lower }
                    } else {
                        fpsRanges.firstOrNull { it.lower == 30 && it.upper == 30 }
                    }
                    targetRange?.let { videoBuilder.setTargetFrameRate(it) }
                    videoBuilder.build()
                } else {
                    null
                }

                cameraProvider.unbindAll()
                if (analysisEnabled) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setTargetResolution(android.util.Size(320, 240))
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { image ->
                        try {
                            val plane = image.planes.firstOrNull()
                            if (plane != null) {
                                val buffer = plane.buffer
                                val data = ByteArray(buffer.remaining())
                                buffer.get(data)
                                val bins = FloatArray(32)
                                var sampled = 0
                                var clipped = 0
                                val zebraMarks = mutableListOf<Offset>()
                                val focusMarks = mutableListOf<Offset>()
                                val rowStride = plane.rowStride
                                val pixelStride = plane.pixelStride
                                var y = 0
                                while (y < image.height) {
                                    var x = 0
                                    while (x < image.width) {
                                        val offset = y * rowStride + x * pixelStride
                                        if (offset < data.size) {
                                            val value = data[offset].toInt() and 0xFF
                                            bins[(value * 32 / 256).coerceIn(0, 31)] += 1f
                                            sampled++
                                            if (value >= 250) { clipped++; if (zebraMarks.size < 1200) zebraMarks.add(Offset(x.toFloat() / image.width, y.toFloat() / image.height)) }
                                            if (x >= 4 && y >= 4 && focusMarks.size < 1800) {
                                                val left = data[y * rowStride + (x - 4) * pixelStride].toInt() and 0xFF
                                                val above = data[(y - 4) * rowStride + x * pixelStride].toInt() and 0xFF
                                                if (kotlin.math.abs(value - left) + kotlin.math.abs(value - above) >= 90) focusMarks.add(Offset(x.toFloat() / image.width, y.toFloat() / image.height))
                                            }
                                        }
                                        x += 4
                                    }
                                    y += 4
                                }
                                val peak = (bins.maxOrNull() ?: 1f).coerceAtLeast(1f)
                                val normalized = bins.map { it / peak }
                                val clipping = if (sampled > 0) clipped.toFloat() / sampled else 0f
                                val now = android.os.SystemClock.elapsedRealtime()
                                val previous = lastAnalysisUpdate.get()
                                if (now - previous >= 180L && lastAnalysisUpdate.compareAndSet(previous, now)) {
                                    val rotation = image.imageInfo.rotationDegrees
                                    fun rotateMarks(marks: List<Offset>): List<Offset> = marks.map { p -> when (rotation) { 90 -> Offset(1f - p.y, p.x); 180 -> Offset(1f - p.x, 1f - p.y); 270 -> Offset(p.y, 1f - p.x); else -> p } }
                                    val rotatedZebras = rotateMarks(zebraMarks)
                                    val rotatedPeaks = rotateMarks(focusMarks)
                                    ContextCompat.getMainExecutor(context).execute { onAnalysis(normalized, clipping, rotatedZebras, rotatedPeaks) }
                                }
                            }
                        } catch (_: Exception) {
                        } finally {
                            image.close()
                        }
                    }
                    try {
                        val groupBuilder = UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(capture)
                            .addUseCase(analysis)
                        if (video != null) groupBuilder.addUseCase(video)
                        if (media3Effect != null) groupBuilder.addEffect(media3Effect)
                        boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, groupBuilder.build())
                    } catch (_: Exception) {
                        analysis.clearAnalyzer()
                        analysisExecutor.shutdown()
                        val fallbackBuilder = UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(capture)
                        if (video != null) fallbackBuilder.addUseCase(video)
                        boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, fallbackBuilder.build())
                    }
                } else {
                    try {
                        val groupBuilder = UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(capture)
                        if (video != null) groupBuilder.addUseCase(video)
                        if (media3Effect != null) groupBuilder.addEffect(media3Effect)
                        boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, groupBuilder.build())
                    } catch (_: Exception) {
                        boundCamera = if (video != null) {
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture, video)
                        } else {
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                        }
                    }
                    onAnalysis(List(32) { 0f }, 0f, emptyList(), emptyList())
                }
                capture.resolutionInfo?.resolution?.let { selectedSize ->
                    android.util.Log.i("LumaProCamera", "Selected still-photo resolution: ${selectedSize.width}x${selectedSize.height}")
                }
                onCameraReady(boundCamera, capture, video)
                onRawCapabilityChanged(supportsRawJpeg)
            } catch (_: Exception) {
                onCameraReady(null, null, null)
            }
        }, executor)

        onDispose {
            boundCamera = null
            onCameraReady(null, null, null)
            // Do not clear RAW support during a rebind: toggling RAW itself disposes this effect,
            // and clearing the capability here immediately turns the user toggle back off.
            onHardwareInfoChanged("Camera diagnostics unavailable while camera is closed.")
            if (cameraProviderFuture.isDone) {
                runCatching { cameraProviderFuture.get().unbindAll() }
            }
            analysisExecutor.shutdown()
            activeMedia3Effect = null
            runCatching { media3Effect?.close() }
            effectExecutor.shutdown()
        }
    }
}