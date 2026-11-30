package com.khushi.ai;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebChromeClient;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AppLauncherPlugin.class);
        super.onCreate(savedInstanceState);

        // Poori screen (status bar + nav bar chhupa ke), screen on rahe
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.hide(WindowInsetsCompat.Type.systemBars());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        // Camera / mic: runtime permission maango
        java.util.ArrayList<String> pl = new java.util.ArrayList<>();
        pl.add(Manifest.permission.CAMERA);
        pl.add(Manifest.permission.RECORD_AUDIO);
        pl.add(Manifest.permission.READ_CONTACTS);
        pl.add(Manifest.permission.CALL_PHONE);
        pl.add(Manifest.permission.ACCESS_FINE_LOCATION);
        pl.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (android.os.Build.VERSION.SDK_INT >= 33) pl.add(Manifest.permission.POST_NOTIFICATIONS);
        String[] perms = pl.toArray(new String[0]);
        boolean need = false;
        for (String p : perms) if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) need = true;
        if (need) ActivityCompat.requestPermissions(this, perms, 77);

        // WebView ko camera/mic ka access do (getUserMedia)
        WebView wv = getBridge().getWebView();
        wv.getSettings().setMediaPlaybackRequiresUserGesture(false);
        // Do ungli se pinch zoom in/out aur khiskana (left/right/up/down)
        wv.getSettings().setSupportZoom(true);
        wv.getSettings().setBuiltInZoomControls(true);
        wv.getSettings().setDisplayZoomControls(false);
        wv.getSettings().setUseWideViewPort(true);
        wv.setWebChromeClient(new BridgeWebChromeClient(getBridge()) {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            c.hide(WindowInsetsCompat.Type.systemBars());
        }
    }
}
