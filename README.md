# Bizzfy Stream (M1)

Netflix-style Android TV streaming app MVP (Combo A, modified): **Topbar + Immersive Hero + Live Now row**.

## What M1 includes
- Android TV app (Kotlin, Compose for TV) for Vitron Android 12 target
- Home: topbar, hero banner, rows (`Continue Watching`, `Live Now`, `Trending`, `Movies`, `TV Shows`, `My List`)
- Config-driven catalog (`app/src/main/assets/config.default.json`) so you can plug in your own authorized APIs/links
- Details screen + ExoPlayer (Media3) playback for HLS/MP4
- Basic search
- Local Room state for Continue Watching + My List

## Plug in your links/APIs
Edit `app/src/main/assets/config.default.json`.
- Add VOD items under `providers[id=vod].items[]` with `streams[]` (hls/mp4 URLs you are authorized to use).
- Add live channels under `providers[id=live].items[]`.
- Or point `sources.remoteConfigUrl` to a JSON endpoint with the same shape.

## Build (GitHub Actions)
Push to `main` or run workflow `Build Android TV APK`. Download artifact `bizzfy-stream-debug-apk`.

## Install/test on Vitron TV (PowerShell)
```powershell
$env:TV = "192.168.3.9:5555"
adb connect $env:TV
adb devices

# from folder containing downloaded app-debug.apk
adb install -r .\app-debug.apk
adb shell monkey -p app.bizzfy.stream -c android.intent.category.LEANBACK_LAUNCHER 1

# logs
adb logcat -c
adb logcat | Select-String "BizzfyStream|AndroidRuntime|ExoPlayer|Media3"
```

## Notes
- Uses public/test/legal stream URLs for MVP validation (NASA public HLS, Blender/open samples, test HLS). Replace with your authorized content.
- Settings screen is a placeholder in M1.
- Autoplay video preview in hero is phase 2 (backdrop-first for Vitron performance).
