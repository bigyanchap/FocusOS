# FocusOS Architecture and Design Document

## Introduction

FocusOS is a minimalist, intent-driven Android launcher designed to replace the traditional grid of applications with a streamlined, distraction-free interface. By modifying the Android Open Source Project (AOSP) Launcher3, FocusOS presents users with a single, central search box asking, "What do you want to do?" alongside essential communication tools (Phone and SMS) anchored at the bottom of the screen. 

The core innovation of FocusOS lies in its use of a lightweight, on-device Large Language Model (LLM) to decode user input into actionable intents. This approach ensures privacy, low latency, and offline capability while providing a highly intuitive user experience.

## System Architecture

The architecture of FocusOS is divided into three primary components: the User Interface (UI) Layer, the Intent Engine (LLM Inference), and the Action Executor.

### 1. User Interface (UI) Layer

The UI layer is a heavily modified version of the AOSP `Launcher3`. The traditional `Workspace` (home screen pages), `Hotseat` (bottom app dock), and `AllApps` (app drawer) components are removed or hidden to achieve the minimalist design.

The new layout consists of:
*   **Central Search Box**: A prominent `EditText` field centered on the screen, serving as the primary interaction point. It captures natural language input from the user.
*   **Quick Actions Bar**: A simplified bottom bar containing only two static icons: Phone (Dialer) and SMS (Messaging). These provide immediate access to core communication features without requiring LLM inference.

### 2. Intent Engine (LLM Inference)

The Intent Engine is responsible for processing the natural language input from the search box and translating it into a structured command. To achieve this locally on the device, FocusOS utilizes the **MediaPipe LLM Inference API** [1].

The MediaPipe framework is chosen for its official support from Google, optimization for Android devices (leveraging GPU and NPU where available), and compatibility with lightweight models like Gemma-2B [1]. 

The LLM is initialized with a specific system prompt designed to constrain its output to a predefined JSON structure. 

**System Prompt Example:**
> You are the core intelligence of FocusOS, a minimalist mobile operating system. Your task is to analyze the user's input and determine their intent. You must output your decision strictly as a JSON object. 
> 
> Available actions:
> *   `LAUNCH_APP`: Use this when the user wants to open a specific application (e.g., "open camera", "check emails"). You must provide the likely Android package name or a generic app category.
> *   `CALL`: Use this when the user wants to make a phone call. Extract the contact name or number.
> *   `SMS`: Use this when the user wants to send a text message. Extract the contact and the message content if provided.
> *   `SEARCH`: Use this as a fallback for general queries or web searches.
> 
> Output Format: `{"action": "<ACTION_TYPE>", "target": "<TARGET_VALUE>", "extra": "<OPTIONAL_EXTRA_DATA>"}`

### 3. Action Executor

The Action Executor acts as the bridge between the Intent Engine's structured output and the Android operating system. It parses the JSON response and constructs the appropriate Android `Intent` to execute the requested action.

**Execution Mapping:**

| LLM Action | Target | Android Intent Mapping |
| :--- | :--- | :--- |
| `LAUNCH_APP` | App Name / Category | `PackageManager.getLaunchIntentForPackage()` or implicit intent based on category (e.g., `MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA`). |
| `CALL` | Contact Name / Number | `Intent.ACTION_DIAL` with `tel:` URI. If a name is provided, a Contacts Provider lookup is performed first. |
| `SMS` | Contact Name / Number | `Intent.ACTION_SENDTO` with `smsto:` URI. |
| `SEARCH` | Query String | `Intent.ACTION_WEB_SEARCH` with the query as an extra. |

## Development and Integration Plan

Developing FocusOS involves creating a standalone Android application that can be installed as a custom launcher. While it is inspired by AOSP Launcher3, building it as a fresh Android Studio project allows for faster iteration and easier integration of modern libraries like MediaPipe.

### Phase 1: UI Implementation
1.  Create a new Android project with an empty Activity (`FocusLauncherActivity`).
2.  Configure the `AndroidManifest.xml` to declare the app as a Home Launcher (`CATEGORY_HOME` and `CATEGORY_DEFAULT`).
3.  Design the XML layout featuring the central search box and the bottom Phone/SMS icons.
4.  Implement basic click listeners for the Phone and SMS icons to launch the respective default apps using standard Android Intents.

### Phase 2: LLM Integration
1.  Integrate the `com.google.mediapipe:tasks-genai` dependency into the project [1].
2.  Implement the `IntentEngine` class to handle the initialization of the MediaPipe `LlmInference` object.
3.  Configure the model path, max tokens, and temperature settings.
4.  Implement an asynchronous task to pass the user's input from the search box to the `generateResponseAsync()` method of the LLM [1].

### Phase 3: Action Execution and Refinement
1.  Implement the `ActionExecutor` to parse the JSON string returned by the LLM.
2.  Add logic to handle app name resolution (mapping common names like "browser" to installed packages like `com.android.chrome`).
3.  Implement contact lookup functionality to resolve names to phone numbers for the `CALL` and `SMS` actions (requires `READ_CONTACTS` permission).
4.  Refine the LLM system prompt based on testing to improve accuracy and reduce latency.

## References
[1] Google AI for Developers. "LLM Inference guide for Android." https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference/android
