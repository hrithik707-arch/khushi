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

// Minimize karne par sirf arc reactor ka floating bubble dikhata hai.
// Bubble par tap = Khushi wapas full screen. Drag karke kahin bhi rakh sakte ho.
public class BubbleService extends Service {
    private WindowManager wm;
    private View bubble;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        showBubble();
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
        super.onDestroy();
    }
}
