# FocusOS Research & Architecture Design

## 1. AOSP Launcher Modification
- **Base**: AOSP `Launcher3` is the standard starting point.
- **UI Changes**:
    - Remove `Workspace`, `Hotseat` (except Phone/SMS), and `AllApps` drawer.
    - Implement a central `EditText` for the "What do you want to do?" search box.
    - Fixed bottom bar with `Phone` and `SMS` icons.
- **Intent Routing**:
    - The search box will trigger an LLM inference.
    - The LLM will output a JSON or structured string: `{"intent": "launch_app", "package": "com.android.settings"}` or `{"intent": "call", "number": "123456"}`.

## 2. On-Device LLM Options
- **Option A: MediaPipe LLM Inference API**
    - Pros: Official Google support, optimized for Android (GPU/NPU), supports Gemma-2B/Gemma-3.
    - Cons: Larger model size (~1-2GB), might be overkill for simple intent classification.
- **Option B: TensorFlow Lite (TFLite) Text Classification**
    - Pros: Extremely lightweight (<10MB), very fast, low battery impact.
    - Cons: Requires training a specific model for intents; less "flexible" than a generative LLM.
- **Option C: MLC LLM / ExecuTorch**
    - Pros: High performance for Llama/Qwen models.
    - Cons: Complex setup.

**Decision**: For "FocusOS", we will use **MediaPipe LLM Inference API** with a quantized **Gemma-2B** or **Gemma-3** model for high flexibility in understanding natural language, but also provide a fallback/alternative design using a smaller **TFLite** model for intent classification if the device is resource-constrained.

## 3. FocusOS Architecture
- **FocusLauncherActivity**: The main entry point.
- **IntentEngine**: A singleton class managing the LLM lifecycle.
- **UI Components**:
    - `SearchBox`: Captures user input.
    - `QuickActions`: Bottom bar with Phone and SMS.
- **ActionExecutor**: Maps LLM output to Android Intents (e.g., `Intent.ACTION_DIAL`, `Intent.ACTION_SENDTO`, `PackageManager.getLaunchIntentForPackage`).

## 4. LLM Prompting Strategy
- **System Prompt**: "You are FocusOS, a minimalist mobile assistant. Your task is to decode user intent into a JSON action. Available actions: LAUNCH_APP(package), CALL(number), SMS(number, message), SEARCH(query). If unsure, return SEARCH(query)."
- **Example**: 
    - User: "I want to check my emails" -> `{"action": "LAUNCH_APP", "package": "com.google.android.gm"}`
    - User: "Call Mom" -> `{"action": "CALL", "contact": "Mom"}` (Requires contact permission/lookup)
