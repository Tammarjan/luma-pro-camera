# Luma Camera2 Capability Probe

This is a separate, read-only Android app module in the `luma-capability-probe` branch.

## Build

Latest Camera2 key-enumeration compiler fix: commit `630ed1752970da98c8bfd6adfaa0cd4b84f35004`.


The GitHub Actions workflow `.github/workflows/probe-apk.yml` builds:

```bash
gradle --no-daemon :probe:assembleDebug
```

APK output:

`probe/build/outputs/apk/debug/probe-debug.apk`

## Run on the target phone

1. Install the debug APK.
2. Open **Luma Camera Probe**.
3. Grant camera permission.
4. Tap **Run Camera2 Probe**.
5. Tap **Save report to Downloads** or **Share report**.

## Scope

The probe reads public Camera2 metadata. It does not open a capture session, submit vendor requests, change camera settings, modify the original MIUI camera, or touch Magisk modules. It cannot prove vendor-key ranges, physical sensor identity, Xiaomi multi-frame 50MP processing, or preview/capture image parity.

The module is isolated from the existing `:app` module. The existing camera app and its source are not replaced by this probe.


Build validation rerun after Camera2 key-list fix.

Probe build retriggered after removing unsupported CameraCharacteristics.Key.type access.
