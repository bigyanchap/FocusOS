package com.focusos.launcher;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class FocusLauncherActivity extends Activity {

    private EditText searchBox;
    private ImageView iconPhone;
    private ImageView iconSms;
    private IntentEngine intentEngine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_focus_launcher);

        searchBox = findViewById(R.id.search_box);
        iconPhone = findViewById(R.id.icon_phone);
        iconSms = findViewById(R.id.icon_sms);

        // Initialize Intent Engine (LLM)
        intentEngine = new IntentEngine(this);

        // Handle search box input
        searchBox.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || 
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    processUserInput(searchBox.getText().toString());
                    return true;
                }
                return false;
            }
        });

        // Handle Phone icon click
        iconPhone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                startActivity(intent);
            }
        });

        // Handle SMS icon click
        iconSms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_APP_MESSAGING);
                startActivity(intent);
            }
        });
    }

    private void processUserInput(String input) {
        if (input.isEmpty()) return;

        Toast.makeText(this, "Processing: " + input, Toast.LENGTH_SHORT).show();
        
        // Asynchronously process with LLM
        intentEngine.processIntent(input, new IntentEngine.IntentCallback() {
            @Override
            public void onResult(String jsonResult) {
                runOnUiThread(() -> executeAction(jsonResult));
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> Toast.makeText(FocusLauncherActivity.this, "Error: " + error, Toast.LENGTH_LONG).show());
            }
        });
        
        searchBox.setText(""); // Clear input
    }

    private void executeAction(String jsonResult) {
        try {
            JSONObject json = new JSONObject(jsonResult);
            String action = json.optString("action", "SEARCH");
            String target = json.optString("target", "");

            switch (action) {
                case "LAUNCH_APP":
                    launchApp(target);
                    break;
                case "CALL":
                    makeCall(target);
                    break;
                case "SMS":
                    sendSms(target, json.optString("extra", ""));
                    break;
                case "SEARCH":
                default:
                    performWebSearch(target.isEmpty() ? jsonResult : target);
                    break;
            }
        } catch (Exception e) {
            performWebSearch(jsonResult);
        }
    }

    private void launchApp(String packageName) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent != null) {
            startActivity(intent);
        } else {
            // Fallback: search for the app name if package is not found
            performWebSearch("Open " + packageName);
        }
    }

    private void makeCall(String target) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        if (!target.isEmpty()) {
            intent.setData(Uri.parse("tel:" + target));
        }
        startActivity(intent);
    }

    private void sendSms(String target, String message) {
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("smsto:" + target));
        if (!message.isEmpty()) {
            intent.putExtra("sms_body", message);
        }
        startActivity(intent);
    }

    private void performWebSearch(String query) {
        Intent intent = new Intent(Intent.ACTION_WEB_SEARCH);
        intent.putExtra("query", query);
        startActivity(intent);
    }
}
