package pl.zdrowiedzieci;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Po restarcie telefonu, aktualizacji aplikacji lub zmianie czasu – ustaw budzik ponownie. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Reminders.schedule(c);
    }
}
