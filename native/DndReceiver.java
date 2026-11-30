package com.khushi.ai;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class DndReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        if (a == null) return;
        if (DndScheduler.ACT_ON.equals(a)) {
            DndScheduler.apply(c, true);
            DndScheduler.rescheduleFromPrefs(c);   // kal ke liye dobara
        } else if (DndScheduler.ACT_OFF.equals(a)) {
            DndScheduler.apply(c, false);
            DndScheduler.rescheduleFromPrefs(c);
        } else {
            // phone restart / app update / time badla: alarm dobara lagao
            DndScheduler.rescheduleFromPrefs(c);
        }
    }
}
