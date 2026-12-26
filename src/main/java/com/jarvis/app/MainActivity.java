package com.jarvis.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 1);
        Button btn = new Button(this);
        btn.setText("Jarvis chalu karo (Accessibility)");
        btn.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        setContentView(btn);
    }
}
