package com.domainradar.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Shows the exact error text after a crash and lets the user copy it. */
public class CrashActivity extends AppCompatActivity {

    public static final String EXTRA_ERROR = "error";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crash);

        String raw = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_ERROR);
        final String text = (raw == null || raw.isEmpty()) ? "خطأ غير معروف" : raw;

        TextView error = findViewById(R.id.errorText);
        error.setText(text);

        findViewById(R.id.copy).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Domain Radar crash", text));
                Ui.toast(this, "اتنسخ. ابعتهولنا.");
            }
        });
        findViewById(R.id.close).setOnClickListener(v -> {
            finishAffinity();
        });
    }
}
