# MIUI Stock Camera Parity Specification

## Target device and stock reference

- Device: Redmi 13C 4G, model 23106RN0DA (device codename gale)
- OS: Android 13, MIUI V14.0.8.0.TGPMIXM
- SoC: MediaTek MT6768 / Helio G85
- Stock camera package: `com.android.camera`
- Stock camera version: `5.0.001830.4` (versionCode 500018304)
- Original user-provided source archive: `MiuiCamera-Source.zip` (337,648,901 bytes; ZIP integrity verified)
- Additional source archive: `MiuiCamera-project.zip`
- Authoritative resources: source APK decompile (smali, res/layout, res/xml, res/values, assets); device camera-service / Camera2 metadata audits.

## Non-negotiable project objective

Luma Pro is to reproduce the actual Redmi 13C MIUI 14 stock camera experience, not merely approximate its appearance. The goal is behavioral and output parity wherever the provided source and Android camera stack permit it: capture pipeline, modes, image/video output, settings, defaults, saved settings, audio, metadata, lens behavior, and UI. Do not label placeholder controls as working features. Do not ask the user for further screenshots when the source archive contains the relevant implementation data. Use user screenshots already provided as visual confirmation only.

The stock camera source and this device's own hardware capability data outrank generic Xiaomi assumptions. Never force a vendor request key just because it exists in the APK; check that the target camera HAL advertises/supports it. Preserve the existing Luma CameraX/Camera2 capture engine while replacing or extending behavior in tested, capability-gated steps.

The user wants to avoid being asked to carry out manual testing just to discover information already present in the supplied source. Perform source analysis, static inspection, compilation, and automated build verification in this project. Be honest where live-device behavior cannot be proven without a phone runtime.

## UI references supplied by the user

- Camera preview is full-screen, black UI around the preview.
- Scrollable bottom mode rail visibly includes Time-lapse, Video, Photo, Portrait, Night, and 50MP; selected mode is emphasized with white bold type and a small yellow indicator.
- Bottom action row: gallery thumbnail on left, large white shutter centered, camera switch on right.
- Zoom controls over the lower preview include 1x and 2x.
- Top controls include flash, a center expand/collapse control, and HDR.
- Settings screen is a white, scrollable MIUI-style page titled “Camera settings”.

## Settings values shown on the user's device

- Smart suggestions: opens a subpage
- Notify about orientation: Off
- Picture quality: High
- Mirror front camera: On
- Tap to take a photo: Off
- Auto frame rate: On
- Video encoder: H.264 High compatibility
- Volume buttons function: Timer (2s)
- Shoot with screen off: Off
- Preserve settings: opens a subpage; description says it preserves previously used mode instead of resetting preferences
- Custom shutter sound: Default
- Save location info: On
- Shutter sound: On
- Anti banding: 50 Hz
- Restore default settings

## Source-verified setting strings and supported choices

From `MiuiCamera/res/values/strings.xml`:
- Picture quality entries: Low, Standard, High, Super (default resource points to High).
- Video encoder entries: H.264 High compatibility, H.265 High performance (default resource is h264).
- Volume button entries: Shutter, Shutter countdown (timer), Volume, Zoom (default resource value is timer).
- Anti-banding entries: Off, 50 Hz, 60 Hz, Auto (default resource is 50 Hz).
- Custom shutter sound profiles: Default, Retro, Modern, Film.
- Front-camera mirror entries: Auto, Off, On (default is On).
- Auto frame rate default is true.
- Tap-to-shoot default is false.
- Save-location default resource is false; the user's actual shown device setting is On.
- Shoot-with-screen-off default resource is false.
- Preserve-camera-mode default resource is false; current UI wording is Preserve settings.

These defaults are not interchangeable with the user's current stored settings shown above.

## Source-verified Camera2 / MediaTek data

- Device rear camera characteristics advertise BACKWARD_COMPATIBLE, MANUAL_SENSOR, MANUAL_POST_PROCESSING, RAW, and BURST_CAPTURE.
- Android Camera2 metadata audit recorded 211 available request keys for the rear camera.
- MediaTek source maps Contrast, Hue/Tint, Temperature, Shadow, Texture, Saturation, and Edge/Sharpness to vendor keys under `com.mediatek.ispfeature`.
- Source-presence alone is not proof that the active HAL accepts every vendor key. Capability-gate each request.
- Stock Camera2 source includes a device-facing UI gate for Custom Quality and a distinct Color Enhance capability check; do not force either on.

## Current branch and implementation discipline

- Repository: `Tammarjan/luma-pro-camera`
- Current working branch: `stock-ui-quality-parity` (the older `miui-stock-camera-clone` branch is preserved and not modified)
- Do not modify `main` while implementing this parity branch.
- Keep the app package separate from the privileged stock camera package.
- Never replace the Xiaomi system camera APK or alter Magisk modules as part of this app clone task.
- Every mode must have a real compatible capture path or be clearly marked unavailable; do not show fake working behavior.
- Preserve the exact stock UI settings and visible labels where practical, but only enable operations supported by the Luma implementation and device capabilities.


## Implementation status (2026-12-03)

- Compact main camera layout is implemented on `stock-ui-quality-parity`; the top toolbar now contains Flash, expand and HDR/HDR+ controls.
- Image controls now use a parameter picker: selecting Brightness, Contrast, Saturation, Denoise, Color Noise Reduction, Clarity, Texture, Whites or Blacks closes the picker and shows only that parameter's slider in a compact in-app overlay over the live viewfinder. The focused slider can return to the parameter list or close back to camera preview.
- The camera mode rail and bottom action row (gallery, shutter/record, camera switch) are explicitly layered above the expanded quick-controls scrim so those primary camera actions remain visible and interactive.
- A Pro controls panel is now exposed from the expanded quick controls. Manual ISO/shutter, manual focus, white balance, exposure compensation, RAW+JPEG and higher-resolution JPEG are gated by Camera2 capability reports.
- Main mode rail includes Time-lapse, Video, Photo, Portrait, Night and 50MP. Portrait is enabled only when the CameraX OEM Bokeh extension is advertised; Night uses OEM Night when available and otherwise a five-frame best-frame fallback; Time-lapse is implemented as accelerated video output.
- Xiaomi 50MP capture uses the advertised `superResolution.enabled` byte request key only when the 8160×6144 super-resolution stream configuration is reported. Its output still requires device validation against the Xiaomi stock app.
- Unsupported scene suggestions, screen-off shooting and Xiaomi shutter-sound profile controls are disabled in the standalone app instead of being exposed as working toggles.
- The debug build compiles in GitHub Actions. Installation, camera runtime, thermal/memory behavior, and image-output parity remain unverified on the target handset.
