# Mobile SkyDive (Android On-Device LLM App)

A lightweight Jetpack Compose Android app powered by **MediaPipe Tasks GenAI** (`com.google.mediapipe:tasks-genai:0.10.29`) with a **1-tap default model downloader** (ungated `Qwen2.5-0.5B-Instruct` `.task`), automatic startup loading, live tokens/sec speedometer, and custom `.task` sideloading.

## Build APK in GitHub Actions (No PC Required)

1. Push the contents of `mobile-skydive-android/` to the root of your GitHub repo on `main`.
2. Open the **Actions** tab — **Build Mobile SkyDive APK** runs automatically (~2 minutes).
3. Download **`mobile-skydive-debug-apk`** from **Artifacts**, unzip, and install `app-debug.apk` on your Android phone.

## Using Mobile SkyDive

- On first launch, tap **Get Default** to download the built-in ultra-light `Qwen2.5-0.5B-Instruct` `.task` model directly into the app (saved offline for every launch after).
- Or tap **Load .task** anytime to sideload another `.task` model (like Gemma 3 270M IT) from your Downloads folder.
