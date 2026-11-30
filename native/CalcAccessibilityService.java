package com.khushi.ai;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

// v2.7: Sirf tab kaam karta hai jab Khushi khud bole. Baaki time kuch nahi padhta, kuch nahi karta.
public class CalcAccessibilityService extends AccessibilityService {
    public interface Done { void onDone(String error); }

    static volatile CalcAccessibilityService instance;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override protected void onServiceConnected() { instance = this; }
    @Override public boolean onUnbind(Intent i) { instance = null; return super.onUnbind(i); }
    @Override public void onDestroy() { instance = null; super.onDestroy(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    // ===================== CALCULATOR (v2.6, wahi) =====================
    void run(String expr, String pkg, Done cb) {
        List<String> keys = new ArrayList<>();
        keys.add("C");
        for (char ch : expr.toCharArray()) keys.add(String.valueOf(ch));
        keys.add("=");
        step(keys, 0, 0, pkg, cb);
    }

    private void step(final List<String> keys, final int i, final int tries, final String pkg, final Done cb) {
        if (i >= keys.size()) { cb.onDone(null); return; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        boolean inCalc = root != null && root.getPackageName() != null && pkg.equals(root.getPackageName().toString());
        if (!inCalc) {
            if (tries > 15) { cb.onDone("calculator ki screen nahi mili"); return; }
            h.postDelayed(new Runnable() { public void run() { step(keys, i, tries + 1, pkg, cb); } }, 400);
            return;
        }
        String k = keys.get(i);
        boolean ok = press(root, k);
        if (!ok) {
            if (k.equals("C")) { step(keys, i + 1, 0, pkg, cb); return; }
            if (tries > 3) { cb.onDone("button '" + k + "' nahi mila"); return; }
            h.postDelayed(new Runnable() { public void run() { step(keys, i, tries + 1, pkg, cb); } }, 300);
            return;
        }
        h.postDelayed(new Runnable() { public void run() { step(keys, i + 1, 0, pkg, cb); } }, 300);
    }

    private String[] names(String k) {
        switch (k) {
            case "C": return new String[]{"AC", "C", "clear", "all clear", "clr"};
            case "+": return new String[]{"+", "plus", "add", "addition"};
            case "-": return new String[]{"-", "\u2212", "\u2013", "minus", "subtract", "subtraction"};
            case "*": return new String[]{"\u00d7", "x", "*", "multiply", "multiplication", "times"};
            case "/": return new String[]{"\u00f7", "/", "divide", "division", "divided by"};
            case "=": return new String[]{"=", "equals", "equal"};
            case ".": return new String[]{".", ",", "point", "dot", "decimal point"};
            default: return new String[]{k};
        }
    }

    private boolean press(AccessibilityNodeInfo root, String k) {
        for (String name : names(k)) {
            if (clickByName(root, name)) return true;
        }
        return false;
    }

    // ===================== v2.7: GENERIC HELPERS =====================
    // Screen par "name" wala text/description dhoondh ke click karta hai (exact match)
    boolean clickByName(AccessibilityNodeInfo root, String name) {
        if (root == null) return false;
        List<AccessibilityNodeInfo> found = new ArrayList<>();
        collect(root, name, found, true);
        return clickFirst(found);
    }

    // Screen par jis element ke text/description me "part" ho (contains) use click karta hai
    boolean clickByContains(AccessibilityNodeInfo root, String part) {
        if (root == null) return false;
        List<AccessibilityNodeInfo> found = new ArrayList<>();
        collect(root, part, found, false);
        return clickFirst(found);
    }

    private boolean clickFirst(List<AccessibilityNodeInfo> found) {
        for (AccessibilityNodeInfo n : found) {
            if (n.isClickable() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        }
        for (AccessibilityNodeInfo n : found) {
            AccessibilityNodeInfo p = n.getParent();
            int d = 0;
            while (p != null && d < 5) {
                if (p.isClickable() && p.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
                p = p.getParent();
                d++;
            }
        }
        return false;
    }

    private void collect(AccessibilityNodeInfo n, String name, List<AccessibilityNodeInfo> out, boolean exact) {
        if (n == null) return;
        CharSequence t = n.getText(), d = n.getContentDescription();
        String ts = t == null ? "" : t.toString().trim().toLowerCase();
        String ds = d == null ? "" : d.toString().trim().toLowerCase();
        String q = name.toLowerCase();
        boolean hit = exact ? (ts.equals(q) || ds.equals(q)) : ((!ts.isEmpty() && ts.contains(q)) || (!ds.isEmpty() && ds.contains(q)));
        if (hit) out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), name, out, exact);
    }

    // Pehla editable box (search / message box) dhoondhta hai
    private AccessibilityNodeInfo firstEditable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isEditable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = firstEditable(n.getChild(i));
            if (r != null) return r;
        }
        return null;
    }

    boolean typeText(AccessibilityNodeInfo root, String text) {
        AccessibilityNodeInfo e = firstEditable(root);
        if (e == null) return false;
        e.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return e.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    // Kisi bhi package ki screen aane tak rukta hai, phir job chalata hai
    interface Job { String go(AccessibilityNodeInfo root); } // null = ho gaya, string = error
    void whenIn(final String pkg, final int tries, final Job job, final Done cb) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        boolean ok = root != null && root.getPackageName() != null && pkg.equals(root.getPackageName().toString());
        if (!ok) {
            if (tries > 25) { cb.onDone("screen nahi mili"); return; }
            h.postDelayed(new Runnable() { public void run() { whenIn(pkg, tries + 1, job, cb); } }, 400);
            return;
        }
        cb.onDone(job.go(root));
    }

    void later(long ms, Runnable r) { h.postDelayed(r, ms); }
    AccessibilityNodeInfo root() { return getRootInActiveWindow(); }
    boolean pkgIs(AccessibilityNodeInfo r, String p) {
        return r != null && r.getPackageName() != null && r.getPackageName().toString().equals(p);
    }

    // ----- YouTube: search result me pehla video click -----
    void youtubePlayFirst(final String pkg, final Done cb) {
        step2Youtube(pkg, 0, cb);
    }
    private void step2Youtube(final String pkg, final int tries, final Done cb) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (!pkgIs(root, pkg)) {
            if (tries > 30) { cb.onDone("youtube ki screen nahi mili"); return; }
            h.postDelayed(new Runnable() { public void run() { step2Youtube(pkg, tries + 1, cb); } }, 500);
            return;
        }
        // result list ka pehla video: jiske description me "minutes"/"seconds"/"watch" ho
        String[] hints = {"minute", "second", "hour", "views", "play video", "\u092e\u093f\u0928\u091f", "\u0938\u0947\u0915\u0902\u0921"};
        for (String hnt : hints) {
            if (clickByContains(root, hnt)) { h.postDelayed(new Runnable() { public void run() { cb.onDone(null); } }, 800); return; }
        }
        if (tries > 30) { cb.onDone("pehla video nahi mila"); return; }
        h.postDelayed(new Runnable() { public void run() { step2Youtube(pkg, tries + 1, cb); } }, 600);
    }

    // ----- WhatsApp: message box me text daalo (bhejna alag step) -----
    void whatsappFill(final String pkg, final String text, final Done cb) {
        whenIn(pkg, 0, new Job() { public String go(AccessibilityNodeInfo r) {
            return typeText(r, text) ? null : "message box nahi mila";
        }}, cb);
    }
    void whatsappSend(final String pkg, final Done cb) {
        whenIn(pkg, 0, new Job() { public String go(AccessibilityNodeInfo r) {
            String[] names = {"Send", "\u092d\u0947\u091c\u0947\u0902"};
            for (String n : names) if (clickByName(r, n)) return null;
            return "send button nahi mila";
        }}, cb);
    }

    // ----- Power off: power menu kholo, "Power off" dabao -----
    void powerOff(final Done cb) {
        boolean ok = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG);
        if (!ok) { cb.onDone("power menu nahi khula"); return; }
        h.postDelayed(new Runnable() { public void run() { pressPowerOff(0, cb); } }, 1200);
    }
    private void pressPowerOff(final int tries, final Done cb) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        String[] names = {"Power off", "Power Off", "Shut down", "Switch off", "\u092a\u093e\u0935\u0930 \u0911\u092b"};
        if (root != null) {
            for (String n : names) {
                if (clickByName(root, n) || clickByContains(root, n)) { cb.onDone(null); return; }
            }
        }
        if (tries > 6) { cb.onDone("power off ka button nahi mila"); return; }
        h.postDelayed(new Runnable() { public void run() { pressPowerOff(tries + 1, cb); } }, 500);
    }

    // ----- Settings: kisi toggle ko naam se dabao (WiFi, Bluetooth ...) -----
    void settingsToggle(final String label, final Done cb) {
        whenIn("com.android.settings", 0, new Job() { public String go(AccessibilityNodeInfo r) {
            if (clickByContains(r, label)) return null;
            return "settings me '" + label + "' nahi mila";
        }}, cb);
    }
}
