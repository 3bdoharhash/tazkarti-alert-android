package com.abdo.tazkartialert;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class WatchService extends Service {
    static final String URL_MATCHES = "https://tazkarti.com/data/matches-list-json.json";
    static final String CH_ALERT = "alerts";
    static final String CH_SVC = "service";
    private volatile boolean running = false;
    private Thread worker;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        makeChannels(this);
        Notification.Builder nb = base(CH_SVC).setContentTitle("صافرة")
            .setContentText("بيراقب قايمة المباريات").setOngoing(true);
        startForeground(1, nb.build());
        if (!running) {
            running = true;
            worker = new Thread(new Runnable() { public void run() { loop(); } });
            worker.start();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (worker != null) worker.interrupt();
        super.onDestroy();
    }

    private Notification.Builder base(String channel) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_dialog_info);
        Intent open = new Intent(this, MainActivity.class);
        b.setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE));
        return b;
    }

    static void makeChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel a = new NotificationChannel(CH_ALERT, "تنبيهات التذاكر", NotificationManager.IMPORTANCE_HIGH);
        Uri snd = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        a.setSound(snd, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        a.enableVibration(true);
        a.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 900});
        nm.createNotificationChannel(a);
        NotificationChannel s = new NotificationChannel(CH_SVC, "المراقبة في الخلفية", NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(s);
    }

    static void notifyAlert(Context c, String title, String text) {
        makeChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH_ALERT) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)).setVibrate(new long[]{0, 600, 300, 600});
            b.setPriority(Notification.PRIORITY_MAX);
        }
        Intent open = new Intent(c, AlertActivity.class);
        open.putExtra("text", text);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int rc = (int) (System.currentTimeMillis() % 100000) + 100;
        b.setContentIntent(PendingIntent.getActivity(c, rc, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        nm.notify((int) (System.currentTimeMillis() % 100000) + 10, b.build());
    }

    private void loop() {
        SharedPreferences sp = getSharedPreferences("cfg", Context.MODE_PRIVATE);
        while (running) {
            try {
                check(sp);
            } catch (Exception e) {
                sp.edit().putString("last", now() + " error: " + e.getClass().getSimpleName()).apply();
            }
            int iv = Math.max(120, sp.getInt("interval", 180));
            try { Thread.sleep(iv * 1000L + (long) (Math.random() * 15000)); } catch (InterruptedException e) { return; }
            if (!sp.getBoolean("on", false)) { stopSelf(); return; }
        }
    }

    private static String now() { return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()); }

    private static String fetch() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(URL_MATCHES).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) TazkartiAlert/1.0");
        c.setRequestProperty("Accept", "application/json");
        if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
        InputStream in = c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toString("UTF-8");
    }

    static String norm(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT).replace('أ', 'ا').replace('إ', 'ا').replace('ى', 'ي').replace('ة', 'ه'); }

    static boolean matchesTeam(JSONObject m, String team) {
        String t = norm(team.trim());
        if (t.length() == 0) return true;
        String[] keys = {"teamName1", "teamName2", "teamNameAr1", "teamNameAr2", "teamNameFr1", "teamNameFr2"};
        for (String k : keys) {
            String v = norm(m.optString(k, ""));
            if (v.contains(t)) return true;
        }
        return false;
    }

    static String describe(JSONObject m) {
        String a = m.optString("teamNameAr1", m.optString("teamName1"));
        String b = m.optString("teamNameAr2", m.optString("teamName2"));
        return a + " vs " + b + "\n" + m.optString("kickOffTime", "").replace('T', ' ') + "  " + m.optString("stadiumNameAr", m.optString("stadiumName", ""));
    }

    private void check(SharedPreferences sp) throws Exception {
        JSONArray arr = new JSONArray(fetch());
        String team = sp.getString("team", "");
        JSONObject snap = null;
        String old = sp.getString("snapshot", null);
        if (old != null) snap = new JSONObject(old);
        JSONObject fresh = new JSONObject();
        List<String> alerts = new ArrayList<String>();
        int tracked = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.getJSONObject(i);
            if (!matchesTeam(m, team)) continue;
            tracked++;
            String id = String.valueOf(m.opt("matchId"));
            fresh.put(id, m);
            if (snap == null) continue; // first run: baseline only
            if (!snap.has(id)) {
                alerts.add("NEW match: " + describe(m));
            } else {
                JSONObject before = snap.getJSONObject(id);
                StringBuilder diff = new StringBuilder();
                Iterator<String> it = m.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String a = String.valueOf(m.opt(k)), b = String.valueOf(before.opt(k));
                    if (!a.equals(b)) diff.append(k).append(' ');
                }
                if (diff.length() > 0) alerts.add("CHANGED (" + diff.toString().trim() + "): " + describe(m));
            }
        }
        License.sync(this);
        for (String a : alerts) {
            if (License.canRing(this)) {
                if (!License.licensed(this)) License.consumeTrial(this);
                notifyAlert(this, "صافرة: تحديث في المباريات", a);
            } else {
                notifyAlert(this, "صافرة: فيه تنبيه جديد", "التجربة خلصت. فعّل كود الاشتراك من التطبيق عشان التنبيهات تفضل ترن.");
                break;
            }
        }
        if (!alerts.isEmpty()) License.sync(this);
        sp.edit().putString("snapshot", fresh.toString())
            .putString("last", "Last check " + now() + ", tracking " + tracked + " match(es)").apply();
    }
}
