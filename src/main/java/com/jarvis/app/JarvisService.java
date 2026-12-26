package com.jarvis.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Bundle;
import android.speech.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class JarvisService extends AccessibilityService {
    private SpeechRecognizer sr;
    private Button bubble;
    private String pending;

    @Override
    protected void onServiceConnected() {
        bubble = new Button(this);
        bubble.setText("J");
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                150, 150,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(bubble, p);
        bubble.setOnClickListener(v -> listen());
    }

    private void listen() {
        if (sr != null) sr.destroy();
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(new RecognitionListener() {
            public void onResults(Bundle r) {
                bubble.setText("J");
                run(r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .get(0).toLowerCase().trim());
            }
            public void onError(int e) { bubble.setText("J"); say("Sunai nahi diya " + e); }
            public void onReadyForSpeech(Bundle b) { bubble.setText("..."); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float f) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int i, Bundle b) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        sr.startListening(i);
    }

    private boolean blocked() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null) return true;
        String p = root.getPackageName().toString().toLowerCase();
        for (String k : new String[]{"paisa", "phonepe", "paytm", "upi", "pay",
                "bank", "wallet", "sbi", "icici", "hdfc", "axis", "kotak",
                "bhim", "cred", "amazon"}) {
            if (p.contains(k)) return true;
        }
        return false;
    }

    private void run(String c) {
        say(c);
        if (c.equals("haan") || c.equals("yes")) {
            if (pending != null && !blocked()) tap(pending);
            pending = null;
            return;
        }
        pending = null;
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (c.contains("torch")) {
            try {
                CameraManager m = (CameraManager) getSystemService(CAMERA_SERVICE);
                m.setTorchMode(m.getCameraIdList()[0],
                        !(c.contains("off") || c.contains("band")));
            } catch (Exception e) { say("Torch nahi chali"); }
        } else if (c.contains("volume")) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    c.contains("down") || c.contains("kam")
                            ? AudioManager.ADJUST_LOWER : AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI);
        } else if (c.equals("home")) {
            performGlobalAction(GLOBAL_ACTION_HOME);
        } else if (c.equals("back")) {
            performGlobalAction(GLOBAL_ACTION_BACK);
        } else if (c.startsWith("open ") || c.endsWith(" kholo")) {
            open(c.replace("open ", "").replace(" kholo", "").trim());
        } else if (blocked()) {
            say("Yahan control band hai");
        } else if (c.contains("scroll")) {
            swipe(c.contains("up") || c.contains("upar"));
        } else if (c.startsWith("tap ") || c.startsWith("click ")) {
            String t = c.substring(c.indexOf(' ') + 1);
            if (t.matches(".*(send|delete|call|pay|buy|order).*")) {
                pending = t;
                say("Pakka? J daba kar haan bolo");
            } else tap(t);
        } else if (c.startsWith("type ")) {
            type(c.substring(5));
        } else say("Ye command nahi aati");
    }

    private void open(String name) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            if (!name.isEmpty()
                    && r.loadLabel(pm).toString().toLowerCase().contains(name)) {
                startActivity(pm.getLaunchIntentForPackage(r.activityInfo.packageName)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
        }
        say("App nahi mila");
    }

    private void swipe(boolean up) {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Path path = new Path();
        path.moveTo(w / 2f, h * (up ? 0.3f : 0.7f));
        path.lineTo(w / 2f, h * (up ? 0.7f : 0.3f));
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 300))
                .build(), null, null);
    }

    private void tap(String text) {
        for (AccessibilityNodeInfo n :
                getRootInActiveWindow().findAccessibilityNodeInfosByText(text)) {
            while (n != null && !n.isClickable()) n = n.getParent();
            if (n != null) {
                n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                return;
            }
        }
        say("Button nahi mila");
    }

    private void type(String text) {
        AccessibilityNodeInfo n =
                getRootInActiveWindow().findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (n == null) { say("Pehle typing box par tap karo"); return; }
        Bundle a = new Bundle();
        a.putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, a);
    }

    private void say(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
}
