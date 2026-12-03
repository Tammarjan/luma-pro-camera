package com.lumapro.probe

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.util.Size
import android.os.Build
import java.util.Locale

class CapabilityProbe(context: Context) {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    fun createReport(): String = buildString {
        appendLine("# Luma Camera2 capability report")
        appendLine()
        appendLine("- Generated: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(java.util.Date())}")
        appendLine("- Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("- Model: ${Build.MODEL}")
        appendLine("- Device codename: ${Build.DEVICE}")
        appendLine("- Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("- Build fingerprint: ${Build.FINGERPRINT}")
        appendLine()
        appendLine("## 1. Verified live on this device")
        appendLine()
        val ids = manager.cameraIdList
        appendLine("- Camera IDs reported by CameraManager: ${ids.joinToString().ifBlank { "(none)" }}")
        appendLine()
        ids.forEach { id ->
            appendLine("### Camera ID $id")
            appendLine()
            val c = manager.getCameraCharacteristics(id)
            appendLine("- Hardware level: ${hardwareLevel(c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL))}")
            appendLine("- Capabilities: ${c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.joinToString { capabilityName(it) } ?: "not reported"}")
            appendLine("- Physical camera IDs: ${c.physicalCameraIds.joinToString().ifBlank { "(none / not exposed)" }}")
            appendLine("- Active array: ${c.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE) ?: "not reported"}")
            appendLine("- Pixel array: ${c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE) ?: "not reported"}")
            appendLine("- Apertures: ${c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.joinToString() ?: "not reported"}")
            appendLine("- Focal lengths (mm): ${c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.joinToString() ?: "not reported"}")
            appendLine("- Minimum focus distance: ${c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: "not reported"}")
            appendLine("- Max digital zoom: ${c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: "not reported"}")
            appendLine("- Flash available: ${c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: "not reported"}")
            appendLine("- ISO range: ${c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE) ?: "not reported"}")
            appendLine("- Exposure-time range (ns): ${c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE) ?: "not reported"}")
            appendLine("- Exposure compensation: ${c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE) ?: "not reported"}")
            appendLine("- Exposure compensation step: ${c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP) ?: "not reported"}")
            appendLine("- AWB modes: ${c.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)?.joinToString { awbName(it) } ?: "not reported"}")
            appendLine("- Scene modes: ${c.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)?.joinToString { sceneName(it) } ?: "not reported"}")
            appendLine("- Edge modes: ${c.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?.joinToString() ?: "not reported"}")
            appendLine("- Noise-reduction modes: ${c.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?.joinToString() ?: "not reported"}")
            appendLine("- Tonemap modes: ${c.get(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.joinToString() ?: "not reported"}")
            appendLine("- AE modes: ${c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES)?.joinToString() ?: "not reported"}")
            appendLine("- AF modes: ${c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.joinToString() ?: "not reported"}")
            appendLine()
            appendLine("#### Output stream sizes")
            val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            if (map == null) {
                appendLine("- Stream configuration map unavailable")
            } else {
                appendSizes("JPEG", map.getOutputSizes(ImageFormat.JPEG))
                appendSizes("YUV_420_888", map.getOutputSizes(ImageFormat.YUV_420_888))
                appendSizes("RAW_SENSOR", map.getOutputSizes(ImageFormat.RAW_SENSOR))
                appendSizes("PRIVATE / SurfaceTexture", map.getOutputSizes(SurfaceTexture::class.java))
                appendLine("- Advertised 8160×6144 JPEG: ${map.getOutputSizes(ImageFormat.JPEG)?.any { it.width == 8160 && it.height == 6144 } == true}")
            }
            appendLine()
            appendLine("#### CameraCharacteristics keys")
            val characteristicKeys = c.keys.orEmpty().sortedBy { it.name }
            characteristicKeys.forEach { key -> appendLine("- ${key.name} : ${key.type.simpleName}") }
            appendLine()
            appendLine("#### CaptureRequest keys advertised by HAL")
            val requestKeys = c.get(CameraCharacteristics.REQUEST_AVAILABLE_REQUEST_KEYS).orEmpty()
            requestKeys.sortedBy { it.name }.forEach { appendLine("- ${it.name} : ${it.type.simpleName}") }
            appendLine()
            appendLine("#### CaptureResult keys advertised by HAL")
            val resultKeys = c.get(CameraCharacteristics.REQUEST_AVAILABLE_RESULT_KEYS).orEmpty()
            resultKeys.sortedBy { it.name }.forEach { appendLine("- ${it.name} : ${it.type.simpleName}") }
            appendLine()
            appendLine("#### Session keys advertised by HAL")
            val sessionKeys = c.get(CameraCharacteristics.REQUEST_AVAILABLE_SESSION_KEYS).orEmpty()
            sessionKeys.sortedBy { it.name }.forEach { appendLine("- ${it.name} : ${it.type.simpleName}") }
            appendLine()
            val vendorCharacteristics = characteristicKeys.filterNot { it.name.startsWith("android.") }
            val vendorRequests = requestKeys.filterNot { it.name.startsWith("android.") }
            val vendorResults = resultKeys.filterNot { it.name.startsWith("android.") }
            appendLine("#### Non-android vendor keys")
            appendLine("- Characteristic keys: ${vendorCharacteristics.joinToString { it.name }.ifBlank { "(none advertised)" }}")
            appendLine("- Request keys: ${vendorRequests.joinToString { it.name }.ifBlank { "(none advertised)" }}")
            appendLine("- Result keys: ${vendorResults.joinToString { it.name }.ifBlank { "(none advertised)" }}")
            appendLine()
        }

        appendLine("## 2. Public Android Camera2 control mapping")
        appendLine()
        appendLine("| Requested control | Public API relation | Limitation |")
        appendLine("|---|---|---|")
        appendLine("| Brightness | CONTROL_AE_EXPOSURE_COMPENSATION; TONEMAP_* | EV changes exposure; not a full brightness curve")
        appendLine("| Contrast | TONEMAP_CURVE / software processing | HAL must advertise compatible tonemap support")
        appendLine("| Saturation | Software processing | No standard saturation request key")
        appendLine("| Denoise | NOISE_REDUCTION_MODE | Discrete HAL modes, not a strength slider")
        appendLine("| Color Noise Reduction | Software chroma filtering | No standard independent chroma-denoise key")
        appendLine("| Clarity | Software local-contrast processing | No standard clarity key")
        appendLine("| Texture | Software detail processing; vendor key only if advertised | No standard texture key")
        appendLine("| Whites | Software tone curve | No standard whites slider")
        appendLine("| Blacks | Software tone curve | No standard blacks slider")
        appendLine("| HDR On/Off | Camera extensions / scene modes / exposure bracketing | Device and pipeline dependent")
        appendLine()
        appendLine("## 3. Previously recorded values — not reverified in this run")
        appendLine()
        appendLine("- Target previously recorded as Redmi 13C 4G, model 23106RN0DA, codename gale, Android 13 / MIUI 14.")
        appendLine("- Previous stock camera record: com.android.camera v5.0.001830.4.")
        appendLine("- Previous main rear array: 4080×3072; a Xiaomi 8160×6144 Super Resolution stream had been reported.")
        appendLine("- Previously observed MediaTek key names included contrast, hue, temperature, shadow, texture, saturation and edge controls. This probe only confirms keys advertised by the current Camera2 HAL.")
        appendLine()
        appendLine("## 4. Unknown / not tested by this read-only probe")
        appendLine()
        appendLine("- Physical sensor manufacturer/model is not reliably identified by public Camera2 metadata.")
        appendLine("- Vendor-key value ranges and actual effect are not inferred from key names.")
        appendLine("- No vendor key is written or experimentally applied.")
        appendLine("- No camera session is opened and no stream-combination support test is run.")
        appendLine("- A listed 8160×6144 output size does not prove Xiaomi multi-frame 50MP processing.")
        appendLine("- Preview-vs-saved-image matching for the ten Luma controls requires separate image-pipeline tests.")
        appendLine()
        appendLine("## Safety")
        appendLine()
        appendLine("This probe reads Camera2 metadata only. It does not modify the stock camera, vendor files, system settings or Magisk modules.")
    }

    private fun StringBuilder.appendSizes(label: String, sizes: Array<Size>?) {
        appendLine("- $label: ${sizes?.joinToString { "${it.width}×${it.height}" } ?: "not advertised"}")
    }

    private fun hardwareLevel(value: Int?): String = when (value) {
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
        else -> "unknown ($value)"
    }

    private fun capabilityName(value: Int): String = when (value) {
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE -> "BACKWARD_COMPATIBLE"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "MANUAL_SENSOR"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "MANUAL_POST_PROCESSING"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "BURST_CAPTURE"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "LOGICAL_MULTI_CAMERA"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "DEPTH_OUTPUT"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO -> "HIGH_SPEED_VIDEO"
        else -> "CAPABILITY_$value"
    }

    private fun awbName(value: Int): String = when (value) {
        CaptureRequest.CONTROL_AWB_MODE_OFF -> "OFF"
        CaptureRequest.CONTROL_AWB_MODE_AUTO -> "AUTO"
        CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT -> "INCANDESCENT"
        CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT -> "FLUORESCENT"
        CaptureRequest.CONTROL_AWB_MODE_WARM_FLUORESCENT -> "WARM_FLUORESCENT"
        CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT -> "DAYLIGHT"
        CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "CLOUDY_DAYLIGHT"
        CaptureRequest.CONTROL_AWB_MODE_TWILIGHT -> "TWILIGHT"
        CaptureRequest.CONTROL_AWB_MODE_SHADE -> "SHADE"
        else -> "AWB_$value"
    }

    private fun sceneName(value: Int): String = when (value) {
        CaptureRequest.CONTROL_SCENE_MODE_DISABLED -> "DISABLED"
        CaptureRequest.CONTROL_SCENE_MODE_FACE_PRIORITY -> "FACE_PRIORITY"
        CaptureRequest.CONTROL_SCENE_MODE_ACTION -> "ACTION"
        CaptureRequest.CONTROL_SCENE_MODE_PORTRAIT -> "PORTRAIT"
        CaptureRequest.CONTROL_SCENE_MODE_LANDSCAPE -> "LANDSCAPE"
        CaptureRequest.CONTROL_SCENE_MODE_NIGHT -> "NIGHT"
        CaptureRequest.CONTROL_SCENE_MODE_NIGHT_PORTRAIT -> "NIGHT_PORTRAIT"
        CaptureRequest.CONTROL_SCENE_MODE_THEATRE -> "THEATRE"
        CaptureRequest.CONTROL_SCENE_MODE_BEACH -> "BEACH"
        CaptureRequest.CONTROL_SCENE_MODE_SNOW -> "SNOW"
        CaptureRequest.CONTROL_SCENE_MODE_SUNSET -> "SUNSET"
        CaptureRequest.CONTROL_SCENE_MODE_STEADYPHOTO -> "STEADYPHOTO"
        CaptureRequest.CONTROL_SCENE_MODE_FIREWORKS -> "FIREWORKS"
        CaptureRequest.CONTROL_SCENE_MODE_SPORTS -> "SPORTS"
        CaptureRequest.CONTROL_SCENE_MODE_PARTY -> "PARTY"
        CaptureRequest.CONTROL_SCENE_MODE_CANDLELIGHT -> "CANDLELIGHT"
        else -> "SCENE_$value"
    }
}
