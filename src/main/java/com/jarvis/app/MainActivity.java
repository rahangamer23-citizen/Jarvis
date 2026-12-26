package com.jarvis.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Button;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Button mic = new Button(this);
        mic.setText("Bolo");
        mic.setOnClickListener(v -> {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
            try {
                startActivityForResult(i, 1);
            } catch (Exception e) {
                say("Voice input nahi mila");
            }
        });
        setContentView(mic);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null) return;
        String cmd = data.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS).get(0).toLowerCase();
        say(cmd);
        if (cmd.contains("torch")) {
            try {
                CameraManager c = (CameraManager) getSystemService(CAMERA_SERVICE);
                c.setTorchMode(c.getCameraIdList()[0],
                        !(cmd.contains("off") || cmd.contains("band")));
            } catch (Exception e) {
                say("Torch nahi chali");
            }
            return;
        }
        String name = cmd.replace("open", "").replace("kholo", "").trim();
        if (name.isEmpty()) return;
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            if (r.loadLabel(pm).toString().toLowerCase().contains(name)) {
                startActivity(pm.getLaunchIntentForPackage(
                        r.activityInfo.packageName));
                return;
            }
        }
        say("App nahi mila");
    }

    private void say(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
