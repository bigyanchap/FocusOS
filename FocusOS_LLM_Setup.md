# FocusOS LLM Inference Module

The intelligence of FocusOS is powered by a local, on-device Large Language Model (LLM) that decodes user intent into structured actions. This document outlines the model selection, prompt engineering, and integration steps.

## 1. Model Selection

For FocusOS, we recommend using the **Gemma-2B-IT** or **Gemma-3-1B** model, quantized to 4-bit (INT4) for optimal performance on mobile devices.

| Model | Size (Quantized) | Memory Requirement | Best For |
| :--- | :--- | :--- | :--- |
| Gemma-2B-IT | ~1.3 GB | 2-3 GB RAM | High accuracy, complex intent decoding. |
| Gemma-3-1B | ~0.8 GB | 1.5-2 GB RAM | Faster inference, lower memory footprint. |

## 2. Prompt Engineering

The LLM is instructed to act as an "Intent Router." The system prompt is critical to ensure the output is a valid JSON object that the `ActionExecutor` can parse.

### System Prompt
```text
You are FocusOS, a minimalist mobile assistant. Your sole purpose is to decode user intent into a JSON action. 

Available Actions:
1. LAUNCH_APP: User wants to open an app. Target should be the app name or package.
2. CALL: User wants to make a phone call. Target should be the contact name or number.
3. SMS: User wants to send a text. Target is the contact, extra is the message.
4. SEARCH: Fallback for everything else. Target is the query.

Output Format:
{"action": "ACTION_TYPE", "target": "VALUE", "extra": "OPTIONAL_DATA"}

Examples:
- "Open Spotify" -> {"action": "LAUNCH_APP", "target": "spotify"}
- "Call John" -> {"action": "CALL", "target": "John"}
- "Tell Sarah I'm running late" -> {"action": "SMS", "target": "Sarah", "extra": "I'm running late"}
- "What's the weather?" -> {"action": "SEARCH", "target": "weather"}

User Input: {USER_INPUT}
```

## 3. Integration with MediaPipe

The `IntentEngine.java` class in the FocusOS source code handles the interaction with the MediaPipe LLM Inference API.

### Initialization
```java
LlmInferenceOptions options = LlmInferenceOptions.builder()
        .setModelPath("/data/local/tmp/llm/model.bin")
        .setMaxTokens(512)
        .setTopK(40)
        .setTemperature(0.1f) // Low temperature for deterministic JSON output
        .build();

llmInference = LlmInference.createFromOptions(context, options);
```

### Inference
```java
String result = llmInference.generateResponse(fullPrompt);
// Result is then parsed by JSONObject in FocusLauncherActivity
```

## 4. Deployment Steps

1.  **Download Model**: Obtain the `.bin` or `.task` file for Gemma from Hugging Face or Google AI Edge Portal.
2.  **Push to Device**: Use ADB to push the model to the device's local storage.
    ```bash
    adb shell mkdir -p /data/local/tmp/llm/
    adb push gemma-2b-it-gpu-int4.bin /data/local/tmp/llm/
    ```
3.  **Permissions**: Ensure the app has storage read permissions if the model is stored in a non-standard directory.
