package pl.zdrowiedzieci;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Przypomnienia o lekach. Strona przekazuje listę przypisanych leków (godziny, zakres dat)
 * oraz listę już podanych dawek; tutaj liczymy najbliższą dawkę i ustawiamy jeden budzik.
 * Gdy budzik zadzwoni, pokazujemy powiadomienia dla wszystkich dawek z tej chwili i ustawiamy następny.
 */
final class Reminders {
    static final String CHANNEL = "leki";
    static final String ACTION_GIVEN = "pl.zdrowiedzieci.GIVEN";
    private static final String PREFS = "reminders";

    private Reminders() { }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** Dane ze strony: {"plans":[{id,title,text,times[],start,end,stop,from}], "done":["planId|YYYY-MM-DDTHH:MM", ...]} */
    static synchronized void setData(Context c, String json) {
        prefs(c).edit().putString("data", json).apply();
        try {
            // powiadomienia o dawkach już podanych (np. na drugim telefonie) – usuń
            JSONArray done = new JSONObject(json).optJSONArray("done");
            NotificationManagerCompat nm = NotificationManagerCompat.from(c);
            if (done != null) for (int i = 0; i < done.length(); i++) nm.cancel(done.getString(i).hashCode());
        } catch (Exception ignored) { }
        schedule(c);
    }

    static String fmtDate(Calendar d) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d", d.get(Calendar.YEAR), d.get(Calendar.MONTH) + 1, d.get(Calendar.DAY_OF_MONTH));
    }

    static String nowLocal() {
        Calendar n = Calendar.getInstance();
        return fmtDate(n) + String.format(Locale.ROOT, "T%02d:%02d", n.get(Calendar.HOUR_OF_DAY), n.get(Calendar.MINUTE));
    }

    static long toMillis(String slot) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(slot.substring(0, 4)), Integer.parseInt(slot.substring(5, 7)) - 1, Integer.parseInt(slot.substring(8, 10)),
                Integer.parseInt(slot.substring(11, 13)), Integer.parseInt(slot.substring(14, 16)), 0);
        return c.getTimeInMillis();
    }

    /** Jedna zaplanowana dawka. */
    static final class Slot {
        String planId, key, slot, title, text;
        long at;
    }

    /** Dawki z zakresu dni [dzisiaj-1, dzisiaj+2], które nie zostały jeszcze podane. */
    static List<Slot> slots(Context c) {
        List<Slot> out = new ArrayList<>();
        try {
            JSONObject data = new JSONObject(prefs(c).getString("data", "{}"));
            Set<String> done = new HashSet<>();
            JSONArray d = data.optJSONArray("done");
            if (d != null) for (int i = 0; i < d.length(); i++) done.add(d.getString(i));
            done.addAll(prefs(c).getStringSet("doneLocal", new HashSet<>()));
            JSONArray plans = data.optJSONArray("plans");
            if (plans == null) return out;
            for (int i = 0; i < plans.length(); i++) {
                JSONObject p = plans.getJSONObject(i);
                String id = p.getString("id"), start = p.optString("start"), end = p.optString("end"), stop = p.optString("stop"), from = p.optString("from");
                JSONArray times = p.optJSONArray("times");
                if (times == null) continue;
                for (int off = -1; off <= 2; off++) {
                    Calendar day = Calendar.getInstance();
                    day.add(Calendar.DAY_OF_MONTH, off);
                    String ds = fmtDate(day);
                    if (ds.compareTo(start) < 0 || (!end.isEmpty() && ds.compareTo(end) > 0)) continue;
                    for (int t = 0; t < times.length(); t++) {
                        String slot = ds + "T" + times.getString(t);
                        if (!stop.isEmpty() && slot.compareTo(stop) >= 0) continue;
                        if (!from.isEmpty() && slot.compareTo(from) < 0) continue;
                        String key = id + "|" + slot;
                        if (done.contains(key)) continue;
                        Slot s = new Slot();
                        s.planId = id; s.key = key; s.slot = slot; s.at = toMillis(slot);
                        s.title = p.optString("title", "Lek"); s.text = p.optString("text", "");
                        out.add(s);
                    }
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    /** Ustaw budzik na najbliższą niepodaną dawkę. */
    static synchronized void schedule(Context c) {
        long now = System.currentTimeMillis(), next = Long.MAX_VALUE;
        for (Slot s : slots(c)) if (s.at > now && s.at < next) next = s.at;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (next == Long.MAX_VALUE) return;
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
    }

    /** Pokaż powiadomienia o dawkach z ostatnich 15 minut, o których jeszcze nie powiadomiono. */
    static synchronized void fire(Context c) {
        long now = System.currentTimeMillis();
        SharedPreferences p = prefs(c);
        Set<String> notified = new HashSet<>(p.getStringSet("notified", new HashSet<>()));
        for (Slot s : slots(c)) {
            if (s.at > now + 30_000 || s.at < now - 15 * 60_000 || notified.contains(s.key)) continue;
            notify(c, s);
            notified.add(s.key);
        }
        // nie trzymaj w nieskończoność: zostaw tylko wpisy z ostatnich 3 dni
        Calendar lim = Calendar.getInstance();
        lim.add(Calendar.DAY_OF_MONTH, -3);
        String limS = fmtDate(lim);
        Set<String> keep = new HashSet<>();
        for (String k : notified) { int i = k.indexOf('|'); if (i > 0 && k.substring(i + 1).compareTo(limS) >= 0) keep.add(k); }
        p.edit().putStringSet("notified", keep).apply();
        schedule(c);
    }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Przypomnienia o lekach", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Godziny podania przypisanych leków");
            ch.enableVibration(true);
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }

    static void notify(Context c, Slot s) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        ensureChannel(c);
        int id = s.key.hashCode();
        Intent open = new Intent(c, MainActivity.class).putExtra("hash", "#/meds").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent given = new Intent(c, ActionReceiver.class).setAction(ACTION_GIVEN).putExtra("planId", s.planId).putExtra("slot", s.slot).putExtra("key", s.key);
        PendingIntent givenPi = PendingIntent.getBroadcast(c, id, given, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String body = (s.text.isEmpty() ? "" : s.text + " · ") + "godz. " + s.slot.substring(11);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(s.title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(0, "Podano ✓", givenPi);
        try { NotificationManagerCompat.from(c).notify(id, b.build()); } catch (SecurityException ignored) { }
    }

    /** Kliknięto „Podano” w powiadomieniu: zapamiętaj, strona dopisze dawkę przy najbliższym otwarciu. */
    static synchronized void markGiven(Context c, String planId, String slot, String key) {
        SharedPreferences p = prefs(c);
        try {
            JSONArray g = new JSONArray(p.getString("given", "[]"));
            g.put(new JSONObject().put("planId", planId).put("slot", slot).put("at", nowLocal()));
            Set<String> doneLocal = new HashSet<>(p.getStringSet("doneLocal", new HashSet<>()));
            doneLocal.add(key);
            p.edit().putString("given", g.toString()).putStringSet("doneLocal", doneLocal).apply();
        } catch (Exception ignored) { }
        NotificationManagerCompat.from(c).cancel(key.hashCode());
        schedule(c);
    }

    /** Odbierz (i wyczyść) dawki oznaczone w powiadomieniach. */
    static synchronized String takeGiven(Context c) {
        SharedPreferences p = prefs(c);
        String g = p.getString("given", "[]");
        p.edit().putString("given", "[]").putStringSet("doneLocal", new HashSet<>()).apply();
        return g;
    }
}
