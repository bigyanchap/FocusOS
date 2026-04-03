package com.focusos.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInference.LlmInferenceOptions;

import java.io.File;

public class IntentEngine {

    private final Context context;
    private LlmInference llmInference;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface IntentCallback {
        void onResult(String jsonResult);
        void onError(String error);
    }

    public IntentEngine(Context context) {
        this.context = context;
        initializeLlm();
    }

    private void initializeLlm() {
        // In a real app, the model would be downloaded or pre-installed.
        // For this prototype, we point to a local path.
        String modelPath = "/data/local/tmp/llm/gemma-2b-it-gpu-int4.bin";
        
        File modelFile = new File(modelPath);
        if (!modelFile.exists()) {
            // Fallback: If model doesn't exist, we'll use a mock engine for demonstration.
            return;
        }

        LlmInferenceOptions options = LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(512)
                .setTopK(40)
                .setTemperature(0.8f)
                .build();

        try {
            llmInference = LlmInference.createFromOptions(context, options);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void processIntent(String input, IntentCallback callback) {
        if (llmInference == null) {
            // Mock engine for demonstration if LLM is not initialized
            mockProcessIntent(input, callback);
            return;
        }

        String systemPrompt = "You are FocusOS, a minimalist mobile assistant. Decode user intent into JSON. " +
                "Actions: LAUNCH_APP(package), CALL(number), SMS(number, message), SEARCH(query). " +
                "Example: 'Call Mom' -> {\"action\": \"CALL\", \"target\": \"Mom\"}. " +
                "User input: " + input;

        new Thread(() -> {
            try {
                String result = llmInference.generateResponse(systemPrompt);
                mainHandler.post(() -> callback.onResult(result));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        }).start();
    }

    private void mockProcessIntent(String input, IntentCallback callback) {
        // Simple heuristic-based mock for demonstration
        String lowerInput = input.toLowerCase();
        String json;

        if (lowerInput.contains("call")) {
            json = "{\"action\": \"CALL\", \"target\": \"" + input.replace("call", "").trim() + "\"}";
        } else if (lowerInput.contains("message") || lowerInput.contains("sms")) {
            json = "{\"action\": \"SMS\", \"target\": \"\", \"extra\": \"" + input + "\"}";
        } else if (lowerInput.contains("open") || lowerInput.contains("launch")) {
            String app = input.replace("open", "").replace("launch", "").trim();
            json = "{\"action\": \"LAUNCH_APP\", \"target\": \"" + app + "\"}";
        } else {
            json = "{\"action\": \"SEARCH\", \"target\": \"" + input + "\"}";
        }

        mainHandler.post(() -> callback.onResult(json));
    }
}
