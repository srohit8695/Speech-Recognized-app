# Speech-to-Text Android Application

A modern, lightweight Android application demonstrating real-time Speech-to-Text (STT) functionality using Kotlin, Jetpack Compose, and Android's native `SpeechRecognizer` API without third-party dependencies.

---

## 🚀 Features

- 🎙️ **Real-Time Speech Recognition**: Converts spoken voice into text dynamically as you speak using partial results (`EXTRA_PARTIAL_RESULTS`).
- 📝 **Cumulative Text Logging**: Accumulates finalized text across multiple listening sessions without overwriting previously recognized sentences.
- 🎨 **Modern Material 3 UI**: Clean, responsive layout using Jetpack Compose with visual microphone status indicators and clear text options.
- 🔐 **Runtime Permissions**: Requests `RECORD_AUDIO` runtime permission seamlessly using the Activity Result API (`rememberLauncherForActivityResult`).
- 🔄 **Lifecycle-Aware**: Uses `DisposableEffect` to properly clean up and release `SpeechRecognizer` resources when composables leave the composition.
- 🔍 **Detailed Logging**: Comprehensive `Logcat` logs for every `RecognitionListener` event for easy debugging.
- 👁️ **Compose Preview Support**: Includes an `@Preview` function to inspect the UI directly in Android Studio.

---

## 🛠️ Tech Stack & Requirements

| Component | Technology / Version |
|---|---|
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose (Material 3) |
| **Speech Engine** | Native Android `SpeechRecognizer` API |
| **Minimum SDK** | API 25 (Android 7.1) |
| **Target / Compile SDK** | API 37 |
| **Build Tool** | Gradle (Kotlin DSL `.gradle.kts`) |

---

## 📂 Key File Structure

```text
speechrecognitionapp/
├── app/
│   ├── build.gradle.kts                   # App-level Gradle config & Compose dependencies
│   └── src/main/
│       ├── AndroidManifest.xml            # RECORD_AUDIO permission & API 30+ <queries>
│       └── java/com/example/speechrecognitionapp/
│           └── MainActivity.kt            # Jetpack Compose UI & SpeechRecognizer logic
├── build.gradle.kts                       # Root Gradle configuration
└── README.md                              # Documentation
```

---

## 🔐 Permissions & Manifest Configuration

The app requires microphone access and speech recognition service discovery on Android 11+ (API 30+):

```xml
<!-- Microphone Permission -->
<uses-permission android:name="android.permission.RECORD_AUDIO" />

<!-- Required for Android 11+ to discover system speech services -->
<queries>
    <intent>
        <action android:name="android.speech.RecognitionService" />
    </intent>
</queries>
```

---

## ⚡ How it Works

1. **Permission Handling**: Tapping **Start Listening** checks for `RECORD_AUDIO` permission. If missing, a runtime prompt is displayed using `ActivityResultContracts.RequestPermission()`.
2. **Speech Recognition**:
   - Uses `SpeechRecognizer.createSpeechRecognizer(context)` and `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`.
   - `onPartialResults` updates live spoken words dynamically on screen.
   - `onResults` finalizes recognized sentences and appends them to the accumulated text.
3. **Error Management**: Maps `SpeechRecognizer` error codes (`ERROR_NO_MATCH`, `ERROR_SPEECH_TIMEOUT`, `ERROR_AUDIO`, etc.) into readable UI messages.
4. **Lifecycle Cleanup**: Automatically destroys `SpeechRecognizer` instances via `DisposableEffect` on teardown.

---

## ⚙️ How to Build and Run

1. **Prerequisites**:
   - Android Studio (Ladybug / 2024.2.1+ or modern version).
   - JDK 11+.
   - A physical Android device connected via USB or an Android Emulator with microphone audio passthrough enabled.

2. **Open & Build**:
   - Open the project folder in Android Studio.
   - Wait for Gradle Sync to complete.
   - Click **Run** (`Shift + F10`) or select **Run 'app'**.

3. **Testing Speech Recognition**:
   - Grant microphone permission when prompted.
   - Tap **Start Listening** and speak into your device microphone.
   - Observe live speech-to-text conversion in the UI card.
   - Tap **Stop Listening** to stop or **Clear Text** to reset the recognized speech area.

4. **Monitoring Logcat Logs**:
   - Filter Logcat using:
     ```text
     tag:SpeechRecognizer
     ```
