package pl.zdrowiedzieci;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Budzik na godzinę dawki leku. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Reminders.fire(c);
    }
}
