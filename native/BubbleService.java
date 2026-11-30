package com.khushi.ai;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.graphics.BitmapFactory;
import android.graphics.Bitmap;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

// Minimize karne par sirf arc reactor ka floating bubble dikhata hai.
// Bubble par tap = Khushi wapas full screen. Drag karke kahin bhi rakh sakte ho.
public class BubbleService extends Service {
    private WindowManager wm;
    private View bubble;

    // ===== v2.9.2: bubble ke time peeche bhi sunna =====
    private static BubbleService inst;
    private final Handler h = new Handler(Looper.getMainLooper());
    private SpeechRecognizer sr;
    private boolean stopped = true, paused = false, on = false;

    static void pauseListen() {
        final BubbleService s = inst;
        if (s != null) s.h.post(new Runnable() { public void run() { s.paused = true; s.killSr(); } });
    }
    static void resumeListen() {
        final BubbleService s = inst;
        if (s != null) s.h.postDelayed(new Runnable() { public void run() { s.paused = false; s.startSr(); } }, 700);
    }
    private void again(long ms) {
        h.postDelayed(new Runnable() { public void run() { startSr(); } }, ms);
    }
    private void killSr() {
        on = false;
        if (sr != null) { try { sr.cancel(); sr.destroy(); } catch (Exception e) { } sr = null; }
    }
    private void startSr() {
        if (stopped || paused || on) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        try {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { }
                public void onBeginningOfSpeech() { }
                public void onRmsChanged(float v) { }
                public void onBufferReceived(byte[] b) { }
                public void onEndOfSpeech() { }
                public void onPartialResults(Bundle b) { }
                public void onEvent(int t, Bundle b) { }
                public void onError(int e) { killSr(); again(e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 1500 : 400); }
                public void onResults(Bundle b) {
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    killSr();
                    if (r != null && !r.isEmpty() && r.get(0) != null && !r.get(0).trim().isEmpty()) AppLauncherPlugin.bgHeard(r.get(0));
                    again(400);
                }
            });
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            on = true;
            sr.startListening(i);
        } catch (Exception e) { killSr(); again(2000); }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        showBubble();
        inst = this; stopped = false; startSr();
        return START_STICKY;
    }

    private void startAsForeground() {
        String ch = "khushi_bg";
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(ch, "Khushi AI", NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
        b.setContentTitle("Khushi AI chal rahi hai").setContentText("Wapas aane ke liye dabao")
         .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentIntent(pi).setOngoing(true);
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(1, b.build(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(1, b.build());
        } catch (Exception e) {
            // mic permission na ho to bina type ke chalao
            try { startForeground(1, b.build()); } catch (Exception e2) { }
        }
    }

    private void showBubble() {
        if (bubble != null) return;
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) return;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        int size = (int) (84 * getResources().getDisplayMetrics().density);

        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#CC080204"));
        bg.setStroke(4, Color.parseColor("#FF2A45"));
        box.setBackground(bg);
        box.setClipToOutline(true);

        ImageView iv = new ImageView(this);
        try {
            Bitmap bm = BitmapFactory.decodeStream(getAssets().open("public/icon-192.png"));
            iv.setImageBitmap(bm);
        } catch (Exception e) { /* icon na mile to sirf ring dikhegi */ }
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int pad = size / 10;
        box.addView(iv, new FrameLayout.LayoutParams(size, size));
        iv.setPadding(pad, pad, pad, pad);

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(size, size, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20; lp.y = 300;

        box.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy; float tx, ty; boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN: sx = lp.x; sy = lp.y; tx = e.getRawX(); ty = e.getRawY(); moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - tx, dy = e.getRawY() - ty;
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true;
                        lp.x = sx + (int) dx; lp.y = sy + (int) dy; wm.updateViewLayout(bubble, lp); return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            Intent open = new Intent(BubbleService.this, MainActivity.class);
                            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                            startActivity(open);
                        }
                        return true;
                }
                return false;
            }
        });
        bubble = box;
        wm.addView(bubble, lp);
    }

    @Override
    public void onDestroy() {
        if (bubble != null && wm != null) { try { wm.removeView(bubble); } catch (Exception e) {} }
        bubble = null;
        stopped = true; inst = null; killSr();
        super.onDestroy();
    }
}
