# FocusOS: A Minimalist, LLM-Driven Android Launcher

FocusOS is an experimental Android launcher designed for ultimate minimalism and efficiency. It replaces the traditional app grid with a single, intelligent search box powered by a local Large Language Model (LLM) and provides quick access to essential communication functions.

## Features

*   **Minimalist UI**: A clean home screen with only a central "What do you want to do?" search box.
*   **Intent-Driven Interaction**: Uses a local LLM to understand natural language commands and launch apps, make calls, send SMS, or perform web searches.
*   **Quick Access**: Dedicated icons for Phone and SMS at the bottom of the screen.
*   **Privacy-Focused**: All LLM inference happens on-device, ensuring user data remains private.

## Architecture Overview

FocusOS is built upon a modified AOSP Launcher3 concept, featuring:

*   **FocusLauncherActivity**: The main Android Activity that serves as the home screen.
*   **IntentEngine**: Manages the lifecycle and inference of the on-device LLM (MediaPipe LLM Inference API).
*   **ActionExecutor**: Interprets the LLM's JSON output and executes corresponding Android Intents.

## Setup and Installation Guide

This guide assumes you have Android Studio and ADB (Android Debug Bridge) installed and configured.

### 1. Clone the Repository (Simulated)

In a real scenario, you would clone the FocusOS repository. For this demonstration, assume all files are in `/home/ubuntu/FocusOS`.

### 2. Prepare the LLM Model

FocusOS uses a lightweight Gemma model for on-device inference. You need to download a compatible model and push it to your Android device.

1.  **Download the Model**: Obtain a quantized Gemma-2B-IT or Gemma-3-1B model (e.g., `gemma-2b-it-gpu-int4.bin`) from sources like Hugging Face or the Google AI Edge Portal. Save it to your local machine.

2.  **Push Model to Device**: Connect your Android device via USB and ensure ADB debugging is enabled. Then, push the model to the device:
    ```bash
    adb shell mkdir -p /data/local/tmp/llm/
    adb push /path/to/your/gemma-2b-it-gpu-int4.bin /data/local/tmp/llm/model.bin
    ```
    **Note**: The `IntentEngine.java` expects the model at `/data/local/tmp/llm/model.bin`. If you use a different filename, update `IntentEngine.java` accordingly.

### 3. Build the FocusOS Application

Navigate to the `FocusOS` project root directory and build the application using Gradle.

```bash
cd /home/ubuntu/FocusOS
./gradlew assembleDebug
```

This will generate an APK file in `app/build/outputs/apk/debug/app-debug.apk`.

### 4. Install and Set as Default Launcher

1.  **Install the APK**: Install the generated APK on your Android device:
    ```bash
    adb install app/build/outputs/apk/debug/app-debug.apk
    ```

2.  **Set as Default Launcher**: After installation, press the home button on your device. You will be prompted to choose a default launcher. Select "FocusOS" from the list.

## Usage

*   **Search Box**: Type your command (e.g., "Open Chrome", "Call Mom", "Send SMS to Jane I'll be late", "What's the weather?") into the central search box and press Enter.
*   **Phone Icon**: Tap the phone icon to open the default dialer.
*   **SMS Icon**: Tap the SMS icon to open the default messaging app.

## Development Notes

*   **Permissions**: FocusOS requires `CALL_PHONE`, `SEND_SMS`, `READ_CONTACTS`, and `QUERY_ALL_PACKAGES` permissions. Ensure these are granted on your device.
*   **Contact Resolution**: For "Call" and "SMS" intents with contact names, FocusOS attempts to resolve the name to a number using the Contacts Provider. This requires the `READ_CONTACTS` permission.
*   **App Package Names**: For `LAUNCH_APP` intents, the LLM will try to infer the package name. If it fails, a web search will be performed. You might need to refine the LLM's prompt or implement a more robust app name-to-package mapping.

## Contributing

(In a real project, this section would contain guidelines for contributions.)

## License

(In a real project, this section would specify the license.)
