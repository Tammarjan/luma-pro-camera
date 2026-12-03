# Luma Pro Camera — Native Android

A standalone Kotlin camera app built with Jetpack Compose, CameraX, Camera2 interop and Media3 GPU effects. The project targets the Redmi 13C 4G and is being brought toward the MIUI 14 Stock Camera layout. It is a separate app; it does not replace or patch Xiaomi's privileged system camera.

## Target device and SDK

- Target: Redmi 13C 4G, model 23106RN0DA / codename gale
- Android 13 / MIUI 14 target; minimum Android API 29
- Target SDK 34, compile SDK 36
- JDK 17 / Gradle 8.13
- Application ID: `com.lumapro.camera`

Hardware capabilities vary by handset and firmware. RAW, manual sensor controls, high-resolution streams and OEM CameraX extensions are used only when reported as supported.

## Main camera UI

- Compact stock-style viewfinder with top Flash, center expand handle and HDR/HDR+ control.
- Expanded quick toolbar for Flash, HDR/HDR+, Grid, Tune, Settings, aspect ratio, timer, Photo/Video and Gallery.
- Lower 1× / 2× zoom shortcuts where supported; 50MP mode stays at 1×.
- Horizontal Time-lapse, Video, Photo, Portrait, Night and 50MP mode rail.
- Gallery thumbnail, shutter and rear/front switch.
- Expandable Pro panel exposes supported exposure compensation, manual ISO/shutter, manual focus, white balance, RAW+JPEG, higher-resolution JPEG selection and live hardware diagnostics.
- Camera mode can be remembered across launches when Preserve settings is enabled.
- Orientation notification can display when the handset is held parallel to the ground.

The interface is a close reconstruction from the supplied Redmi 13C screenshots, not a byte-for-byte copy of Xiaomi's private resources.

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

The controls affect the live preview and saved JPEG / RAW-development paths. Preview uses GPU effects while saved stills use a separate CPU bitmap pipeline, so preview-to-photo equivalence still needs to be checked on the Redmi 13C itself. When the rear camera advertises CameraX OEM HDR, the HDR toggle uses that extension and disables the extra local HDR tone map to avoid stacking two HDR effects. If the extension is unavailable, Luma falls back to single-frame local tone mapping; that fallback is not a multi-exposure merge and cannot restore clipped sensor detail.

## Capture and processing currently implemented

- CameraX rear/front preview and camera switching.
- JPEG capture and MediaStore saving to `DCIM/Camera`.
- Optional CameraX RAW+JPEG capture when the active camera advertises support.
- DNG development using LibRaw with the selected image-control values and JPEG quality.
- Camera2 capability reporting, exposure controls, manual focus / WB / sensor options where supported.
- High-quality still-capture defaults and support-checked standard Camera2 image-processing modes.
- Redmi 13C Xiaomi 50MP path: tries the advertised Xiaomi super-resolution request key with the 8160×6144 JPEG output. A generic high-resolution stream alone does not prove stock Xiaomi processing parity; validate on the handset.
- Video capture with device-selected quality fallback and H.264 / H.265 selection where available.
- Time-lapse recording: captures a silent video and creates an 8× accelerated MP4 by compressing video sample timestamps. This is a functional app-side time-lapse implementation, not a reproduction of Xiaomi's complete time-lapse controls or pipeline.
- Portrait mode uses CameraX OEM Bokeh only when the rear camera advertises that extension. If Bokeh is unavailable, Luma returns to Photo mode rather than inventing fake depth blur.
- Night mode uses the CameraX OEM Night extension when the rear camera advertises it. Otherwise it captures five JPEG frames and saves the sharpest original frame as a basic fallback; it is not a full multi-frame merge.
- HDR uses the CameraX OEM HDR extension when advertised; otherwise it uses Luma's single-frame local tone-mapping fallback.
- Gallery, grid, histogram, clipping and focus-peaking overlays.
- JSON import / export for image adjustment presets.

## Known limitations requiring device validation

- OEM Portrait/Bokeh availability depends on the actual active camera and MIUI firmware. Depth16 streams are reported in diagnostics, but Luma does not yet implement its own depth-map portrait segmentation.
- Xiaomi's exact multi-frame HDR, proprietary MFNR, original ISP tuning and complete Xiaomi Night/50MP processing chains are not replicated. CameraX OEM HDR/Night/Bokeh extensions are used only when advertised, but their output is not guaranteed to match Xiaomi's bundled camera modes. Private MediaTek/Xiaomi vendor tags are reported for diagnostics; unverified values are never forced into capture requests.
- A listed 8160×6144 stream does not by itself reproduce Xiaomi's proprietary multi-frame 50MP processing.
- The ten-control preview uses GPU processing while saved JPEG processing uses CPU bitmaps; color and detail may differ until checked with real handset photos.
- Portrait, Time-lapse, 50MP, HDR and Night capture output, EXIF, memory use and thermals all require on-device testing.
- The `stock-ui-quality-parity` branch has passed GitHub Actions debug builds, but no current APK has yet been installed and function-tested on the Redmi 13C. A successful CI build is not proof of runtime compatibility.
- Debug APKs are for testing, not Play Store release builds. GitHub-hosted debug signing may differ between workflow runs; an update may require removing an earlier test APK first. Do not uninstall without backing up any app data you need.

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

## Phone test checklist

- Install and launch; confirm permission prompts and rear/front preview.
- Open the expanded quick toolbar; test Flash, HDR, Grid, aspect ratio, timer, Photo/Video, Tune, Settings and Gallery.
- Test 1× / 2× zoom, focus, exposure, flash and the camera switch.
- Capture JPEGs with each of the ten Tune controls separately; compare live preview with saved photos.
- Repeat with RAW+JPEG enabled if the device reports support, and inspect the developed DNG/JPEG.
- Test Portrait/Bokeh, Night and HDR; check the diagnostics report to confirm which OEM extensions are advertised and verify fallback behavior when unavailable.
- Record a normal video and an 8× Time-lapse; confirm the time-lapse MP4 plays and has no audio.
- Test 50MP, Night and HDR output; inspect actual dimensions, EXIF and artifacts rather than relying on the mode label.
- Check orientation notification, Preserve settings, sustained use, crashes, memory and heat.
