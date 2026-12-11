package pl.zdrowiedzieci;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Przycisk „Podano ✓” w powiadomieniu. */
public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!Reminders.ACTION_GIVEN.equals(i.getAction())) return;
        String planId = i.getStringExtra("planId"), slot = i.getStringExtra("slot"), key = i.getStringExtra("key");
        if (planId == null || slot == null || key == null) return;
        Reminders.markGiven(c, planId, slot, key);
        MainActivity.notifyGiven();
    }
}
