package com.khushi.ai;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;
import android.os.Build;
import android.content.Context;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.provider.AlarmClock;
import android.net.Uri;
import android.accessibilityservice.AccessibilityService;
import java.util.List;
import java.util.Locale;

@CapacitorPlugin(name = "AppLauncher")
public class AppLauncherPlugin extends Plugin {

    @PluginMethod
    public void list(PluginCall call) {
        PackageManager pm = getContext().getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        JSArray arr = new JSArray();
        for (ResolveInfo ri : apps) {
            JSObject o = new JSObject();
            o.put("name", ri.loadLabel(pm).toString());
            o.put("pkg", ri.activityInfo.packageName);
            arr.put(o);
        }
        JSObject res = new JSObject();
        res.put("apps", arr);
        call.resolve(res);
    }

    @PluginMethod
    public void open(PluginCall call) {
        String pkg = call.getString("pkg");
        if (pkg == null) { call.reject("pkg missing"); return; }
        Intent i = getContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) { call.reject("not installed"); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    // Phone ko home screen par bhejta hai (app background me chalti rehti hai)
    @PluginMethod
    public void minimize(PluginCall call) {
        getActivity().moveTaskToBack(true);
        call.resolve();
    }

    @PluginMethod
    public void canOverlay(PluginCall call) {
        JSObject r = new JSObject();
        r.put("granted", Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(getContext()));
        call.resolve(r);
    }

    @PluginMethod
    public void askOverlay(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getContext().getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    // Floating arc reactor bubble (service) on/off
    @PluginMethod
    public void bubble(PluginCall call) {
        boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        Context c = getContext();
        Intent s = new Intent(c, BubbleService.class);
        if (on) {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
        } else {
            c.stopService(s);
        }
        call.resolve();
    }

    // ===== v2.6: phone ki apni awaaz (WebView ki speechSynthesis chup ho to ye bolegi) =====
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private PluginCall speakCall = null;
    private String curUtt = "";

    // v2.9.2: bubble ke time service ne jo suna wo JS tak bhejta hai
    static AppLauncherPlugin self;
    static void bgHeard(String t) {
        AppLauncherPlugin p = self;
        if (p == null) return;
        com.getcapacitor.JSObject o = new com.getcapacitor.JSObject();
        o.put("text", t);
        p.notifyListeners("bgHeard", o);
    }

    @Override
    public void load() {
        self = this;
        tts = new TextToSpeech(getContext(), new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) { ttsReady = (status == TextToSpeech.SUCCESS); }
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { finishSpeak(id, null); }
            @Override public void onStop(String id, boolean interrupted) { finishSpeak(id, null); }
            @Override public void onError(String id) { finishSpeak(id, "tts error"); }
        });
    }

    private synchronized void finishSpeak(String id, String err) {
        BubbleService.resumeListen();
        if (speakCall != null && id != null && id.equals(curUtt)) {
            PluginCall c = speakCall;
            speakCall = null;
            if (err != null) c.reject(err); else c.resolve();
        }
    }

    @PluginMethod
    public void speak(PluginCall call) {
        String text = call.getString("text", "");
        if (text == null || text.trim().isEmpty()) { call.resolve(); return; }
        if (!ttsReady || tts == null) { call.reject("tts not ready"); return; }
        if (text.length() > 3900) text = text.substring(0, 3900);
        String lang = call.getString("lang", "hi-IN");
        float rate = call.getFloat("rate", 1.0f);
        float pitch = call.getFloat("pitch", 1.0f);
        String[] lp = lang.split("-");
        Locale loc = lp.length > 1 ? new Locale(lp[0], lp[1]) : new Locale(lp[0]);
        int r = tts.setLanguage(loc);
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.getDefault());
        }
        tts.setSpeechRate(rate);
        tts.setPitch(pitch);
        synchronized (this) {
            if (speakCall != null) { PluginCall old = speakCall; speakCall = null; old.resolve(); }
            curUtt = "k" + System.nanoTime();
            speakCall = call;
        }
        BubbleService.pauseListen();
        int res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, curUtt);
        if (res != TextToSpeech.SUCCESS) { finishSpeak(curUtt, "tts speak failed"); }
    }

    @PluginMethod
    public void stopSpeak(PluginCall call) {
        try { if (tts != null) tts.stop(); } catch (Exception e) { }
        call.resolve();
    }

    // ===== v2.6: calculator me bolke type karwana (Accessibility Service chahiye) =====
    @PluginMethod
    public void calcEnabled(PluginCall call) {
        JSObject r = new JSObject();
        r.put("on", CalcAccessibilityService.instance != null);
        call.resolve(r);
    }

    @PluginMethod
    public void askAccess(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    @PluginMethod
    public void calc(final PluginCall call) {
        final String expr = call.getString("expr");
        final String pkg = call.getString("pkg");
        final CalcAccessibilityService s = CalcAccessibilityService.instance;
        if (expr == null || pkg == null) { call.reject("expr/pkg missing"); return; }
        if (s == null) { call.reject("accessibility off"); return; }
        Intent i = getContext().getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) { call.reject("calculator not installed"); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        final Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override public void run() {
                s.run(expr, pkg, new CalcAccessibilityService.Done() {
                    @Override public void onDone(final String err) {
                        // 2 second jawab screen par dikhne do, phir Khushi wapas
                        h.postDelayed(new Runnable() {
                            @Override public void run() {
                                try {
                                    Intent b = new Intent(getContext(), MainActivity.class);
                                    b.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                                    s.startActivity(b);
                                } catch (Exception e) { }
                                if (err != null) call.reject(err); else call.resolve();
                            }
                        }, 2200);
                    }
                });
            }
        }, 1300);
    }

    // ===================== v2.7 =====================
    private void goBackToKhushi(final Handler h, long delay) {
        h.postDelayed(new Runnable() { @Override public void run() {
            try {
                Intent b = new Intent(getContext(), MainActivity.class);
                b.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                getContext().startActivity(b);
            } catch (Exception e) { }
        }}, delay);
    }

    private CalcAccessibilityService svcOrReject(PluginCall call) {
        CalcAccessibilityService s = CalcAccessibilityService.instance;
        if (s == null) call.reject("accessibility off");
        return s;
    }

    // ---- Alarm (bina Accessibility ke, seedha clock app me set) ----
    @PluginMethod
    public void setAlarm(PluginCall call) {
        Integer hh = call.getInt("hour"), mm = call.getInt("minute");
        String msg = call.getString("message", "Khushi alarm");
        if (hh == null || mm == null) { call.reject("hour/minute missing"); return; }
        Intent i = new Intent(AlarmClock.ACTION_SET_ALARM);
        i.putExtra(AlarmClock.EXTRA_HOUR, hh);
        i.putExtra(AlarmClock.EXTRA_MINUTES, mm);
        i.putExtra(AlarmClock.EXTRA_MESSAGE, msg);
        i.putExtra(AlarmClock.EXTRA_SKIP_UI, true);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { getContext().startActivity(i); call.resolve(); }
        catch (Exception e) { call.reject("alarm set nahi hua"); }
    }

    // ---- YouTube: search karo aur pehla video chalao ----
    @PluginMethod
    public void youtubePlay(final PluginCall call) {
        final String q = call.getString("query");
        final boolean latest = Boolean.TRUE.equals(call.getBoolean("latest", false));
        if (q == null || q.trim().isEmpty()) { call.reject("query missing"); return; }
        final CalcAccessibilityService s = svcOrReject(call);
        if (s == null) return;
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q) + (latest ? "&sp=CAI%253D" : "")));
        i.setPackage("com.google.android.youtube");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { getContext().startActivity(i); }
        catch (Exception e) { call.reject("youtube nahi mila"); return; }
        s.youtubePlayFirst("com.google.android.youtube", new CalcAccessibilityService.Done() {
            @Override public void onDone(String err) { if (err != null) call.reject(err); else call.resolve(); }
        });
    }

    // ---- WhatsApp: pehle sirf message likho (bhejna nahi) ----
    @PluginMethod
    public void waFill(final PluginCall call) {
        String phone = call.getString("phone", "");
        final String text = call.getString("text", "");
        final CalcAccessibilityService s = svcOrReject(call);
        if (s == null) return;
        String url = "https://wa.me/" + phone.replaceAll("[^0-9]", "") + "?text=" + Uri.encode(text);
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.setPackage("com.whatsapp");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { getContext().startActivity(i); }
        catch (Exception e) { call.reject("whatsapp nahi mila"); return; }
        // wa.me link message box me text pehle se bhar deta hai; bas screen aane tak ruko
        s.whenIn("com.whatsapp", 0, new CalcAccessibilityService.Job() {
            public String go(android.view.accessibility.AccessibilityNodeInfo r) { return null; }
        }, new CalcAccessibilityService.Done() {
            @Override public void onDone(String err) { if (err != null) call.reject(err); else call.resolve(); }
        });
    }

    // ---- WhatsApp: haan kehne par bhejo ----
    @PluginMethod
    public void waSend(final PluginCall call) {
        final CalcAccessibilityService s = svcOrReject(call);
        if (s == null) return;
        final Handler h = new Handler(Looper.getMainLooper());
        s.whatsappSend("com.whatsapp", new CalcAccessibilityService.Done() {
            @Override public void onDone(String err) {
                goBackToKhushi(h, 1500);
                if (err != null) call.reject(err); else call.resolve();
            }
        });
    }

    // ---- Settings: kisi cheez ka page kholo, phir naam se toggle dabao ----
    @PluginMethod
    public void settingsDo(final PluginCall call) {
        String page = call.getString("page", "");   // wifi, bluetooth, display, sound, battery, airplane, location, main
        final String label = call.getString("label", "");
        final CalcAccessibilityService s = svcOrReject(call);
        if (s == null) return;
        String act = Settings.ACTION_SETTINGS;
        if (page.equals("wifi")) act = Settings.ACTION_WIFI_SETTINGS;
        else if (page.equals("bluetooth")) act = Settings.ACTION_BLUETOOTH_SETTINGS;
        else if (page.equals("display")) act = Settings.ACTION_DISPLAY_SETTINGS;
        else if (page.equals("sound")) act = Settings.ACTION_SOUND_SETTINGS;
        else if (page.equals("battery")) act = Intent.ACTION_POWER_USAGE_SUMMARY;
        else if (page.equals("airplane")) act = Settings.ACTION_AIRPLANE_MODE_SETTINGS;
        else if (page.equals("location")) act = Settings.ACTION_LOCATION_SOURCE_SETTINGS;
        Intent i = new Intent(act);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { getContext().startActivity(i); }
        catch (Exception e) { call.reject("settings page nahi khula"); return; }
        final Handler h = new Handler(Looper.getMainLooper());
        if (label.isEmpty()) { call.resolve(); return; }   // sirf page kholna tha
        s.settingsToggle(label, new CalcAccessibilityService.Done() {
            @Override public void onDone(String err) {
                goBackToKhushi(h, 1800);
                if (err != null) call.reject(err); else call.resolve();
            }
        });
    }

    // ---- Phone band karo (power menu me "Power off" dabana) ----
    @PluginMethod
    public void powerOff(final PluginCall call) {
        final CalcAccessibilityService s = svcOrReject(call);
        if (s == null) return;
        s.powerOff(new CalcAccessibilityService.Done() {
            @Override public void onDone(String err) { if (err != null) call.reject(err); else call.resolve(); }
        });
    }

    // ===== v2.8: Do Not Disturb (raat 10 se subah 4) =====
    @PluginMethod
    public void dndStatus(PluginCall call) {
        JSObject r = new JSObject();
        r.put("access", DndScheduler.hasAccess(getContext()));
        call.resolve(r);
    }

    @PluginMethod
    public void dndAskAccess(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    @PluginMethod
    public void dndSchedule(PluginCall call) {
        int onH = call.getInt("onHour", 22), onM = call.getInt("onMinute", 0);
        int offH = call.getInt("offHour", 4), offM = call.getInt("offMinute", 0);
        DndScheduler.schedule(getContext(), onH, onM, offH, offM);
        JSObject r = new JSObject();
        r.put("access", DndScheduler.hasAccess(getContext()));
        call.resolve(r);
    }

    @PluginMethod
    public void dndCancel(PluginCall call) {
        DndScheduler.cancel(getContext());
        call.resolve();
    }

    // ===== v2.9: phone contacts, call, WhatsApp ke aaye message =====
    @PluginMethod
    public void contactFind(PluginCall call) {
        String name = call.getString("name");
        if (name == null || name.trim().isEmpty()) { call.reject("name missing"); return; }
        if (getContext().checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            call.reject("contacts permission nahi hai");
            return;
        }
        JSArray arr = new JSArray();
        android.database.Cursor cur = null;
        try {
            cur = getContext().getContentResolver().query(
                android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                    android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER},
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                new String[]{"%" + name.trim() + "%"},
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            while (cur != null && cur.moveToNext() && arr.length() < 8) {
                JSObject o = new JSObject();
                o.put("name", cur.getString(0));
                o.put("number", cur.getString(1));
                arr.put(o);
            }
        } catch (Exception e) {
            call.reject("contacts nahi padh paayi: " + e.getMessage());
            return;
        } finally {
            if (cur != null) cur.close();
        }
        JSObject r = new JSObject();
        r.put("matches", arr);
        call.resolve(r);
    }

    @PluginMethod
    public void callNumber(PluginCall call) {
        String ph = call.getString("phone");
        if (ph == null || ph.trim().isEmpty()) { call.reject("phone missing"); return; }
        boolean can = getContext().checkSelfPermission(android.Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        Intent i = new Intent(can ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.parse("tel:" + ph.trim()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
        } catch (Exception e) {
            call.reject("call nahi lag paya: " + e.getMessage());
            return;
        }
        JSObject r = new JSObject();
        r.put("direct", can);
        call.resolve(r);
    }

    private boolean notifAccess() {
        try {
            return androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(getContext()).contains(getContext().getPackageName());
        } catch (Exception e) { return false; }
    }

    @PluginMethod
    public void waInbox(PluginCall call) {
        JSObject r = new JSObject();
        r.put("access", notifAccess());
        String raw = getContext().getSharedPreferences("khushi_wa", Context.MODE_PRIVATE).getString("inbox", "[]");
        try { r.put("items", new JSArray(raw)); } catch (Exception e) { r.put("items", new JSArray()); }
        call.resolve(r);
    }

    @PluginMethod
    public void notifAccessAsk(PluginCall call) {
        Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    // ===== v2.9.1: app ki apni Notifications ON/OFF page =====
    @PluginMethod
    public void appNotifOn(PluginCall call) {
        JSObject r = new JSObject();
        r.put("on", androidx.core.app.NotificationManagerCompat.from(getContext()).areNotificationsEnabled());
        call.resolve(r);
    }

    @PluginMethod
    public void askAppNotif(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        i.putExtra(Settings.EXTRA_APP_PACKAGE, getContext().getPackageName());
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }
}
