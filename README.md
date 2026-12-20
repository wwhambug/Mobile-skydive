# Mobile SkyDive (Android On-Device LLM App)

A lightweight Jetpack Compose Android app powered by **MediaPipe Tasks GenAI** (`com.google.mediapipe:tasks-genai:0.10.29`) with a live tokens/sec speedometer and built-in `.task` model sideloader.

## Option 1: Cloud Build with GitHub Actions (No PC Required)

1. Create a new GitHub repo (private or public) and push the **contents** of the unzipped `mobile-skydive-android/` folder to `main` (make sure `.github/workflows/build-apk.yml` is at the repo root).
2. Open the **Actions** tab on GitHub — the **Build Mobile SkyDive APK** workflow runs automatically (or click **Run workflow**).
3. Once green (~2 minutes), scroll to **Artifacts** and download **`mobile-skydive-debug-apk`** directly to your phone, unzip it, and tap `app-debug.apk` to install.

## Option 2: Build Locally in Android Studio

1. Unzip and open `mobile-skydive-android` in Android Studio (JDK 17).
2. Let Gradle sync finish, plug in your Android phone (Android 8.0+ / API 26+), and click **Run**.

## Loading a 50+ tok/s Model

Download a 4-bit MediaPipe `.task` bundle onto your phone's `Downloads` folder:
- **Gemma 3 270M IT (INT4 / QAT)** (~240–300 MB, tuned for ultra-fast mobile speed)
- **Gemma 3 1B IT (INT4)** (~550–700 MB, higher quality on flagship phones)

Inside **Mobile SkyDive**, tap **Load .task**, pick the file, and toggle **Backend: GPU / CPU** to see which hits the highest tok/s on your chip.
