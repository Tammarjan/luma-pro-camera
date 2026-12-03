# Luma Pro Camera — Native Android

A standalone Kotlin camera app built with Jetpack Compose, CameraX, Camera2 interop and Media3 GPU effects. This work continues the existing `miui-stock-camera-clone` codebase on an isolated feature branch; it does not replace the Xiaomi system camera.

## Target device and SDK

- Target: Redmi 13C 4G, model 23106RN0DA / codename gale
- Android 13 / MIUI 14 target; minimum Android API 29
- Target SDK 34, compile SDK 36
- JDK 17 / Gradle 8.13
- Application ID: `com.luma.camera`

Camera capabilities vary by device and firmware. RAW, manual sensor settings, high-resolution outputs and OEM extensions are used only when reported as supported.

## Ten image controls

The `TUNE` panel exposes exactly these ten user-facing controls:

1. Brightness
2. Contrast
3. Saturation
4. Denoise (luminance)
5. Color Noise Reduction (chroma, independently adjustable)
6. Clarity
7. Texture
8. Whites
9. Blacks
10. HDR On/Off

The controls are wired into the live preview and the saved JPEG/RAW-development processing paths. Preview uses GPU shaders and saved stills use a separate CPU bitmap pipeline, so visual equivalence still needs to be checked on the Redmi 13C itself. HDR currently means single-frame local tone mapping; it is not a multi-exposure HDR merge and cannot restore clipped sensor detail.

## Current implementation

- CameraX rear/front preview and camera switching.
- JPEG capture and MediaStore saving to `DCIM/Camera`.
- Optional CameraX RAW+JPEG capture when the active camera advertises it.
- DNG development using LibRaw with the same user-selected image-control values.
- Camera2 capability reporting, zoom/exposure controls and manual camera options where supported.
- Video capture with device-selected quality fallback.
- Gallery, grid, histogram, clipping and focus-peaking overlays.
- JSON import/export for image adjustment presets.
- A separate read-only Camera2 probe app in the `luma-capability-probe` branch.

## Known limitations awaiting device validation

- The Camera2 probe has compiled successfully, but its report has not yet been collected from the target phone. Actual sensor outputs, vendor keys and stream support therefore remain unverified in this branch.
- Portrait depth capture and time-lapse recording are not implemented yet.
- HDR is single-frame tone mapping, not Xiaomi multi-frame HDR.
- A listed high-resolution stream does not by itself reproduce Xiaomi's proprietary multi-frame 50MP processing.
- MIUI 14-inspired UI is not a byte-for-byte reproduction of Xiaomi's proprietary camera interface.
- GPU shader behavior, output quality, preview/saved-photo matching, memory use and thermal behavior require on-device testing.

## Build locally

1. Install Android Studio or Android command-line tools, JDK 17 and Android SDK 36.
2. Open the repository in Android Studio and allow Gradle sync.
3. Build with:

```bash
gradle --no-daemon :app:assembleDebug
```

4. Install `app/build/outputs/apk/debug/app-debug.apk` on the phone.

## GitHub Actions APK

Every push runs the Android debug build. Open the repository's Actions tab, select the latest **Luma Pro Camera Android CI** run, and download the `luma-pro-camera-debug-<run>` artifact. The APK is debug-signed for testing; it is not a Play Store release build.

Latest controls build: https://github.com/Tammarjan/luma-pro-camera/actions/runs/47129795243

## Phone test checklist

- Grant camera permission and confirm the preview starts.
- Open `TUNE`; verify that all ten controls move smoothly and affect the live view.
- Capture normal JPEGs with each control separately, then compare them with preview.
- Repeat with RAW+JPEG enabled if the device reports support.
- Test front and rear cameras, flash, zoom and HDR toggle.
- Check sustained use for crashes, excess heat or memory pressure.
